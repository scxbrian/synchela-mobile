package ke.co.scxlabs.synchela.ui.screens.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ke.co.scxlabs.synchela.ui.components.ButtonStyle
import ke.co.scxlabs.synchela.ui.components.Field
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.components.PillButton
import ke.co.scxlabs.synchela.ui.components.Sheet
import ke.co.scxlabs.synchela.ui.components.TextInput
import ke.co.scxlabs.synchela.ui.components.pressable
import ke.co.scxlabs.synchela.ui.theme.Synchela
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The welcome screen from "What we want/Ui steals.mp4": three wallet cards fan in over a mint
 * wash, then the headline, "Get started" and "Sign in". The forms open as a sheet over it, so
 * the cards stay in view. When PIN and fingerprint unlock arrive, the lock screen reuses
 * [WalletFan] above its keypad, so opening the app always starts from this picture.
 */
@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onSignedIn: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val colors = Synchela.colors
    var formOpen by rememberSaveable { mutableStateOf(false) }
    var introOpen by rememberSaveable { mutableStateOf(false) }

    var forgotOpen by rememberSaveable { mutableStateOf(false) }
    if (forgotOpen) {
        ForgotPasswordPage(initialEmail = state.email, onSignedIn = onSignedIn, onBack = { forgotOpen = false })
        return
    }
    ke.co.scxlabs.synchela.ui.platform.BackHandler(enabled = formOpen) { formOpen = false }
    if (formOpen) {
        AuthPage(viewModel, state, onSignedIn, onBack = { formOpen = false }, onForgot = { forgotOpen = true })
        return
    }

    // "Get started" runs the intro first (goal, wallets, salary, privacy, trial), then the
    // sign-up form. Its answers wait on the phone until the account exists.
    if (introOpen) {
        val introModel = org.koin.compose.viewmodel.koinViewModel<ke.co.scxlabs.synchela.ui.screens.onboarding.OnboardingViewModel>(
            key = "onboarding-intro",
            parameters = { org.koin.core.parameter.parametersOf(true) },
        )
        ke.co.scxlabs.synchela.ui.screens.onboarding.OnboardingScreen(
            viewModel = introModel,
            firstName = null,
            onFinished = {
                introOpen = false
                viewModel.setMode(LoginViewModel.Mode.SIGN_UP)
                formOpen = true
            },
            onExit = { introOpen = false },
        )
        return
    }

    // The copy and buttons rise in once the cards have landed.
    val copy = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(650)
        copy.animateTo(1f, tween(450))
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(0f to colors.accentWash, 0.55f to colors.bg, 1f to colors.bg))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = Synchela.space.s5)) {
            WalletFan(Modifier.fillMaxWidth().weight(1f))

            Column(
                Modifier.graphicsLayer {
                    alpha = copy.value
                    translationY = (1f - copy.value) * 24.dp.toPx()
                },
                verticalArrangement = Arrangement.spacedBy(Synchela.space.s3),
            ) {
                Row(
                    Modifier.background(colors.surface, RoundedCornerShape(Synchela.shapes.pill))
                        .border(1.dp, colors.line, RoundedCornerShape(Synchela.shapes.pill))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(6.dp).background(colors.accent, CircleShape))
                    Text("SyncHela · built for Kenya", color = colors.ink2, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    "Every shilling,\nin one calm place",
                    color = colors.ink, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    "M-Pesa, bank and savings side by side. Your SMS alerts become a tidy ledger, and every budget keeps itself up to date.",
                    color = colors.ink2, fontSize = Synchela.fontSizes.sm,
                )
                Spacer(Modifier.height(Synchela.space.s2))
                PillButton(
                    "Get started",
                    { introOpen = true },
                    Modifier.fillMaxWidth(), height = 52.dp,
                )
                Box(
                    Modifier.fillMaxWidth().height(52.dp)
                        .clip(RoundedCornerShape(Synchela.shapes.pill))
                        .background(colors.surface)
                        .border(1.dp, colors.line, RoundedCornerShape(Synchela.shapes.pill))
                        .pressable { viewModel.setMode(LoginViewModel.Mode.SIGN_IN); formOpen = true },
                    contentAlignment = Alignment.Center,
                ) { Text("Sign in", color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.height(Synchela.space.s4))
            }
        }
    }

}

private data class WalletCard(val name: String, val kind: String, val amount: String, val tail: String, val brush: Brush)

private val CARDS = listOf(
    WalletCard("Bank account", "KES · CURRENT", "KES 48,200", "•••• 6630", Brush.linearGradient(listOf(Color(0xFF26335C), Color(0xFF41528F)))),
    WalletCard("Savings", "KES · MONEY MARKET", "KES 23,712", "•••• 1907", Brush.linearGradient(listOf(Color(0xFFE9843F), Color(0xFFF6B27C)))),
    WalletCard("M-Pesa", "KES · WALLET", "KES 12,480", "•••• 4821", Brush.linearGradient(listOf(Color(0xFF0E8F63), Color(0xFF3CC795)))),
)

/** Where each card comes to rest: (x, y) from the centre in card widths, and the tilt. */
private val REST = listOf(Triple(-0.12f, -0.34f, -14f), Triple(0.16f, -0.08f, -9f), Triple(0.02f, 0.22f, -5f))

/** The three cards; each slides in from the right and settles into the fan, back card first. */
@Composable
fun WalletFan(modifier: Modifier = Modifier, onSettled: () -> Unit = {}) {
    val progress = remember { CARDS.map { Animatable(0f) } }
    LaunchedEffect(Unit) {
        // A cold start draws its first frames slowly (the app is still loading). Cards set off
        // then would move while nothing is drawn and appear to jump, so they wait until the
        // screen is drawing smoothly: three quick frames in a row, or 2.5 s at most.
        awaitSmoothFrames()
        progress.mapIndexed { i, anim ->
            launch {
                delay(120L * i)
                anim.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow))
            }
        }.forEach { it.join() }
        onSettled()
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        // The fan is about 1.25 card widths tall. When the keypad takes room, the whole fan is
        // scaled down as one picture, so the cards keep their proportions and text.
        val cardWidth: Dp = minOf(maxWidth * 0.78f, 300.dp)
        val cardHeight = cardWidth * 0.6f
        val fit by androidx.compose.animation.core.animateFloatAsState((maxHeight / (cardWidth * 1.25f)).coerceIn(0.3f, 1f))
        Box(Modifier.graphicsLayer { scaleX = fit; scaleY = fit }, contentAlignment = Alignment.Center) {
        CARDS.forEachIndexed { i, card ->
            val (x, y, tilt) = REST[i]
            val anim = progress[i]
            Box(
                Modifier
                    .width(cardWidth).height(cardHeight)
                    .graphicsLayer {
                        // Read here, not in composition: each frame only moves the drawn card,
                        // instead of rebuilding three cards of text and shadow.
                        val p = anim.value
                        val w = cardWidth.toPx()
                        translationX = x * w + (1f - p) * w * 0.9f
                        translationY = y * w + (1f - p) * w * 0.1f
                        rotationZ = tilt * p + 6f * (1f - p)
                        alpha = p.coerceIn(0f, 1f)
                    }
                    .shadow(18.dp, RoundedCornerShape(22.dp), ambientColor = Color.Black.copy(alpha = 0.25f))
                    .clip(RoundedCornerShape(22.dp))
                    .background(card.brush)
                    .padding(18.dp),
            ) { CardFace(card) }
        }
        }
    }
}

/** Returns once three frames in a row came within 50 ms of each other, or after 2.5 s. */
private suspend fun awaitSmoothFrames() {
    val start = androidx.compose.runtime.withFrameNanos { it }
    var last = start
    var quick = 0
    while (quick < 3 && last - start < 2_500_000_000L) {
        val now = androidx.compose.runtime.withFrameNanos { it }
        quick = if (now - last < 50_000_000L) quick + 1 else 0
        last = now
    }
}

@Composable
private fun CardFace(card: WalletCard) {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.align(Alignment.TopStart)) {
            Text(card.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(card.kind, color = Color.White.copy(alpha = 0.75f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
        }
        Text(
            "Active",
            color = Color(0xFF1B1F1D), fontSize = 10.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.TopEnd).background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(50)).padding(horizontal = 9.dp, vertical = 3.dp),
        )
        Column(Modifier.align(Alignment.BottomStart)) {
            Text(card.amount, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text(card.tail, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(
            "synchela",
            color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.align(Alignment.BottomEnd),
        )
    }
}
