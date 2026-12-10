package ke.co.scxlabs.synchela.data.remote

import ke.co.scxlabs.synchela.core.network.ApiClient
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * One function per endpoint the app uses, named after it. Paths are relative to /api, which
 * [ApiClient] adds.
 */
class SynchelaApi(private val client: ApiClient) {

    // ---- auth ----------------------------------------------------------------------------
    /**
     * Sending `device_name` is what makes the server mint a long-lived token with scope
     * "mobile"; without it we would only get a session cookie, which a native app cannot use.
     */
    suspend fun login(email: String, password: String, deviceName: String): AuthDto =
        client.post(
            "/auth/login",
            AuthDto.serializer(),
            buildJsonObject {
                put("email", email)
                put("password", password)
                put("device_name", deviceName)
            },
        )

    suspend fun register(
        email: String,
        displayName: String,
        password: String,
        deviceName: String,
    ): AuthDto = client.post(
        "/auth/register",
        AuthDto.serializer(),
        buildJsonObject {
            put("email", email)
            put("display_name", displayName)
            put("password", password)
            put("device_name", deviceName)
        },
    )

    suspend fun me(): MeDto = client.get("/auth/me", MeDto.serializer())

    /**
     * Signing out of a device means revoking that device's token, not calling /auth/logout:
     * logout ends a browser session, and this app never has one. The name is the device_name
     * the token was created with.
     */
    suspend fun revokeToken(deviceName: String) {
        client.delete("/auth/tokens/$deviceName")
    }

    // ---- reads ---------------------------------------------------------------------------
    suspend fun overview(granularity: String, anchorDate: String): OverviewDto =
        client.get(
            "/overview",
            OverviewDto.serializer(),
            mapOf("granularity" to granularity, "date" to anchorDate),
        )

    suspend fun transaction(id: String): TransactionDetailDto =
        client.get("/transactions/$id", TransactionEnvelopeDto.serializer(), emptyMap()).transaction

    suspend fun transactions(
        granularity: String,
        anchorDate: String,
        kind: String? = null,
        account: String? = null,
        category: String? = null,
        query: String? = null,
        allTime: Boolean = false,
        limit: Int = 100,
        offset: Int = 0,
    ): TransactionsPageDto = client.get(
        "/transactions",
        TransactionsPageDto.serializer(),
        mapOf(
            "granularity" to granularity,
            "date" to anchorDate,
            "kind" to kind,
            "account" to account,
            "category" to category,
            "q" to query,
            "all_time" to if (allTime) "true" else null,
            "limit" to limit.toString(),
            "offset" to offset.toString(),
        ),
    )

    suspend fun accounts(): AccountsDto = client.get("/accounts", AccountsDto.serializer())

    suspend fun budgets(granularity: String, anchorDate: String): BudgetsDto =
        client.get(
            "/budgets",
            BudgetsDto.serializer(),
            mapOf("granularity" to granularity, "date" to anchorDate),
        )

    suspend fun insights(granularity: String, anchorDate: String): InsightsDto =
        client.get(
            "/insights",
            InsightsDto.serializer(),
            mapOf("granularity" to granularity, "date" to anchorDate),
        )

    suspend fun categoryDetail(categoryId: String, limit: Int = 100): CategoryDetailDto =
        client.get("/categories/$categoryId", CategoryDetailDto.serializer(), mapOf("limit" to limit.toString()))

    // ---- categories (online only, like the web) ------------------------------------------
    /** Returns the new category's id. */
    suspend fun createCategory(name: String, kind: String): String? =
        client.post("/accounts", CreatedAccountDto.serializer(), buildJsonObject { put("name", name); put("kind", kind) })
            .let { it.account?.id ?: it.id }

    suspend fun deleteAccount(accountId: String) {
        client.delete("/accounts/$accountId")
    }

    suspend fun renameAccount(accountId: String, name: String) {
        client.patch("/accounts/$accountId", JsonObject.serializer(), buildJsonObject { put("name", name) })
    }

    /** Re-runs the categorisation rules over past uncategorised entries. */
    suspend fun recategorizePast(): RecategorizeDto =
        client.post("/categories/recategorize", RecategorizeDto.serializer(), buildJsonObject { })

    // ---- budgets and salary (online only: a limit is a setting, not a ledger write) -----
    suspend fun setBudget(categoryId: String, limitMinor: Long) {
        client.put("/budgets/$categoryId", JsonObject.serializer(), buildJsonObject { put("limit_minor", limitMinor) })
    }

    suspend fun removeBudget(categoryId: String) {
        client.delete("/budgets/$categoryId")
    }

    suspend fun setPayroll(input: PayrollInput): PayrollDto =
        client.put(
            "/budgets/payroll",
            PayrollDto.serializer(),
            buildJsonObject {
                put("gross_minor", input.grossMinor)
                put("sacco_minor", input.saccoMinor)
                put("loan_minor", input.loanMinor)
                put("other_deductions_minor", input.otherMinor)
                put("working_days_per_month", input.workingDays)
                put("hours_per_day", input.hoursPerDay)
            },
        )

    suspend fun clearPayroll() {
        client.delete("/budgets/payroll")
    }

    // ---- writes (replayed from the outbox) -----------------------------------------------
    suspend fun createTransaction(payload: JsonObject): CreatedTransactionDto =
        client.post("/transactions", CreatedTransactionDto.serializer(), payload)

    suspend fun setCategory(transactionId: String, payload: JsonObject) {
        client.patch("/transactions/$transactionId/category", CreatedTransactionDto.serializer(), payload)
    }

    suspend fun ingestSms(payload: JsonObject) {
        client.postIgnoringBody("/ingest/sms", payload)
    }
}
