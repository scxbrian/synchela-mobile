package ke.co.scxlabs.synchela.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ke.co.scxlabs.synchela.ui.components.Glyph
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.components.PillButton
import ke.co.scxlabs.synchela.ui.components.TextInput
import ke.co.scxlabs.synchela.ui.components.pressable
import ke.co.scxlabs.synchela.ui.screens.auth.LoginViewModel.Mode
import ke.co.scxlabs.synchela.ui.screens.settings.LegalDoc
import ke.co.scxlabs.synchela.ui.screens.settings.LegalDocs
import ke.co.scxlabs.synchela.ui.screens.settings.LegalSheet
import ke.co.scxlabs.synchela.ui.theme.Synchela

/**
 * The web's full-page "Log in" and "Create account" (What we want/Screenshot 2026-12-10…):
 * round back, the other mode top right, big title, labelled fields, one green button, "Or",
 * then Google (and Apple on iPhone).
 */
@Composable
fun AuthPage(viewModel: LoginViewModel, state: LoginViewModel.State, onSignedIn: () -> Unit, onBack: () -> Unit, onForgot: () -> Unit = {}) {
    val colors = Synchela.colors
    val signUp = state.mode == Mode.SIGN_UP
    var legal by rememberSaveable { mutableStateOf<String?>(null) }
    val openTerms = { legal = "terms" }
    val openPrivacy = { legal = "privacy" }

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
                    Modifier.size(44.dp).clip(CircleShape).background(colors.surface).border(1.dp, colors.line, CircleShape).pressable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Glyph("arrow-left", colors.ink, size = 20.dp) }
                Spacer(Modifier.weight(1f))
                Text(
                    if (signUp) "Log in" else "Create account",
                    color = colors.ink2, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(CircleShape).pressable(onClick = viewModel::switchMode).padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (signUp) "Create account" else "Log in", color = colors.ink, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                if (signUp) {
                    Text("Free to start. Review our policies below before creating your account.", color = colors.ink2, fontSize = Synchela.fontSizes.sm)
                } else {
                    LinkText("By logging in, you agree to SyncHela's ", openTerms, openPrivacy, end = ".")
                }
            }

            state.error?.let { Notice(message = it, tone = NoticeTone.ERROR) }

            if (signUp) {
                Labelled("Full name") {
                    TextInput(state.displayName, viewModel::displayName, "Your name", imeAction = ImeAction.Next, height = 54.dp)
                }
            }
            Labelled("Email") {
                TextInput(state.email, viewModel::email, if (signUp) "Your email" else "you@example.com", keyboardType = KeyboardType.Email, imeAction = ImeAction.Next, height = 54.dp)
            }
            Labelled("Password") {
                SecretInput(state.password, viewModel::password, if (signUp) "At least ${PasswordRules.MIN} characters" else "Your password", if (signUp) ImeAction.Next else ImeAction.Done)
                if (signUp) PasswordHelp(state)
                if (!signUp) {
                    Text(
                        "Forgot password?",
                        color = colors.accent, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.End).clip(CircleShape).pressable(onClick = onForgot).padding(horizontal = 6.dp, vertical = 6.dp),
                    )
                }
            }
            if (signUp) {
                Labelled("Confirm password") {
                    SecretInput(state.confirm, viewModel::confirm, "Type it again", ImeAction.Done)
                    if (state.confirm.isNotEmpty()) {
                        Rule(if (state.confirmOk) "Passwords match" else "Passwords don't match yet", state.confirmOk)
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).pressable { viewModel.agree(!state.agreed) }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CheckBox(state.agreed)
                    Box(Modifier.weight(1f)) { LinkText("I have read and agree to SyncHela's ", openTerms, openPrivacy, end = ".") }
                }
            }

            PillButton(
                when {
                    state.submitting -> if (signUp) "Creating account…" else "Signing in…"
                    signUp -> "Create account"
                    else -> "Continue"
                },
                { viewModel.submit(onSignedIn) },
                Modifier.fillMaxWidth(), height = 56.dp,
                enabled = state.canSubmit,
            )

            if (viewModel.googleAvailable || viewModel.appleAvailable) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1f).height(1.dp).background(colors.line))
                    Text("Or", color = colors.ink3, fontSize = Synchela.fontSizes.sm)
                    Box(Modifier.weight(1f).height(1.dp).background(colors.line))
                }
                if (viewModel.googleAvailable) {
                    SocialButton(
                        if (state.socialBusy == "google") "Opening Google…" else if (signUp) "Sign up with Google" else "Sign in with Google",
                        mark = { GoogleMark() },
                        enabled = state.socialBusy == null && !state.submitting,
                    ) { viewModel.social("google", onSignedIn) }
                }
                if (viewModel.appleAvailable) {
                    SocialButton(
                        if (state.socialBusy == "apple") "Opening Apple…" else if (signUp) "Sign up with Apple" else "Sign in with Apple",
                        mark = { Box(Modifier.size(24.dp).clip(CircleShape).background(Color(0xFF111111)), contentAlignment = Alignment.Center) { Text("", color = Color.White, fontSize = 13.sp) } },
                        enabled = state.socialBusy == null && !state.submitting,
                    ) { viewModel.social("apple", onSignedIn) }
                }
            }

            Footer(signUp, viewModel::switchMode, openPrivacy)
            Spacer(Modifier.height(Synchela.space.s4))
        }
    }

    legal?.let { which ->
        val doc: LegalDoc = if (which == "terms") LegalDocs.terms else LegalDocs.privacy
        LegalSheet(doc) { legal = null }
    }
}

@Composable
internal fun Labelled(label: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = Synchela.colors.ink2, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold)
        content()
    }
}

/** A password field with the eye that shows what you typed. */
@Composable
internal fun SecretInput(value: String, onChange: (String) -> Unit, placeholder: String, ime: ImeAction) {
    val colors = Synchela.colors
    var shown by rememberSaveable { mutableStateOf(false) }
    TextInput(
        value, onChange, placeholder,
        password = !shown, passwordKeyboard = true, imeAction = ime, height = 54.dp,
        trailing = {
            Box(Modifier.size(40.dp).clip(CircleShape).pressable { shown = !shown }, contentAlignment = Alignment.Center) {
                Glyph(if (shown) "eye-off" else "eye", colors.ink3, size = 20.dp)
            }
        },
    )
}

/** The strength bar and the rules, ticking off as you type. */
@Composable
private fun PasswordHelp(state: LoginViewModel.State) = PasswordHelp(state.password, state.email, state.displayName)

@Composable
internal fun PasswordHelp(password: String, email: String, name: String) {
    val colors = Synchela.colors
    val strength = PasswordRules.strength(password, email, name)
    val label = listOf("", "Weak", "Fair", "Good", "Strong")[strength]
    val tone = when (strength) {
        0, 1 -> colors.neg
        2 -> colors.warn
        else -> colors.accent
    }
    AnimatedVisibility(password.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(4) { i ->
                    val fill by animateColorAsState(if (i < strength) tone else colors.track)
                    Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(fill))
                }
                Text(label, color = tone, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 6.dp))
            }
            PasswordRules.checks(password, email, name).forEach { Rule(it.label, it.ok) }
        }
    }
}

@Composable
internal fun Rule(text: String, ok: Boolean) {
    val colors = Synchela.colors
    val pop by animateFloatAsState(if (ok) 1f else 0f)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.size(18.dp).clip(CircleShape).background(if (ok) colors.accent else Color.Transparent)
                .border(if (ok) 0.dp else 1.5.dp, colors.line, CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (pop > 0f) Glyph("check", Color.White, size = 11.dp) }
        Text(text, color = if (ok) colors.ink else colors.ink3, fontSize = Synchela.fontSizes.xs, fontWeight = if (ok) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun CheckBox(on: Boolean) {
    val colors = Synchela.colors
    val fill by animateColorAsState(if (on) colors.accent else colors.surface)
    Box(
        Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(fill).border(1.5.dp, if (on) colors.accent else colors.line, RoundedCornerShape(7.dp)),
        contentAlignment = Alignment.Center,
    ) { if (on) Glyph("check", Color.White, size = 15.dp) }
}

/** "…SyncHela's Terms of Service and Privacy Policy." with both as links. */
@Composable
private fun LinkText(lead: String, onTerms: () -> Unit, onPrivacy: () -> Unit, end: String = "") {
    val colors = Synchela.colors
    val style = TextLinkStyles(SpanStyle(color = colors.accent, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline))
    val text = buildAnnotatedString {
        append(lead)
        withLink(LinkAnnotation.Clickable("terms", style) { onTerms() }) { append("Terms of Service") }
        append(" and ")
        withLink(LinkAnnotation.Clickable("privacy", style) { onPrivacy() }) { append("Privacy Policy") }
        append(end)
    }
    Text(text, color = colors.ink2, fontSize = Synchela.fontSizes.sm, lineHeight = 20.sp)
}

/** The white pill for Google and Apple, as on the web. */
@Composable
private fun SocialButton(text: String, mark: @Composable () -> Unit, enabled: Boolean, onClick: () -> Unit) {
    val shape = CircleShape
    Row(
        Modifier.fillMaxWidth().height(56.dp).clip(shape).background(Color.White).border(1.dp, Color(0xFFDADCE0), shape)
            .pressable(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        mark()
        Spacer(Modifier.size(12.dp))
        Text(text, color = Color(0xFF1F1F1F), fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.SemiBold)
    }
}

/** Google's "G", drawn in its four colours (brand guidelines allow the mark on white). */
@Composable
private fun GoogleMark() {
    val text = buildAnnotatedString {
        withStyleColor(Color(0xFF4285F4)) { append("G") }
    }
    Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0xFFF1F3F4)), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
    }
}

private inline fun androidx.compose.ui.text.AnnotatedString.Builder.withStyleColor(color: Color, block: androidx.compose.ui.text.AnnotatedString.Builder.() -> Unit) {
    val i = pushStyle(SpanStyle(color = color))
    block()
    pop(i)
}

@Composable
private fun Footer(signUp: Boolean, onSwitch: () -> Unit, onPrivacy: () -> Unit) {
    val colors = Synchela.colors
    val style = TextLinkStyles(SpanStyle(color = colors.accent, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline))
    val text = buildAnnotatedString {
        append(if (signUp) "Already have an account? " else "New to SyncHela? ")
        withLink(LinkAnnotation.Clickable("switch", style) { onSwitch() }) { append(if (signUp) "Log in" else "Create an account") }
        append(" · Raw SMS bodies are parsed and never stored (")
        withLink(LinkAnnotation.Clickable("privacy", style) { onPrivacy() }) { append("Privacy Policy") }
        append(").")
    }
    Text(text, color = colors.ink2, fontSize = Synchela.fontSizes.sm, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), lineHeight = 20.sp)
}
