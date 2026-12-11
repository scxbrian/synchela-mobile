package ke.co.scxlabs.synchela.domain

/**
 * Turns M-Pesa's titles into the name a person would say, for display only (the stored title,
 * search and categorising rules keep the full text):
 *
 *   "6548054 - David Kireru Wanjohi"                 → "David Kireru Wanjohi"
 *   "Sent to - 254725***812 BENARD LUKAS"            → "Benard Lukas"
 *   "Customer Bundle Purchase to 4093441SAFARICOM DATA BUNDLES by - 2547…"  → "Safaricom Data Bundles"
 *   "Business Payment from 333223 - M-KOPA via API. Original conversation ID is …"  → "M-KOPA"
 *   "Deposit of Funds at Agent Till 106280 - SEVEN ELEVEN INVESTMENTS LTD …"  → "Agent deposit · Seven Eleven Investments Ltd …"
 *
 * Anything it doesn't recognise comes back unchanged.
 */
object PayeeName {
    private val flags = setOf(RegexOption.IGNORE_CASE)
    private const val MASKED = """(?:\+?\b\d+\*+\d+|\b\d{9,12}\b)"""

    private val rules: List<Pair<Regex, (MatchResult) -> String>> = listOf(
        // Airtime and bundles bought for yourself: the shop, not your own name.
        Regex("""^(?:Customer Bundle Purchase|Recharge for Customer|Customer Airtime Purchase)\s+to\s+\d*\s*(.+?)\s+by\s+-\s+.*$""", flags) to { m -> m.groupValues[1] },
        // Bulk payments in: "Business Payment from 333223 - M-KOPA via API. Original conversation ID is …"
        Regex("""^Business Payment from\s+\d+\s+-\s+(.+?)(?:\s+via API.*)?$""", flags) to { m -> m.groupValues[1].replace(Regex("""\s*-\s*(?:Bulk(?: Payment)?|B2C)\s*$""", flags), "") },
        // Online card payments: "Card Pay Bill Online to 903470 - M-PESA GlobalPay Acc. DLC* PRIME VIDEO"
        Regex("""^Card Pay Bill Online to\s+\d+\s+-\s+M-PESA GlobalPay(?: Acc\.)?\s*(.*)$""", flags) to { m -> card(m.groupValues[1], dropCountry = true).ifEmpty { "Card payment" } },
        Regex("""^GlobalPay reversal from.*$""", flags) to { _ -> "Card refund" },
        // Bank card lines: "REV:Spotify 919856 3014…", "Google LinkedIn Jobs 492454 3014…"
        Regex("""^REV:\s*(.+)$""", flags) to { m -> "Refund · " + card(m.groupValues[1]) },
        // Money in from M-Pesa on a bank statement: "TE961H2T5M 2547… 0110… MPESAC2B_400 200 BRIAN KENNEDY"
        Regex("""^.*\bMPESAC2B.*$""", flags) to { _ -> "From M-Pesa" },
        Regex("""^Send Money to\s+.*$""", flags) to { m -> m.value },
        // "Eldoretwest002 ATM0181 3014… 0110…": a cash machine.
        Regex("""^(\S+)\s+ATM\d{3,}\b.*$""", flags) to { m -> "ATM withdrawal · " + m.groupValues[1] },
        // Agent deposits name the shop twice ("X by X\Ak"); keep the first.
        Regex("""^Deposit of Funds at Agent Till\s+\d+\s+-\s+(.+?)(?:\s+by\s+.*)?$""", flags) to { m -> "Agent deposit · " + tidy(m.groupValues[1]) },
        Regex("""^Customer Withdrawal At Agent Till\s+\d+\s+-\s+(.+?)(?:\s+by\s+.*)?$""", flags) to { m -> "Agent withdrawal · " + tidy(m.groupValues[1]) },
        Regex("""^Cash withdrawal\s+·\s+Agent Till\s+\d+\s+-\s+(.+)$""", flags) to { m -> "Cash withdrawal · " + tidy(m.groupValues[1]) },
        // Bank statement lines: "ABE813DDF226 TRANSFER TO M-PESA 254705984412"
        Regex("""^(?:[A-Z0-9]{10,14}\s+)?TRANSFER TO M-PESA\b.*$""", flags) to { _ -> "Transfer to M-Pesa" },
        Regex("""^(?:[A-Z0-9]{10,14}\s+)?(?:Safaricom\s+)?PayToTill\s+(\d+).*$""", flags) to { m -> "Till " + m.groupValues[1] },
        // Anything ending in a masked phone and a name: "Sent to - 254725***812 BENARD LUKAS",
        // "Received from - 0799***546 Marion Ambia", "Pochi La Biashara · - 254115***043 Mark Wambura",
        // "Send Money Reversal via API to - 254711***877 MARIAM SULEIMAN"
        Regex("""^(.*?)\s*-\s*$MASKED\s+(.*[A-Za-z].*)$""", flags) to { m -> reversal(m.groupValues[1]) + tidy(m.groupValues[2]) },
        // Tills and paybills, with or without words first: "6548054 - David Kireru Wanjohi",
        // "Merchant Customer Payment from 6498133 - TEDDY ODERA", "Reversal: 4027701 - SPOTIFY",
        // "Offnet C2B Transfer to 585555 - AIRTEL MONEY. for Mobile No. 2547…"
        Regex("""^(.*?)\s*\b\d{5,8}\s+-\s+(.+?)(?:\.?\s+for Mobile No\..*)?$""", flags) to { m -> reversal(m.groupValues[1]) + tidy(m.groupValues[2]) },
    )

    fun of(title: String): String {
        val raw = title.trim()
        for ((rx, pick) in rules) {
            val m = rx.matchEntire(raw) ?: continue
            val name = tidy(pick(m))
            return name.ifEmpty { raw }
        }
        val cleaned = withoutReferences(raw)
        return tidy(cleaned).ifEmpty { raw }
    }

    private fun reversal(prefix: String) = if (prefix.contains("reversal", ignoreCase = true)) "Reversal · " else ""

    /** "GOOGLE *Spotify g.co/helppay#US" → "Spotify"; "0302316631496886 Spotify Stockholm SE" → "Spotify Stockholm"; "CANVA* PAAAAG4…" → "Canva". */
    private fun card(text: String, dropCountry: Boolean = false): String {
        val words = text.split(Regex("""\s+""")).filter { w ->
            w.isNotBlank() && !REFERENCE.matches(w) && !BANK_REF.matches(w) && !w.all(Char::isDigit) &&
                !w.startsWith("g.co", ignoreCase = true) && !w.startsWith("+") && !Regex("""\d{3}-\d{4,}""").matches(w) && !CODE.matches(w)
        }.toMutableList()
        if (dropCountry && words.size > 1 && Regex("""[A-Z]{2}""").matches(words.last())) words.removeAt(words.lastIndex) // country code
        val joined = words.joinToString(" ")
        val star = Regex("""^(\S+?)\s?\*\s?(.*)$""").matchEntire(joined)
        if (star != null) {
            val rest = star.groupValues[2].trim()
            return tidy(if (rest.count(Char::isLetter) >= 3 && !Regex("""^[A-Z0-9]{8,}$""").matches(rest)) rest else star.groupValues[1])
        }
        return tidy(joined)
    }

    // Card and bank lines are mostly reference numbers around a few words:
    // "409289:000000 01101884530001 440783OIDAAF9226 Debit Card Annual Fe" → "Debit Card Annual Fe"
    // "Google EA SPORTS FC M 637511 30145069226 01101884530001 99999999 4098484561" → "Google EA SPORTS FC M"
    private val REFERENCE = Regex("""^(?=.*\d.*\d.*\d.*\d.*\d.*\d)[A-Za-z0-9:/*.-]+$""")
    private val CODE = Regex("""^(?=.*\d)(?=.*[A-Za-z])[A-Za-z0-9]{7,}$""")
    private val BANK_REF = Regex("""^(?=.*\d)(?=.*[A-Z])[A-Z0-9]{10,14}$""")

    private fun withoutReferences(raw: String): String {
        val words = raw.split(Regex("""\s+""")).filter { it.isNotBlank() }
        if (words.none { REFERENCE.matches(it) || BANK_REF.matches(it) }) return raw
        val text = card(words.filterNot { it == "null" }.joinToString(" "))
        return if (text.count(Char::isLetter) >= 3) text else raw
    }

    // Words kept in capitals even when a name is retyped in normal case.
    private val ACRONYMS = setOf(
        "KCB", "NCBA", "DTB", "SBM", "ABC", "I&M", "KRA", "NHIF", "NSSF", "SHA", "SHIF", "KPLC", "MMF", "ATM", "CBD",
        "M-PESA", "MPESA", "M-KOPA", "TV", "DSTV", "GOTV", "KFC", "SACCO", "HQ", "UK", "USA", "AC", "PA", "LLC", "EA",
    )

    private fun tidy(name: String): String {
        var s = name.replace('�', ' ').replace(Regex("""\s+_\s+\d+$"""), "").replace(Regex("""\s*\.\.+$"""), "").replace(Regex("""\.?\s*Original conversation ID.*$""", flags), "")
        s = s.replace(Regex("""\s+"""), " ").trim().trimEnd('-', ' ', '.')
        // Shouted or all-lowercase names read better in normal case; mixed case is left as typed.
        val letters = s.filter(Char::isLetter)
        if (letters.isNotEmpty() && (letters.all(Char::isUpperCase) || letters.all(Char::isLowerCase))) {
            s = s.split(' ').joinToString(" ") { word -> recase(word) }
        }
        return s
    }

    private fun recase(word: String): String {
        if (word.uppercase() in ACRONYMS) return word.uppercase()
        return word.lowercase().split('-').joinToString("-") { part -> part.replaceFirstChar { it.uppercase() } }
    }
}
