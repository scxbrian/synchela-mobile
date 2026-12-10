package ke.co.scxlabs.synchela.ui.screens.auth

/**
 * The API's password rules (app/core/security.py validate_password), checked as you type so
 * the list under the field ticks off. The server checks again; these only spare a round trip.
 */
object PasswordRules {
    const val MIN = 12
    const val MAX = 128

    private val COMMON_WORDS = """
        password passw0rd passwd pass qwerty qwertyuiop asdfgh asdfghjkl zxcvbnm abc abcdef abcdefgh
        letmein welcome iloveyou admin administrator login master monkey dragon football baseball
        soccer shadow sunshine princess superman batman michael jesus jesuslovesme god love lovely
        hello trustno freedom whatever secret changeme default test testing user guest computer
        internet samsung iphone android google facebook instagram whatsapp tiktok twitter
        synchela mpesa safaricom airtel equity kenya nairobi mombasa kisumu nakuru eldoret
    """.trim().split(Regex("""\s+""")).toSet()
    private val SEQUENCES = listOf("abcdefghijklmnopqrstuvwxyz", "qwertyuiopasdfghjklzxcvbnm", "01234567890", "09876543210")

    data class Check(val label: String, val ok: Boolean)

    /** The ticks shown under the field. */
    fun checks(password: String, email: String, name: String): List<Check> = listOf(
        Check("At least $MIN characters", password.length in MIN..MAX),
        Check("Letters and at least one number or symbol", mixed(password)),
        Check("Not a common word, run or repeat", password.isNotEmpty() && !guessable(password)),
        Check("Doesn't contain your name or email", password.isNotEmpty() && !personal(password, email, name)),
    )

    fun ok(password: String, email: String, name: String): Boolean = checks(password, email, name).all { it.ok }

    /** 0–4 for the bar: the rules first, then length past the minimum. */
    fun strength(password: String, email: String, name: String): Int {
        if (password.isEmpty()) return 0
        val passed = checks(password, email, name).count { it.ok }
        if (passed < 4) return 1 // any rule still failing reads as Weak
        val kinds = listOf(password.any(Char::isLowerCase), password.any(Char::isUpperCase), password.any(Char::isDigit), password.any { !it.isLetterOrDigit() }).count { it }
        return if (password.length >= 16 || kinds >= 4) 4 else 3
    }

    private fun mixed(p: String) = p.any(Char::isLetter) && !p.all(Char::isLetter)

    private fun guessable(p: String): Boolean {
        val lowered = p.lowercase()
        if (lowered.toSet().size < 5) return true
        val letters = lowered.filter(Char::isLetter)
        if (letters in COMMON_WORDS || (letters.length >= 4 && SEQUENCES.any { letters in it })) return true
        val digits = lowered.filter(Char::isDigit)
        return digits.length >= 8 && SEQUENCES.drop(2).any { digits in it + it }
    }

    private fun personal(p: String, email: String, name: String): Boolean {
        val lowered = p.lowercase()
        if (email.isNotBlank() && lowered.trim() == email.trim().lowercase()) return true
        val local = email.substringBefore('@').lowercase()
        if (local.length >= 4 && local in lowered) return true
        return name.lowercase().split(Regex("""\s+""")).any { it.length >= 4 && it in lowered }
    }
}
