package ke.co.scxlabs.synchela.ui.screens.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import ke.co.scxlabs.synchela.ui.components.SectionCard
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
            contentPadding = ke.co.scxlabs.synchela.ui.components.screenPadding(),
            verticalArrangement = Arrangement.spacedBy(Synchela.space.s4),
        ) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Categories", color = colors.ink, fontSize = Synchela.fontSizes.xl, fontWeight = FontWeight.Bold)
                    TextButton(onClick = viewModel::autoCategorisePast, enabled = !state.busy) { Text("Auto-categorise past") }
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
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    state.adding?.let { kind ->
        NameDialog(
            title = if (kind == "expense") "New expense category" else "New income category",
            initial = "",
            confirm = "Add",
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

    SectionCard(
        title = "$title · ${items.size}",
        trailing = { TextButton(onClick = onAdd) { Text("+ Add") } },
    ) {
        if (items.isEmpty()) Text(empty, color = colors.ink3, fontSize = Synchela.fontSizes.sm)
        shown.forEachIndexed { index, cat ->
            if (index > 0) HorizontalDivider(color = colors.line)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(cat.id, cat.name) }
                    .padding(vertical = Synchela.space.s3),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3),
            ) {
                CategoryTile(cat.name, cat.kind)
                Column(Modifier.weight(1f)) {
                    Text(cat.name, color = colors.ink, fontSize = Synchela.fontSizes.base)
                    Text("View entries", color = colors.ink3, fontSize = Synchela.fontSizes.xs)
                }
                Text("›", color = colors.ink3, fontSize = Synchela.fontSizes.lg)
            }
        }
        if (items.size > VISIBLE) {
            TextButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
                Text(if (expanded) "Show less" else "See all (${items.size})")
            }
        }
    }
}

/** The coloured glyph tile the web draws beside a category. */
@Composable
fun CategoryTile(name: String, kind: String) {
    val badge = resolveCategoryBadge(name, kind)
    val tone = toneColors(badge.tone)
    Box(
        Modifier.size(36.dp).clip(RoundedCornerShape(Synchela.shapes.tile)).background(tone.fill),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(name = badge.glyph, tint = tone.ink)
    }
}

@Composable
fun NameDialog(
    title: String,
    initial: String,
    confirm: String,
    busy: Boolean,
    error: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
                OutlinedTextField(value = name, onValueChange = { name = it.take(80) }, singleLine = true, label = { Text("Name") })
                if (error != null) Text(error, color = Synchela.colors.negInk, fontSize = Synchela.fontSizes.xs)
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(name) }, enabled = !busy && name.isNotBlank()) { Text(if (busy) "Saving…" else confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
