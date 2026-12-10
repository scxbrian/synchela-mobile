package ke.co.scxlabs.synchela

import ke.co.scxlabs.synchela.ui.screens.auth.PasswordRules
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The same cases as the API's tests/test_security.py, so the two stay in step. */
class PasswordRulesTest {
    private fun ok(p: String, email: String = "", name: String = "") = PasswordRules.ok(p, email, name)

    @Test fun aLongMixedPasswordPasses() = assertTrue(ok("harbour-mango-7-lantern", "brian@example.com", "Brian Kennedy"))
    @Test fun passphrasesWithSpacesPass() = assertTrue(ok("another fine passphrase"))
    @Test fun lettersOnlyFail() = assertFalse(ok("alllowercasebutlong"))
    @Test fun digitsOnlyFail() = assertFalse(ok("123456789012345"))
    @Test fun commonWordsFail() = assertFalse(ok("Password2026!"))
    @Test fun keyboardRunsFail() = assertFalse(ok("Qwertyuiop123"))
    @Test fun theAppNameFails() = assertFalse(ok("Synchela#2026"))
    @Test fun repeatsFail() = assertFalse(ok("aaaaaaaaaaa1"))
    @Test fun sequencesFail() = assertFalse(ok("abcd1234567890"))
    @Test fun theNameFails() = assertFalse(ok("kennedyrocks2026!", "b@example.com", "Brian Kennedy"))
    @Test fun theEmailFails() = assertFalse(ok("myemail-brian.k-99", "brian.k@example.com"))
    @Test fun shortFails() = assertFalse(ok("Ab1!"))
}
