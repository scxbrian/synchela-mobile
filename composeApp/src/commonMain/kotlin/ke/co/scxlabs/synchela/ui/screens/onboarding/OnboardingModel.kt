package ke.co.scxlabs.synchela.ui.screens.onboarding

import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.db.SynchelaDatabase
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The steps, as the web names them (js/views/onboarding.js). */
enum class Step { WELCOME, GOAL, SOURCES, SALARY, PRIVACY, TRIAL, HISTORY, INSIGHT, BUDGET, DONE }

/** Before sign-up: the choices that need no account. Then "Create my account". */
val INTRO_STEPS = listOf(Step.WELCOME, Step.GOAL, Step.SOURCES, Step.SALARY, Step.PRIVACY, Step.TRIAL)

/** After sign-up, when the intro was finished: only the steps that need an account. */
val SHORT_SETUP = listOf(Step.HISTORY, Step.INSIGHT, Step.BUDGET, Step.DONE)

/** After sign-up without the intro (e.g. "Sign in" → "Create an account"). */
val FULL_SETUP = listOf(
    Step.WELCOME, Step.GOAL, Step.SOURCES, Step.HISTORY, Step.INSIGHT,
    Step.SALARY, Step.BUDGET, Step.PRIVACY, Step.TRIAL, Step.DONE,
)

data class Goal(val id: String, val glyph: String, val title: String, val desc: String)

val GOALS = listOf(
    Goal("fees", "card", "Stop fee leaks", "See every M-Pesa and bank charge, and what they add up to."),
    Goal("budget", "gauge", "Stick to a budget", "Set limits per category and watch them fill up."),
    Goal("salary", "briefcase", "Track my salary", "Net pay after PAYE, SHIF, NSSF and the Housing Levy."),
    Goal("overview", "wallet", "See everything in one place", "Every wallet, bank and MMF in one ledger."),
)

/** Ids match the API's users.heard_from. */
data class Heard(val id: String, val label: String, val ask: String? = null)

val HEARD_FROM = listOf(
    Heard("friend", "Friend or family", "Who? (optional)"),
    Heard("tiktok", "TikTok"),
    Heard("instagram", "Instagram"),
    Heard("x", "X (Twitter)"),
    Heard("facebook", "Facebook"),
    Heard("whatsapp", "WhatsApp"),
    Heard("youtube", "YouTube"),
    Heard("google", "Google search"),
    Heard("app_store", "Play Store / App Store"),
    Heard("ai", "AI assistant", "Which one? ChatGPT, Gemini, Claude… (optional)"),
    Heard("other", "Other", "Where? (optional)"),
)

/** Names match the API's chart, so SMS and statements post into these same wallets. */
data class Source(val name: String, val subtype: String, val group: String, val glyph: String)

val SOURCES = listOf(
    Source("M-Pesa", "mpesa", "Mobile money", "phone"),
    Source("Co-op Bank", "bank", "Banks", "bank"),
    Source("Equity Bank", "bank", "Banks", "bank"),
    Source("KCB Bank", "bank", "Banks", "bank"),
    Source("M-Shwari", "savings", "Savings & MMFs", "piggy"),
    Source("Ziidi", "mmf", "Savings & MMFs", "piggy"),
    Source("Etica", "mmf", "Savings & MMFs", "piggy"),
    Source("Cytonn MMF", "mmf", "Savings & MMFs", "piggy"),
    Source("Cash", "cash", "Cash", "cash"),
)

/**
 * What Pro adds, for the trial step. Features only: no prices and no way to buy here. Pro
 * bought on the web simply shows up on the account.
 */
val TRIAL_FEATURES = listOf(
    "gauge" to "Unlimited budgets, with 80% and 100% alerts",
    "chart" to "Insights and health scores for any period",
    "upload" to "Unlimited statement imports",
    "tag" to "Unlimited auto-categorising rules",
    "briefcase" to "Salary and PAYE calculator",
    "repeat" to "Balance reconciliation",
    "camera" to "Receipt scanning",
)

/** Always free, so nobody worries about the trial ending. */
val ALWAYS_FREE = listOf(
    "Manual entries, every wallet, Home and Ledger",
    "SMS capture for M-Pesa, banks and MMFs",
    "Export and backup of your data",
)

/** Intro answers kept until the new account applies them; a day old and they're dropped. */
@Serializable
data class IntroAnswers(
    val step: Int = 0,
    val goal: String? = null,
    val heardFrom: String? = null,
    val heardDetail: String = "",
    val picked: List<String> = emptyList(),
    val grossMinor: Long? = null,
    val finished: Boolean = false,
    val savedAt: Long = 0,
)

class IntroStore(private val db: SynchelaDatabase) {
    private val json = Json { ignoreUnknownKeys = true }

    fun read(): IntroAnswers? {
        val raw = db.syncQueries.getState(KEY).executeAsOneOrNull()?.state_value ?: return null
        val answers = runCatching { json.decodeFromString(IntroAnswers.serializer(), raw) }.getOrNull() ?: return null
        return answers.takeIf { Nairobi.nowEpochMillis() - it.savedAt < TTL_MS }
    }

    fun write(answers: IntroAnswers) {
        val now = Nairobi.nowEpochMillis()
        db.syncQueries.putState(KEY, json.encodeToString(IntroAnswers.serializer(), answers.copy(savedAt = now)), now)
    }

    fun clear() {
        db.syncQueries.putState(KEY, null, Nairobi.nowEpochMillis())
    }

    private companion object {
        const val KEY = "onboarding.intro"
        const val TTL_MS = 24L * 60 * 60 * 1000
    }
}
