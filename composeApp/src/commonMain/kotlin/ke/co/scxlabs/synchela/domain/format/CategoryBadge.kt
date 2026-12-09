package ke.co.scxlabs.synchela.domain.format

/**
 * Which glyph and colour a category gets. Ported rule-for-rule from js/lib/category-badge.js,
 * including the hash fallback, so an unrecognised category gets the same colour on both apps.
 */
data class CategoryBadge(val glyph: String, val tone: Tone)

enum class Tone { OLIVE, GREEN, EMERALD, AMBER, TEAL, BROWN, CORAL, CYAN, PURPLE }

private class Rule(pattern: String, val glyph: String, val tone: Tone) {
    val test = Regex(pattern, RegexOption.IGNORE_CASE)
}

private val RULES = listOf(
    Rule("food|dining|restaurant|cafe|coffee|lunch|dinner|breakfast|snack", "utensils", Tone.OLIVE),
    Rule("grocer|supermarket|naivas|quickmart|carrefour|market", "cart", Tone.GREEN),
    Rule("transport|uber|bolt|matatu|fuel|petrol|parking|fare|travel|trip", "car", Tone.EMERALD),
    Rule("bill|utilit|power|kplc|water|electricity|internet|wifi|fiber", "bolt", Tone.AMBER),
    Rule("airtime|data|safaricom|airtel|telkom|bundles|telecom", "sim", Tone.TEAL),
    Rule("rent|housing|house|mortgage|home", "home", Tone.EMERALD),
    Rule("saving|mmf|etica|ziidi|m-?shwari|lock|invest|chama", "piggy", Tone.GREEN),
    Rule("debt|loan|fuliza|repay|credit|fee|charge|tariff", "card", Tone.BROWN),
    Rule("transfer", "transfer", Tone.EMERALD),
    Rule("shop|cloth|fashion|electronics|personal care", "cart", Tone.OLIVE),
    Rule("health|hospital|clinic|pharmacy|chemist|medical|doctor", "health", Tone.CORAL),
    Rule("entertain|movie|cinema|netflix|game|fun", "film", Tone.CYAN),
    Rule("subscri|spotify|software|cloud|apple|google", "repeat", Tone.PURPLE),
    Rule("salary|wage|payroll|client|freelance|business|consult|retainer|side hustle", "briefcase", Tone.GREEN),
    Rule("gift|family|mom|dad|sister|brother|charity|giving|allowance|grant", "gift", Tone.CORAL),
    Rule("educat|school|tuition|book|course", "education", Tone.CYAN),
    Rule("dividend|interest|refund|reversal", "piggy", Tone.TEAL),
)

private val FALLBACK_TONES = listOf(
    Tone.OLIVE, Tone.EMERALD, Tone.AMBER, Tone.TEAL, Tone.BROWN,
    Tone.CORAL, Tone.CYAN, Tone.PURPLE, Tone.GREEN,
)

/** The web's `h = (h * 31 + charCode) >>> 0`, kept bit-for-bit so colours agree. */
private fun hashTone(name: String): Tone {
    var hash = 0u
    for (character in name) hash = (hash * 31u + character.code.toUInt())
    return FALLBACK_TONES[(hash % FALLBACK_TONES.size.toUInt()).toInt()]
}

fun resolveCategoryBadge(name: String?, kind: String = "expense"): CategoryBadge {
    val label = (name ?: "").trim()
    RULES.firstOrNull { it.test.containsMatchIn(label) }?.let { return CategoryBadge(it.glyph, it.tone) }
    val glyph = when (kind) {
        "income" -> "income"
        "transfer" -> "transfer"
        else -> "tag"
    }
    return CategoryBadge(glyph, hashTone(label.ifEmpty { kind }))
}
