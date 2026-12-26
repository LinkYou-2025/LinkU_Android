package com.linku.core.designsystem.theme.font

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily

/**
 * 상위 [currentTypography]의 기본 15개 스타일에서 글꼴만 [font]로 바꿉니다.
 * 글자 크기·굵기·기울기·줄 높이·자간은 각 스타일에서 그대로 상속합니다.
 */
fun getTypography(currentTypography: Typography, font: FontFamily): Typography {
    return Typography(
        displayLarge = currentTypography.displayLarge.copy(fontFamily = font),
        displayMedium = currentTypography.displayMedium.copy(fontFamily = font),
        displaySmall = currentTypography.displaySmall.copy(fontFamily = font),
        headlineLarge = currentTypography.headlineLarge.copy(fontFamily = font),
        headlineMedium = currentTypography.headlineMedium.copy(fontFamily = font),
        headlineSmall = currentTypography.headlineSmall.copy(fontFamily = font),
        titleLarge = currentTypography.titleLarge.copy(fontFamily = font),
        titleMedium = currentTypography.titleMedium.copy(fontFamily = font),
        titleSmall = currentTypography.titleSmall.copy(fontFamily = font),
        bodyLarge = currentTypography.bodyLarge.copy(fontFamily = font),
        bodyMedium = currentTypography.bodyMedium.copy(fontFamily = font),
        bodySmall = currentTypography.bodySmall.copy(fontFamily = font),
        labelLarge = currentTypography.labelLarge.copy(fontFamily = font),
        labelMedium = currentTypography.labelMedium.copy(fontFamily = font),
        labelSmall = currentTypography.labelSmall.copy(fontFamily = font),
    )
}
