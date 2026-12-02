package com.firkat.fillin.fmdesignsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

@Immutable
class FMTypography internal constructor() {
    val displayTitle = displayTitle(availableWidth = 375.dp)
    val subtitle = TextStyle(
        fontFamily = inter,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 24.sp
    )
    val description = subtitle.copy(fontSize = 15.sp, lineHeight = 22.sp)
    val button = description.copy(fontWeight = FontWeight.SemiBold)
    val snackbar = description.copy(fontWeight = FontWeight.Medium)
    val status = TextStyle(
        fontFamily = ibmPlexMono,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp
    )
    val brand = status.copy(fontSize = 13.sp, lineHeight = 20.sp, letterSpacing = 0.09.em)

    /** Adapts the display style to the available viewport width before content gutters. */
    fun displayTitle(
        availableWidth: Dp
    ): TextStyle {
        val size = (availableWidth.value * 0.15f).coerceIn(44f, 76f).sp
        return TextStyle(
            fontFamily = inter,
            fontWeight = FontWeight.Bold,
            fontSize = size,
            lineHeight = size,
            letterSpacing = (-0.035).em
        )
    }
}

private val inter = FontFamily(
    interFont(FontWeight.Normal),
    interFont(FontWeight.Medium),
    interFont(FontWeight.SemiBold),
    interFont(FontWeight.Bold)
)

private fun interFont(
    weight: FontWeight
) = Font(
    resId = R.font.fm_inter,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
)

private val ibmPlexMono = FontFamily(Font(R.font.fm_ibm_plex_mono_semibold, FontWeight.SemiBold))
