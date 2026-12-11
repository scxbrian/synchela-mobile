package ke.co.scxlabs.synchela.ui.screens.settings

import ke.co.scxlabs.synchela.ui.components.RefreshOnPull
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.core.prefs.ThemeMode
import ke.co.scxlabs.synchela.data.remote.ReconcileProviderDto
import ke.co.scxlabs.synchela.domain.format.Dates
import ke.co.scxlabs.synchela.domain.format.Money
import ke.co.scxlabs.synchela.domain.format.Tone
import ke.co.scxlabs.synchela.ui.components.ButtonStyle
import ke.co.scxlabs.synchela.ui.components.ChipButton
import ke.co.scxlabs.synchela.ui.components.Eyebrow
import ke.co.scxlabs.synchela.ui.components.Field
import ke.co.scxlabs.synchela.ui.components.FormError
import ke.co.scxlabs.synchela.ui.components.Glyph
import ke.co.scxlabs.synchela.ui.components.HubLabel
import ke.co.scxlabs.synchela.ui.components.HubMenu
import ke.co.scxlabs.synchela.ui.components.HubRow
import ke.co.scxlabs.synchela.ui.components.HubSwitch
import ke.co.scxlabs.synchela.ui.components.StatusChip
import ke.co.scxlabs.synchela.ui.components.LocalToast
import ke.co.scxlabs.synchela.ui.components.PillButton
import ke.co.scxlabs.synchela.ui.components.RowDivider
import ke.co.scxlabs.synchela.ui.components.Sheet
import ke.co.scxlabs.synchela.ui.components.TextInput
import ke.co.scxlabs.synchela.ui.components.pressable
import ke.co.scxlabs.synchela.ui.components.screenPadding
import ke.co.scxlabs.synchela.ui.theme.Synchela
import ke.co.scxlabs.synchela.ui.theme.toneColors

/**
 * Settings: the app and your data. A balance-discrepancy card when the Pro check finds one,
 * then Appearance, Your data (SMS, import, export), Notifications, About, and Reset.
 * Account (the photo in the bottom bar) holds what is about you: profile, plan, security.
 */
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onImport: () -> Unit,
    onOpenTransaction: (String) -> Unit,
) {
    var exporting by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    if (exporting) ExportSheet { exporting = false }
    var smsOpen by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    if (smsOpen) SmsSheet { smsOpen = false }
    val state by viewModel.state.collectAsState()
    RefreshOnPull(false, viewModel::refresh)
    val mode by viewModel.themeMode.collectAsState()
    val hidden by viewModel.hideBalances.collectAsState()
    val sms = org.koin.compose.koinInject<ke.co.scxlabs.synchela.core.sms.SmsCapture>()
    val notifier = org.koin.compose.koinInject<ke.co.scxlabs.synchela.core.notify.Notifier>()
    var notifyOn by remember { mutableStateOf(notifier.allowed()) }
    val (_, askNotify) = ke.co.scxlabs.synchela.core.notify.rememberNotificationPermission { granted ->
        notifyOn = granted && notifier.allowed()
        if (!granted) notifier.openSystemSettings() // Android stops asking after two "Don't allow"s
    }
    val colors = Synchela.colors
    val toast = LocalToast.current
    val systemDark = isSystemInDarkTheme()
    val dark = when (mode) { ThemeMode.SYSTEM -> systemDark; ThemeMode.DARK -> true; ThemeMode.LIGHT -> false }

    LaunchedEffect(state.message) {
        state.message?.let {
            toast(it)
            viewModel.messageShown()
        }
    }
    LaunchedEffect(state.resetDone) {
        if (state.resetDone) {
            viewModel.resetHandled()
            onImport()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenPadding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s4),
    ) {
        if (state.flagged.isNotEmpty()) {
            item { Discrepancy(state.flagged, state.syncing, viewModel::syncBalance, onImport, onOpenTransaction) }
        }

        item {
            Column {
                HubLabel("Appearance")
                HubMenu {
                    HubRow(
                        "Theme", if (mode == ThemeMode.SYSTEM) "Following your phone (${if (dark) "dark" else "light"} now)" else if (dark) "Dark" else "Light",
                        leading = { ToneTile("contrast", Tone.PURPLE) },
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(start = 64.dp, end = Synchela.space.s3, bottom = Synchela.space.s2),
                        horizontalArrangement = Arrangement.spacedBy(Synchela.space.s2),
                    ) {
                        listOf(ThemeMode.SYSTEM to "Phone", ThemeMode.LIGHT to "Light", ThemeMode.DARK to "Dark").forEach { (m, label) ->
                            ChipButton(if (m == mode) "$label ✓" else label, { viewModel.setTheme(m) }, enabled = m != mode)
                        }
                    }
                    HubRow(
                        "Hide balances on Home", "Mask totals and wallet balances when others can see your screen",
                        leading = { ToneTile("wallet", Tone.OLIVE) },
                        onClick = { viewModel.setHideBalances(!hidden) },
                        trailing = { HubSwitch(hidden, viewModel::setHideBalances) },
                    )
                }
            }
        }

        item {
            Column {
                HubLabel("Your data")
                HubMenu {
                    HubRow(
                        "SMS capture",
                        if (!sms.supported) "Not available on iPhone yet"
                        else if (sms.enabled) "On · ${sms.capturedCount} messages read" else "Off · add M-Pesa and bank messages automatically",
                        leading = { ToneTile("message", Tone.TEAL) },
                        onClick = { smsOpen = true },
                    )
                    HubRow("Import data", "Upload M-Pesa/bank PDF statements or scan receipts", leading = { ToneTile("plus", Tone.AMBER) }, onClick = onImport)
                    HubRow(
                        "Export ledger backup", "Save your accounts and transactions (CSV or JSON)",
                        leading = { ToneTile("list", Tone.CYAN) },
                        onClick = { exporting = true },
                    )
                }
            }
        }

        if (notifier.supported) {
            item {
                Column {
                    HubLabel("Notifications")
                    HubMenu {
                        HubRow(
                            "Budget alerts and imports",
                            if (notifyOn) "On · a budget at 80% or over, and when old messages are in" else "Off · tap to allow",
                            leading = { ToneTile("gauge", Tone.CORAL) },
                            onClick = { if (notifyOn) notifier.openSystemSettings() else askNotify() },
                            trailing = { StatusChip(if (notifyOn) "ON" else "OFF") },
                        )
                    }
                }
            }
        }

        item {
            Column {
                HubLabel("About")
                HubMenu {
                    HubRow("Privacy Policy", "Zero-retention SMS guarantee & Kenya DPA rights", leading = { ToneTile("user", Tone.GREEN) }, onClick = { viewModel.openLegal(LegalDocs.privacy) })
                    HubRow("Terms of Service", "Usage terms, disclaimers, and governing law", leading = { ToneTile("list", Tone.OLIVE) }, onClick = { viewModel.openLegal(LegalDocs.terms) })
                    HubRow("Version", ke.co.scxlabs.synchela.core.app.appVersion, leading = { ToneTile("settings", Tone.CYAN) })
                }
            }
        }

        item {
            HubMenu {
                HubRow(
                    "Reset financial data", "Delete all transactions & uploads without deleting your account",
                    leading = { ToneTile("trash", Tone.CORAL) },
                    onClick = { viewModel.openReset(true) },
                    titleColor = colors.negInk,
                )
            }
        }
    }

    state.legal?.let { doc -> LegalSheet(doc) { viewModel.openLegal(null) } }
    if (state.resetting) ResetSheet(state.busy, state.resetError, viewModel::reset) { viewModel.openReset(false) }
}

/** .tile--circle with a category tone. */
@Composable
private fun ToneTile(glyph: String, tone: Tone) {
    val t = toneColors(tone)
    Box(Modifier.size(40.dp).clip(CircleShape).background(t.fill), contentAlignment = Alignment.Center) { Glyph(glyph, t.ink, size = 18.dp) }
}

/** The web's reconciliationCard: which wallets disagree with their SMS balance, and the fix. */
@Composable
private fun Discrepancy(
    flagged: List<ReconcileProviderDto>,
    syncing: Set<String>,
    onSync: (List<ReconcileProviderDto>) -> Unit,
    onImport: () -> Unit,
    onOpenTransaction: (String) -> Unit,
) {
    val colors = Synchela.colors
    Column(
        Modifier.fillMaxWidth().background(colors.warnWash, RoundedCornerShape(Synchela.shapes.card)).padding(Synchela.space.s4),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s3),
    ) {
        Text("Balance discrepancy detected", color = colors.warnInk, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold)
        Text(
            "Review mismatches below, import a PDF statement to fill missing history, or sync directly to the latest reported balance.",
            color = colors.ink2, fontSize = Synchela.fontSizes.sm,
        )
        flagged.forEach { p ->
            val latest = p.mismatches.last()
            val roots = p.mismatches.count { it.isRootCause }
            val label = p.provider.uppercase()
            val delta = (if (latest.deltaMinor > 0) "+" else if (latest.deltaMinor < 0) "-" else "") + Money.format(kotlin.math.abs(latest.deltaMinor))
            RowDivider()
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
                Column(Modifier.weight(1f)) {
                    Text("$label · Reported ${Money.format(latest.reportedMinor)}", color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold)
                    Text(
                        "${p.mismatches.size} ${if (p.mismatches.size == 1) "mismatch" else "mismatches"} ($roots root ${if (roots == 1) "cause" else "causes"}) · net delta $delta",
                        color = colors.ink2, fontSize = Synchela.fontSizes.xs,
                    )
                }
                ChipButton(if (p.accountId in syncing) "Syncing…" else "Sync balance", { onSync(listOf(p)) }, enabled = p.accountId !in syncing)
            }
            p.mismatches.takeLast(5).asReversed().forEach { m ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .then(if (m.transactionId != null) Modifier.pressable { onOpenTransaction(m.transactionId) } else Modifier)
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(m.title ?: m.reference ?: "Unmatched message", color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        val day = m.occurredAt?.take(10)?.let { runCatching { Dates.formatDay(it) }.getOrNull() }
                        Text(listOfNotNull(day, m.reference).joinToString(" · "), color = colors.ink3, fontSize = Synchela.fontSizes.xs)
                        Text("Issue: ${m.reason ?: "Balance mismatch"}", color = colors.ink2, fontSize = Synchela.fontSizes.xs)
                        Text("Fix: ${m.fixHint ?: "Sync balance or import statement PDF."}", color = colors.ink2, fontSize = Synchela.fontSizes.xs)
                    }
                    if (m.transactionId != null) Glyph("chevron-right", colors.ink3, size = 16.dp)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
            if (flagged.size > 1) PillButton("Sync all (${flagged.size})", { onSync(flagged) }, enabled = syncing.isEmpty())
            PillButton("Import statement PDF", onImport, style = ButtonStyle.SOFT)
        }
    }
}

/** The web's legal sheet: the document's title, effective date, then its text. */
@Composable
internal fun LegalSheet(doc: LegalDoc, onDismiss: () -> Unit) {
    val colors = Synchela.colors
    Sheet(doc.title, onDismiss) {
        Eyebrow(doc.updated)
        doc.blocks.forEach { b ->
            val text = bold(b.text)
            when (b.kind) {
                LegalKind.HEADING -> Text(text, color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = Synchela.space.s2))
                LegalKind.PARAGRAPH -> Text(text, color = colors.ink2, fontSize = Synchela.fontSizes.sm)
                LegalKind.BULLET -> Row {
                    Text("•  ", color = colors.ink2, fontSize = Synchela.fontSizes.sm)
                    Text(text, color = colors.ink2, fontSize = Synchela.fontSizes.sm)
                }
            }
        }
    }
}

/** **bold** marks from the generator, as bold spans. */
private fun bold(source: String) = buildAnnotatedString {
    source.split("**").forEachIndexed { i, part ->
        if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(part) } else append(part)
    }
}

@Composable
private fun ResetSheet(busy: Boolean, error: String?, onConfirm: (Boolean) -> Unit, onDismiss: () -> Unit) {
    val colors = Synchela.colors
    var keep by remember { mutableStateOf(true) }
    var typed by remember { mutableStateOf("") }
    Sheet("Reset financial data", onDismiss) {
        Eyebrow("Keep account · Wipe ledger")
        Text(
            bold("This permanently deletes all transactions, double-entry lines, budgets, and import logs so you can redo clean statement uploads. Your **account, login, and SMS forwarder token** remain intact."),
            color = colors.ink2, fontSize = Synchela.fontSizes.sm,
        )
        Row(Modifier.clip(RoundedCornerShape(12.dp)).pressable { keep = !keep }, verticalAlignment = Alignment.Top) {
            Checkbox(keep, { keep = it }, colors = CheckboxDefaults.colors(checkedColor = colors.accent, uncheckedColor = colors.ink3))
            Text(
                "Keep my accounts (M-Pesa, Bank, MMF) and custom categories—only wipe transactions, import history, and reset balances to KES 0.",
                color = colors.ink2, fontSize = Synchela.fontSizes.sm, modifier = Modifier.padding(top = 12.dp),
            )
        }
        Field("Type RESET to confirm") { TextInput(typed, { typed = it.uppercase() }, "RESET") }
        FormError(error)
        PillButton(
            if (busy) "Resetting…" else "Reset financial data",
            { onConfirm(keep) },
            Modifier.fillMaxWidth(),
            style = ButtonStyle.DANGER,
            enabled = !busy && typed.trim() == "RESET",
        )
    }
}
