package ke.co.scxlabs.synchela

import ke.co.scxlabs.synchela.domain.PayeeName
import kotlin.test.Test
import kotlin.test.assertEquals

class PayeeNameTest {
    private fun check(expected: String, title: String) = assertEquals(expected, PayeeName.of(title), title)

    @Test
    fun tills_and_paybills_lose_the_number() {
        check("David Kireru Wanjohi", "6548054 - David Kireru Wanjohi")
        check("Primeplus Chemist Limited - KCB", "7621893 - PRIMEPLUS CHEMIST LIMITED - KCB")
        check("Teddy Odera", "Merchant Customer Payment from 6498133 - TEDDY ODERA")
        check("Airtel Money", "Offnet C2B Transfer to 585555 - AIRTEL MONEY. for Mobile No. 254788368328")
        check("Reversal · Spotify", "Reversal: 4027701 - SPOTIFY")
    }

    @Test
    fun people_lose_the_masked_phone() {
        check("Benard Lukas", "Sent to - 254725***812 BENARD LUKAS")
        check("Marion Ambia", "Received from - 0799***546 Marion Ambia")
        check("Mark Wambura", "Pochi La Biashara · - 254115***043 Mark Wambura")
        check("Reversal · Mariam Suleiman", "Send Money Reversal via API to - 254711***877 MARIAM SULEIMAN")
        check("Alice kuria", "Sent to - 0746***964 Alice kuria") // mixed case is left as typed
    }

    @Test
    fun businesses_bundles_and_agents() {
        check("M-KOPA", "Business Payment from 333223 - M-KOPA via API. Original conversation ID is ac5a4b79- ef23.")
        check("Gulf African Bank", "Business Payment from 985051 - Gulf African Bank-Bulk Payment via API. Original conversation ID is MB_28455981.")
        check("Safaricom Data Bundles", "Customer Bundle Purchase to 4093441SAFARICOM DATA BUNDLES by - 254705***412 SOME ONE")
        check("Agent deposit · SEVEN ELEVEN INVESTMENTS LTD Jeglar agencies kaiboi ELDORET", "Deposit of Funds at Agent Till 106280 - SEVEN ELEVEN INVESTMENTS LTD Jeglar agencies kaiboi ELDORET")
    }

    @Test
    fun card_and_bank_lines_lose_their_references() {
        check("Prime Video Panam", "Card Pay Bill Online to 903470 - M-PESA GlobalPay Acc. DLC* PRIME VIDEO PANAM PA")
        check("Spotify Stockholm", "Card Pay Bill Online to 903470 - M-PESA GlobalPay Acc. 0302316631496886 Spotify Stockholm SE")
        check("Canva", "CANVA* PAAAAG4HZD2W2NJ 748894 30145069226 01101884530001 RHM0EZQC 4063595425")
        check("Refund · Spotify", "REV:Spotify 919856 30145069226 01101884530001 35464142 4081225121")
        check("Debit Card Annual Fe", "409289:000000 01101884530001 440783OIDAAF9226 Debit Card Annual Fe")
        check("Transfer to M-Pesa", "AB893F7EC625 TRANSFER TO M-PESA 0769512951 null")
        check("ATM withdrawal · Eldoretwest002", "Eldoretwest002 ATM0181 30145069226 01101884530001 4057418812")
    }

    @Test
    fun plain_titles_are_untouched() {
        check("Naivas Westlands", "Naivas Westlands")
        check("M-Shwari Lock Deposit", "M-Shwari Lock Deposit")
        check("Send Money to 0705984412", "Send Money to 0705984412")
        check("Elizabeth Chemuge Kandie", "ELIZABETH CHEMUGE KANDIE")
        check("Excise Duty", "EXCISE DUTY")
    }
}
