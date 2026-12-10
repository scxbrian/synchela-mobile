package ke.co.scxlabs.synchela.ui.screens.account

import ke.co.scxlabs.synchela.ui.components.RefreshOnPull
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.core.prefs.ThemeMode
import ke.co.scxlabs.synchela.data.remote.PlanDto
import ke.co.scxlabs.synchela.data.remote.UsageLimitDto
import ke.co.scxlabs.synchela.domain.format.Money
import ke.co.scxlabs.synchela.domain.model.Session
import ke.co.scxlabs.synchela.ui.components.Avatar
import ke.co.scxlabs.synchela.ui.components.ButtonStyle
import ke.co.scxlabs.synchela.ui.components.Card
import ke.co.scxlabs.synchela.ui.components.ChipButton
import ke.co.scxlabs.synchela.ui.components.ChipTone
import ke.co.scxlabs.synchela.ui.components.Eyebrow
import ke.co.scxlabs.synchela.ui.components.Field
import ke.co.scxlabs.synchela.ui.components.FormError
import ke.co.scxlabs.synchela.ui.components.Glyph
import ke.co.scxlabs.synchela.ui.components.HubLabel
import ke.co.scxlabs.synchela.ui.components.HubMenu
import ke.co.scxlabs.synchela.ui.components.HubRow
import ke.co.scxlabs.synchela.ui.components.HubSwitch
import ke.co.scxlabs.synchela.ui.components.LocalToast
import ke.co.scxlabs.synchela.ui.components.PillButton
import ke.co.scxlabs.synchela.ui.components.ProBadge
import ke.co.scxlabs.synchela.ui.components.RowDivider
import ke.co.scxlabs.synchela.ui.components.Sheet
import ke.co.scxlabs.synchela.ui.components.StatusChip
import ke.co.scxlabs.synchela.ui.components.TextInput
import ke.co.scxlabs.synchela.ui.components.pressable
import ke.co.scxlabs.synchela.ui.components.screenPadding
import ke.co.scxlabs.synchela.ui.theme.Synchela

/**
 * The Account hub, laid out as the web's js/views/account.js: the profile card, Plan & Billing,
 * Account & Preferences (currency, hide balances, dark appearance), and Security & Account.
 * Paying happens on the web only, so the plan row opens the web plans page.
 */
@Composable
fun AccountScreen(viewModel: AccountViewModel, onSeePlans: () -> Unit) {
    val state by viewModel.state.collectAsState()
    RefreshOnPull(false, viewModel::refresh)
    val session by viewModel.session.collectAsState()
    val plan by viewModel.plan.collectAsState()
    val mode by viewModel.themeMode.collectAsState()
    val hidden by viewModel.hideBalances.collectAsState()
    val colors = Synchela.colors
    val toast = LocalToast.current
    val me = session ?: return
    var verifying by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    if (verifying) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { verifying = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            ke.co.scxlabs.synchela.ui.screens.auth.VerifyEmailPage(me.email, codeAlreadySent = false, onVerified = { verifying = false }, onLater = { verifying = false })
        }
    }
    val name = me.displayName?.takeIf { it.isNotBlank() } ?: me.email.substringBefore('@')
    val systemDark = isSystemInDarkTheme()
    val dark = when (mode) { ThemeMode.SYSTEM -> systemDark; ThemeMode.DARK -> true; ThemeMode.LIGHT -> false }

    LaunchedEffect(state.message) {
        state.message?.let {
            toast(it)
            viewModel.messageShown()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenPadding(),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s5),
    ) {
        item { Profile(me, name, busy = state.busy, onEdit = { viewModel.open(AccountSheet.NAME) }, onRemovePhoto = viewModel::removePhoto) }

        item {
            Column {
                HubLabel("Plan & Billing")
                HubMenu {
                    HubRow(
                        title = planSummary(plan),
                        meta = if (plan?.status == "active") "Thank you for supporting SyncHela" else "What's in Pro",
                        leading = {
                            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                if (plan?.plan == "pro") ProBadge() else StatusChip("FREE")
                            }
                        },
                        onClick = onSeePlans,
                    )
                    if (plan != null && plan?.plan != "pro") {
                        UsageRow("Statement imports this month", plan?.limits?.statements)
                        UsageRow("Auto-categorisation rules", plan?.limits?.rules)
                        UsageRow("Budgeted categories", plan?.limits?.budgets)
                    }
                }
            }
        }

        item {
            Column {
                HubLabel("Account & Preferences")
                HubMenu {
                    HubRow("Primary Currency", "Kenyan Shilling (KES)", glyph = "wallet", trailing = { StatusChip("KES") })
                    HubRow(
                        "Hide Balances on Home", "Mask net worth and wallet totals in public", glyph = "eye-off",
                        onClick = { viewModel.setHideBalances(!hidden) },
                        trailing = { HubSwitch(hidden, viewModel::setHideBalances) },
                    )
                    HubRow(
                        "Dark Appearance",
                        if (mode == ThemeMode.SYSTEM) "Following your phone's setting" else "Switch between light and dark mode",
                        glyph = "settings",
                        onClick = { viewModel.setDark(!dark) },
                        trailing = { HubSwitch(dark, viewModel::setDark) },
                    )
                    if (mode != ThemeMode.SYSTEM) {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 64.dp, end = Synchela.space.s3, bottom = Synchela.space.s2),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Eyebrow("Set by you on this phone", Modifier.weight(1f))
                            ChipButton("Use phone setting", viewModel::followPhone)
                        }
                    }
                }
            }
        }

        item {
            Column {
                HubLabel("Security & Account")
                HubMenu {
                    if (!me.emailVerified) {
                        HubRow(
                            "Verify your email", "We'll send a 6-digit code to ${me.email}", glyph = "mail",
                            onClick = { verifying = true },
                            trailing = { StatusChip("UNVERIFIED") },
                        )
                    }
                    HubRow("Change Password", "Update your SyncHela login password", glyph = "lock", onClick = { viewModel.open(AccountSheet.PASSWORD) })
                    LockSettings()
                    HubRow("Sign Out", "End your current session on this device", glyph = "logout", onClick = { viewModel.open(AccountSheet.SIGN_OUT) }, trailing = null)
                    RowDivider(Modifier.padding(horizontal = Synchela.space.s2))
                    HubRow("Delete Account", "Permanently erase your profile and financial data", glyph = "trash", danger = true, onClick = { viewModel.open(AccountSheet.DELETE) })
                }
            }
        }
    }

    when (state.sheet) {
        AccountSheet.NAME -> NameSheet(name, state.busy, state.sheetError, viewModel::saveName) { viewModel.open(null) }
        AccountSheet.PASSWORD -> PasswordSheet(state.busy, state.sheetError, viewModel::changePassword) { viewModel.open(null) }
        AccountSheet.DELETE -> DeleteSheet(me, state.busy, state.sheetError, viewModel::deleteAccount) { viewModel.open(null) }
        AccountSheet.SIGN_OUT -> Sheet("Sign out?", { viewModel.open(null) }) {
            Text(
                "This removes your data from this phone. It stays safe on your account; sign in again to bring it back.",
                color = colors.ink2, fontSize = Synchela.fontSizes.sm,
            )
            PillButton(if (state.busy) "Signing out…" else "Sign out", viewModel::signOut, Modifier.fillMaxWidth(), enabled = !state.busy)
            PillButton("Cancel", { viewModel.open(null) }, Modifier.fillMaxWidth(), style = ButtonStyle.SOFT)
        }
        null -> Unit
    }
}

/** .hub-profile: photo, name and email, Edit, and the photo actions. */
@Composable
private fun Profile(me: Session, name: String, busy: Boolean, onEdit: () -> Unit, onRemovePhoto: () -> Unit) {
    val colors = Synchela.colors
    val toast = LocalToast.current
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(Synchela.space.s5)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
            Box {
                Avatar(name, me.avatarUrl, 60.dp)
                Box(
                    Modifier.align(Alignment.BottomEnd).size(24.dp).background(colors.ink, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Glyph("camera", colors.onInk, size = 14.dp) }
            }
            Column(Modifier.weight(1f)) {
                Text(name, color = colors.ink, fontSize = Synchela.fontSizes.lg, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(me.email, color = colors.ink2, fontSize = Synchela.fontSizes.sm, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            ChipButton("Edit", onEdit)
        }
        Spacer(Modifier.height(Synchela.space.s3))
        RowDivider()
        Spacer(Modifier.height(Synchela.space.s3))
        Row(horizontalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
            ChipButton("Change photo", { toast("Choosing a photo on the phone arrives in a later update. You can change it on the web.") })
            if (me.avatarUrl != null) {
                Text(
                    "Remove photo",
                    color = colors.negInk, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(colors.negWash, RoundedCornerShape(Synchela.shapes.pill))
                        .pressable(enabled = !busy, onClick = onRemovePhoto)
                        .padding(horizontal = Synchela.space.s4, vertical = 9.dp),
                )
            }
        }
    }
}

@Composable
private fun UsageRow(label: String, usage: UsageLimitDto?) {
    if (usage == null || usage.unlimited || usage.limit == null) return
    HubRow(
        label, "${usage.used} of ${usage.limit} on Free",
        trailing = { StatusChip("${usage.used}/${usage.limit}", if (usage.atLimit) ChipTone.NEG else ChipTone.FLAT) },
    )
}

private val PLAN_NAMES = mapOf("weekly" to "Weekly", "yearly" to "Yearly", "lifetime" to "Forever")
private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/** The web's planSummaryLine. */
private fun planSummary(plan: PlanDto?): String = when {
    plan == null -> "Your plan"
    plan.status == "trialing" -> (plan.trialDaysLeft ?: 0).let { "Pro trial · $it day${if (it == 1) "" else "s"} left" }
    plan.status == "active" && plan.interval == "lifetime" -> "Pro · Forever"
    plan.status == "active" -> buildString {
        append("Pro · ${PLAN_NAMES[plan.interval] ?: ""}")
        plan.expiresAt?.take(10)?.split("-")?.takeIf { it.size == 3 }?.let { (y, m, d) ->
            append(" · until ${d.toInt()} ${MONTHS[m.toInt() - 1]} $y")
        }
    }
    else -> "Free plan"
}

@Composable
private fun NameSheet(current: String, busy: Boolean, error: String?, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(current) }
    Sheet("Edit Display Name", onDismiss) {
        Field("Display name") { TextInput(name, { name = it.take(60) }, "e.g. Brian Kennedy") }
        FormError(error)
        PillButton(if (busy) "Saving…" else "Save Name", { onSave(name) }, Modifier.fillMaxWidth(), enabled = !busy && name.isNotBlank())
    }
}

@Composable
private fun PasswordSheet(busy: Boolean, error: String?, onSave: (String, String) -> Unit, onDismiss: () -> Unit) {
    var current by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    Sheet("Change Password", onDismiss) {
        FormError(error)
        Field("Current password") { TextInput(current, { current = it }, "", password = true) }
        Field("New password") {
            TextInput(new, { new = it }, "", password = true)
            Eyebrow("At least 12 characters.")
        }
        PillButton(if (busy) "Updating…" else "Update Password", { onSave(current, new) }, Modifier.fillMaxWidth(), enabled = !busy && current.isNotEmpty() && new.isNotEmpty())
    }
}

@Composable
private fun DeleteSheet(me: Session, busy: Boolean, error: String?, onDelete: (String, String, String) -> Unit, onDismiss: () -> Unit) {
    val colors = Synchela.colors
    var confirm by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    Sheet("Delete Account", onDismiss) {
        FormError(error)
        Text(
            "This permanently erases your profile, wallets, transactions, budgets and imports. It cannot be undone.",
            color = colors.ink2, fontSize = Synchela.fontSizes.sm,
        )
        Field("Type DELETE to confirm") { TextInput(confirm, { confirm = it }, "DELETE") }
        Field("Type your email address") { TextInput(email, { email = it }, me.email, keyboardType = KeyboardType.Email) }
        if (me.hasPassword) Field("Current password") { TextInput(password, { password = it }, "", password = true) }
        PillButton(
            if (busy) "Deleting…" else "Delete my account",
            { onDelete(confirm, email, password) },
            Modifier.fillMaxWidth(),
            style = ButtonStyle.DANGER,
            enabled = !busy && confirm.trim() == "DELETE",
        )
    }
}
