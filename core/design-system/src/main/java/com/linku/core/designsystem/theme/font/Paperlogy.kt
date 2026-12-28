package com.linku.core.designsystem.theme.font

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.linku.core.designsystem.R

/**
 * 기본 서체로 Paperlogy 1.001을 사용합니다.
 *
 * 숫자로 굵기를 구분한 1.000 파일은 지원 문자와 일부 글자의 폭이 달라 별도로 보관합니다.
 * Thin과 ExtraLight는 두 버전 모두 내부 굵기 값이 250이므로 Compose의 굵기를 직접 지정합니다.
 */
data object Paperlogy: ThemeFontScheme(
    font = FontFamily(
//        Font(R.font.paperlogy_bold, FontWeight.Bold),
//        Font(R.font.paperlogy_medium, FontWeight.Medium),
//        Font(R.font.paperlogy_regular, FontWeight.Normal),
//        Font(R.font.paperlogy_light, FontWeight.Light),

        Font(R.font.paperlogy_black, FontWeight.Black, FontStyle.Normal),
        Font(R.font.paperlogy_bold, FontWeight.Bold, FontStyle.Normal),
        Font(R.font.paperlogy_extra_bold, FontWeight.ExtraBold, FontStyle.Normal),
        Font(R.font.paperlogy_light, FontWeight.Light, FontStyle.Normal),
        Font(R.font.paperlogy_medium, FontWeight.Medium, FontStyle.Normal),
        Font(R.font.paperlogy_regular, FontWeight.Normal, FontStyle.Normal),
        Font(R.font.paperlogy_semi_bold, FontWeight.SemiBold, FontStyle.Normal),
        Font(R.font.paperlogy_thin, FontWeight.Thin, FontStyle.Normal),
        Font(R.font.paperlogy_extra_light, FontWeight.ExtraLight, FontStyle.Normal)
    )
)