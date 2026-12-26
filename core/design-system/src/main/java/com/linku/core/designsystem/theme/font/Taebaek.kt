package com.linku.core.designsystem.theme.font

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.linku.core.designsystem.R

data object Taebaek : ThemeFontScheme(
    font = FontFamily(
        Font(R.font.taebaek_font, FontWeight.Normal, FontStyle.Normal)
    )
)