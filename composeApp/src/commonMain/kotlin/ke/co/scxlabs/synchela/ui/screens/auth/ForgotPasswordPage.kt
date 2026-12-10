package ke.co.scxlabs.synchela.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.data.repository.AuthRepository
import ke.co.scxlabs.synchela.ui.components.Glyph
import ke.co.scxlabs.synchela.ui.components.LocalToast
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.components.PillButton
import ke.co.scxlabs.synchela.ui.components.TextInput
import ke.co.scxlabs.synchela.ui.components.pressable
import ke.co.scxlabs.synchela.ui.platform.BackHandler
import ke.co.scxlabs.synchela.ui.theme.Synchela
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private val EMAIL = Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""")

/**
 * "Forgot password?": email → 6-digit code + new password (same rules as sign-up) → signed in.
 * The server answers the same whether or not the email has an account, so this page does too.
 */
@Composable
fun ForgotPasswordPage(initialEmail: String, onSignedIn: () -> Unit, onBack: () -> Unit) {
    val colors = Synchela.colors
    val auth = koinInject<AuthRepository>()
    val toast = LocalToast.current
    val scope = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf(initialEmail.trim()) }
    var sent by rememberSaveable { mutableStateOf(false) }
    var code by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var wait by rememberSaveable { mutableIntStateOf(0) }

    BackHandler { if (sent) { sent = false; error = null } else onBack() }
    LaunchedEffect(wait > 0) { while (wait > 0) { delay(1_000); wait-- } }

    fun explain(e: Throwable, fallback: String) = when {
        e is ApiError && e.isOffline -> "You're offline. Connect and try again."
        e is ApiError.Http && e.status == 404 -> "The server hasn't been updated for password resets yet."
        e is ApiError.Http && e.status == 429 -> "Too many tries. Wait a few minutes, then try again."
        else -> e.message ?: fallback
    }

    fun send() {
        busy = true
        error = null
        scope.launch {
            auth.forgotPassword(email).fold(
                onSuccess = { sent = true; wait = 60; toast("If $email has an account, a code is on its way.") },
                onFailure = { e -> error = explain(e, "Couldn't send a code.") },
            )
            busy = false
        }
    }

    val passwordOk = PasswordRules.ok(password, email, "")
    val canReset = code.length == 6 && passwordOk && confirm == password && !busy

    fun reset() {
        busy = true
        error = null
        scope.launch {
            auth.resetPassword(email, code, password).fold(
                onSuccess = { toast("Password changed. You're signed in."); onSignedIn() },
                onFailure = { e -> error = explain(e, "Couldn't change the password."); busy = false },
            )
        }
    }

    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(0f to colors.accentWash, 0.45f to colors.bg, 1f to colors.bg))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding(),
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Synchela.space.s5, vertical = Synchela.space.s4),
            verticalArrangement = Arrangement.spacedBy(Synchela.space.s4),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(colors.surface).border(1.dp, colors.line, CircleShape)
                        .pressable { if (sent) { sent = false; error = null } else onBack() },
                    contentAlignment = Alignment.Center,
                ) { Glyph("arrow-left", colors.ink, size = 20.dp) }
                Spacer(Modifier.weight(1f))
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (sent) "Check your email" else "Reset password", color = colors.ink, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    if (sent) {
                        "If $email has a SyncHela account, we sent it a 6-digit code. Enter it with your new password. You'll be signed out everywhere else."
                    } else {
                        "Enter your account's email and we'll send a code to set a new password."
                    },
                    color = colors.ink2, fontSize = Synchela.fontSizes.sm,
                )
            }

            error?.let { Notice(message = it, tone = NoticeTone.ERROR) }

            if (!sent) {
                Labelled("Email") {
                    TextInput(email, { email = it }, "you@example.com", keyboardType = KeyboardType.Email, imeAction = ImeAction.Done, height = 54.dp)
                }
                PillButton(if (busy) "Sending…" else "Send code", ::send, Modifier.fillMaxWidth(), height = 56.dp, enabled = !busy && EMAIL.matches(email.trim()))
            } else {
                Labelled("Code") {
                    TextInput(code, { code = it.filter(Char::isDigit).take(6) }, "6 digits", keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next, height = 54.dp)
                }
                Labelled("New password") {
                    SecretInput(password, { password = it }, "At least ${PasswordRules.MIN} characters", ImeAction.Next)
                    PasswordHelp(password, email, "")
                }
                Labelled("Confirm new password") {
                    SecretInput(confirm, { confirm = it }, "Type it again", ImeAction.Done)
                    if (confirm.isNotEmpty()) Rule(if (confirm == password) "Passwords match" else "Passwords don't match yet", confirm == password)
                }
                PillButton(if (busy) "Changing password…" else "Set new password", ::reset, Modifier.fillMaxWidth(), height = 56.dp, enabled = canReset)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Text("No email? ", color = colors.ink3, fontSize = Synchela.fontSizes.sm)
                    Text(
                        if (wait > 0) "Resend in ${wait}s" else "Send a new code",
                        color = if (wait > 0) colors.ink3 else colors.accent, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(CircleShape).pressable(enabled = wait == 0 && !busy, onClick = ::send).padding(6.dp),
                    )
                }
                Text("Check spam too. Codes expire after 15 minutes.", color = colors.ink3, fontSize = Synchela.fontSizes.xs)
            }
        }
    }
}
