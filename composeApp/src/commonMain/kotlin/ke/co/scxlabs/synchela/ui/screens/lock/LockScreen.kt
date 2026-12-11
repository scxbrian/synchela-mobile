package ke.co.scxlabs.synchela.ui.screens.lock

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.core.security.AppLock
import ke.co.scxlabs.synchela.core.security.BiometricKind
import ke.co.scxlabs.synchela.core.security.BiometricResult
import ke.co.scxlabs.synchela.core.security.Unlock
import ke.co.scxlabs.synchela.ui.components.Avatar
import ke.co.scxlabs.synchela.ui.components.Glyph
import ke.co.scxlabs.synchela.ui.components.Keypad
import ke.co.scxlabs.synchela.ui.components.PinBoxes
import ke.co.scxlabs.synchela.ui.components.pressable
import ke.co.scxlabs.synchela.ui.components.rememberPinEntry
import ke.co.scxlabs.synchela.ui.screens.auth.WalletFan
import ke.co.scxlabs.synchela.ui.theme.Synchela
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The returning-person screen: the welcome cards stay, the account's photo and name sit under
 * them, and where "Get started / Sign in" were there are two toggles, PIN and biometrics. A
 * green biometrics toggle starts the system check by itself; tapping PIN opens our keypad.
 */
@Composable
fun LockScreen(lock: AppLock, name: String, avatarUrl: String?, onSignOut: () -> Unit) {
    val colors = Synchela.colors
    val scope = rememberCoroutineScope()
    val bioOn by lock.biometricsOn.collectAsState(initial = null)
    var pinOpen by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    var autoTried by remember { mutableStateOf(false) }
    val entry = rememberPinEntry(lock.pinLength)
    remember { LockIntro.settled.value = false } // the cards play again each time it locks

    fun biometric() {
        if (checking) return
        message = null
        scope.launch {
            when (val r = lock.unlockWithBiometrics()) {
                BiometricResult.Success -> Unit
                BiometricResult.Cancelled -> pinOpen = true
                is BiometricResult.Failed -> { message = r.message; pinOpen = true }
            }
        }
    }

    // Biometrics on: start the check as soon as the screen settles. Off: straight to the keypad.
    LaunchedEffect(bioOn) {
        when (bioOn) {
            true -> if (!autoTried) {
                autoTried = true
                // After the cards land: the system prompt would cut their animation short.
                kotlinx.coroutines.withTimeoutOrNull(4_000) { LockIntro.settled.first { it } }
                delay(150)
                biometric()
            }
            // No biometrics: let the cards and name show for a moment, then open the keypad.
            false -> {
                delay(5_000)
                pinOpen = true
            }
            null -> Unit
        }
    }

    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(0f to colors.accentWash, 0.55f to colors.bg, 1f to colors.bg))
            // Nothing behind the lock may be touched.
            .clickable(remember { MutableInteractionSource() }, indication = null) {}
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = Synchela.space.s5), horizontalAlignment = Alignment.CenterHorizontally) {
            WalletFan(Modifier.fillMaxWidth().weight(1f), onSettled = { LockIntro.settled.value = true })

            Avatar(name, avatarUrl, 64.dp, Modifier.border(3.dp, colors.surface, CircleShape))
            Spacer(Modifier.height(Synchela.space.s2))
            Text(name, color = colors.ink, fontSize = Synchela.fontSizes.lg, fontWeight = FontWeight.ExtraBold)
            Text(if (pinOpen) "Enter your PIN" else "Welcome back", color = colors.ink3, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(Synchela.space.s4))

            AnimatedContent(pinOpen, transitionSpec = { (fadeIn() + slideInVertically { it / 4 }) togetherWith fadeOut() }) { open ->
                if (!open) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
                        LockToggle("PIN", "lock", on = false, Modifier.weight(1f)) { pinOpen = true }
                        if (bioOn == true) LockToggle(lock.label(), bioGlyph(lock.biometricKind), on = true, Modifier.weight(1f)) { biometric() }
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
                        PinBoxes(entry.length, entry.digits.length, entry.error, entry.shake)
                        Text(
                            message ?: " ",
                            color = colors.negInk, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold,
                        )
                        Keypad(
                            onDigit = { d ->
                                entry.type(d) { pin ->
                                    checking = true
                                    scope.launch {
                                        when (val r = lock.unlockWithPin(pin)) {
                                            Unlock.Opened -> Unit
                                            is Unlock.Wrong -> {
                                                entry.wrong()
                                                message = "Wrong PIN. ${r.attemptsLeft} ${if (r.attemptsLeft == 1) "try" else "tries"} left."
                                            }
                                            is Unlock.Wait -> {
                                                entry.wrong()
                                                message = if (r.seconds >= 60) "Too many tries. Wait ${r.seconds / 60} minutes." else "Too many tries. Wait ${r.seconds} seconds."
                                            }
                                        }
                                        checking = false
                                    }
                                }
                            },
                            onDelete = entry::delete,
                            enabled = !checking,
                            corner = if (bioOn == true) {
                                {
                                    Box(
                                        Modifier.size(56.dp).clip(CircleShape).background(colors.accent).pressable { biometric() },
                                        contentAlignment = Alignment.Center,
                                    ) { Glyph(bioGlyph(lock.biometricKind), colors.onInk, size = 24.dp) }
                                }
                            } else {
                                null
                            },
                        )
                    }
                }
            }

            Text(
                "Not you? Sign out",
                color = colors.ink3, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = Synchela.space.s3).clip(RoundedCornerShape(8.dp)).pressable(onClick = onSignOut).padding(8.dp),
            )
            Spacer(Modifier.height(Synchela.space.s2))
        }
    }
}

/** Whether the lock screen's cards have landed; Home and the fingerprint prompt wait for it. */
object LockIntro {
    val settled = kotlinx.coroutines.flow.MutableStateFlow(false)
}

private fun bioGlyph(kind: BiometricKind) = if (kind == BiometricKind.FACE) "face" else "fingerprint"

/** A pill with an icon, a label and a small switch; green when on. */
@Composable
private fun LockToggle(label: String, glyph: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = Synchela.colors
    Row(
        modifier.height(60.dp).clip(RoundedCornerShape(Synchela.shapes.pill))
            .background(if (on) colors.accent else colors.surface)
            .border(1.dp, if (on) colors.accent else colors.line, RoundedCornerShape(Synchela.shapes.pill))
            .pressable(onClick = onClick)
            .padding(start = 18.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Glyph(glyph, if (on) colors.onInk else colors.ink, size = 20.dp)
        Text(label, color = if (on) colors.onInk else colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f))
        Box(
            Modifier.size(width = 40.dp, height = 24.dp).clip(RoundedCornerShape(12.dp))
                .background(if (on) colors.onInk.copy(alpha = 0.35f) else colors.surface2),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(Modifier.padding(3.dp).size(18.dp).background(if (on) colors.onInk else colors.ink3, CircleShape))
        }
    }
}
