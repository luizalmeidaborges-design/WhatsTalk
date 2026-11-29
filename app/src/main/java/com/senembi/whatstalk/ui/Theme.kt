package com.senembi.whatstalk.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.senembi.whatstalk.R

/**
 * Identidade visual Senembi (1004 Identidade Visual), a mesma do 3Drawn:
 * ink #141513, paper, lime #A6D83C como cor de assinatura; Archivo condensada nos títulos,
 * IBM Plex Mono nos rótulos e Roboto (fonte do sistema) no texto. Cantos arredondados.
 */
object Wt {
    val Ink = Color(0xFF141513)
    val Paper = Color(0xFFECEBE4)
    val Lime = Color(0xFFA6D83C)
    val LimeDeep = Color(0xFF4F7A12)
    val Muted = Color(0xFF585A53)
    val Bg = Color(0xFFECEFF1)
    val Surface = Color(0xFFFFFFFF)
    /** Balão do usuário: lima clarinho (o lima puro fica só para preenchimento de destaque). */
    val UserBubble = Color(0xFFE6F4C8)
    val Danger = Color(0xFFA63D14)

    val Title = FontFamily(Font(R.font.archivo_condensed_bold, FontWeight.Bold))
    val Mono = FontFamily(Font(R.font.ibm_plex_mono_medium, FontWeight.Medium))

    val Radius = 18.dp
    val RadiusSmall = 12.dp
}

@Composable
fun WtTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Wt.LimeDeep,
            onPrimary = Color.White,
            secondary = Wt.Lime,
            onSecondary = Wt.Ink,
            background = Wt.Bg,
            surface = Wt.Surface,
            onSurface = Wt.Ink,
            onBackground = Wt.Ink,
            error = Wt.Danger,
        ),
        content = content,
    )
}
