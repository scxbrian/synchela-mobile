package ke.co.scxlabs.synchela.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.runtime.LaunchedEffect
import ke.co.scxlabs.synchela.core.network.Connection
import kotlinx.coroutines.delay
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.domain.period.PeriodMath
import ke.co.scxlabs.synchela.domain.period.PeriodStore
import ke.co.scxlabs.synchela.ui.icons.SynchelaLogo
import ke.co.scxlabs.synchela.ui.navigation.Route
import ke.co.scxlabs.synchela.ui.theme.Synchela

/** A short message at the bottom of the screen, like the web's toast. Provided by the shell. */
val LocalToast = compositionLocalOf<(String) -> Unit> { {} }

/** What the header's status dot says. */

/**
 * The header: the logo on the left (with the name on Home), the screen title in the middle
 * elsewhere, and the sync dot and Settings on the right. The person's photo lives at the end
 * of the bottom bar.
 */
@Composable
fun TopBar(
    title: String,
    home: Boolean,
    connection: Connection,
    pending: Int,
    onCheckConnection: () -> Unit,
    onSettings: () -> Unit,
    onLogo: () -> Unit,
    settingsActive: Boolean = false,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = Synchela.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Synchela.space.s4, end = Synchela.space.s4, top = Synchela.space.s4, bottom = Synchela.space.s2),
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(38.dp)
                    .surface(CircleShape, depth = Depth.TILE)
                    .pressable(onClick = onBack)
                    .semantics { contentDescription = "Back" },
                contentAlignment = Alignment.Center,
            ) { Glyph("chevron-left", colors.ink, size = 20.dp) }
        } else Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .clip(RoundedCornerShape(Synchela.shapes.pill))
                .clickable(onClick = onLogo)
                .semantics { contentDescription = "SyncHela, go Home" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.size(38.dp).surface(CircleShape, depth = Depth.TILE), contentAlignment = Alignment.Center) {
                Image(rememberVectorPainter(SynchelaLogo.mark), contentDescription = null, modifier = Modifier.size(22.dp))
            }
            if (home) {
                Text("SyncHela", color = colors.ink, fontSize = Synchela.fontSizes.lg, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
        }

        if (!home) {
            Text(
                text = title,
                color = colors.ink,
                fontSize = Synchela.fontSizes.lg,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.align(Alignment.Center),
                maxLines = 1,
            )
        }

        // Right: sync dot, then Settings.
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ConnectionPill(connection, pending, onCheckConnection)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .surface(CircleShape, fill = if (settingsActive) colors.surface2 else colors.surface, depth = Depth.TILE)
                    .pressable(onClick = onSettings)
                    .semantics { contentDescription = "Settings" },
                contentAlignment = Alignment.Center,
            ) {
                Glyph("settings", if (settingsActive) colors.accent else colors.ink, size = 20.dp)
            }
        }
    }
}

/**
 * The web's #conn-status: a dot that opens to say "Connected" (or "Offline", "Checking…") and
 * folds back to the dot 2.5 s later. Tapping opens it again and re-asks the server. Changes
 * still waiting to send turn it amber, since "Connected" alone would hide them.
 */
@Composable
private fun ConnectionPill(connection: Connection, pending: Int, onCheck: () -> Unit) {
    val colors = Synchela.colors
    val label = when {
        connection == Connection.CHECKING -> "Checking…"
        connection == Connection.OFFLINE -> "Offline"
        pending > 0 -> "$pending to send"
        else -> "Connected"
    }
    val dot = when {
        connection == Connection.CHECKING -> colors.ink3
        connection == Connection.OFFLINE -> colors.negInk
        pending > 0 -> colors.warn
        else -> colors.pos
    }
    var open by remember { mutableStateOf(true) }
    var pokes by remember { mutableStateOf(0) }
    LaunchedEffect(label, pokes) {
        open = true
        if (connection != Connection.CHECKING) {
            delay(2500)
            open = false
        }
    }
    Row(
        modifier = Modifier
            .height(36.dp)
            .surface(RoundedCornerShape(Synchela.shapes.pill), depth = Depth.TILE)
            .pressable {
                pokes++
                onCheck()
            }
            .padding(horizontal = 13.5.dp)
            .semantics { contentDescription = "Server status: $label" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(dot))
        AnimatedVisibility(open, enter = expandHorizontally() + fadeIn(), exit = shrinkHorizontally() + fadeOut()) {
            Text(
                label, color = colors.ink, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.Bold, maxLines = 1,
                modifier = Modifier.padding(start = 7.dp),
            )
        }
    }
}

/**
 * The web's floating pill nav (layout.css .sidebar on phones). Inactive tabs are round icon
 * buttons on the mint surface; the active one widens to show its label in accent green.
 */
@Composable
fun FloatingNav(
    tabs: List<Pair<Route, String>>,
    current: Route,
    visible: Boolean,
    onSelect: (Route) -> Unit,
    modifier: Modifier = Modifier,
    displayName: String = "",
    avatarUrl: String? = null,
) {
    val colors = Synchela.colors
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Synchela.space.s3, vertical = Synchela.space.s3)
                .surface(RoundedCornerShape(Synchela.shapes.pill), depth = Depth.NAV)
                .padding(Synchela.space.s2),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { (tab, glyph) ->
                val active = tab == current
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .then(if (active && tab != Route.Account) Modifier else Modifier.width(48.dp))
                        .clip(RoundedCornerShape(Synchela.shapes.pill))
                        .background(if (active) colors.accent.copy(alpha = 0.16f) else colors.surface2)
                        .pressable { onSelect(tab) }
                        .padding(horizontal = if (active) Synchela.space.s4 else 0.dp)
                        .semantics { contentDescription = tab.title },
                    horizontalArrangement = Arrangement.spacedBy(Synchela.space.s2, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (tab == Route.Account) {
                        // The person's own photo (or initial) rather than an icon.
                        Avatar(
                            displayName, avatarUrl, 32.dp,
                            Modifier.then(if (active) Modifier.border(2.dp, colors.accent, CircleShape) else Modifier),
                        )
                    } else {
                        Glyph(glyph, if (active) colors.accent else colors.ink2, size = 22.dp)
                    }
                    if (active && tab != Route.Account) {
                        Text(tab.title, color = colors.accent, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** The web's "Month ▾" select: a small white pill that opens the zoom levels. */
@Composable
fun GranularityPill(store: PeriodStore, modifier: Modifier = Modifier) {
    val colors = Synchela.colors
    val period by store.period.collectAsState()
    var open by remember { mutableStateOf(false) }
    val label = PeriodMath.GRANULARITIES.firstOrNull { it.first == period.granularity }?.second ?: "Month"
    Box(modifier) {
        Row(
            modifier = Modifier
                .height(30.dp)
                .surface(RoundedCornerShape(Synchela.shapes.pill), depth = Depth.TILE)
                .clickable { open = true }
                .padding(start = 11.dp, end = 10.dp)
                .semantics { contentDescription = "Timeframe: $label" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(label, color = colors.ink, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.Bold)
            Text("▾", color = colors.ink2, fontSize = Synchela.fontSizes.xs)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            PeriodMath.GRANULARITIES.forEach { (value, text) ->
                DropdownMenuItem(
                    text = {
                        Text(text, fontWeight = if (value == period.granularity) FontWeight.ExtraBold else FontWeight.Medium)
                    },
                    onClick = {
                        store.setGranularity(value)
                        open = false
                    },
                )
            }
            DropdownMenuItem(
                text = { Text("Back to today", color = colors.accent, fontWeight = FontWeight.Bold) },
                onClick = {
                    store.resetToToday()
                    open = false
                },
            )
        }
    }
}

/** The web's .month-nav: ‹ December ›. Forward is disabled once it reaches today. */
@Composable
fun MonthStepper(store: PeriodStore, modifier: Modifier = Modifier) {
    val colors = Synchela.colors
    val period by store.period.collectAsState()
    val isAll = period.granularity == "all"
    val canForward = !isAll && store.canStepForward
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        StepButton("chevron-left", "Previous", enabled = !isAll) { store.step(-1) }
        Text(
            text = store.label(period),
            color = colors.ink,
            fontSize = Synchela.fontSizes.sm,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = Synchela.space.s2),
            maxLines = 1,
        )
        StepButton("chevron-right", "Next", enabled = canForward) { store.step(1) }
    }
}

@Composable
private fun StepButton(glyph: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = Synchela.colors
    Box(
        modifier = Modifier
            .size(width = 28.dp, height = 30.dp)
            .clip(RoundedCornerShape(Synchela.shapes.pill))
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Glyph(glyph, if (enabled) colors.ink2 else colors.ink3.copy(alpha = 0.4f), size = 18.dp)
    }
}

/** "Month ▾" on the left, "‹ December ›" on the right: the row Home and Budgets use. */
@Composable
fun PeriodRow(store: PeriodStore, modifier: Modifier = Modifier, leading: (@Composable () -> Unit)? = null) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (leading != null) leading() else GranularityPill(store)
        MonthStepper(store)
    }
}

/**
 * Padding for a screen's scrolling list: the web's 16 at the sides, and room at the bottom so
 * the last card clears the floating nav (layout.css .workspace).
 */
fun screenPadding(top: androidx.compose.ui.unit.Dp = 8.dp): androidx.compose.foundation.layout.PaddingValues =
    androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = top, bottom = 112.dp)
