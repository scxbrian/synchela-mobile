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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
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
import ke.co.scxlabs.synchela.ui.components.pressable
import ke.co.scxlabs.synchela.ui.theme.Synchela
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private const val RESEND_SECONDS = 60

/**
 * "Check your email": the 6-digit code from sign-up. [codeAlreadySent] is true straight after
 * signing up (the server sent one); otherwise a code is requested when the page opens.
 */
@Composable
fun VerifyEmailPage(email: String, codeAlreadySent: Boolean, onVerified: () -> Unit, onLater: () -> Unit) {
    val colors = Synchela.colors
    val auth = koinInject<AuthRepository>()
    val toast = LocalToast.current
    val scope = rememberCoroutineScope()
    var code by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var wait by rememberSaveable { mutableIntStateOf(if (codeAlreadySent) RESEND_SECONDS else 0) }
    val focus = remember { FocusRequester() }

    fun explain(e: Throwable, fallback: String) = when {
        e is ApiError && e.isOffline -> "You're offline. Connect and try again."
        e is ApiError.Http && e.status == 404 -> "The server hasn't been updated for email codes yet."
        else -> e.message ?: fallback
    }

    fun send() {
        scope.launch {
            error = null
            auth.sendEmailCode().fold(
                onSuccess = { wait = RESEND_SECONDS; toast("Code sent to $email.") },
                onFailure = { e ->
                    // "Sent less than a minute ago" still means a code is on its way.
                    if (e is ApiError.Http && e.status == 400) wait = RESEND_SECONDS
                    error = explain(e, "Could not send a code.")
                },
            )
        }
    }

    fun verify(value: String) {
        if (busy || value.length != 6) return
        busy = true
        error = null
        scope.launch {
            auth.verifyEmail(value).fold(
                onSuccess = { toast("Email verified."); onVerified() },
                onFailure = { e -> error = explain(e, "Could not check the code."); code = ""; busy = false },
            )
        }
    }

    LaunchedEffect(Unit) {
        if (!codeAlreadySent) send()
        runCatching { focus.requestFocus() }
    }
    LaunchedEffect(wait > 0) {
        while (wait > 0) { delay(1_000); wait-- }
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
                Spacer(Modifier.weight(1f))
                Text(
                    "Do it later",
                    color = colors.ink2, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(CircleShape).pressable(onClick = onLater).padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(colors.accentWash).border(1.dp, colors.line, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Glyph("mail", colors.accent, size = 28.dp) }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Check your email", color = colors.ink, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Enter the 6-digit code we sent to $email. It proves the address is yours, so nobody else can claim your account.",
                    color = colors.ink2, fontSize = Synchela.fontSizes.sm,
                )
            }

            error?.let { Notice(message = it, tone = NoticeTone.ERROR) }

            BasicTextField(
                value = code,
                onValueChange = { typed ->
                    val digits = typed.filter(Char::isDigit).take(6)
                    code = digits
                    if (digits.length == 6) verify(digits)
                },
                enabled = !busy,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                decorationBox = { _ ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
                        repeat(6) { i ->
                            val filled = i < code.length
                            val current = i == code.length
                            Box(
                                Modifier.weight(1f).height(60.dp).clip(RoundedCornerShape(14.dp)).background(colors.surface)
                                    .border(if (current) 2.dp else 1.dp, if (current) colors.accent else colors.line, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(if (filled) code[i].toString() else "", color = colors.ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                },
            )

            PillButton(if (busy) "Checking…" else "Verify email", { verify(code) }, Modifier.fillMaxWidth(), enabled = !busy && code.length == 6)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Text("Didn't get it? ", color = colors.ink3, fontSize = Synchela.fontSizes.sm)
                Text(
                    if (wait > 0) "Resend in ${wait}s" else "Send a new code",
                    color = if (wait > 0) colors.ink3 else colors.accent,
                    fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(CircleShape).pressable(enabled = wait == 0 && !busy, onClick = ::send).padding(horizontal = 6.dp, vertical = 6.dp),
                )
            }
            Text("Check your spam folder too. Codes expire after 15 minutes.", color = colors.ink3, fontSize = Synchela.fontSizes.xs, modifier = Modifier.fillMaxWidth())
        }
    }
}
