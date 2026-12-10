package ke.co.scxlabs.synchela.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.core.network.UploadFile
import ke.co.scxlabs.synchela.core.prefs.BalancePrivacy
import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.data.remote.ImportJobDto
import ke.co.scxlabs.synchela.data.remote.PayrollDto
import ke.co.scxlabs.synchela.data.remote.PayrollInput
import ke.co.scxlabs.synchela.data.remote.SynchelaApi
import ke.co.scxlabs.synchela.data.repository.AuthRepository
import ke.co.scxlabs.synchela.data.repository.ImportJobs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What "What we found" shows, from the person's own ledger. */
data class Found(val fees: Long, val spent: Long, val topName: String?, val topMinor: Long, val count: Int)

data class BudgetChoice(val id: String, val name: String, val spentMinor: Long)

data class OnboardingState(
    val steps: List<Step>,
    val index: Int = 0,
    /** +1 going forward, -1 going back: which way the step slides. */
    val direction: Int = 1,
    val goal: String? = null,
    val heardFrom: String? = null,
    val heardDetail: String = "",
    val heardSaved: Boolean = false,
    val picked: Set<String> = setOf("M-Pesa"),
    val walletsMade: Int = 0,
    val grossText: String = "",
    val payroll: PayrollDto? = null,
    val hideBalances: Boolean = false,
    // history
    val statement: UploadFile? = null,
    val statementPassword: String = "",
    val uploading: Boolean = false,
    val statementError: String? = null,
    // insight and budget
    val found: Found? = null,
    val budgetChoices: List<BudgetChoice> = emptyList(),
    val budgetCategory: String? = null,
    val budgetText: String = "",
    val budgetSaved: Boolean = false,
    val trialDays: Int? = null,
    val busy: Boolean = false,
    val message: String? = null,
) {
    val step: Step get() = steps[index]
    val last: Boolean get() = index == steps.lastIndex
}

/**
 * The web's onboarding, in two parts. [intro] runs before the account exists and keeps its
 * answers on the phone; setup runs after sign-up and applies them. Everything after the goal
 * can be skipped, and nothing here blocks the app.
 */
class OnboardingViewModel(
    private val intro: Boolean,
    private val api: SynchelaApi,
    private val auth: AuthRepository,
    private val store: IntroStore,
    private val privacy: BalancePrivacy,
    private val jobs: ImportJobs,
) : ViewModel() {
    // A finished intro that was never followed by sign-up: "Get started" again starts fresh.
    private val saved = store.read()?.let { if (intro && it.finished) { store.clear(); null } else it }
    private val applyIntro = !intro && saved?.finished == true

    private val _state = MutableStateFlow(
        OnboardingState(
            steps = when {
                intro -> INTRO_STEPS
                applyIntro -> SHORT_SETUP
                else -> FULL_SETUP
            },
            index = if (intro && saved != null && !saved.finished) saved.step.coerceIn(0, INTRO_STEPS.lastIndex) else 0,
            goal = (if (intro || applyIntro) saved?.goal else null) ?: auth.session.value?.goal,
            heardFrom = if (intro) saved?.heardFrom else null,
            heardDetail = if (intro) saved?.heardDetail.orEmpty() else "",
            heardSaved = auth.session.value?.heardFromSaved == true,
            picked = saved?.picked?.takeIf { it.isNotEmpty() && intro }?.toSet() ?: setOf("M-Pesa"),
            grossText = saved?.grossMinor?.takeIf { intro }?.let { (it / 100).toString() }.orEmpty(),
        ),
    )
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    /** The statement job, while it runs, from the same tracker as the bar above the nav. */
    val job: StateFlow<ImportJobDto?> = jobs.job

    init {
        viewModelScope.launch { _state.update { it.copy(hideBalances = privacy.hidden.first()) } }
        if (applyIntro) viewModelScope.launch { applySaved(saved!!) }
        if (!intro) {
            loadFound()
            viewModelScope.launch {
                val days = runCatching { api.plan().trialDaysLeft }.getOrNull()
                _state.update { it.copy(trialDays = days) }
            }
        }
        enter(_state.value.step)
    }

    // ---- moving --------------------------------------------------------------------------

    /** Continue: does the step's work (save goal, create wallets…), then moves on. */
    fun next(onFinished: () -> Unit) {
        val s = _state.value
        when (s.step) {
            Step.GOAL -> {
                if (s.goal == null) return say("Choose one to continue, or tap Skip.")
                if (!intro) viewModelScope.launch {
                    auth.saveOnboarding(goal = s.goal, heardFrom = s.heardFrom.takeIf { !s.heardSaved }, heardDetail = s.heardDetail)
                }
            }
            Step.SOURCES -> if (!intro && s.picked.isNotEmpty() && s.walletsMade == 0) {
                return work { createWallets(s.picked); advance(onFinished) }
            }
            Step.SALARY -> {
                val gross = grossMinor(s.grossText)
                if (!intro && gross != null && s.payroll?.grossMinor != gross) {
                    return work { calculate(gross); advance(onFinished) }
                }
            }
            Step.BUDGET -> if (!s.budgetSaved && s.budgetCategory != null && minor(s.budgetText) != null) {
                return work { saveBudget(); advance(onFinished) }
            }
            else -> Unit
        }
        advance(onFinished)
    }

    fun skip(onFinished: () -> Unit) = advance(onFinished)

    /** False when there is nowhere to go back to (the caller then leaves the intro). */
    fun back(): Boolean {
        val s = _state.value
        if (s.index == 0) return false
        _state.update { it.copy(index = it.index - 1, direction = -1, message = null) }
        remember()
        return true
    }

    private fun advance(onFinished: () -> Unit) {
        val s = _state.value
        if (s.last) {
            finish(onFinished)
            return
        }
        _state.update { it.copy(index = it.index + 1, direction = 1, message = null) }
        remember()
        enter(_state.value.step)
    }

    private fun enter(step: Step) {
        when (step) {
            Step.INSIGHT -> loadFound()
            Step.BUDGET -> loadBudgets()
            else -> Unit
        }
    }

    private fun finish(onFinished: () -> Unit) {
        val s = _state.value
        if (intro) {
            store.write(answers(s).copy(finished = true))
            onFinished()
            return
        }
        store.clear()
        viewModelScope.launch {
            auth.saveOnboarding(completed = true)
            onFinished()
        }
    }

    private fun answers(s: OnboardingState) = IntroAnswers(
        step = s.index,
        goal = s.goal,
        heardFrom = s.heardFrom,
        heardDetail = s.heardDetail,
        picked = s.picked.toList(),
        grossMinor = grossMinor(s.grossText),
    )

    private fun remember() {
        if (intro) store.write(answers(_state.value))
    }

    // ---- choices -------------------------------------------------------------------------

    fun pickGoal(id: String) = _state.update { it.copy(goal = id, message = null) }

    fun pickHeard(id: String) = _state.update { it.copy(heardFrom = if (it.heardFrom == id) null else id, heardDetail = "") }

    fun heardDetail(text: String) = _state.update { it.copy(heardDetail = text.take(120)) }

    fun toggleSource(name: String) = _state.update {
        it.copy(picked = if (name in it.picked) it.picked - name else it.picked + name)
    }

    fun gross(text: String) = _state.update { it.copy(grossText = text.filter(Char::isDigit).take(9)) }

    fun calculateNow() {
        val gross = grossMinor(_state.value.grossText) ?: return say("Enter your monthly gross pay.")
        work { calculate(gross) }
    }

    fun setHidden(on: Boolean) {
        privacy.set(on)
        _state.update { it.copy(hideBalances = on) }
    }

    fun pickStatement(file: UploadFile?) {
        if (file == null) return
        if (file.bytes.size > 10 * 1024 * 1024) return say("Statement PDF must be 10 MB or smaller.")
        _state.update { it.copy(statement = file, statementError = null) }
    }

    fun statementPassword(text: String) = _state.update { it.copy(statementPassword = text) }

    fun uploadStatement() {
        val s = _state.value
        val file = s.statement ?: return
        _state.update { it.copy(uploading = true, statementError = null) }
        viewModelScope.launch {
            try {
                // "auto": the server reads the first page and works out whose statement it is.
                val started = api.uploadStatement("auto", file, s.statementPassword.trim())
                jobs.track(started)
                _state.update { it.copy(uploading = false, statement = null, statementPassword = "") }
            } catch (e: ApiError) {
                _state.update {
                    it.copy(uploading = false, statementError = if (e.isOffline) "You're offline. You can import it later from Import." else e.message ?: "Could not upload that statement.")
                }
            }
        }
    }

    fun pickBudgetCategory(id: String) = _state.update { it.copy(budgetCategory = id) }

    fun budgetLimit(text: String) = _state.update { it.copy(budgetText = text.filter(Char::isDigit).take(9)) }

    fun messageShown() = _state.update { it.copy(message = null) }

    // ---- work ----------------------------------------------------------------------------

    private suspend fun applySaved(a: IntroAnswers) {
        auth.saveOnboarding(goal = a.goal, heardFrom = a.heardFrom, heardDetail = a.heardDetail)
        if (a.picked.isNotEmpty()) runCatching { createWallets(a.picked.toSet()) }
        a.grossMinor?.let { runCatching { calculate(it) } }
        store.write(a.copy(finished = true, picked = emptyList(), grossMinor = null, goal = null, heardFrom = null))
    }

    private suspend fun createWallets(names: Set<String>) {
        try {
            val have = api.accounts().accounts.map { it.name.lowercase() }.toSet()
            var made = 0
            for (name in names) {
                if (name.lowercase() in have) continue
                val src = SOURCES.firstOrNull { it.name == name } ?: continue
                api.createWallet(src.name, src.subtype)
                made += 1
            }
            _state.update { it.copy(walletsMade = names.size, message = "${names.size} wallet${if (names.size == 1) "" else "s"} ready.") }
        } catch (e: ApiError) {
            say(if (e.isOffline) "You're offline. Add wallets later from Home." else e.message ?: "Couldn't create your wallets.")
        }
    }

    private suspend fun calculate(gross: Long) {
        try {
            val pay = api.setPayroll(PayrollInput(grossMinor = gross))
            _state.update { it.copy(payroll = pay) }
        } catch (e: ApiError) {
            say(if (e.isOffline) "You're offline. Add your salary later on Budgets." else e.message ?: "Couldn't work that out.")
        }
    }

    private fun loadFound() {
        viewModelScope.launch {
            val data = try {
                // New accounts are on the trial, so all-time works; after it, this month does.
                api.insights("all", Nairobi.today().toString())
            } catch (e: ApiError) {
                if (e is ApiError.Http && e.status == 402) runCatching { api.insights("month", Nairobi.today().toString()) }.getOrNull() else null
            }
            val cats = data?.categories.orEmpty()
            val top = cats.firstOrNull { !Regex("uncategori[sz]ed", RegexOption.IGNORE_CASE).containsMatchIn(it.name) }
            _state.update {
                it.copy(
                    found = Found(
                        fees = data?.overview?.summary?.feesMinor ?: 0,
                        spent = data?.overview?.summary?.expensesMinor ?: 0,
                        topName = top?.name,
                        topMinor = top?.minor ?: 0,
                        count = cats.sumOf { c -> c.count },
                    ),
                )
            }
        }
    }

    private fun loadBudgets() {
        if (_state.value.budgetChoices.isNotEmpty()) return
        viewModelScope.launch {
            val list = runCatching { api.budgets("month", Nairobi.today().toString()).budgets }.getOrNull().orEmpty()
                .map { BudgetChoice(it.categoryId, it.categoryName, it.spentMinor) }
                .sortedByDescending { it.spentMinor }
            val top = _state.value.found?.topName
            _state.update { s ->
                s.copy(
                    budgetChoices = list,
                    budgetCategory = s.budgetCategory ?: (list.firstOrNull { it.name == top } ?: list.firstOrNull())?.id,
                    budgetText = s.budgetText.ifEmpty { s.found?.topMinor?.takeIf { it > 0 }?.let { roundUp(it).toString() }.orEmpty() },
                )
            }
        }
    }

    private suspend fun saveBudget() {
        val s = _state.value
        val id = s.budgetCategory ?: return
        val limit = minor(s.budgetText) ?: return
        try {
            api.setBudget(id, limit)
            _state.update { it.copy(budgetSaved = true, message = "Budget saved.") }
        } catch (e: ApiError) {
            say(if (e.isOffline) "You're offline. Set it later on Budgets." else e.message ?: "Couldn't save that budget.")
        }
    }

    private fun work(block: suspend () -> Unit) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                block()
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    private fun say(text: String) = _state.update { it.copy(message = text) }
}

private fun minor(text: String): Long? = text.toLongOrNull()?.takeIf { it > 0 }?.times(100)
private fun grossMinor(text: String): Long? = minor(text)

/** A friendly starting limit: what they spent, rounded up to the next 500 shillings. */
private fun roundUp(minor: Long): Long = ((minor / 100 + 499) / 500) * 500
