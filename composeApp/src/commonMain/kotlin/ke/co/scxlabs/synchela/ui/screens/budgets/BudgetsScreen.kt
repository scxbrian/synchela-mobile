package ke.co.scxlabs.synchela.ui.screens.budgets

import ke.co.scxlabs.synchela.ui.components.RefreshOnPull
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ke.co.scxlabs.synchela.data.remote.BudgetItemDto
import ke.co.scxlabs.synchela.data.remote.BudgetsDto
import ke.co.scxlabs.synchela.data.remote.PayrollDto
import ke.co.scxlabs.synchela.data.remote.PayrollInput
import ke.co.scxlabs.synchela.domain.format.Money
import ke.co.scxlabs.synchela.domain.period.PeriodStore
import ke.co.scxlabs.synchela.ui.components.ButtonStyle
import ke.co.scxlabs.synchela.ui.components.Card
import ke.co.scxlabs.synchela.ui.components.ChipButton
import ke.co.scxlabs.synchela.ui.components.Depth
import ke.co.scxlabs.synchela.ui.components.Eyebrow
import ke.co.scxlabs.synchela.ui.components.Field
import ke.co.scxlabs.synchela.ui.components.FormError
import ke.co.scxlabs.synchela.ui.components.Glyph
import ke.co.scxlabs.synchela.ui.components.GranularityPill
import ke.co.scxlabs.synchela.ui.components.LocalToast
import ke.co.scxlabs.synchela.ui.components.Meter
import ke.co.scxlabs.synchela.ui.components.MonthStepper
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.components.PillButton
import ke.co.scxlabs.synchela.ui.components.ProLock
import ke.co.scxlabs.synchela.ui.components.Sheet
import ke.co.scxlabs.synchela.ui.components.TextInput
import ke.co.scxlabs.synchela.ui.components.pressable
import ke.co.scxlabs.synchela.ui.components.screenPadding
import ke.co.scxlabs.synchela.ui.components.surface
import ke.co.scxlabs.synchela.ui.screens.categories.CategoryTile
import ke.co.scxlabs.synchela.ui.theme.Synchela
import kotlin.math.roundToLong

/** The web's PERIOD_META: how each view names itself. */
private data class PeriodMeta(val title: String, val noun: String, val short: String, val cad: String)

private fun periodMeta(granularity: String) = when (granularity) {
    "week" -> PeriodMeta("Weekly budget", "week", "/wk", "Weekly")
    "year" -> PeriodMeta("Annual budget", "year", "/yr", "Annual")
    "day" -> PeriodMeta("Daily budget", "day", "/day", "Daily")
    else -> PeriodMeta("Monthly budget", "month", "/mo", "Monthly")
}

/**
 * Budgets, laid out as the web's js/views/budgets.js: the view and stepper, a hero with the total
 * cap, the Net Pay & Deductions card, any 80%/100% alerts, then the expense categories as tiles
 * with a meter each. Upgrading happens on the web only, so a Pro lock opens the plans there.
 */
@Composable
fun BudgetsScreen(
    viewModel: BudgetsViewModel,
    periods: PeriodStore,
    onSeePlans: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    RefreshOnPull(state.refreshing, viewModel::refresh)
    val colors = Synchela.colors
    val toast = LocalToast.current
    val data = state.data

    LaunchedEffect(state.message) {
        state.message?.let {
            toast(it)
            viewModel.messageShown()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenPadding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s4),
    ) {
        item { GranularityPill(periods) }
        item {
            Row(Modifier.fillMaxWidth().padding(start = Synchela.space.s1), verticalAlignment = Alignment.CenterVertically) {
                val meta = periodMeta(data?.granularity ?: "month")
                Eyebrow("${meta.cad} view${data?.periodLabel?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""}", Modifier.weight(1f))
                MonthStepper(periods)
            }
        }

        if (state.error != null) {
            item {
                Notice(
                    message = state.error!!,
                    tone = if (state.offline) NoticeTone.WARN else NoticeTone.ERROR,
                    actionLabel = "Retry",
                    onAction = viewModel::refresh,
                )
            }
        }

        if (data == null) {
            item { Text(if (state.refreshing) "Loading budgets…" else "No budgets saved on this device yet.", color = colors.ink2, fontSize = Synchela.fontSizes.sm) }
            return@LazyColumn
        }

        item { Hero(data) }
        item {
            PayrollSection(
                raw = data.payroll,
                totalBudgetMinor = data.totalBudgetMinor,
                granularity = data.granularity,
                periodStart = data.periodStart,
                onEdit = { viewModel.editSalary(true) },
                onSeePlans = onSeePlans,
            )
        }
        val alerts = data.budgets.filter { it.limitMinor != null && (it.status == "warning" || it.status == "exceeded") }
        if (alerts.isNotEmpty()) item { Alerts(alerts) }
        data.limits?.budgets?.let { usage ->
            if (!usage.unlimited && usage.limit != null) {
                item {
                    Notice(
                        message = "Free includes ${usage.limit} budgets · ${usage.used} used. Pro has no limit and adds 80% and 100% alerts.",
                        tone = NoticeTone.INFO,
                        actionLabel = "What's in Pro",
                        onAction = onSeePlans,
                    )
                }
            }
        }
        item {
            CategoryCaps(
                items = data.budgets,
                cad = periodMeta(data.granularity).cad,
                onAdd = { viewModel.addingCategory(true) },
                onOpen = { viewModel.edit(it) },
            )
        }
    }

    state.editing?.let { item ->
        LimitSheet(
            item = item,
            data = data,
            saving = state.saving,
            error = state.sheetError,
            needsPro = state.sheetNeedsPro,
            onSave = viewModel::saveLimit,
            onRemove = viewModel::removeLimit,
            onSeePlans = {
                viewModel.edit(null)
                onSeePlans()
            },
            onDismiss = { viewModel.edit(null) },
        )
    }
    if (state.editingSalary) {
        SalarySheet(
            payroll = data?.payroll,
            saving = state.saving,
            error = state.salaryError,
            onSave = viewModel::saveSalary,
            onClear = viewModel::clearSalary,
            onDismiss = { viewModel.editSalary(false) },
        )
    }
    if (state.addingCategory) {
        NewCategorySheet(
            saving = state.saving,
            error = state.sheetError,
            onCreate = viewModel::createCategory,
            onDismiss = { viewModel.addingCategory(false) },
        )
    }
}

/** The hero: the period's total cap, how many categories have one, and spent / remaining. */
@Composable
private fun Hero(data: BudgetsDto) {
    val colors = Synchela.colors
    val space = Synchela.space
    val meta = periodMeta(data.granularity)
    val budgeted = data.budgets.count { it.limitMinor != null }
    val label = data.periodLabel.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
    Column(
        Modifier.fillMaxWidth().surface(RoundedCornerShape(Synchela.shapes.card), fill = colors.heroEnd, depth = Depth.NAV).background(colors.heroBrush),
    ) {
        Row(Modifier.fillMaxWidth().padding(space.s5), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(space.s3)) {
            Column(Modifier.weight(1f)) {
                Text("${meta.title}$label", color = colors.heroSub, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold)
                Text(
                    Money.format(data.totalBudgetMinor, cents = false),
                    color = colors.heroInk,
                    fontSize = Synchela.fontSizes.xxl,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.9).sp,
                    maxLines = 1,
                    modifier = Modifier.padding(top = space.s1),
                )
            }
            Text(
                "$budgeted budgeted ${if (budgeted == 1) "category" else "categories"}",
                color = colors.heroInk,
                fontSize = Synchela.fontSizes.xs,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(Synchela.shapes.pill))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        Row(
            Modifier.fillMaxWidth().background(colors.heroFoot).padding(horizontal = space.s5, vertical = space.s3),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            FootValue("Spent: ", Money.format(data.totalSpentMinor, cents = false), colors.heroInk)
            FootValue(
                "Remaining: ",
                Money.format(data.totalRemainingMinor, cents = false),
                if (data.totalRemainingMinor < 0) Color(0xFFFFB4AB) else colors.heroInk,
            )
        }
    }
}

@Composable
private fun FootValue(label: String, value: String, valueColor: Color) {
    Row {
        Text(label, color = Synchela.colors.heroInk, fontSize = Synchela.fontSizes.sm)
        Text(value, color = valueColor, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.ExtraBold)
    }
}

/** The web's scaleAmount: a monthly figure as a week (12/52), a day or a year. */
private fun scale(monthlyMinor: Long, granularity: String, periodStart: String): Long = when (granularity) {
    "year" -> monthlyMinor * 12
    "week" -> (monthlyMinor * 12.0 / 52.0).roundToLong()
    "day" -> {
        val (y, m) = periodStart.split("-").let { (it.getOrNull(0)?.toIntOrNull() ?: 2026) to (it.getOrNull(1)?.toIntOrNull() ?: 1) }
        val days = when (m) { 2 -> if (y % 4 == 0 && (y % 100 != 0 || y % 400 == 0)) 29 else 28; 4, 6, 9, 11 -> 30; else -> 31 }
        (monthlyMinor.toDouble() / days).roundToLong()
    }
    else -> monthlyMinor
}

/** The web's payrollSection: locked, empty, or the payslip with what the budgets cover. */
@Composable
private fun PayrollSection(
    raw: PayrollDto?,
    totalBudgetMinor: Long,
    granularity: String,
    periodStart: String,
    onEdit: () -> Unit,
    onSeePlans: () -> Unit,
) {
    val colors = Synchela.colors
    if (raw?.locked == true) {
        ProLock(
            title = "Net Pay & Deductions",
            body = "Enter your gross salary once and see Kenya 2026 PAYE, SHIF, NSSF and the Housing Levy, your net take-home pay, and how much of it your budgets cover.",
            cta = "Unlock with Pro",
            onCta = onSeePlans,
        )
        return
    }
    val meta = periodMeta(granularity)
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(Synchela.space.s5)) {
        val has = raw != null && raw.hasPayroll && raw.grossMinor > 0
        if (!has) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Net Pay & Deductions", color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold)
                    Eyebrow("Kenya 2026 PAYE · NSSF · SHIF · Housing Levy")
                }
                ChipButton("+ Add salary", onEdit)
            }
            Spacer(Modifier.height(Synchela.space.s3))
            Eyebrow("Add your monthly gross salary to calculate statutory deductions, net take-home pay, effective daily/hourly net rates, and ${meta.noun} budget coverage.")
            return@Card
        }
        val p = raw!!
        val s = { v: Long -> scale(v, granularity, periodStart) }
        val net = if (granularity == "day" && p.dailyNetMinor > 0) p.dailyNetMinor else s(p.netPayMinor)
        val statutory = s(p.statutoryDeductionsMinor.takeIf { it > 0 } ?: (p.payeMinor + p.shifMinor + p.nssfMinor + p.housingLevyMinor))
        val voluntary = s(p.voluntaryDeductionsMinor)
        val totalDed = s(p.totalDeductionsMinor)

        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text("${meta.cad} Net Pay & Deductions", color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold)
                Eyebrow("Gross ${Money.format(s(p.grossMinor), cents = false)}${meta.short} · ${pct(p.effectiveTaxRatePct)}% deducted")
            }
            ChipButton("Edit", onEdit)
        }
        Spacer(Modifier.height(Synchela.space.s4))
        // .payslip-summary-row
        Row(
            Modifier.fillMaxWidth().background(colors.surface2, RoundedCornerShape(16.dp)).padding(Synchela.space.s3),
            horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3),
        ) {
            Metric(
                "Net take-home (${meta.noun})",
                Money.format(net, cents = false),
                colors.posInk,
                "${Money.format(p.dailyNetMinor, cents = false)}/day · ${Money.format(p.hourlyNetMinor, cents = false)}/hr",
                Modifier.weight(1f),
            )
            Metric(
                "Total deductions (${meta.noun})",
                "-" + Money.format(totalDed, cents = false),
                colors.negInk,
                "Statutory ${Money.format(statutory, cents = false)}" + if (voluntary > 0) " · Check-offs ${Money.format(voluntary, cents = false)}" else "",
                Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(Synchela.space.s3))
        Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
            PayslipItem("PAYE (Net of KES 2,400/mo + SHIF relief)", s(p.payeMinor))
            PayslipItem("SHIF (2.75%)", s(p.shifMinor))
            PayslipItem("NSSF (Tier I & II · 6%)", s(p.nssfMinor))
            PayslipItem("Housing Levy (1.5%)", s(p.housingLevyMinor))
            if (voluntary > 0) PayslipItem("SACCO / Loans / Other check-offs", voluntary)
        }
        // .payslip-coverage
        Spacer(Modifier.height(Synchela.space.s3))
        Spacer(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
        Spacer(Modifier.height(Synchela.space.s3))
        val allocPct = if (net > 0) ((totalBudgetMinor * 100.0) / net).roundToLong().coerceIn(0, 999) else 0
        val unallocated = net - totalBudgetMinor
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
            Text(
                "Allocated to ${meta.noun} budgets: ${Money.format(totalBudgetMinor, cents = false)} ($allocPct% of net)",
                color = colors.ink3, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
            )
            Text(
                if (unallocated >= 0) "${Money.format(unallocated, cents = false)} unallocated" else "${Money.format(-unallocated, cents = false)} over net pay",
                color = if (unallocated < 0) colors.negInk else colors.ink3, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(Synchela.space.s2))
        Meter(allocPct / 100f, colors.accent, height = 8)
    }
}

private fun pct(v: Double): String = if (v == v.toLong().toDouble()) v.toLong().toString() else ((v * 10).roundToLong() / 10.0).toString()

@Composable
private fun Metric(label: String, value: String, valueColor: Color, foot: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = Synchela.colors.ink3, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.Bold)
        Text(value, color = valueColor, fontSize = Synchela.fontSizes.lg, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Eyebrow(foot)
    }
}

@Composable
private fun PayslipItem(label: String, minor: Long) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
        Text(label, color = Synchela.colors.ink2, fontSize = Synchela.fontSizes.xs, modifier = Modifier.weight(1f))
        Text(Money.format(minor, cents = true), color = Synchela.colors.ink, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.Bold)
    }
}

/** The web's alertsBanner: categories past 80% or 100% of their cap. */
@Composable
private fun Alerts(alerts: List<BudgetItemDto>) {
    val colors = Synchela.colors
    val exceeded = alerts.count { it.status == "exceeded" }
    val warning = alerts.size - exceeded
    val danger = exceeded > 0
    val (fill, ink) = if (danger) colors.negWash to colors.negInk else colors.warnWash to colors.warnInk
    Column(
        Modifier.fillMaxWidth().background(fill, RoundedCornerShape(Synchela.shapes.card)).padding(Synchela.space.s4),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s2),
    ) {
        Text(
            if (danger) "$exceeded ${if (exceeded == 1) "category at 100%+" else "categories at 100%+"}"
            else "$warning ${if (warning == 1) "category crossed 80%" else "categories crossed 80%"}",
            color = ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold,
        )
        alerts.forEach { a ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${a.categoryName} · ${pct(a.pctUsed ?: 0.0)}%", color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold)
                    Text("Spent ${Money.format(a.spentMinor, cents = false)} of ${Money.format(a.limitMinor ?: 0, cents = false)}", color = colors.ink2, fontSize = Synchela.fontSizes.xs)
                }
                Text(if (a.status == "exceeded") "100%+" else "80%", color = ink, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

/** "Expense categories": a 2-column grid of tiles, each with its spend, cap and a meter. */
@Composable
private fun CategoryCaps(items: List<BudgetItemDto>, cad: String, onAdd: () -> Unit, onOpen: (BudgetItemDto) -> Unit) {
    val colors = Synchela.colors
    Card(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Expense categories", color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold)
                Eyebrow("$cad caps · 80% & 100% alerts")
            }
            ChipButton("+ Add", onAdd)
        }
        Spacer(Modifier.height(Synchela.space.s4))
        if (items.isEmpty()) {
            Notice("No expense categories yet. Tap + Add to create one and set its monthly limit.", tone = NoticeTone.INFO)
            return@Card
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { item -> BudgetTile(item, Modifier.weight(1f)) { onOpen(item) } }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/** .cat-tile--budget */
@Composable
private fun BudgetTile(item: BudgetItemDto, modifier: Modifier, onClick: () -> Unit) {
    val colors = Synchela.colors
    val shape = RoundedCornerShape(16.dp)
    val (badge, bar, width) = when (item.status) {
        "exceeded" -> Triple("100%+ Exceeded", colors.neg, 1f)
        "warning" -> Triple("${pct(item.pctUsed ?: 0.0)}% · 80% Alert", colors.warn, ((item.pctUsed ?: 0.0) / 100).toFloat())
        "ok" -> Triple("${pct(item.pctUsed ?: 0.0)}% used", colors.accent, ((item.pctUsed ?: 0.0) / 100).toFloat())
        else -> Triple("No limit", colors.accent, 0f)
    }
    Column(
        modifier.background(colors.surface2, shape).border(1.dp, colors.line, shape).pressable(onClick = onClick).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CategoryTile(item.categoryName, "expense")
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.categoryName, color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    Money.format(item.spentMinor, cents = false) + (item.limitMinor?.let { " / ${Money.format(it, cents = false)}" } ?: ""),
                    color = colors.ink2, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (item.limitMinor != null) Meter(width, bar)
        Text(if (item.limitMinor != null) badge else "No limit", color = colors.ink3, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

/** "Rent budget": the monthly cap, saved or removed. */
@Composable
private fun LimitSheet(
    item: BudgetItemDto,
    data: BudgetsDto?,
    saving: Boolean,
    error: String?,
    needsPro: Boolean,
    onSave: (Long) -> Unit,
    onRemove: () -> Unit,
    onSeePlans: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = Synchela.colors
    var amount by remember(item.categoryId) { mutableStateOf(item.monthlyLimitMinor?.let { (it / 100).toString() } ?: "") }
    val parsed = Money.parse(amount)?.takeIf { it > 0 }
    val granularity = data?.granularity ?: "month"
    Sheet("${item.categoryName} budget", onDismiss) {
        Eyebrow("Set a monthly cap. Weekly, daily and annual views scale it automatically.")
        Text(
            buildString {
                append("Spent in ${data?.periodLabel?.ifBlank { null } ?: "this period"}: ${Money.format(item.spentMinor, cents = false)}")
                if (item.limitMinor != null && granularity != "month") append(" · ${periodMeta(granularity).cad} cap: ${Money.format(item.limitMinor, cents = false)}")
            },
            color = colors.ink2, fontSize = Synchela.fontSizes.sm,
        )
        Field("Monthly limit (KES)") { TextInput(amount, { amount = it }, "e.g. 15000", keyboardType = KeyboardType.Decimal) }
        FormError(error)
        if (needsPro) PillButton("What's in Pro", onSeePlans, Modifier.fillMaxWidth(), style = ButtonStyle.SOFT)
        PillButton(if (saving) "Saving…" else "Save budget", { parsed?.let(onSave) }, Modifier.fillMaxWidth(), enabled = !saving && parsed != null)
        if (item.monthlyLimitMinor != null) {
            PillButton("Remove budget", onRemove, Modifier.fillMaxWidth(), style = ButtonStyle.SOFT, enabled = !saving)
        }
    }
}

/** "Monthly Salary & Deductions": gross, check-offs and working days. */
@Composable
private fun SalarySheet(
    payroll: PayrollDto?,
    saving: Boolean,
    error: String?,
    onSave: (PayrollInput) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    fun major(minor: Long?) = minor?.takeIf { it > 0 }?.let { (it / 100).toString() } ?: ""
    var gross by remember { mutableStateOf(major(payroll?.grossMinor)) }
    var sacco by remember { mutableStateOf(major(payroll?.saccoMinor)) }
    var loan by remember { mutableStateOf(major(payroll?.loanMinor)) }
    var other by remember { mutableStateOf(major(payroll?.otherDeductionsMinor)) }
    var days by remember { mutableStateOf((payroll?.workingDaysPerMonth ?: 22).toString()) }
    var localError by remember { mutableStateOf<String?>(null) }
    Sheet("Monthly Salary & Deductions", onDismiss) {
        Eyebrow("We work out Kenya 2026 PAYE, SHIF, NSSF and the Housing Levy from your gross, then take off any check-offs.")
        Field("Gross monthly pay (KES)") { TextInput(gross, { gross = it }, "e.g. 85000", keyboardType = KeyboardType.Decimal) }
        Row(horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
            Field("SACCO contribution (KES)", Modifier.weight(1f)) { TextInput(sacco, { sacco = it }, "0", keyboardType = KeyboardType.Decimal) }
            Field("Loan repayments (KES)", Modifier.weight(1f)) { TextInput(loan, { loan = it }, "0", keyboardType = KeyboardType.Decimal) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
            Field("Other deductions (KES)", Modifier.weight(1f)) { TextInput(other, { other = it }, "0", keyboardType = KeyboardType.Decimal) }
            Field("Working days / month", Modifier.weight(1f)) { TextInput(days, { days = it.filter(Char::isDigit).take(2) }, "22", keyboardType = KeyboardType.Number) }
        }
        FormError(localError ?: error)
        PillButton(
            if (saving) "Calculating…" else "Save payslip profile",
            {
                val g = if (gross.isBlank()) 0L else Money.parse(gross)
                if (g == null || g < 0) {
                    localError = "Enter a valid gross salary in KES."
                } else {
                    localError = null
                    onSave(
                        PayrollInput(
                            grossMinor = g,
                            saccoMinor = (Money.parse(sacco) ?: 0).coerceAtLeast(0),
                            loanMinor = (Money.parse(loan) ?: 0).coerceAtLeast(0),
                            otherMinor = (Money.parse(other) ?: 0).coerceAtLeast(0),
                            workingDays = (days.toIntOrNull() ?: 22).coerceIn(1, 31),
                            hoursPerDay = payroll?.hoursPerDay ?: 8.0,
                        ),
                    )
                }
            },
            Modifier.fillMaxWidth(),
            enabled = !saving,
        )
        if (payroll?.hasPayroll == true) {
            PillButton(if (saving) "Clearing…" else "Clear salary profile", onClear, Modifier.fillMaxWidth(), style = ButtonStyle.SOFT, enabled = !saving)
        }
    }
}

/** "+ Add": a new expense category and, if given, its monthly cap. */
@Composable
private fun NewCategorySheet(saving: Boolean, error: String?, onCreate: (String, Long?) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var limit by remember { mutableStateOf("") }
    val limitMinor = if (limit.isBlank()) null else Money.parse(limit)
    val badLimit = limit.isNotBlank() && (limitMinor == null || limitMinor <= 0)
    Sheet("New expense category", onDismiss) {
        Field("Category name") { TextInput(name, { name = it.take(40) }, "e.g. Groceries, Transport, Rent & Bills") }
        Field("Monthly limit (KES, optional)") { TextInput(limit, { limit = it }, "e.g. 15000", keyboardType = KeyboardType.Decimal) }
        FormError(if (badLimit) "Enter a valid monthly limit, or leave it empty." else error)
        PillButton(
            if (saving) "Creating…" else "Create category",
            { onCreate(name, limitMinor) },
            Modifier.fillMaxWidth(),
            enabled = !saving && name.isNotBlank() && !badLimit,
        )
    }
}
