package ke.co.scxlabs.synchela.ui.screens.categories

import ke.co.scxlabs.synchela.ui.components.RefreshOnPull
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import ke.co.scxlabs.synchela.ui.components.TextInput
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import ke.co.scxlabs.synchela.ui.components.ButtonStyle
import ke.co.scxlabs.synchela.ui.components.Card
import ke.co.scxlabs.synchela.ui.components.ChipButton
import ke.co.scxlabs.synchela.ui.components.Eyebrow
import ke.co.scxlabs.synchela.ui.components.PillButton
import ke.co.scxlabs.synchela.ui.components.pressable
import ke.co.scxlabs.synchela.ui.components.screenPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.data.remote.LedgerAccountDto
import ke.co.scxlabs.synchela.domain.format.resolveCategoryBadge
import ke.co.scxlabs.synchela.ui.components.Glyph
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.theme.Synchela
import ke.co.scxlabs.synchela.ui.theme.toneColors

private const val VISIBLE = 6

/**
 * Categories, following the web's js/views/categories.js: expense and income groups, six shown
 * until "See all", "+ Add" per group, and "Auto-categorise past" to re-run the rules over old
 * uncategorised entries. Tapping a category opens its page.
 */
@Composable
fun CategoriesScreen(
    viewModel: CategoriesViewModel,
    onOpenCategory: (id: String, name: String) -> Unit,
) {
    val state by viewModel.state.collectAsState()
    RefreshOnPull(state.refreshing, viewModel::refresh)
    val colors = Synchela.colors
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = screenPadding(),
            verticalArrangement = Arrangement.spacedBy(Synchela.space.s4),
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = Synchela.space.s2),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Eyebrow("Tap a category to view entries")
                    ChipButton(
                        text = if (state.busy && state.adding == null) "Working…" else "Auto-categorize past",
                        onClick = viewModel::autoCategorisePast,
                        enabled = !state.busy,
                    )
                }
            }
            state.error?.let { message ->
                item {
                    Notice(
                        message = message,
                        tone = if (state.offline) NoticeTone.WARN else NoticeTone.ERROR,
                        actionLabel = "Retry",
                        onAction = viewModel::refresh,
                    )
                }
            }
            if (!state.loaded) {
                item { Text("Loading categories…", color = colors.ink2, fontSize = Synchela.fontSizes.sm) }
                return@LazyColumn
            }
            item { Group("Expense", state.expense, "No expense categories yet.", { viewModel.startAdding("expense") }, onOpenCategory) }
            item { Group("Income", state.income, "No income categories yet.", { viewModel.startAdding("income") }, onOpenCategory) }
            if (state.expense.isEmpty() && state.income.isEmpty()) {
                item {
                    Notice(message = "Organize your money. Tap + Add on Expense or Income above to create your first category.", tone = NoticeTone.INFO)
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp))
    }

    state.adding?.let { kind ->
        NameDialog(
            title = if (kind == "expense") "New expense category" else "New income category",
            initial = "",
            confirm = "Create category",
            placeholder = if (kind == "income") "e.g. Client & Freelance, Salary, Chama Payouts" else "e.g. Groceries, Transport, Rent & Bills",
            busy = state.busy,
            error = state.dialogError,
            onConfirm = viewModel::add,
            onDismiss = { viewModel.startAdding(null) },
        )
    }
}

@Composable
private fun Group(
    title: String,
    items: List<LedgerAccountDto>,
    empty: String,
    onAdd: () -> Unit,
    onOpen: (String, String) -> Unit,
) {
    val colors = Synchela.colors
    var expanded by rememberSaveable(title) { mutableStateOf(false) }
    val shown = if (expanded) items else items.take(VISIBLE)

    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Eyebrow("${items.size}", Modifier.weight(1f))
            ChipButton("+ Add", onAdd)
        }
        Spacer(Modifier.height(Synchela.space.s4))
        if (items.isEmpty()) {
            Eyebrow(empty)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                shown.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { cat ->
                            CategoryGridTile(cat.name, cat.kind, "View entries", Modifier.weight(1f)) { onOpen(cat.id, cat.name) }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        if (items.size > VISIBLE) {
            Spacer(Modifier.height(Synchela.space.s4))
            PillButton(
                text = if (expanded) "Show less" else "See all (${items.size})",
                onClick = { expanded = !expanded },
                style = ButtonStyle.SOFT,
                height = 38.dp,
                fontSize = Synchela.fontSizes.xs,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * The web's .cat-tile: badge, name over a muted line, and a chevron, on the mint surface. On a
 * phone the two columns are narrow, so the chevron goes and the padding tightens to give the
 * name room.
 */
@Composable
fun CategoryGridTile(name: String, kind: String, meta: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = Synchela.colors
    val shape = RoundedCornerShape(16.dp)
    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .background(colors.surface2)
            .border(1.dp, colors.line, shape)
            .pressable(onClick = onClick),
    ) {
        val roomy = maxWidth >= 180.dp
        Row(
            modifier = Modifier.padding(if (roomy) 12.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (roomy) 10.dp else 8.dp),
        ) {
            CategoryTile(name, kind)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(name, color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(meta, color = colors.ink2, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (roomy) Glyph("chevron-right", colors.ink2.copy(alpha = 0.65f), size = 16.dp)
        }
    }
}

/** The coloured glyph tile the web draws beside a category. */
@Composable
fun CategoryTile(name: String, kind: String) {
    val badge = resolveCategoryBadge(name, kind)
    val tone = toneColors(badge.tone)
    Box(
        Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(tone.fill),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(name = badge.glyph, tint = tone.ink)
    }
}

/** The web's sheet for naming a category: title and Close, a labelled field, one primary button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NameDialog(
    title: String,
    initial: String,
    confirm: String,
    busy: Boolean,
    error: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    placeholder: String = "e.g. Groceries, Transport, Rent & Bills",
) {
    val colors = Synchela.colors
    var name by remember(initial) { mutableStateOf(initial) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = Synchela.shapes.card, topEnd = Synchela.shapes.card),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = Synchela.space.s5).padding(bottom = Synchela.space.s6).imePadding(),
            verticalArrangement = Arrangement.spacedBy(Synchela.space.s4),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = colors.ink, fontSize = Synchela.fontSizes.lg, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                ChipButton("Close", onDismiss)
            }
            if (error != null) Text(error, color = colors.negInk, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold)
            Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
                Text("Category name", color = colors.ink2, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold)
                TextInput(value = name, onValueChange = { name = it.take(40) }, placeholder = placeholder)
            }
            PillButton(
                text = if (busy) "Saving…" else confirm,
                onClick = { onConfirm(name) },
                enabled = !busy && name.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
