package ke.co.scxlabs.synchela.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import ke.co.scxlabs.synchela.domain.format.Tone

/** The circular category badges, from css/components.css. A fill and an ink per tone. */
data class ToneColors(val fill: Color, val ink: Color)

private val LIGHT = mapOf(
    Tone.OLIVE to ToneColors(Color(0xFFEEF4D4), Color(0xFF4C5C16)),
    Tone.GREEN to ToneColors(Color(0xFFDCF3DE), Color(0xFF1B5E20)),
    Tone.EMERALD to ToneColors(Color(0xFFD8F2E0), Color(0xFF165B2B)),
    Tone.AMBER to ToneColors(Color(0xFFF9F2CF), Color(0xFF6D5E0E)),
    Tone.TEAL to ToneColors(Color(0xFFD9F3E8), Color(0xFF155C3E)),
    Tone.BROWN to ToneColors(Color(0xFFF8EAD8), Color(0xFF754612)),
    Tone.CORAL to ToneColors(Color(0xFFFAE2DF), Color(0xFF822C24)),
    Tone.CYAN to ToneColors(Color(0xFFD9F0F5), Color(0xFF135867)),
    Tone.PURPLE to ToneColors(Color(0xFFEBE4F9), Color(0xFF4C317D)),
)

private val DARK = mapOf(
    Tone.OLIVE to ToneColors(Color(0xFF3F4A19), Color(0xFFD8EF7A)),
    Tone.GREEN to ToneColors(Color(0xFF1E4620), Color(0xFF9BE79D)),
    Tone.EMERALD to ToneColors(Color(0xFF1A4326), Color(0xFF8BE3A1)),
    Tone.AMBER to ToneColors(Color(0xFF4A4314), Color(0xFFF2DE6D)),
    Tone.TEAL to ToneColors(Color(0xFF1B4332), Color(0xFF8CE4B8)),
    Tone.BROWN to ToneColors(Color(0xFF4F3212), Color(0xFFF3BD79)),
    Tone.CORAL to ToneColors(Color(0xFF542824), Color(0xFFF4A49C)),
    Tone.CYAN to ToneColors(Color(0xFF16444E), Color(0xFF8AD8EA)),
    Tone.PURPLE to ToneColors(Color(0xFF3E2D5C), Color(0xFFCBB6F7)),
)

@Composable
fun toneColors(tone: Tone): ToneColors {
    val table = if (Synchela.colors.isDark) DARK else LIGHT
    return table.getValue(tone)
}
