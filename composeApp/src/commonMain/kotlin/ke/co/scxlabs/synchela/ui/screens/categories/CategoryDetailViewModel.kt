package ke.co.scxlabs.synchela.ui.screens.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.data.remote.CategoryDetailDto
import ke.co.scxlabs.synchela.data.remote.TransactionDto
import ke.co.scxlabs.synchela.data.repository.CategoriesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CategoryDetailUiState(
    val data: CategoryDetailDto? = null,
    val refreshing: Boolean = false,
    val error: String? = null,
    val offline: Boolean = false,
    val renaming: Boolean = false,
    val busy: Boolean = false,
    val dialogError: String? = null,
    /** The "Delete this category?" question is open. */
    val confirmingDelete: Boolean = false,
    /** Set once the server has deleted it, so the screen can leave. */
    val deleted: Boolean = false,
    /** Older entries fetched with "Load more", after the cached first page. */
    val more: List<TransactionDto> = emptyList(),
    val loadingMore: Boolean = false,
    val moreError: String? = null,
) {
    /** The first page and everything loaded after it, each entry once. */
    val transactions: List<TransactionDto>
        get() = ((data?.transactions ?: emptyList()) + more).distinctBy { it.id }
    val total: Int get() = maxOf(data?.total ?: 0, transactions.size)
    val hasMore: Boolean get() = data != null && transactions.size < total
}

class CategoryDetailViewModel(private val repository: CategoriesRepository) : ViewModel() {
    private val _state = MutableStateFlow(CategoryDetailUiState())
    val state: StateFlow<CategoryDetailUiState> = _state.asStateFlow()

    private var categoryId: String? = null
    private var observing: Job? = null

    /** Called by the screen with the category it shows. */
    fun show(id: String) {
        if (id == categoryId) return
        categoryId = id
        _state.value = CategoryDetailUiState()
        observing?.cancel()
        observing = viewModelScope.launch {
            repository.observeDetail(id).collectLatest { dto -> _state.update { it.copy(data = dto) } }
        }
        refresh()
    }

    fun loadMore() {
        val id = categoryId ?: return
        val current = _state.value
        if (current.loadingMore || !current.hasMore) return
        _state.update { it.copy(loadingMore = true, moreError = null) }
        viewModelScope.launch {
            repository.detailPage(id, offset = current.transactions.size).fold(
                onSuccess = { page -> _state.update { it.copy(loadingMore = false, more = it.more + page.transactions) } },
                onFailure = { e ->
                    val api = e as? ApiError
                    _state.update {
                        it.copy(
                            loadingMore = false,
                            moreError = if (api?.isOffline == true) "You're offline. Older entries need a connection." else e.message ?: "Couldn't load more.",
                        )
                    }
                },
            )
        }
    }

    fun refresh() {
        val id = categoryId ?: return
        // A refresh can move entries in or out, so start the extra pages again.
        _state.update { it.copy(refreshing = true, more = emptyList(), moreError = null) }
        viewModelScope.launch {
            val error = repository.refreshDetail(id)
            _state.update {
                it.copy(
                    refreshing = false,
                    offline = error?.isOffline == true,
                    error = error?.let { e -> if (e.isOffline) "Showing saved entries. Not connected." else e.message },
                )
            }
        }
    }

    fun startRename(open: Boolean) = _state.update { it.copy(renaming = open, dialogError = null) }

    fun rename(name: String) {
        val id = categoryId ?: return
        val clean = name.trim()
        if (clean.isEmpty()) return
        _state.update { it.copy(busy = true, dialogError = null) }
        viewModelScope.launch {
            val result = repository.rename(id, clean)
            if (result.isSuccess) {
                _state.update { it.copy(busy = false, renaming = false) }
                refresh()
            } else {
                val api = result.exceptionOrNull() as? ApiError
                _state.update {
                    it.copy(
                        busy = false,
                        dialogError = if (api?.isOffline == true) "You're offline. Renaming needs a connection."
                        else api?.message ?: "Could not rename.",
                    )
                }
            }
        }
    }

    fun askDelete(open: Boolean) = _state.update { it.copy(confirmingDelete = open, error = null) }

    fun delete() {
        val id = categoryId ?: return
        _state.update { it.copy(busy = true, confirmingDelete = false) }
        viewModelScope.launch {
            val result = repository.delete(id)
            val api = result.exceptionOrNull() as? ApiError
            _state.update {
                if (result.isSuccess) it.copy(busy = false, deleted = true)
                else it.copy(
                    busy = false,
                    error = if (api?.isOffline == true) "You're offline. Deleting needs a connection."
                    else api?.message ?: "Could not delete category.",
                )
            }
        }
    }
}
