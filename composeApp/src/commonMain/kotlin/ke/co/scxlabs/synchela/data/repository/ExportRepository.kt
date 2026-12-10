package ke.co.scxlabs.synchela.data.repository

import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.data.remote.SynchelaApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/**
 * "Export ledger backup": every account and every transaction, all time. The server serves
 * 200 a page, so this walks the pages (the web asked for 5,000 at once, was refused, and
 * saved backups with no transactions in them).
 */
class ExportRepository(private val api: SynchelaApi, private val auth: AuthRepository) {
    class Snapshot(val accounts: JsonElement, val transactions: List<JsonObject>)

    suspend fun fetch(progress: (Int) -> Unit): Snapshot {
        val accounts = api.accountsRaw()["accounts"] ?: JsonArray(emptyList())
        val rows = mutableListOf<JsonObject>()
        var offset = 0
        while (true) {
            val page = api.transactionsRaw(offset)["transactions"]?.jsonArray.orEmpty().map { it.jsonObject }
            rows += page
            progress(rows.size)
            if (page.size < PAGE || offset > MAX) break
            offset += PAGE
        }
        return Snapshot(accounts, rows)
    }

    fun json(s: Snapshot): ByteArray {
        val body = buildJsonObject {
            put("app", "SyncHela")
            put("format", 1)
            put("exported_at", kotlinx.datetime.Clock.System.now().toString())
            put("user", auth.session.value?.email)
            put("accounts", s.accounts)
            put("transactions", JsonArray(s.transactions))
        }
        return pretty.encodeToString(JsonObject.serializer(), body).encodeToByteArray()
    }

    /** Opens in Excel or Google Sheets. Amounts in shillings, spending negative. */
    fun csv(s: Snapshot): ByteArray {
        val out = StringBuilder("﻿") // BOM: Excel then reads the file as UTF-8
        out.append("Date,Title,Type,Amount (KES),Fee (KES),Category,Account,To account,Source,ID\r\n")
        for (t in s.transactions) {
            val kind = t.text("kind")
            val amount = (t.number("amount_minor") ?: 0L).let { if (kind == "expense") -it else it }
            out.append(
                listOf(
                    t.text("occurred_on"), t.text("title"), kind, shillings(amount), shillings(t.number("fee_minor") ?: 0L),
                    t.text("category"), t.ref("account"), t.ref("to_account"), t.text("source"), t.text("id"),
                ).joinToString(",") { cell(it) },
            ).append("\r\n")
        }
        return out.toString().encodeToByteArray()
    }

    fun fileName(ext: String) = "synchela-backup-${Nairobi.today()}.$ext"

    companion object {
        private const val PAGE = 200
        private const val MAX = 200_000
        private val pretty = Json { prettyPrint = true }

        internal fun shillings(minor: Long): String {
            val sign = if (minor < 0) "-" else ""
            val abs = kotlin.math.abs(minor)
            return "$sign${abs / 100}.${(abs % 100).toString().padStart(2, '0')}"
        }

        /** Quotes when needed; a leading = + - @ is defused so a title can't run as a formula. */
        internal fun cell(value: String): String {
            var v = value
            if (v.isNotEmpty() && v[0] in "=+-@\t\r" && v.toDoubleOrNull() == null) v = "'$v"
            return if (v.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + v.replace("\"", "\"\"") + "\"" else v
        }

        private fun JsonObject.text(key: String): String = (this[key] as? JsonPrimitive)?.contentOrNull.orEmpty()
        private fun JsonObject.number(key: String): Long? = (this[key] as? JsonPrimitive)?.longOrNull
        private fun JsonObject.ref(key: String): String = (this[key] as? JsonObject)?.get("name")?.jsonPrimitive?.contentOrNull.orEmpty()
    }
}
