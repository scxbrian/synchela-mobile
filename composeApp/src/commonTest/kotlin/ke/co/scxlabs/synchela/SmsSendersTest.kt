package ke.co.scxlabs.synchela

import ke.co.scxlabs.synchela.core.sms.SmsSenders
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SmsSendersTest {
    @Test
    fun money_senders_are_known_however_the_phone_spells_them() {
        listOf("MPESA", "M-PESA", "Ziidi", "EticaLtd", "Co-opBank", "COOPBANK", "Equity Bank", "EQUITEL").forEach {
            assertTrue(SmsSenders.isKnown(it), it)
        }
    }

    @Test
    fun people_and_other_services_stay_on_the_phone() {
        listOf("+254712345678", "0712345678", "Safaricom", "Google", "KPLC", "").forEach {
            assertFalse(SmsSenders.isKnown(it), it)
        }
    }

    @Test
    fun one_time_codes_are_never_sent() {
        assertTrue(SmsSenders.isOtp("Your M-PESA verification code is 123456. Do not share it."))
        assertFalse(SmsSenders.isOtp("QK12AB3CD Confirmed. Ksh500.00 sent to JOHN DOE 0712345678 on 11/12/26 at 9:15 AM."))
    }
}
