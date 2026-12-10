package ke.co.scxlabs.synchela.ui.screens.budgets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import ke.co.scxlabs.synchela.data.remote.BudgetItemDto
import ke.co.scxlabs.synchela.data.remote.BudgetsDto
import ke.co.scxlabs.synchela.data.remote.PayrollDto
import ke.co.scxlabs.synchela.domain.format.Dates
import ke.co.scxlabs.synchela.domain.format.Money
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.theme.Synchela

/**
 * Budgets, following the web's js/views/budgets.js: the period's total limit against spend,
 * the salary card (PAYE, SHIF, NSSF, Housing Levy, net pay), then one bar per category.
 * Tapping a category sets or removes its monthly limit.
 *
 * Upgrading happens on the web only (no store fees), so a Pro lock here explains what's
 * locked and opens the web plans page through [onSeePlans].
 */
@Composable
fun BudgetsScreen(
    viewModel: BudgetsViewModel,
    onSeePlans: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val colors = Synchela.colors
    val data = state.data

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.bg),
        contentPadding = PaddingValues(Synchela.space.s4),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s4),
    ) {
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
            item {
                Text(
                    text = if (state.refreshing) "Loading budgets…" else "No budgets saved on this device yet.",
                    color = colors.ink2,
                    fontSize = Synchela.fontSizes.sm,
                )
            }
            return@LazyColumn
        }

        item { TotalCard(data) }
        data.limits?.budgets?.let { usage ->
            if (!usage.unlimited && usage.limit != null) {
                item {
                    Notice(
                        message = "Free includes ${usage.limit} budgets · ${usage.used} used. Pro has no limit and adds 80% and 100% alerts.",
                        tone = NoticeTone.INFO,
                        actionLabel = "See plans",
                        onAction = onSeePlans,
                    )
                }
            }
        }
        item {
            PayrollCard(
                payroll = data.payroll,
                saving = state.saving,
                error = state.salaryError,
                onSave = viewModel::saveSalary,
                onSeePlans = onSeePlans,
            )
        }

        val (set, unset) = data.budgets.partition { it.limitMinor != null }
        if (set.isNotEmpty()) {
            item { SectionLabel("Your budgets") }
            items(set, key = { it.categoryId }) { item -> BudgetRow(item, onClick = { viewModel.edit(item) }) }
        }
        if (unset.isNotEmpty()) {
            item { SectionLabel(if (set.isEmpty()) "Set your first limit" else "No limit yet") }
            items(unset, key = { it.categoryId }) { item -> BudgetRow(item, onClick = { viewModel.edit(item) }) }
        }
    }

    state.editing?.let { item ->
        LimitDialog(
            item = item,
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
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = Synchela.colors.ink2, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold)
}

/** Spent against the total of every limit, for the period on the navigator. */
@Composable
private fun TotalCard(data: BudgetsDto) {
    val colors = Synchela.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Synchela.shapes.card))
            .background(colors.heroBrush)
            .padding(Synchela.space.s6),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s2),
    ) {
        Text("Left to spend", color = colors.heroSub, fontSize = Synchela.fontSizes.sm)
        Text(
            text = if (data.totalBudgetMinor > 0) Money.format(data.totalRemainingMinor, cents = false) else "No limits set",
            color = colors.heroInk,
            fontSize = if (data.totalBudgetMinor > 0) Synchela.fontSizes.xxl else Synchela.fontSizes.xl,
            fontWeight = FontWeight.ExtraBold,
        )
        if (data.totalBudgetMinor > 0) {
            Text(
                text = "${Money.format(data.totalSpentMinor, cents = false)} of ${Money.format(data.totalBudgetMinor, cents = false)} · " +
                    Dates.formatRange(data.periodStart, data.periodEnd),
                color = colors.heroSub,
                fontSize = Synchela.fontSizes.xs,
            )
        } else {
            Text("Tap a category below to give it a monthly limit.", color = colors.heroSub, fontSize = Synchela.fontSizes.xs)
        }
    }
}

@Composable
private fun BudgetRow(item: BudgetItemDto, onClick: () -> Unit) {
    val colors = Synchela.colors
    val limit = item.limitMinor
    val (barColor, statusText) = when (item.status) {
        "exceeded" -> colors.neg to "Over by ${Money.format(-(item.remainingMinor ?: 0), cents = false)}"
        "warning" -> colors.warn to "${Money.format(item.remainingMinor ?: 0, cents = false)} left"
        "ok" -> colors.pos to "${Money.format(item.remainingMinor ?: 0, cents = false)} left"
        else -> colors.ink3 to "Set a limit"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Synchela.shapes.tile))
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(Synchela.space.s4),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s2),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(item.categoryName, color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.SemiBold)
            Text(
                text = if (limit != null) "${Money.format(item.spentMinor, cents = false)} / ${Money.format(limit, cents = false)}"
                else Money.format(item.spentMinor, cents = false),
                color = colors.ink2,
                fontSize = Synchela.fontSizes.sm,
            )
        }
        if (limit != null) {
            ProgressBar(fraction = ((item.pctUsed ?: 0.0) / 100.0).toFloat(), color = barColor)
        }
        Text(statusText, color = if (limit == null) colors.accent else colors.ink3, fontSize = Synchela.fontSizes.xs)
    }
}

@Composable
private fun ProgressBar(fraction: Float, color: Color) {
    val colors = Synchela.colors
    Box(
        Modifier
            .fillMaxWidth()
            .height(Synchela.space.s2)
            .clip(RoundedCornerShape(Synchela.shapes.pill))
            .background(colors.track),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(Synchela.space.s2)
                .clip(RoundedCornerShape(Synchela.shapes.pill))
                .background(color),
        )
    }
}

/**
 * The salary card. Locked on Free (the server sends an empty, `locked` calculation), an input
 * when no salary is saved, otherwise the payslip.
 */
@Composable
private fun PayrollCard(
    payroll: PayrollDto?,
    saving: Boolean,
    error: String?,
    onSave: (Long) -> Unit,
    onSeePlans: () -> Unit,
) {
    val colors = Synchela.colors
    var editing by remember { mutableStateOf(false) }
    var gross by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Synchela.shapes.card))
            .background(colors.surface)
            .padding(Synchela.space.s4),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s3),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Salary & take-home", color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold)
            if (payroll?.locked == true) ProBadge()
        }

        when {
            payroll?.locked == true -> {
                Text(
                    "See your real net pay after PAYE, SHIF, NSSF and the Housing Levy. Part of Pro.",
                    color = colors.ink2,
                    fontSize = Synchela.fontSizes.sm,
                )
                Button(onClick = onSeePlans, modifier = Modifier.fillMaxWidth()) { Text("See plans") }
            }

            payroll == null || !payroll.hasPayroll || editing -> {
                Text(
                    "Enter your monthly gross. We'll work out PAYE, SHIF, NSSF and the Housing Levy for 2026.",
                    color = colors.ink2,
                    fontSize = Synchela.fontSizes.sm,
                )
                OutlinedTextField(
                    value = gross,
                    onValueChange = { gross = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Monthly gross (KES)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                if (error != null) Text(error, color = colors.negInk, fontSize = Synchela.fontSizes.xs)
                Button(
                    onClick = {
                        Money.parse(gross)?.takeIf { it > 0 }?.let {
                            onSave(it)
                            editing = false
                        }
                    },
                    enabled = !saving && (Money.parse(gross) ?: 0) > 0,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (saving) "Calculating…" else "Calculate") }
            }

            else -> {
                PayslipLine("Gross", payroll.grossMinor)
                PayslipLine("PAYE", -payroll.payeMinor)
                PayslipLine("SHIF", -payroll.shifMinor)
                PayslipLine("NSSF", -payroll.nssfMinor)
                PayslipLine("Housing Levy", -payroll.housingLevyMinor)
                HorizontalDivider(color = colors.line)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Net pay", color = colors.ink, fontWeight = FontWeight.Bold)
                    Text(Money.format(payroll.netPayMinor, cents = false), color = colors.posInk, fontWeight = FontWeight.Bold)
                }
                Text(
                    "Effective tax rate ${payroll.effectiveTaxRatePct}%",
                    color = colors.ink3,
                    fontSize = Synchela.fontSizes.xs,
                )
                TextButton(onClick = {
                    gross = (payroll.grossMinor / 100).toString()
                    editing = true
                }) { Text("Change salary") }
            }
        }
    }
}

@Composable
private fun PayslipLine(label: String, minor: Long) {
    val colors = Synchela.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = colors.ink2, fontSize = Synchela.fontSizes.sm)
        Text(
            text = if (minor < 0) "−${Money.format(-minor, cents = false)}" else Money.format(minor, cents = false),
            color = colors.ink,
            fontSize = Synchela.fontSizes.sm,
        )
    }
}

@Composable
private fun ProBadge() {
    val colors = Synchela.colors
    Box(
        Modifier
            .clip(RoundedCornerShape(Synchela.shapes.pill))
            .background(colors.warnWash)
            .padding(horizontal = Synchela.space.s2, vertical = Synchela.space.s1),
    ) {
        Text("PRO", color = colors.warnInk, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LimitDialog(
    item: BudgetItemDto,
    saving: Boolean,
    error: String?,
    needsPro: Boolean,
    onSave: (Long) -> Unit,
    onRemove: () -> Unit,
    onSeePlans: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = Synchela.colors
    var amount by remember(item.categoryId) {
        mutableStateOf(item.monthlyLimitMinor?.let { (it / 100).toString() } ?: "")
    }
    val parsed = Money.parse(amount)?.takeIf { it > 0 }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.categoryName) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
                Text("Monthly limit. Weeks, days and years are worked out from it.", color = colors.ink2, fontSize = Synchela.fontSizes.sm)
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    singleLine = true,
                    label = { Text("KES per month") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                if (error != null) Text(error, color = colors.negInk, fontSize = Synchela.fontSizes.xs)
                if (needsPro) TextButton(onClick = onSeePlans) { Text("See plans") }
                if (item.monthlyLimitMinor != null) {
                    TextButton(onClick = onRemove, enabled = !saving) { Text("Remove limit", color = colors.negInk) }
                }
            }
        },
        confirmButton = {
            Button(onClick = { parsed?.let(onSave) }, enabled = !saving && parsed != null) {
                Text(if (saving) "Saving…" else "Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
