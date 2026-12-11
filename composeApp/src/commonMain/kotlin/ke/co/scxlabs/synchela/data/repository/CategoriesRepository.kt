package ke.co.scxlabs.synchela.data.repository

import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.data.local.JsonCache
import ke.co.scxlabs.synchela.data.remote.AccountsDto
import ke.co.scxlabs.synchela.data.remote.CategoryDetailDto
import ke.co.scxlabs.synchela.data.remote.SynchelaApi
import kotlinx.coroutines.flow.Flow

/**
 * Categories are ledger accounts of kind expense or income. The list and each category's page
 * are cached for offline reading; creating, renaming and auto-categorising are online only.
 */
class CategoriesRepository(
    private val cache: JsonCache,
    private val api: SynchelaApi,
) {
    fun observeAccounts(): Flow<AccountsDto?> = cache.observe(ACCOUNTS_KEY, AccountsDto.serializer())

    suspend fun refreshAccounts(): ApiError? = try {
        cache.put(ACCOUNTS_KEY, AccountsDto.serializer(), api.accounts())
        null
    } catch (error: ApiError) {
        error
    }

    fun observeDetail(categoryId: String): Flow<CategoryDetailDto?> =
        cache.observe("category:$categoryId", CategoryDetailDto.serializer())

    /** The next [size] entries after [offset], for "Load more". Online only; not cached. */
    suspend fun detailPage(categoryId: String, offset: Int, size: Int = 100): Result<CategoryDetailDto> =
        runCatching { api.categoryDetail(categoryId, limit = size, offset = offset) }

    suspend fun refreshDetail(categoryId: String): ApiError? = try {
        cache.put("category:$categoryId", CategoryDetailDto.serializer(), api.categoryDetail(categoryId))
        null
    } catch (error: ApiError) {
        error
    }

    suspend fun create(name: String, kind: String): Result<Unit> = runCatching { api.createCategory(name, kind); Unit }

    suspend fun rename(categoryId: String, name: String): Result<Unit> =
        runCatching { api.renameAccount(categoryId, name) }

    /** Deletes it on the server, then refreshes the cached list so Categories drops it. */
    suspend fun delete(categoryId: String): Result<Unit> =
        runCatching { api.deleteAccount(categoryId) }.onSuccess { refreshAccounts() }

    /** How many past entries the server's rules moved out of Uncategorised. */
    suspend fun autoCategorisePast(): Result<Int> = runCatching { api.recategorizePast().updated }

    companion object {
        const val ACCOUNTS_KEY = "accounts.all"
    }
}
