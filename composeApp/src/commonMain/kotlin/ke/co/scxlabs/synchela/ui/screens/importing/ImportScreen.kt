package ke.co.scxlabs.synchela.ui.screens.importing

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.core.network.UploadFile
import ke.co.scxlabs.synchela.ui.components.ButtonStyle
import ke.co.scxlabs.synchela.ui.components.Card
import ke.co.scxlabs.synchela.ui.components.ChipButton
import ke.co.scxlabs.synchela.ui.components.ChoiceField
import ke.co.scxlabs.synchela.ui.components.Eyebrow
import ke.co.scxlabs.synchela.ui.components.Field
import ke.co.scxlabs.synchela.ui.components.FilterChips
import ke.co.scxlabs.synchela.ui.components.Glyph
import ke.co.scxlabs.synchela.ui.components.LocalToast
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.components.PillButton
import ke.co.scxlabs.synchela.ui.components.RefreshOnPull
import ke.co.scxlabs.synchela.ui.components.TextInput
import ke.co.scxlabs.synchela.ui.components.pressable
import ke.co.scxlabs.synchela.ui.components.screenPadding
import ke.co.scxlabs.synchela.ui.platform.rememberFilePicker
import ke.co.scxlabs.synchela.ui.theme.Synchela

private val CATEGORIES = listOf("mobile_money" to "Mobile money", "mmf" to "Money market", "bank" to "Bank")
private val PDF = listOf("application/pdf")

/** The web's js/views/import.js: statement PDF import, "request support", then the receipt scanner. */
@Composable
fun ImportScreen(viewModel: ImportViewModel, onSeePlans: () -> Unit, onScan: () -> Unit, onManual: () -> Unit) {
    val state by viewModel.state.collectAsState()
    RefreshOnPull(false, viewModel::refresh)
    val colors = Synchela.colors
    val toast = LocalToast.current
    val pickStatement = rememberFilePicker(PDF, viewModel::pick)
    val pickSample = rememberFilePicker(PDF) { f -> if (f != null) viewModel.update { it.copy(reqFile = f) } }

    LaunchedEffect(state.message) {
        state.message?.let {
            toast(it)
            viewModel.messageShown()
        }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = screenPadding(), verticalArrangement = Arrangement.spacedBy(Synchela.space.s4)) {
        item {
            Card(Modifier.fillMaxWidth(), padding = PaddingValues(Synchela.space.s5)) {
                Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s4)) {
                    Column {
                        Text("Import statement PDF", color = colors.ink, fontSize = Synchela.fontSizes.lg, fontWeight = FontWeight.ExtraBold)
                        Eyebrow("Backfill history without changing today's live balance. Entries already sent by SMS are updated, not doubled.")
                    }
                    Field("1. Statement type") { FilterChips(CATEGORIES, state.category, viewModel::setCategory) }
                    val matching = state.providers.filter { it.category == state.category }
                    Field("2. Supported institution") {
                        if (matching.isEmpty()) {
                            Text("None supported yet. Request yours below.", color = colors.ink3, fontSize = Synchela.fontSizes.sm)
                        } else {
                            ChoiceField(matching.map { it.key to it.name }, state.providerKey, { k -> viewModel.update { it.copy(providerKey = k, result = null) } })
                        }
                    }
                    Field("3. Statement PDF") { FileDrop(state.file, "Choose statement PDF (max 10 MB)", pickStatement) }
                    Field("PDF password (optional, e.g. National ID)") {
                        TextInput(state.password, { v -> viewModel.update { it.copy(password = v) } }, "Leave blank if unencrypted", password = true)
                    }
                    state.result?.let { Notice(it, tone = if (state.uploading || it.startsWith("Uploaded")) NoticeTone.INFO else NoticeTone.WARN) }
                    if (state.needsPro) PillButton("What's in Pro", onSeePlans, Modifier.fillMaxWidth(), style = ButtonStyle.SOFT)
                    PillButton(
                        if (state.uploading) "Uploading statement…" else "Upload & import statement",
                        viewModel::upload,
                        Modifier.fillMaxWidth(),
                        enabled = !state.uploading && state.file != null && matching.isNotEmpty(),
                    )
                    ChipButton(
                        if (state.requestOpen) "Hide request form" else "Don't see your bank or MMF? Request support",
                        { viewModel.update { it.copy(requestOpen = !it.requestOpen, reqCategory = if (it.category == "mobile_money") "mobile_money" else it.category) } },
                    )
                }
            }
        }

        if (state.requestOpen) {
            item {
                Card(Modifier.fillMaxWidth(), padding = PaddingValues(Synchela.space.s5)) {
                    Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s4)) {
                        Column {
                            Text("Request bank or MMF support", color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold)
                            Eyebrow("Attach a sample statement so we can build its reader. The sample is deleted afterwards.")
                        }
                        Field("Type") { FilterChips(CATEGORIES, state.reqCategory, { c -> viewModel.update { it.copy(reqCategory = c) } }) }
                        Field("Bank or MMF name") { TextInput(state.reqName, { v -> viewModel.update { it.copy(reqName = v.take(120)) } }, "e.g. CIC MMF, KCB, Airtel Money") }
                        Field("Notes (optional)") { TextInput(state.reqNotes, { v -> viewModel.update { it.copy(reqNotes = v.take(500)) } }, "Anything about the statement format") }
                        Field("Sample statement (optional)") { FileDrop(state.reqFile, "Attach a sample PDF", pickSample) }
                        PillButton(
                            if (state.requesting) "Submitting request…" else "Submit institution request",
                            viewModel::request,
                            Modifier.fillMaxWidth(),
                            enabled = !state.requesting && state.reqName.isNotBlank(),
                        )
                    }
                }
            }
        }

        item {
            Card(Modifier.fillMaxWidth(), padding = PaddingValues(Synchela.space.s5)) {
                Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
                    Column {
                        Text("Scan receipt", color = colors.ink, fontSize = Synchela.fontSizes.lg, fontWeight = FontWeight.ExtraBold)
                        Eyebrow("Snap a KRA eTIMS or till receipt to match it to a payment or log it as an expense.")
                    }
                    PillButton("Open receipt scanner", onScan, Modifier.fillMaxWidth())
                    PillButton("Open blank expense form", onManual, Modifier.fillMaxWidth(), style = ButtonStyle.SOFT)
                }
            }
        }
    }
}

/** The web's .file-drop: a dashed box that names the chosen file. */
@Composable
private fun FileDrop(file: UploadFile?, empty: String, onPick: () -> Unit) {
    val colors = Synchela.colors
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(colors.surface2).border(1.5.dp, if (file != null) colors.accent else colors.line, shape)
            .pressable(onClick = onPick).padding(Synchela.space.s4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3),
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(if (file != null) colors.accentWash else colors.surface), contentAlignment = Alignment.Center) {
            Glyph(if (file != null) "file" else "upload", if (file != null) colors.accent else colors.ink2, size = 20.dp)
        }
        Column(Modifier.weight(1f)) {
            Text(file?.name ?: empty, color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (file != null) "${maxOf(1, file.bytes.size / 1024)} KB · tap to change" else "Tap to pick from your phone",
                color = colors.ink3, fontSize = Synchela.fontSizes.xs,
            )
        }
    }
}
