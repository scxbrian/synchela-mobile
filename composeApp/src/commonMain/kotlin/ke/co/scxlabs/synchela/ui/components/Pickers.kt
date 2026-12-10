package ke.co.scxlabs.synchela.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.domain.format.Dates
import ke.co.scxlabs.synchela.ui.theme.Synchela
import kotlinx.datetime.LocalDate
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.minus

/** The web's <select class="input">: looks like a text input, opens a menu of [options]. */
@Composable
fun <T> ChoiceField(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Choose",
) {
    val colors = Synchela.colors
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Box(modifier) {
        Row(
            Modifier.fillMaxWidth().height(50.dp).clip(shape).background(colors.surface2).border(1.dp, colors.line, shape)
                .pressable { open = true }
                .padding(start = Synchela.space.s4, end = Synchela.space.s3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val label = options.firstOrNull { it.first == selected }?.second
            Text(
                label ?: placeholder, color = if (label == null) colors.ink3 else colors.ink, fontSize = Synchela.fontSizes.base,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            Glyph("chevron-down", colors.ink3, size = 16.dp)
        }
        DropdownMenu(open, { open = false }, Modifier.heightIn(max = 360.dp).background(colors.surface)) {
            options.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label, color = if (value == selected) colors.accent else colors.ink, fontWeight = if (value == selected) FontWeight.Bold else FontWeight.Medium) },
                    onClick = {
                        open = false
                        onSelect(value)
                    },
                )
            }
        }
    }
}

/** Today / Yesterday chips and a calendar for anything older. Future dates can't be picked. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(dayIso: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = Synchela.colors
    val today = Nairobi.today()
    val yesterday = today.minus(DatePeriod(days = 1))
    var calendar by remember { mutableStateOf(false) }
    Row(modifier, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Synchela.space.s2), verticalAlignment = Alignment.CenterVertically) {
        DayChip("Today", dayIso == today.toString()) { onChange(today.toString()) }
        DayChip("Yesterday", dayIso == yesterday.toString()) { onChange(yesterday.toString()) }
        val other = dayIso != today.toString() && dayIso != yesterday.toString()
        DayChip(if (other) runCatching { Dates.formatDay(dayIso) }.getOrDefault(dayIso) else "Pick date", other) { calendar = true }
    }
    if (calendar) {
        val todayMillis = today.toEpochDays() * 86_400_000L
        val state = rememberDatePickerState(
            initialSelectedDateMillis = runCatching { LocalDate.parse(dayIso).toEpochDays() * 86_400_000L }.getOrNull(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMillis
            },
        )
        DatePickerDialog(
            onDismissRequest = { calendar = false },
            confirmButton = {
                TextButton({
                    state.selectedDateMillis?.let { onChange(LocalDate.fromEpochDays((it / 86_400_000L).toInt()).toString()) }
                    calendar = false
                }) { Text("Use date", color = colors.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton({ calendar = false }) { Text("Cancel", color = colors.ink2) } },
            colors = DatePickerDefaults.colors(containerColor = colors.surface),
        ) {
            DatePicker(
                state, showModeToggle = false,
                colors = DatePickerDefaults.colors(
                    containerColor = colors.surface,
                    selectedDayContainerColor = colors.accent,
                    todayDateBorderColor = colors.accent,
                    todayContentColor = colors.accent,
                ),
            )
        }
    }
}

@Composable
private fun DayChip(text: String, active: Boolean, onClick: () -> Unit) {
    val colors = Synchela.colors
    Text(
        text,
        color = if (active) colors.onInk else colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold,
        modifier = Modifier.clip(RoundedCornerShape(Synchela.shapes.pill))
            .background(if (active) colors.ink else colors.surface2)
            .pressable(onClick = onClick)
            .padding(horizontal = Synchela.space.s4, vertical = 9.dp),
    )
}
