package ke.co.scxlabs.synchela.ui.screens.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ke.co.scxlabs.synchela.data.remote.ImportJobDto
import ke.co.scxlabs.synchela.domain.format.Money
import ke.co.scxlabs.synchela.ui.components.ButtonStyle
import ke.co.scxlabs.synchela.ui.components.Glyph
import ke.co.scxlabs.synchela.ui.components.HubSwitch
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.components.PillButton
import ke.co.scxlabs.synchela.ui.components.TextInput
import ke.co.scxlabs.synchela.ui.components.pressable
import ke.co.scxlabs.synchela.ui.platform.rememberFilePicker
import ke.co.scxlabs.synchela.ui.theme.Synchela

/**
 * First-run setup in the welcome screen's style: mint wash, round back, Skip, a bar per step,
 * a picture made from the person's own answers, a big title and one green button.
 */
@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    firstName: String?,
    onFinished: () -> Unit,
    onExit: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsState()
    val job by viewModel.job.collectAsState()
    val colors = Synchela.colors

    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(0f to colors.accentWash, 0.5f to colors.bg, 1f to colors.bg))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding(),
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = Synchela.space.s5)) {
            ke.co.scxlabs.synchela.ui.platform.BackHandler(enabled = state.index > 0 || onExit != null) {
                if (!viewModel.back()) onExit?.invoke()
            }
            TopRow(
                showBack = state.index > 0 || onExit != null,
                showSkip = state.step.skippable(state),
                onBack = { if (!viewModel.back()) onExit?.invoke() },
                onSkip = { viewModel.skip(onFinished) },
            )
            StepBar(state.steps.size, state.index, Modifier.padding(top = Synchela.space.s2))

            AnimatedContent(
                targetState = state.index,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(340)) { it / 4 * dir } + fadeIn(tween(260))) togetherWith
                        (slideOutHorizontally(tween(300)) { -it / 4 * dir } + fadeOut(tween(200)))
                },
                modifier = Modifier.weight(1f),
                label = "onboarding-step",
            ) { index ->
                val step = state.steps[index]
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = Synchela.space.s5, bottom = Synchela.space.s4),
                    verticalArrangement = Arrangement.spacedBy(Synchela.space.s4),
                ) {
                    StepBody(step, state, job, firstName, viewModel)
                }
            }

            state.message?.let {
                LaunchedEffect(it) {
                    kotlinx.coroutines.delay(3500)
                    viewModel.messageShown()
                }
                Notice(it, tone = NoticeTone.INFO, modifier = Modifier.padding(bottom = Synchela.space.s2))
            }
            PillButton(
                if (state.busy) "One moment…" else state.step.cta(state, job),
                { viewModel.next(onFinished) },
                Modifier.fillMaxWidth().padding(bottom = Synchela.space.s4),
                enabled = !state.busy,
                height = 54.dp,
            )
        }
    }
}

@Composable
private fun TopRow(showBack: Boolean, showSkip: Boolean, onBack: () -> Unit, onSkip: () -> Unit) {
    val colors = Synchela.colors
    Row(Modifier.fillMaxWidth().padding(top = Synchela.space.s3), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp)) {
            if (showBack) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(colors.surface).border(1.dp, colors.line, CircleShape).pressable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Glyph("arrow-left", colors.ink, size = 18.dp) }
            }
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(colors.accent))
            Spacer(Modifier.width(6.dp))
            Text("SyncHela", color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.ExtraBold)
        }
        Box(Modifier.width(56.dp), contentAlignment = Alignment.CenterEnd) {
            if (showSkip) {
                Text(
                    "Skip", color = colors.ink2, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(CircleShape).pressable(onClick = onSkip).padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }
    }
}

private fun Step.skippable(s: OnboardingState): Boolean = when (this) {
    Step.WELCOME, Step.INSIGHT, Step.TRIAL, Step.DONE, Step.PRIVACY -> false
    else -> !s.busy
}

private fun Step.cta(s: OnboardingState, job: ImportJobDto?): String = when (this) {
    Step.WELCOME -> "Let's set up"
    Step.GOAL -> if (s.goal == null) "Choose one" else "Continue"
    Step.SOURCES -> if (s.picked.isEmpty() || s.walletsMade > 0) "Continue" else "Create ${s.picked.size} wallet${if (s.picked.size == 1) "" else "s"}"
    Step.HISTORY -> if (job?.status == "processing") "Continue while it imports" else "Continue"
    Step.BUDGET -> if (!s.budgetSaved && s.budgetCategory != null && s.budgetText.isNotEmpty()) "Save and continue" else "Continue"
    Step.TRIAL -> if (s.steps == INTRO_STEPS) "Create my account" else "Continue"
    Step.DONE -> "Go to Home"
    else -> "Continue"
}

@Composable
private fun StepBody(step: Step, s: OnboardingState, job: ImportJobDto?, firstName: String?, vm: OnboardingViewModel) {
    when (step) {
        Step.WELCOME -> Welcome(firstName)
        Step.GOAL -> GoalStep(s, vm)
        Step.SOURCES -> SourcesStep(s, vm)
        Step.SALARY -> SalaryStep(s, vm, intro = s.steps == INTRO_STEPS)
        Step.PRIVACY -> PrivacyStep(s, vm)
        Step.TRIAL -> TrialStep(s)
        Step.HISTORY -> HistoryStep(s, job, vm)
        Step.INSIGHT -> InsightStep(s)
        Step.BUDGET -> BudgetStep(s, vm)
        Step.DONE -> DoneStep(s, job, firstName)
    }
}

private fun kes(minor: Long) = Money.format(minor, cents = false)

// ---- steps ---------------------------------------------------------------------------------

@Composable
private fun Welcome(firstName: String?) {
    Stage {
        Column {
            StageRow("check", "Your goal", "What SyncHela puts first", 120) { Pill("1 tap") }
            StageRow("wallet", "Your wallets", "M-Pesa, banks, MMFs, cash", 240) { Pill("Pick") }
            StageRow("file", "Your history", "Statement PDF or SMS", 360) { Pill("Optional") }
            StageRow("briefcase", "Salary & budget", "Take-home pay, first limit", 480) { Pill("Optional") }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
        Kicker(if (firstName.isNullOrBlank()) "Karibu" else "Karibu, $firstName")
        Title("Let's make SyncHela yours.")
        Sub("A few quick choices, about two minutes. You can skip anything and change it later.")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalStep(s: OnboardingState, vm: OnboardingViewModel) {
    val colors = Synchela.colors
    Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
        Kicker("Your goal")
        Title("What do you want SyncHela to do for you?")
        Sub("We'll put that first. You get everything either way.")
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GOALS.forEach { g -> ChoiceCard(g.glyph, g.title, g.desc, s.goal == g.id) { vm.pickGoal(g.id) } }
    }
    if (!s.heardSaved) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("How did you hear about SyncHela? · optional", color = colors.ink3, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HEARD_FROM.forEach { h -> ToggleChip(h.label, s.heardFrom == h.id, { vm.pickHeard(h.id) }) }
            }
            HEARD_FROM.firstOrNull { it.id == s.heardFrom }?.ask?.let { ask ->
                TextInput(s.heardDetail, vm::heardDetail, ask)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourcesStep(s: OnboardingState, vm: OnboardingViewModel) {
    val colors = Synchela.colors
    val dots = listOf(colors.accent, androidx.compose.ui.graphics.Color(0xFF4F6BD8), colors.warn)
    Stage {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Your wallets", color = colors.ink3, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Pill(if (s.picked.isEmpty()) "None yet" else "${s.picked.size} selected", colors.accent)
            }
            Spacer(Modifier.height(6.dp))
            val shown = SOURCES.filter { it.name in s.picked }.take(3)
            if (shown.isEmpty()) {
                Text("Tap the ones you use below.", color = colors.ink3, fontSize = Synchela.fontSizes.sm, modifier = Modifier.padding(vertical = 10.dp))
            }
            shown.forEachIndexed { i, src ->
                androidx.compose.runtime.key(src.name) { StageRow(src.glyph, src.name, src.group, tint = dots[i % dots.size]) }
            }
            if (s.picked.size > 3) Text("+ ${s.picked.size - 3} more", color = colors.ink3, fontSize = Synchela.fontSizes.xs, modifier = Modifier.padding(start = 50.dp))
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
        Kicker("Your money")
        Title("Where does your money live?")
        Sub("Tap every one you use. We'll create a wallet for each.")
    }
    listOf("Mobile money", "Banks", "Savings & MMFs", "Cash").forEach { group ->
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(group, color = colors.ink3, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SOURCES.filter { it.group == group }.forEach { src ->
                    ToggleChip(src.name, src.name in s.picked, { vm.toggleSource(src.name) }, glyph = src.glyph)
                }
            }
        }
    }
}

@Composable
private fun SalaryStep(s: OnboardingState, vm: OnboardingViewModel, intro: Boolean) {
    val colors = Synchela.colors
    val pay = s.payroll
    Stage {
        if (pay == null) {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PAYE", "SHIF", "NSSF", "Housing Levy").forEach { Pill(it, colors.accent) }
                }
                StageRow("briefcase", "Gross in, real take-home out", "Every statutory deduction, 2026 rates", 150)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Payline("Gross", kes(pay.grossMinor))
                Payline("PAYE", "−" + kes(pay.payeMinor))
                Payline("SHIF · NSSF · Housing Levy", "−" + kes(pay.shifMinor + pay.nssfMinor + pay.housingLevyMinor))
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Net pay a month", color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    Text(kes(pay.netPayMinor), color = colors.accent, fontSize = Synchela.fontSizes.lg, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
        Kicker("Salary · optional")
        Title("Know your real take-home pay.")
        Sub(
            if (intro) "Enter your monthly gross. As soon as your account is ready we'll work out PAYE, SHIF, NSSF and the Housing Levy for 2026."
            else "Enter your monthly gross. We'll work out PAYE, SHIF, NSSF and the Housing Levy for 2026.",
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        TextInput(s.grossText, vm::gross, "Monthly gross, e.g. 120000", Modifier.weight(1f), keyboardType = KeyboardType.Number)
        if (!intro) PillButton("Calculate", vm::calculateNow, style = ButtonStyle.SOFT, enabled = s.grossText.isNotEmpty() && !s.busy, height = 48.dp)
    }
}

@Composable
private fun Payline(label: String, value: String) {
    val colors = Synchela.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = colors.ink2, fontSize = Synchela.fontSizes.sm, modifier = Modifier.weight(1f))
        Text(value, color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PrivacyStep(s: OnboardingState, vm: OnboardingViewModel) {
    val colors = Synchela.colors
    Stage {
        Column {
            StageRow("shield", "We keep the transaction, not the message", "Parsed in memory · never stored", 100)
            StageRow("eye-off", "No ads, no data brokers", "Nothing is sold or shared", 220)
            StageRow("lock", "Lock it your way", "App PIN and fingerprint in Account", 340)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
        Kicker("Privacy")
        Title("Your money stays yours.")
        Sub("Statements and SMS are read in memory and thrown away. Nothing is sold or shared.")
    }
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Hide balances on Home", color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold)
                Text("Mask totals when people are around. Change it anytime in Account.", color = colors.ink2, fontSize = Synchela.fontSizes.xs)
            }
            HubSwitch(s.hideBalances, vm::setHidden)
        }
    }
}

@Composable
private fun TrialStep(s: OnboardingState) {
    val colors = Synchela.colors
    val started = s.steps != INTRO_STEPS
    Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
        Text(
            if (started) "PRO TRIAL" else "30 DAYS OF PRO",
            color = androidx.compose.ui.graphics.Color.White, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.clip(CircleShape).background(Brush.horizontalGradient(listOf(colors.accent, colors.heroEnd))).padding(horizontal = 12.dp, vertical = 6.dp),
        )
        Title(if (started) "Your ${s.trialDays ?: 30} days of Pro have started." else "Everything unlocked for 30 days.")
        Sub("No card and nothing to cancel. When the trial ends you keep every entry, wallet and budget.")
    }
    Stage {
        Column {
            Text("Unlocked during your trial", color = colors.ink3, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            TRIAL_FEATURES.forEachIndexed { i, (glyph, text) ->
                Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(colors.accentWash), contentAlignment = Alignment.Center) {
                        Glyph(glyph, colors.accent, size = 16.dp)
                    }
                    Text(text, color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Tick(true, size = 20.dp)
                }
            }
        }
    }
    Panel {
        Text("Always free", color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold)
        ALWAYS_FREE.forEach { line ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Glyph("check", colors.accent, size = 14.dp)
                Text(line, color = colors.ink2, fontSize = Synchela.fontSizes.sm)
            }
        }
    }
}

@Composable
private fun HistoryStep(s: OnboardingState, job: ImportJobDto?, vm: OnboardingViewModel) {
    val colors = Synchela.colors
    val pick = rememberFilePicker(listOf("application/pdf"), vm::pickStatement)
    Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
        Kicker("Your history")
        Title("Bring in what already happened.")
        Sub("Import a statement now, or later from Import. Either way, nothing you add twice gets counted twice.")
    }
    Panel {
        OptionHead("file", "Upload a statement PDF", "M-Pesa, Equity, Co-op, KCB or Etica. Password-protected PDFs work: enter your ID number or PIN.")
        when {
            job != null -> JobLine(job)
            else -> {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.surface2)
                        .border(1.5.dp, if (s.statement != null) colors.accent else colors.line, RoundedCornerShape(14.dp))
                        .pressable(onClick = pick).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Glyph(if (s.statement != null) "file" else "upload", if (s.statement != null) colors.accent else colors.ink2, size = 18.dp)
                    Text(
                        s.statement?.name ?: "Choose PDF statement",
                        color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                    )
                }
                if (s.statement != null) {
                    TextInput(s.statementPassword, vm::statementPassword, "PDF password, if it has one", password = true)
                    PillButton(if (s.uploading) "Uploading…" else "Import statement", vm::uploadStatement, Modifier.fillMaxWidth(), style = ButtonStyle.SOFT, enabled = !s.uploading)
                }
                s.statementError?.let { Notice(it, tone = NoticeTone.WARN) }
            }
        }
    }
    Panel {
        OptionHead("message", "Capture M-Pesa and bank SMS", "SyncHela will read money messages on this phone and keep only the transaction. Messages from people and one-time codes never leave the phone. Sending starts as soon as you allow it.")
        val capture = org.koin.compose.koinInject<ke.co.scxlabs.synchela.core.sms.SmsCapture>()
        if (!capture.supported) {
            Text("Not available on iPhone yet.", color = colors.ink3, fontSize = Synchela.fontSizes.xs)
        } else {
            var smsOn by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(capture.enabled) }
            val (_, askSms) = ke.co.scxlabs.synchela.core.sms.rememberSmsPermission { granted ->
                if (granted) { capture.enabled = true; smsOn = true }
            }
            if (smsOn) {
                Text(
                    "SMS capture is on",
                    color = colors.accent, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.clip(CircleShape).background(colors.accentWash).padding(horizontal = 10.dp, vertical = 5.dp),
                )
                // Straight on to the messages already here; it keeps sending while setup goes on.
                ke.co.scxlabs.synchela.ui.components.SmsHistoryChoice()
                ke.co.scxlabs.synchela.ui.components.SmsSendProgress()
            } else {
                PillButton(
                    "Turn on SMS capture",
                    { if (capture.hasPermission()) { capture.enabled = true; smsOn = true } else askSms() },
                    Modifier.fillMaxWidth(), style = ButtonStyle.SOFT,
                )
            }
        }
    }
    NotificationsPanel()
}

/** Budget alerts and "your messages are in": asked for here, while the reason is fresh. */
@Composable
private fun NotificationsPanel() {
    val colors = Synchela.colors
    val notifier = org.koin.compose.koinInject<ke.co.scxlabs.synchela.core.notify.Notifier>()
    if (!notifier.supported) return
    var on by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(notifier.allowed()) }
    var denied by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val (_, ask) = ke.co.scxlabs.synchela.core.notify.rememberNotificationPermission { granted ->
        on = granted && notifier.allowed()
        denied = !granted
    }
    Panel {
        OptionHead("gauge", "Turn on notifications", "Hear when a budget reaches 80% or goes over, and when your old messages are all in. Nothing else, and never ads.")
        if (on) {
            Text(
                "Notifications are on",
                color = colors.accent, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.clip(CircleShape).background(colors.accentWash).padding(horizontal = 10.dp, vertical = 5.dp),
            )
        } else {
            PillButton("Allow notifications", ask, Modifier.fillMaxWidth(), style = ButtonStyle.SOFT)
            if (denied) {
                Text(
                    "Android didn't allow it. You can turn them on later in the phone's Settings → Apps → SyncHela → Notifications.",
                    color = colors.ink3, fontSize = Synchela.fontSizes.xs,
                )
            }
        }
    }
}

@Composable
private fun OptionHead(glyph: String, title: String, desc: String) {
    val colors = Synchela.colors
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(colors.accentWash), contentAlignment = Alignment.Center) { Glyph(glyph, colors.accent, size = 20.dp) }
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold)
            Text(desc, color = colors.ink2, fontSize = Synchela.fontSizes.xs, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun JobLine(job: ImportJobDto) {
    val colors = Synchela.colors
    val text = when (job.status) {
        "done" -> "${job.result?.accountName ?: "Statement"}: ${job.result?.imported ?: 0} imported"
        "failed" -> job.error ?: "That statement couldn't be read."
        else -> job.stage ?: "Working…"
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text, color = if (job.status == "failed") colors.negInk else colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold)
        if (job.status == "processing") {
            Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(colors.track)) {
                Box(Modifier.fillMaxWidth(job.progress.coerceIn(5, 95) / 100f).height(6.dp).clip(CircleShape).background(colors.accent))
            }
        }
    }
}

@Composable
private fun InsightStep(s: OnboardingState) {
    val colors = Synchela.colors
    val f = s.found
    Stage {
        if (f == null || f.count == 0) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("M-Pesa SMS", "Bank PDF", "Manual").forEach { Pill(it, colors.accent) }
                }
                StageRow("chart", if (f == null) "Reading your ledger…" else "Waiting for data", "Fees, spending and top categories appear here")
            }
        } else {
            Column {
                if (f.fees > 0) StageRow("card", "Transaction & loan fees", "M-Pesa, bank & lending charges", 100, tint = colors.warn) { Pill(kes(f.fees), colors.warnInk) }
                StageRow("expense", "Total spent", "${f.count} transactions", 220) { Pill(kes(f.spent)) }
                f.topName?.let { StageRow("tag", it, "Your biggest category", 340) { Pill(kes(f.topMinor), colors.accent) } }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
        Kicker("What we found")
        Title(if ((f?.count ?: 0) > 0) "Here's your money, at a glance." else "You're ready for your first data.")
        Sub(
            when {
                f == null -> "Loading what we found…"
                f.count == 0 -> "Nothing yet, and that's fine. Home fills in as soon as a statement or your first entry arrives."
                f.fees > 0 -> "You've paid ${kes(f.fees)} in fees. Most people never see that number."
                else -> "This is what Home will keep up to date for you."
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BudgetStep(s: OnboardingState, vm: OnboardingViewModel) {
    val colors = Synchela.colors
    val chosen = s.budgetChoices.firstOrNull { it.id == s.budgetCategory }
    val limit = s.budgetText.toLongOrNull()?.times(100)
    Stage {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(chosen?.name ?: "Your first budget", color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Pill(if (s.budgetSaved) "Set ✓" else limit?.let { kes(it) } ?: "No limit", if (s.budgetSaved) colors.accent else null)
            }
            val spent = chosen?.spentMinor ?: 0
            val fraction = if (limit != null && limit > 0) (spent.toFloat() / limit).coerceIn(0f, 1f) else 0f
            Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(colors.track)) {
                Box(Modifier.fillMaxWidth(fraction).height(10.dp).clip(CircleShape).background(if (fraction >= 1f) colors.neg else if (fraction >= 0.8f) colors.warn else colors.accent))
            }
            Text(
                if (spent > 0) "${kes(spent)} spent so far this month" else "You'll see it fill up on Budgets",
                color = colors.ink3, fontSize = Synchela.fontSizes.xs,
            )
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
        Kicker("First budget · optional")
        Title(chosen?.let { "Set a monthly limit for ${it.name}." } ?: "Set your first monthly limit.")
        Sub("One budget is enough to start. You'll see it fill up on Budgets.")
    }
    if (s.budgetChoices.isNotEmpty() && !s.budgetSaved) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            s.budgetChoices.take(8).forEach { c -> ToggleChip(c.name, c.id == s.budgetCategory, { vm.pickBudgetCategory(c.id) }) }
        }
        TextInput(s.budgetText, vm::budgetLimit, "Monthly limit in KES, e.g. 15000", keyboardType = KeyboardType.Number)
    }
}

@Composable
private fun DoneStep(s: OnboardingState, job: ImportJobDto?, firstName: String?) {
    val colors = Synchela.colors
    val goal = GOALS.firstOrNull { it.id == s.goal }
    val items = listOf(
        (goal != null) to (goal?.let { "Goal: ${it.title}" } ?: "Goal: choose it anytime in Account"),
        (s.walletsMade > 0) to (if (s.walletsMade > 0) "${s.walletsMade} wallet${if (s.walletsMade == 1) "" else "s"} ready" else "Wallets: add them from Home"),
        (job != null && job.status != "failed") to when (job?.status) {
            "processing" -> "Statement importing in the background"
            "done" -> "Statement imported"
            else -> "Statement: import one from Import"
        },
        (s.payroll != null) to (s.payroll?.let { "Net pay ${kes(it.netPayMinor)} a month" } ?: "Salary: add it on Budgets"),
        s.budgetSaved to (if (s.budgetSaved) "First budget set" else "Budget: set one on Budgets"),
    )
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
        Spacer(Modifier.height(Synchela.space.s4))
        DoneBadge()
        Kicker("All set")
        Text(
            if (firstName.isNullOrBlank()) "You're ready." else "You're ready, $firstName.",
            color = colors.ink, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
        )
        Sub("Here's what's set up. Anything left you can do later.")
    }
    Panel {
        items.forEach { (ok, text) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tick(ok, size = 22.dp)
                Text(text, color = if (ok) colors.ink else colors.ink3, fontSize = Synchela.fontSizes.sm, fontWeight = if (ok) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}
