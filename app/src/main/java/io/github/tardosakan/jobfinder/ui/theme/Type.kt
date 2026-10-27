package io.github.tardosakan.jobfinder.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import io.github.tardosakan.jobfinder.R

// Instrument Sans, the web's font: one variable font file (res/font, licence in
// assets/licenses/OFL.txt) with a weight axis (400–700) and a width axis (75–100). Each
// weight the app uses is one entry, set on the weight axis.
private fun instrumentSans(weight: Int, width: Float = 100f) = Font(
    R.font.instrument_sans,
    weight = FontWeight(weight),
    variationSettings =
        FontVariation.Settings(FontVariation.weight(weight), FontVariation.width(width))
)

private val InstrumentSans = FontFamily(
    instrumentSans(400),
    instrumentSans(500),
    instrumentSans(600),
    instrumentSans(700)
)

// The numbers' face: weight 650, semi-condensed (width 87.5), as the web's scores.
private val InstrumentSansNumbers = FontFamily(instrumentSans(650, width = 87.5f))

private fun style(size: Int, line: Int, weight: Int) = TextStyle(
    fontFamily = InstrumentSans,
    fontWeight = FontWeight(weight),
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = 0.sp
)

/** The web's type scale (design-system/tokens.json) in Material's slots. */
val Typography = Typography(
    // Top bar titles; the job title in the detail.
    titleLarge = style(22, 28, 600),
    // The job title on the card.
    titleMedium = style(21, 27, 600),
    // List row titles; the detail's section headings.
    titleSmall = style(16, 22, 600),
    // Running text: key tasks, requirements; the company on the card.
    bodyLarge = style(15, 22, 400),
    // Company and place lines, banner text.
    bodyMedium = style(14, 20, 400),
    // Small muted lines: the top bar's count, the posted date, the salary's basis.
    bodySmall = style(13, 18, 500),
    // Buttons.
    labelLarge = style(15, 20, 600),
    // Labels, chips, helper text.
    labelMedium = style(12, 16, 600),
    labelSmall = style(12, 16, 600)
)

/** The numbers' styles: tabular figures, so scores and salaries line up. */
object JobFinderType {
    /** A score: 44 sp in the detail, 30 on the card, 22 in a list. */
    fun score(size: TextUnit): TextStyle = TextStyle(
        fontFamily = InstrumentSansNumbers,
        fontWeight = FontWeight(650),
        fontSize = size,
        // The tokens' pairs: 44/44, 30/32, 22/28.
        lineHeight = when {
            size.value >= 44f -> size
            size.value >= 30f -> (size.value + 2).sp
            else -> (size.value + 6).sp
        },
        fontFeatureSettings = "tnum"
    )

    /** The salary figure on the card and in the detail. */
    val salary: TextStyle = TextStyle(
        fontFamily = InstrumentSansNumbers,
        fontWeight = FontWeight(650),
        fontSize = 24.sp,
        lineHeight = 28.sp,
        fontFeatureSettings = "tnum"
    )
}
