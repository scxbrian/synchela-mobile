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

    /** Liveness only; the reply is {"status":"ok"}. */
    /** Google or Apple: an ID token from the phone's own sign-in, exchanged for a device token. */
    suspend fun nativeSignIn(provider: String, idToken: String, deviceName: String, displayName: String?): AuthDto =
        client.post(
            "/auth/oauth/$provider/native",
            AuthDto.serializer(),
            buildJsonObject {
                put("id_token", idToken)
                put("device_name", deviceName)
                if (!displayName.isNullOrBlank()) put("display_name", displayName.take(120))
            },
        )

    suspend fun health() {
        client.get("/health", JsonObject.serializer())
    }

    /** Which SMS reader the server runs ("1" when it doesn't say: older servers). */
    suspend fun smsParserVersion(): String =
        client.get("/health", JsonObject.serializer())["sms_parser"]
            ?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content } ?: "1"

    suspend fun me(): MeDto = client.get("/auth/me", MeDto.serializer())

    /**
     * Signing out of a device means revoking that device's token, not calling /auth/logout:
     * logout ends a browser session, and this app never has one. The name is the device_name
     * the token was created with.
     */
    suspend fun revokeToken(deviceName: String) {
        client.delete("/auth/tokens/$deviceName")
    }

    /** Changes only the fields given; [removeAvatar] sends avatar_url: null. */
    suspend fun updateProfile(displayName: String? = null, removeAvatar: Boolean = false): MeDto =
        client.patch(
            "/auth/me",
            MeDto.serializer(),
            buildJsonObject {
                if (displayName != null) put("display_name", displayName)
                if (removeAvatar) put("avatar_url", kotlinx.serialization.json.JsonNull)
            },
        )

    /** [dataUrl] is the photo itself, as `data:image/jpeg;base64,...` (the web stores the same). */
    suspend fun setAvatar(dataUrl: String): MeDto =
        client.patch("/auth/me", MeDto.serializer(), buildJsonObject { put("avatar_url", dataUrl) })

    suspend fun patchMe(body: JsonObject): MeDto = client.patch("/auth/me", MeDto.serializer(), body)

    /** Forgot password: the server answers the same whether or not the email has an account. */
    suspend fun forgotPassword(email: String) {
        client.post("/auth/password/forgot", JsonObject.serializer(), buildJsonObject { put("email", email) })
    }

    suspend fun resetPassword(email: String, code: String, newPassword: String) {
        client.post(
            "/auth/password/reset",
            JsonObject.serializer(),
            buildJsonObject {
                put("email", email)
                put("code", code)
                put("new_password", newPassword)
            },
        )
    }

    /** Emails a fresh 6-digit code; refused (400) if one went out less than a minute ago. */
    suspend fun sendEmailCode() {
        client.post("/auth/email/send-code", JsonObject.serializer(), buildJsonObject { })
    }

    suspend fun verifyEmail(code: String): MeDto =
        client.post("/auth/email/verify", MeDto.serializer(), buildJsonObject { put("code", code) })

    /** A wallet: kind "asset" with a subtype (mpesa, bank, savings, mmf, cash). */
    suspend fun createWallet(name: String, subtype: String) {
        client.post("/accounts", CreatedAccountDto.serializer(), buildJsonObject { put("name", name); put("kind", "asset"); put("subtype", subtype) })
    }

    /** The account's App PIN, 4 to 6 digits. The server keeps only a hash. */
    suspend fun setPin(pin: String) {
        client.postIgnoringBody("/auth/pin/set", buildJsonObject { put("pin", pin) })
    }

    /** 401 for a wrong PIN (not a lost session), 429 once locked for 15 minutes. */
    suspend fun verifyPin(pin: String) {
        client.postIgnoringBody("/auth/pin/verify", buildJsonObject { put("pin", pin) })
    }

    suspend fun changePassword(current: String, new: String) {
        client.postIgnoringBody("/auth/change-password", buildJsonObject { put("current_password", current); put("new_password", new) })
    }

    /** POST, not DELETE: the server needs the confirmation in the body. */
    suspend fun deleteAccount(password: String?, confirmEmail: String?) {
        client.postIgnoringBody(
            "/auth/delete-account",
            buildJsonObject {
                if (password != null) put("password", password)
                if (confirmEmail != null) put("confirm_email", confirmEmail)
            },
        )
    }

    suspend fun plan(): PlanDto = client.get("/billing/plan", PlanDto.serializer())

    suspend fun reconcile(): ReconcileDto = client.get("/reconcile", ReconcileDto.serializer())

    suspend fun setAccountBalance(accountId: String, balanceMinor: Long) {
        client.postIgnoringBody("/accounts/$accountId/balance", buildJsonObject { put("balance_minor", balanceMinor) })
    }

    suspend fun resetLedger(keepStructure: Boolean) {
        client.postIgnoringBody("/ledger/reset", buildJsonObject { put("keep_structure", keepStructure) })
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

    // ---- backup: the server's own JSON, untouched, so nothing is lost in translation ----
    suspend fun accountsRaw(): JsonObject = client.get("/accounts", JsonObject.serializer())

    suspend fun transactionsRaw(offset: Int): JsonObject = client.get(
        "/transactions",
        JsonObject.serializer(),
        mapOf("granularity" to "all", "all_time" to "true", "limit" to "200", "offset" to offset.toString()),
    )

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

    suspend fun categoryDetail(categoryId: String, limit: Int = 100, offset: Int = 0): CategoryDetailDto =
        client.get("/categories/$categoryId", CategoryDetailDto.serializer(), mapOf("limit" to limit.toString(), "offset" to offset.toString()))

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
    /** Only the text and QR read on the phone are sent; the photo stays on it. Pro only (402). */
    suspend fun parseReceipt(text: String, qr: String?): ReceiptDto =
        client.post(
            "/import/receipt",
            ReceiptDto.serializer(),
            buildJsonObject {
                put("raw_text", text.take(20_000))
                if (qr != null) put("qr_text", qr.take(2_000))
            },
        )

    suspend fun createTransaction(payload: JsonObject): CreatedTransactionDto =
        client.post("/transactions", CreatedTransactionDto.serializer(), payload)

    suspend fun setCategory(transactionId: String, payload: JsonObject) {
        client.patch("/transactions/$transactionId/category", CreatedTransactionDto.serializer(), payload)
    }

    // ---- import ---------------------------------------------------------------------------
    suspend fun importProviders(): ImportProvidersDto = client.get("/import/providers", ImportProvidersDto.serializer())

    suspend fun uploadStatement(providerKey: String, file: ke.co.scxlabs.synchela.core.network.UploadFile, password: String?): ImportJobDto =
        client.upload(
            "/import/statement",
            ImportJobDto.serializer(),
            buildMap {
                put("provider_key", providerKey)
                if (!password.isNullOrBlank()) put("password", password)
            },
            file,
        )

    suspend fun importJob(id: String): ImportJobDto = client.get("/import/jobs/$id", ImportJobDto.serializer())

    suspend fun requestProvider(category: String, name: String, notes: String?, file: ke.co.scxlabs.synchela.core.network.UploadFile?) {
        client.upload(
            "/import/provider-requests",
            JsonObject.serializer(),
            buildMap {
                put("category", category)
                put("institution_name", name)
                if (!notes.isNullOrBlank()) put("notes", notes)
            },
            file,
        )
    }

    // ---- edits (online only) --------------------------------------------------------------
    /** Any of title, note, exclude_from_totals; only the fields given change. */
    suspend fun patchTransaction(id: String, body: JsonObject) {
        client.patch("/transactions/$id", JsonObject.serializer(), body)
    }

    suspend fun addRule(matchType: String, matchValue: String, categoryId: String): RuleResultDto =
        client.post(
            "/rules",
            RuleResultDto.serializer(),
            buildJsonObject {
                put("match_type", matchType)
                put("match_value", matchValue)
                put("category_account_id", categoryId)
                put("apply_to_existing", true)
            },
        )

    suspend fun addToCategory(categoryId: String, transactionIds: List<String>): UpdatedDto =
        client.post(
            "/categories/$categoryId/entries",
            UpdatedDto.serializer(),
            buildJsonObject { put("transaction_ids", kotlinx.serialization.json.JsonArray(transactionIds.map { kotlinx.serialization.json.JsonPrimitive(it) })) },
        )

    suspend fun ingestSms(payload: JsonObject) {
        client.postIgnoringBody("/ingest/sms", payload)
    }

    /** Up to 100 messages in one request; one result per message, in the order sent. */
    suspend fun ingestSmsBatch(messages: List<JsonObject>): SmsBatchDto =
        client.post(
            "/ingest/sms/batch",
            SmsBatchDto.serializer(),
            buildJsonObject { put("messages", kotlinx.serialization.json.JsonArray(messages)) },
        )
}
