package ke.co.scxlabs.synchela.ui.screens.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.data.remote.BudgetItemDto
import ke.co.scxlabs.synchela.data.remote.BudgetsDto
import ke.co.scxlabs.synchela.data.repository.BudgetsRepository
import ke.co.scxlabs.synchela.domain.period.PeriodStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BudgetsUiState(
    val data: BudgetsDto? = null,
    val refreshing: Boolean = false,
    val error: String? = null,
    val offline: Boolean = false,
    /** The category whose limit sheet is open. */
    val editing: BudgetItemDto? = null,
    val saving: Boolean = false,
    /** A message for the open sheet (e.g. Free's 3-budget limit), shown inside it. */
    val sheetError: String? = null,
    /** True when the last refusal was a plan limit, so the sheet offers "See plans". */
    val sheetNeedsPro: Boolean = false,
    val salaryError: String? = null,
    /** The salary sheet is open. */
    val editingSalary: Boolean = false,
    /** The new-expense-category sheet is open. */
    val addingCategory: Boolean = false,
    /** A one-off line for the toast ("Saved Rent budget."). */
    val message: String? = null,
)

class BudgetsViewModel(
    private val repository: BudgetsRepository,
    private val periods: PeriodStore,
) : ViewModel() {

    private val _state = MutableStateFlow(BudgetsUiState())
    val state: StateFlow<BudgetsUiState> = _state.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val cached = periods.period.flatMapLatest { repository.observe(it.granularity, it.anchorIso) }

    init {
        viewModelScope.launch { cached.collectLatest { data -> _state.update { it.copy(data = data) } } }
        viewModelScope.launch { periods.period.drop(1).collectLatest { refresh() } }
        refresh()
    }

    fun refresh() {
        val p = periods.period.value
        _state.update { it.copy(refreshing = true) }
        viewModelScope.launch {
            val error = repository.refresh(p.granularity, p.anchorIso)
            _state.update {
                it.copy(
                    refreshing = false,
                    offline = error?.isOffline == true,
                    error = error?.let { e -> if (e.isOffline) "Showing saved budgets. Not connected." else e.message },
                )
            }
        }
    }

    fun edit(item: BudgetItemDto?) {
        _state.update { it.copy(editing = item, sheetError = null, sheetNeedsPro = false) }
    }

    /** [limitMinor] is a monthly amount; the server scales it to weeks, days and years. */
    fun saveLimit(limitMinor: Long) {
        val item = _state.value.editing ?: return
        runWrite("Saved ${item.categoryName} budget.") { repository.setLimit(item.categoryId, limitMinor) }
    }

    fun removeLimit() {
        val item = _state.value.editing ?: return
        runWrite("Removed ${item.categoryName} budget.") { repository.removeLimit(item.categoryId) }
    }

    private fun runWrite(done: String, write: suspend () -> Result<Unit>) {
        _state.update { it.copy(saving = true, sheetError = null, sheetNeedsPro = false) }
        viewModelScope.launch {
            val result = write()
            val error = result.exceptionOrNull() as? ApiError
            if (result.isSuccess) {
                _state.update { it.copy(saving = false, editing = null, message = done) }
                refresh()
            } else {
                _state.update {
                    it.copy(
                        saving = false,
                        sheetError = describeWrite(error),
                        sheetNeedsPro = (error as? ApiError.Http)?.status == 402,
                    )
                }
            }
        }
    }

    fun editSalary(open: Boolean) = _state.update { it.copy(editingSalary = open, salaryError = null) }

    fun saveSalary(input: ke.co.scxlabs.synchela.data.remote.PayrollInput) =
        salaryWrite("Payslip & deductions updated.") { repository.setSalary(input).map { } }

    fun clearSalary() = salaryWrite("Salary profile cleared.") { repository.clearSalary() }

    private fun salaryWrite(done: String, write: suspend () -> Result<Unit>) {
        _state.update { it.copy(saving = true, salaryError = null) }
        viewModelScope.launch {
            val result = write()
            _state.update {
                it.copy(
                    saving = false,
                    editingSalary = if (result.isSuccess) false else it.editingSalary,
                    message = if (result.isSuccess) done else it.message,
                    salaryError = result.exceptionOrNull()?.let { e -> describeWrite(e as? ApiError) },
                )
            }
            if (result.isSuccess) refresh()
        }
    }

    fun addingCategory(open: Boolean) = _state.update { it.copy(addingCategory = open, sheetError = null) }

    fun createCategory(name: String, limitMinor: Long?) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        _state.update { it.copy(saving = true, sheetError = null) }
        viewModelScope.launch {
            val result = repository.createCategory(clean, limitMinor)
            val error = result.exceptionOrNull() as? ApiError
            _state.update {
                it.copy(
                    saving = false,
                    addingCategory = if (result.isSuccess) false else it.addingCategory,
                    message = if (result.isSuccess) "Created \"$clean\"." else it.message,
                    sheetError = if (result.isSuccess) null else describeWrite(error),
                    sheetNeedsPro = (error as? ApiError.Http)?.status == 402,
                )
            }
            if (result.isSuccess) refresh()
        }
    }

    fun messageShown() = _state.update { it.copy(message = null) }

    private fun describeWrite(error: ApiError?): String = when {
        error == null -> "Something went wrong."
        error.isOffline -> "You're offline. Budgets and salary need a connection to save."
        else -> error.message ?: "Could not save."
    }
}
