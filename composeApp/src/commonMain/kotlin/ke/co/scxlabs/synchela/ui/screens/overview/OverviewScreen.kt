package ke.co.scxlabs.synchela.ui.screens.overview

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import ke.co.scxlabs.synchela.ui.components.RefreshOnPull
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ke.co.scxlabs.synchela.domain.format.Dates
import ke.co.scxlabs.synchela.domain.format.Delta
import ke.co.scxlabs.synchela.domain.format.Money
import ke.co.scxlabs.synchela.domain.model.AccountSummary
import ke.co.scxlabs.synchela.domain.model.Overview
import ke.co.scxlabs.synchela.domain.model.PayrollSummary
import ke.co.scxlabs.synchela.domain.period.PeriodStore
import ke.co.scxlabs.synchela.ui.components.Card
import ke.co.scxlabs.synchela.ui.components.CardHead
import ke.co.scxlabs.synchela.ui.components.ChangeChip
import ke.co.scxlabs.synchela.ui.components.Depth
import ke.co.scxlabs.synchela.ui.components.Glyph
import ke.co.scxlabs.synchela.ui.components.IconTile
import ke.co.scxlabs.synchela.ui.components.LocalToast
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.components.PeriodRow
import ke.co.scxlabs.synchela.ui.components.RowDivider
import ke.co.scxlabs.synchela.ui.components.TransactionRow
import ke.co.scxlabs.synchela.ui.components.pressable
import ke.co.scxlabs.synchela.ui.components.surface
import ke.co.scxlabs.synchela.ui.theme.Synchela

/** Where Home's buttons lead; the shell owns navigation. */
class HomeActions(
    val openTransaction: (String) -> Unit,
    val openLedger: () -> Unit,
    val openInsights: () -> Unit,
    val openBudgets: () -> Unit,
    val openScan: () -> Unit,
    val seePlans: () -> Unit,
)

/** Home, laid out as the web's js/views/overview.js. */
@Composable
fun OverviewScreen(
    viewModel: OverviewViewModel,
    periods: PeriodStore,
    actions: HomeActions,
    contentPadding: PaddingValues,
    listState: LazyListState = rememberLazyListState(),
) {
    val state by viewModel.state.collectAsState()
    RefreshOnPull(state.refreshing, viewModel::refresh)
    val pending by viewModel.pendingWrites.collectAsState(initial = 0)
    // Only whether it is sending: the counts change every batch and must redraw the bar, not Home.
    val smsCapture = org.koin.compose.koinInject<ke.co.scxlabs.synchela.core.sms.SmsCapture>()
    val smsSending by androidx.compose.runtime.remember(smsCapture) {
        smsCapture.progress.map { it != null }.distinctUntilChanged()
    }.collectAsState(false)
    val period by periods.period.collectAsState()
    val overview = state.data
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAll by rememberSaveable { mutableStateOf(false) }
    val space = Synchela.space
    val hidden by org.koin.compose.koinInject<ke.co.scxlabs.synchela.core.prefs.BalancePrivacy>().hidden.collectAsState(initial = false)

    androidx.compose.runtime.CompositionLocalProvider(LocalHideBalances provides hidden) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        if (state.error != null) {
            section {
                Notice(
                    message = state.error!!,
                    tone = if (state.offline) NoticeTone.WARN else NoticeTone.ERROR,
                    actionLabel = "Retry",
                    onAction = viewModel::refresh,
                )
            }
        }
        if (pending > 0) {
            section {
                Notice(
                    message = if (pending == 1) "1 entry waiting to be sent." else "$pending entries waiting to be sent.",
                    tone = NoticeTone.INFO,
                )
            }
        }

        if (smsSending) section(key = "sms-progress") { ke.co.scxlabs.synchela.ui.components.SmsSendProgress() }

        if (overview == null) {
            section { EmptyFirstRun(refreshing = state.refreshing) }
            return@LazyColumn
        }

        val selected = overview.accounts.firstOrNull { it.id == selectedId }
        section { Hero(overview, selected, onReset = { selectedId = null }, actions = actions) }
        section {
            Accounts(
                overview = overview,
                selectedId = selectedId,
                showAll = showAll,
                onToggleAll = { showAll = !showAll },
                onSelect = { id -> selectedId = if (selectedId == id) null else id },
            )
        }
        section { PeriodRow(periods) }
        overview.payroll?.let { payroll -> section { PayrollPills(payroll, actions) } }
        section { SummaryGrid(overview, period.granularity, period.anchor.toString()) }
        // One list item per row, so each is built as it scrolls in rather than all at once.
        item(key = "recent-head") { RecentHead(empty = overview.recent.isEmpty(), actions) }
        overview.recent.forEachIndexed { index, tx ->
            item(key = "recent-${tx.id}") {
                RecentRow(first = index == 0, last = index == overview.recent.lastIndex) {
                    TransactionRow(transaction = tx, onClick = { actions.openTransaction(tx.id) })
                }
            }
        }
    }
    }
}

/** A Home section with the usual gap under it (the Recent rows go without, to join up). */
private fun androidx.compose.foundation.lazy.LazyListScope.section(key: Any? = null, content: @Composable () -> Unit) =
    item(key = key) { Box(Modifier.padding(bottom = 16.dp)) { content() } }

// ---------- Hero ----------

@Composable
private fun Hero(overview: Overview, selected: AccountSummary?, onReset: () -> Unit, actions: HomeActions) {
    val colors = Synchela.colors
    val space = Synchela.space
    val toast = LocalToast.current
    val openEntry = ke.co.scxlabs.synchela.ui.components.LocalOpenEntry.current
    val liquid = overview.accounts.count { it.type != "savings" }
    val savings = overview.accounts.count { it.type == "savings" }
    val shape = RoundedCornerShape(Synchela.shapes.card)

    Column(
        Modifier
            .fillMaxWidth()
            .surface(shape, fill = colors.heroEnd, depth = Depth.NAV)
            .background(colors.heroBrush),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = space.s5, end = space.s5, top = space.s5, bottom = space.s4),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(space.s3),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (selected != null) "${selected.name} balance" else "Available balance",
                    color = colors.heroSub,
                    fontSize = Synchela.fontSizes.sm,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = masked(Money.format(selected?.balanceMinor ?: overview.totalBalanceMinor, cents = false)),
                    color = colors.heroInk,
                    fontSize = Synchela.fontSizes.xxl,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.9).sp,
                    modifier = Modifier.padding(top = space.s1),
                    maxLines = 1,
                )
            }
            val pillText = if (selected != null) "All wallets ✕" else "$liquid liquid ${if (liquid == 1) "wallet" else "wallets"}"
            Text(
                text = pillText,
                color = colors.heroInk,
                fontSize = Synchela.fontSizes.xs,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(Synchela.shapes.pill))
                    .background(Color.White.copy(alpha = 0.18f))
                    .then(if (selected != null) Modifier.pressable(onClick = onReset) else Modifier)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(start = space.s4, end = space.s4, bottom = space.s4),
            horizontalArrangement = Arrangement.spacedBy(space.s2),
        ) {
            HeroAction("plus", "Add", Modifier.weight(1f)) { openEntry("expense") }
            HeroAction("transfer", "Transfer", Modifier.weight(1f)) { openEntry("transfer") }
            HeroAction("camera", "Scan", Modifier.weight(1f), actions.openScan)
            HeroAction("chart", "Insights", Modifier.weight(1f), actions.openInsights)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.heroFoot)
                .padding(horizontal = space.s5, vertical = space.s3),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selected != null) {
                Text(TYPE_LABELS[selected.type] ?: "Account", color = colors.heroInk, fontSize = Synchela.fontSizes.sm)
                Text(masked(Money.format(selected.balanceMinor)), color = colors.heroInk, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.ExtraBold)
            } else {
                Text(
                    "Total saved ($savings ${if (savings == 1) "account" else "accounts"})",
                    color = colors.heroInk,
                    fontSize = Synchela.fontSizes.sm,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    masked(Money.format(overview.totalSavedMinor, cents = false)),
                    color = colors.heroInk,
                    fontSize = Synchela.fontSizes.sm,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}

@Composable
private fun HeroAction(glyph: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    val colors = Synchela.colors
    Column(
        modifier = modifier.pressable(onClick = onClick).padding(vertical = Synchela.space.s1),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s2),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 72.dp)
                .height(48.dp)
                .surface(RoundedCornerShape(Synchela.shapes.pill), fill = colors.heroTile, depth = Depth.TILE),
            contentAlignment = Alignment.Center,
        ) {
            Glyph(glyph, colors.heroTileInk, size = 22.dp)
        }
        Text(label, color = colors.heroInk, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.Bold)
    }
}

// ---------- Accounts ----------

private val TYPE_LABELS = mapOf(
    "mpesa" to "Mobile money",
    "bank" to "Bank account",
    "cash" to "Cash wallet",
    "savings" to "Savings account",
)
private val TYPE_ICONS = mapOf("mpesa" to "phone", "bank" to "bank", "cash" to "cash", "savings" to "wallet")

@Composable
private fun Accounts(
    overview: Overview,
    selectedId: String?,
    showAll: Boolean,
    onToggleAll: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val colors = Synchela.colors
    val accounts = overview.accounts
    var editing by remember { mutableStateOf<AccountSummary?>(null) }
    editing?.let { SetBalanceSheet(it) { editing = null } }
    if (accounts.isEmpty()) {
        Notice(message = "Accounts appear here as your transactions come in.", tone = NoticeTone.INFO)
        return
    }
    val visible = if (showAll) accounts else accounts.take(4)
    Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Accounts", color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold)
            if (accounts.size > 4) {
                Text(
                    text = if (showAll) "Show less" else "See all",
                    color = colors.accent,
                    fontSize = Synchela.fontSizes.sm,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).pressable(onClick = onToggleAll).padding(4.dp),
                )
            }
        }
        visible.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
                pair.forEach { account ->
                    AccountTile(
                        account = account,
                        delta = overview.accountDeltas[account.id] ?: 0L,
                        selected = account.id == selectedId,
                        onClick = { onSelect(account.id) },
                        onEdit = { editing = account },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AccountTile(
    account: AccountSummary,
    delta: Long,
    selected: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier,
) {
    val colors = Synchela.colors
    val shape = RoundedCornerShape(20.dp)
    val (fill, ink, border) = when {
        selected && colors.isDark -> Triple(colors.surface2, colors.ink, colors.accent)
        selected -> Triple(Color(0xFF121A16), Color.White, Color(0xFF121A16))
        else -> Triple(colors.surface, colors.ink, colors.line)
    }
    val (iconFill, iconInk) = when (account.type) {
        "mpesa" -> colors.posWash to colors.pos
        "bank" -> if (colors.isDark) Color(0x332563EB) to Color(0xFF60A5FA) else Color(0xFFE0EDFF) to Color(0xFF2563EB)
        "savings" -> colors.warnWash to colors.warn
        "cash" -> if (colors.isDark) Color(0x387C3AED) to Color(0xFFA78BFA) else Color(0xFFEFE6FF) to Color(0xFF7C3AED)
        else -> colors.accentWash to colors.accent
    }
    Column(
        modifier = modifier
            .heightIn(min = 92.dp)
            .surface(shape, fill = fill)
            .border(1.dp, border, shape)
            .pressable(onClick = onClick)
            .padding(horizontal = Synchela.space.s4, vertical = Synchela.space.s3),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
            Box(Modifier.size(28.dp).clip(CircleShape).background(iconFill), contentAlignment = Alignment.Center) {
                Glyph(TYPE_ICONS[account.type] ?: "wallet", iconInk, size = 15.dp)
            }
            Text(
                text = account.name,
                color = ink,
                fontSize = Synchela.fontSizes.sm,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Text("✓", color = ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.ExtraBold)
            } else {
                Text(
                    "✎",
                    color = colors.ink3.copy(alpha = 0.65f),
                    fontSize = Synchela.fontSizes.xs,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).pressable(onClick = onEdit).padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = Synchela.space.s3),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = masked(Money.format(account.balanceMinor, cents = false)),
                color = if (account.balanceMinor < 0 && !selected && !LocalHideBalances.current) colors.negInk else ink,
                fontSize = Synchela.fontSizes.base,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
            when {
                delta > 0 -> Text("↑", color = colors.pos, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.ExtraBold)
                delta < 0 -> Text("↓", color = colors.neg, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

// ---------- Net pay and deductions ----------

@Composable
private fun PayrollPills(payroll: PayrollSummary, actions: HomeActions) {
    val colors = Synchela.colors
    val net: String
    val deductions: String
    when {
        payroll.locked -> {
            net = "Unlock"
            deductions = "PAYE · SHIF · NSSF"
        }
        payroll.hasPayroll -> {
            net = Money.format(payroll.netPayMinor, cents = false)
            deductions = "-" + Money.format(payroll.totalDeductionsMinor, cents = false)
        }
        else -> {
            net = "Set salary"
            deductions = "${payroll.effectiveTaxRatePct.toInt()}% · Tap"
        }
    }
    val onClick = if (payroll.locked) actions.seePlans else actions.openBudgets
    Row(horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
        PayPill("wallet", colors.posWash, colors.posInk, "Net Pay", net, payroll.locked, onClick, Modifier.weight(1f))
        PayPill("tag", colors.negWash, colors.negInk, "Deductions", deductions, payroll.locked, onClick, Modifier.weight(1f))
    }
}

@Composable
private fun PayPill(
    glyph: String,
    fill: Color,
    ink: Color,
    label: String,
    value: String,
    pro: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = Synchela.colors
    val shape = RoundedCornerShape(Synchela.shapes.pill)
    Row(
        modifier = modifier
            .heightIn(min = 58.dp)
            .surface(shape)
            .border(1.dp, colors.line, shape)
            .pressable(onClick = onClick)
            .padding(horizontal = Synchela.space.s3, vertical = Synchela.space.s2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3),
    ) {
        IconTile(glyph, size = 34.dp, fill = fill, tint = ink, shape = CircleShape, depth = null)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, color = colors.ink3, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.Bold)
                if (pro) ProBadge()
            }
            Text(value, color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ProBadge() {
    val colors = Synchela.colors
    Text(
        "PRO",
        color = colors.accent,
        fontSize = 9.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.clip(RoundedCornerShape(Synchela.shapes.pill)).background(colors.accentWash).padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

// ---------- The four stat cards ----------

@Composable
private fun SummaryGrid(overview: Overview, granularity: String, anchorIso: String) {
    val basis = if (overview.previousFrom != null && overview.previousTo != null)
        "vs ${Dates.formatRange(overview.previousFrom, overview.previousTo)}" else "All time recorded"
    val prev = overview.previous
    val flows = overview.flows
    Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
            Stat("income", "Income", flows.incomeMinor, prev?.incomeMinor, true, basis, Modifier.weight(1f))
            Stat("expense", "Expenses", flows.expensesMinor, prev?.expensesMinor, false, basis, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
            Stat("wallet", savedLabel(granularity, anchorIso), flows.savedMinor, prev?.savedMinor, true, basis, Modifier.weight(1f))
            Stat("tag", "Fees", flows.feesMinor, prev?.feesMinor, false, basis, Modifier.weight(1f))
        }
    }
}

/** The web's savedCardLabel. */
private fun savedLabel(granularity: String, anchorIso: String): String = when (granularity) {
    "day" -> if (anchorIso == ke.co.scxlabs.synchela.core.time.Nairobi.today().toString()) "Saved today" else "Saved this day"
    "week" -> "Saved this week"
    "year" -> "Saved this year"
    "all" -> "Saved all time"
    else -> "Saved this month"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Stat(
    glyph: String,
    label: String,
    minor: Long,
    previous: Long?,
    goodWhenUp: Boolean,
    basis: String,
    modifier: Modifier,
) {
    val colors = Synchela.colors
    val change = Delta.describe(minor, previous, goodWhenUp)
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .surface(shape)
            .border(1.dp, colors.line, shape)
            .padding(horizontal = Synchela.space.s4, vertical = Synchela.space.s3),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s2),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
            IconTile(glyph, size = 28.dp, shape = CircleShape)
            Text(label, color = colors.ink2, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        Text(Money.format(minor, cents = false), color = colors.ink, fontSize = Synchela.fontSizes.lg, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        // .stat-foot: the chip and what it compares against share a line, wrapping if narrow.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            if (change != null) ChangeChip(change)
            Text(
                text = if (change != null) basis else "Nothing to compare yet",
                color = colors.ink3,
                fontSize = Synchela.fontSizes.xs,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

// ---------- Recent activity ----------

/** The top of the "Recent activity" card; its rows follow as their own list items. */
@Composable
private fun RecentHead(empty: Boolean, actions: HomeActions) {
    val shape = RoundedCornerShape(topStart = Synchela.shapes.card, topEnd = Synchela.shapes.card,
        bottomStart = if (empty) Synchela.shapes.card else 0.dp, bottomEnd = if (empty) Synchela.shapes.card else 0.dp)
    Column(Modifier.fillMaxWidth().surface(shape, depth = null)
        .padding(start = Synchela.space.s4, end = Synchela.space.s4, top = Synchela.space.s4, bottom = if (empty) Synchela.space.s4 else 0.dp)) {
        CardHead("Recent activity", linkLabel = "View all", onLink = actions.openLedger)
        if (empty) Text("Nothing recorded in this period yet.", color = Synchela.colors.ink3, fontSize = Synchela.fontSizes.sm)
    }
}

/** One row of the "Recent activity" card, drawn so the rows join into one card. */
@Composable
private fun RecentRow(first: Boolean, last: Boolean, content: @Composable () -> Unit) {
    val r = Synchela.shapes.card
    val shape = RoundedCornerShape(bottomStart = if (last) r else 0.dp, bottomEnd = if (last) r else 0.dp)
    Column(Modifier.fillMaxWidth().surface(shape, depth = null)
        .padding(start = Synchela.space.s4, end = Synchela.space.s4, bottom = if (last) Synchela.space.s4 else 0.dp)) {
        if (!first) RowDivider()
        content()
    }
}

@Composable
private fun EmptyFirstRun(refreshing: Boolean) {
    val colors = Synchela.colors
    Card {
        Text(
            text = if (refreshing) "Fetching your figures…" else "Nothing saved on this device yet",
            color = colors.ink,
            fontSize = Synchela.fontSizes.lg,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = "Import a statement or forward a message, and your ledger appears here.",
            color = colors.ink3,
            fontSize = Synchela.fontSizes.sm,
            modifier = Modifier.padding(top = Synchela.space.s2),
        )
    }
}

/** "Hide Balances on Home" (Account): balance figures show as dots while it's on. */
private val LocalHideBalances = androidx.compose.runtime.staticCompositionLocalOf { false }

@Composable
private fun masked(text: String): String = if (LocalHideBalances.current) "KES ••••" else text

/**
 * The web's anchor sheet (overview.js): "Set M-Pesa balance". The ledger keeps its history;
 * the server adds one adjusting entry so the wallet shows what the person actually has.
 */
@Composable
private fun SetBalanceSheet(account: AccountSummary, onClose: () -> Unit) {
    val colors = Synchela.colors
    val toast = LocalToast.current
    val repository = org.koin.compose.koinInject<ke.co.scxlabs.synchela.data.repository.AccountRepository>()
    val host = ke.co.scxlabs.synchela.ui.components.LocalRefreshHost.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var text by remember { mutableStateOf(Money.plain(account.balanceMinor)) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    ke.co.scxlabs.synchela.ui.components.Sheet("Set ${account.name} balance", onClose) {
        Text(
            "Current ledger balance is ${Money.format(account.balanceMinor)}. Enter your actual current balance to anchor it.",
            color = colors.ink2, fontSize = Synchela.fontSizes.sm,
        )
        ke.co.scxlabs.synchela.ui.components.Field("Actual balance (KES)") {
            ke.co.scxlabs.synchela.ui.components.TextInput(
                text, { v -> text = v.filter { it.isDigit() || it == '.' || it == ',' || it == '-' }; error = null }, "0.00",
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
            )
        }
        ke.co.scxlabs.synchela.ui.components.FormError(error)
        ke.co.scxlabs.synchela.ui.components.PillButton(
            if (busy) "Updating…" else "Update balance",
            {
                val negative = text.trim().startsWith("-")
                val minor = Money.parse(text.trim().removePrefix("-"))?.let { if (negative) -it else it }
                if (minor == null) {
                    error = "Enter a valid balance in KES."
                } else {
                    busy = true
                    scope.launch {
                        repository.syncBalance(account.id, minor).fold(
                            onSuccess = {
                                toast("${account.name} balance anchored.")
                                host.action?.invoke()
                                onClose()
                            },
                            onFailure = { e ->
                                busy = false
                                val api = e as? ke.co.scxlabs.synchela.core.network.ApiError
                                error = if (api?.isOffline == true) "You're offline. This needs a connection." else api?.message ?: "Could not update balance."
                            },
                        )
                    }
                }
            },
            Modifier.fillMaxWidth(),
            enabled = !busy,
        )

        // Remove: for a wallet that came in from an old statement or SMS, or one now closed.
        var confirming by remember { mutableStateOf(false) }
        if (!confirming) {
            ke.co.scxlabs.synchela.ui.components.PillButton(
                "Remove this account", { confirming = true; error = null },
                Modifier.fillMaxWidth(), style = ke.co.scxlabs.synchela.ui.components.ButtonStyle.SOFT, enabled = !busy,
            )
        } else {
            Text(
                "Remove ${account.name}? It leaves your accounts and your totals. Its past transactions stay in your ledger.",
                color = colors.ink2, fontSize = Synchela.fontSizes.sm,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
                ke.co.scxlabs.synchela.ui.components.PillButton(
                    "Cancel", { confirming = false },
                    Modifier.weight(1f), style = ke.co.scxlabs.synchela.ui.components.ButtonStyle.SOFT, enabled = !busy,
                )
                ke.co.scxlabs.synchela.ui.components.PillButton(
                    if (busy) "Removing…" else "Remove",
                    {
                        busy = true
                        scope.launch {
                            repository.removeAccount(account.id).fold(
                                onSuccess = {
                                    toast("${account.name} removed.")
                                    host.action?.invoke()
                                    onClose()
                                },
                                onFailure = { e ->
                                    busy = false
                                    confirming = false
                                    val api = e as? ke.co.scxlabs.synchela.core.network.ApiError
                                    error = if (api?.isOffline == true) "You're offline. This needs a connection." else api?.message ?: "Could not remove this account."
                                },
                            )
                        }
                    },
                    Modifier.weight(1f), style = ke.co.scxlabs.synchela.ui.components.ButtonStyle.DANGER, enabled = !busy,
                )
            }
        }
    }
}
