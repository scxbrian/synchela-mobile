package ke.co.scxlabs.synchela.data.repository

import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.data.local.JsonCache
import ke.co.scxlabs.synchela.data.remote.InsightsDto
import ke.co.scxlabs.synchela.data.remote.SynchelaApi
import ke.co.scxlabs.synchela.domain.format.Periods
import ke.co.scxlabs.synchela.domain.insights.DayFlow
import ke.co.scxlabs.synchela.domain.insights.InsightMath
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/** What the Insights screen shows for one period: the server's breakdown plus the daily chart. */
@Serializable
data class InsightsSnapshot(val insights: InsightsDto, val days: List<DayFlow>)

class InsightsRepository(
    private val cache: JsonCache,
    private val api: SynchelaApi,
) {
    private fun key(granularity: String, anchorDate: String) = "insights:${Periods.key(granularity, anchorDate)}"

    fun observe(granularity: String, anchorDate: String): Flow<InsightsSnapshot?> =
        cache.observe(key(granularity, anchorDate), InsightsSnapshot.serializer())

    /** Null on success, or the error (a 402 means the period is Pro-only on this plan). */
    suspend fun refresh(granularity: String, anchorDate: String): ApiError? {
        val insights = try {
            api.insights(granularity, anchorDate)
        } catch (error: ApiError) {
            return error
        }
        // The chart is drawn from the period's transactions; without them the rest still shows.
        val rows = runCatching {
            // The API caps a page at 200; asking for more is refused and leaves the chart empty.
            api.transactions(granularity, anchorDate, allTime = granularity == "all", limit = 200).transactions
        }.getOrDefault(emptyList())
        val period = insights.overview.period
        val days = InsightMath.dailySeries(period?.from, period?.to, rows.map { it.toDomain() })
        cache.put(key(granularity, anchorDate), InsightsSnapshot.serializer(), InsightsSnapshot(insights, days))
        return null
    }
}
