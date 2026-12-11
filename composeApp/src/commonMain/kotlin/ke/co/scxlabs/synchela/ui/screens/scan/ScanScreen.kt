package ke.co.scxlabs.synchela.ui.screens.scan

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ke.co.scxlabs.synchela.core.scan.CameraHandle
import ke.co.scxlabs.synchela.core.scan.CameraPreview
import ke.co.scxlabs.synchela.core.scan.rememberCameraPermission
import ke.co.scxlabs.synchela.data.remote.TransactionDto
import ke.co.scxlabs.synchela.domain.format.Dates
import ke.co.scxlabs.synchela.domain.format.Money
import ke.co.scxlabs.synchela.ui.components.ButtonStyle
import ke.co.scxlabs.synchela.ui.components.Card
import ke.co.scxlabs.synchela.ui.components.ChipButton
import ke.co.scxlabs.synchela.ui.components.Eyebrow
import ke.co.scxlabs.synchela.ui.components.Glyph
import ke.co.scxlabs.synchela.ui.components.LocalOpenDraft
import ke.co.scxlabs.synchela.ui.components.LocalToast
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.components.PillButton
import ke.co.scxlabs.synchela.ui.components.TextInput
import ke.co.scxlabs.synchela.ui.components.pressable
import ke.co.scxlabs.synchela.ui.platform.rememberFilePicker
import ke.co.scxlabs.synchela.ui.theme.Synchela
import kotlinx.coroutines.launch

@Composable
fun ScanScreen(viewModel: ScanViewModel, onBack: () -> Unit, onSeePlans: () -> Unit, onOpenTransaction: (String) -> Unit) {
    val state by viewModel.state.collectAsState()
    val toast = LocalToast.current

    LaunchedEffect(state.attachedTo) {
        state.attachedTo?.let {
            toast("Receipt attached to \"$it\".")
            viewModel.reset()
            onBack()
        }
    }

    when (state.stage) {
        ScanViewModel.Stage.CAMERA -> CameraStage(viewModel, state, onBack)
        ScanViewModel.Stage.READING -> ReadingStage(state.status)
        ScanViewModel.Stage.REVIEW -> ReviewStage(viewModel, state, onBack, onSeePlans, onOpenTransaction)
    }
}

@Composable
private fun CameraStage(viewModel: ScanViewModel, state: ScanViewModel.State, onBack: () -> Unit) {
    val handle = remember { CameraHandle() }
    val scope = rememberCoroutineScope()
    var cameraError by remember { mutableStateOf<String?>(null) }
    var torch by rememberSaveable { mutableStateOf(false) }
    var shooting by remember { mutableStateOf(false) }
    val (granted, ask) = rememberCameraPermission { }
    val pickPhoto = rememberFilePicker(listOf("image/*")) { file -> if (file != null) viewModel.photo(file.bytes) }

    LaunchedEffect(Unit) { if (!granted) ask() }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (granted && cameraError == null) {
            CameraPreview(handle, Modifier.fillMaxSize(), onError = { cameraError = it })
            ReceiptFrame()
        } else {
            Column(
                Modifier.align(Alignment.Center).padding(Synchela.space.s6),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Synchela.space.s3),
            ) {
                Glyph("camera", Color.White, size = 40.dp)
                Text(
                    cameraError ?: "Allow the camera to scan receipts. Photos are read on this phone and never uploaded.",
                    color = Color.White.copy(alpha = 0.85f), fontSize = Synchela.fontSizes.sm, textAlign = TextAlign.Center,
                )
                if (cameraError == null) PillButton("Allow camera", ask, Modifier.width(220.dp))
            }
        }

        // Top: back, title, torch.
        Row(
            Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(Synchela.space.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DarkRound("arrow-left", "Back", onBack)
            Text("Scan receipt", color = Color.White, fontSize = Synchela.fontSizes.lg, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = Synchela.space.s3))
            if (granted && cameraError == null) {
                DarkRound(if (torch) "zap" else "zap-off", if (torch) "Torch off" else "Torch on") {
                    torch = !torch
                    handle.torch?.invoke(torch)
                }
            }
        }

        // Bottom: hint, gallery, shutter.
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)
                .background(Color.Black.copy(alpha = 0.35f)).padding(Synchela.space.s5),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Synchela.space.s4),
        ) {
            Text(
                state.error ?: "Fit the whole receipt in the frame. Flat and well lit reads best.",
                color = if (state.error != null) Color(0xFFFFB4A9) else Color.White.copy(alpha = 0.85f),
                fontSize = Synchela.fontSizes.sm, textAlign = TextAlign.Center,
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    DarkRound("image", "Choose a photo", pickPhoto)
                }
                val ready = granted && cameraError == null && !shooting
                Box(
                    Modifier.size(76.dp).clip(CircleShape).border(4.dp, Color.White, CircleShape).padding(7.dp)
                        .clip(CircleShape).background(if (ready) Color.White else Color.White.copy(alpha = 0.4f))
                        .pressable(enabled = ready) {
                            shooting = true
                            scope.launch {
                                val shot = handle.capture?.invoke()
                                shooting = false
                                viewModel.photo(shot)
                            }
                        },
                )
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Receipt-shaped corners over the preview, to show where to aim. */
@Composable
private fun ReceiptFrame() {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val w = maxWidth * 0.72f
        Box(Modifier.width(w).aspectRatio(0.62f).padding(bottom = 40.dp)) {
            val c = Color.White
            val len = 28.dp
            val t = 4.dp
            listOf(Alignment.TopStart, Alignment.TopEnd, Alignment.BottomStart, Alignment.BottomEnd).forEach { corner ->
                Box(Modifier.align(corner).size(len)) {
                    val horizontal = if (corner == Alignment.TopStart || corner == Alignment.TopEnd) Alignment.TopCenter else Alignment.BottomCenter
                    val vertical = if (corner == Alignment.TopStart || corner == Alignment.BottomStart) Alignment.CenterStart else Alignment.CenterEnd
                    Box(Modifier.align(horizontal).fillMaxWidth().height(t).clip(CircleShape).background(c))
                    Box(Modifier.align(vertical).width(t).fillMaxSize().clip(CircleShape).background(c))
                }
            }
        }
    }
}

@Composable
private fun DarkRound(glyph: String, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(46.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)).border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape).pressable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Glyph(glyph, Color.White, size = 22.dp) }
}

@Composable
private fun ReadingStage(status: String) {
    val colors = Synchela.colors
    val pulse by rememberInfiniteTransition(label = "reading").animateFloat(0.35f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "pulse")
    Box(Modifier.fillMaxSize().background(colors.bg), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
            Box(Modifier.size(72.dp).clip(CircleShape).background(colors.accentWash).alpha(pulse), contentAlignment = Alignment.Center) {
                Glyph("camera", colors.accent, size = 30.dp)
            }
            Text(status, color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold)
            Eyebrow("The photo stays on this phone.")
        }
    }
}

@Composable
private fun ReviewStage(
    viewModel: ScanViewModel,
    state: ScanViewModel.State,
    onBack: () -> Unit,
    onSeePlans: () -> Unit,
    onOpenTransaction: (String) -> Unit,
) {
    val colors = Synchela.colors
    val openDraft = LocalOpenDraft.current
    var showText by rememberSaveable { mutableStateOf(false) }
    var editingTotal by rememberSaveable { mutableStateOf(false) }
    var totalText by rememberSaveable { mutableStateOf("") }
    val r = state.receipt

    Column(
        Modifier.fillMaxSize().background(colors.bg).windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(rememberScrollState()).padding(Synchela.space.s4),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s4),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(colors.surface).border(1.dp, colors.line, CircleShape).pressable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) { Glyph("arrow-left", colors.ink, size = 20.dp) }
            Text("Receipt", color = colors.ink, fontSize = Synchela.fontSizes.lg, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = Synchela.space.s3))
            ChipButton("Scan again", viewModel::reset)
        }

        state.error?.let { Notice(message = it, tone = if (state.needsPro) NoticeTone.INFO else NoticeTone.WARN) }
        if (state.needsPro) PillButton("What's in Pro", onSeePlans, Modifier.fillMaxWidth(), style = ButtonStyle.SOFT)

        if (r != null) {
            Card(Modifier.fillMaxWidth(), padding = PaddingValues(Synchela.space.s5)) {
                Eyebrow(r.merchant ?: "Shop not found on the receipt")
                if (editingTotal) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
                        TextInput(totalText, { totalText = it }, "Total, e.g. 1450", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                        PillButton("Update", { viewModel.setTotal(totalText); editingTotal = false }, enabled = Money.parse(totalText)?.let { it > 0 } == true)
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            r.totalMinor?.let { Money.format(it) } ?: "Total not found",
                            color = colors.ink, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f),
                        )
                        ChipButton(if (r.totalMinor == null) "Enter" else "Fix", {
                            totalText = r.totalMinor?.let(Money::plain).orEmpty()
                            editingTotal = true
                        })
                    }
                }
                Spacer(Modifier.height(Synchela.space.s2))
                Fact("Date", r.occurredOn?.let { runCatching { Dates.formatDayLong(it) }.getOrDefault(it) } ?: "Not on the receipt (today assumed)")
                r.vatMinor?.let { Fact("VAT", Money.format(it)) }
                r.invoiceNumber?.let { Fact("Invoice", it) }
                if (r.qrUrl != null) Fact("KRA eTIMS", "QR code found")
            }

            if (r.totalMinor != null) {
                Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
                    Text(
                        if (state.matches.isEmpty()) "No matching payment" else "Is this the payment?",
                        color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold,
                    )
                    Eyebrow(
                        if (state.matches.isEmpty()) {
                            "Nothing for ${Money.format(r.totalMinor, cents = false)} within 3 days. Paid in cash? Log it below."
                        } else {
                            "Attaching adds the shop, VAT and invoice to it, so the spend isn't counted twice."
                        },
                    )
                    state.matches.forEach { tx -> MatchRow(tx, busy = state.attaching == tx.id, onAttach = { viewModel.attach(tx) }, onOpen = { onOpenTransaction(tx.id) }) }
                }
            }
            PillButton(
                if (state.matches.isEmpty()) "Log as new expense" else "None of these — log as new",
                { openDraft(viewModel.draft()); viewModel.reset(); onBack() },
                Modifier.fillMaxWidth(),
                style = if (state.matches.isEmpty()) ButtonStyle.PRIMARY else ButtonStyle.SOFT,
            )
        } else if (!state.needsPro) {
            PillButton("Try again", viewModel::reset, Modifier.fillMaxWidth())
        }

        if (state.readText.isNotBlank()) {
            ChipButton(if (showText) "Hide what was read" else "Show what the phone read", { showText = !showText })
            if (showText) {
                Text(
                    state.readText,
                    color = colors.ink2, fontSize = 12.sp, fontFamily = FontFamily.Monospace,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(Synchela.shapes.tile)).background(colors.surface2).padding(Synchela.space.s3),
                )
            }
        }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, color = Synchela.colors.ink3, fontSize = Synchela.fontSizes.sm, modifier = Modifier.width(96.dp))
        Text(value, color = Synchela.colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MatchRow(tx: TransactionDto, busy: Boolean, onAttach: () -> Unit, onOpen: () -> Unit) {
    val colors = Synchela.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Synchela.shapes.tile)).background(colors.surface).border(1.dp, colors.line, RoundedCornerShape(Synchela.shapes.tile))
            .pressable(onClick = onOpen).padding(Synchela.space.s3),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3),
    ) {
        Column(Modifier.weight(1f)) {
            Text(ke.co.scxlabs.synchela.domain.PayeeName.of(tx.title), color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(runCatching { Dates.formatDay(tx.occurredOn) }.getOrNull(), tx.account?.name, Money.format(tx.amountMinor, cents = false)).joinToString(" · "),
                color = colors.ink3, fontSize = Synchela.fontSizes.xs, maxLines = 1,
            )
        }
        PillButton(if (busy) "Attaching…" else "Attach", onAttach, enabled = !busy)
    }
}
