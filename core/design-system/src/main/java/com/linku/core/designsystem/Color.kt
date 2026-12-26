package com.linku.core.designsystem

import androidx.compose.ui.graphics.Color
import com.linku.core.designsystem.theme.color.DefaultPalette

//@Deprecated("Use LocalColorTheme instead.") val Color.Companion.MainColor get() = Basic.maincolor

private const val USE_THEME_COLORS = "Compose UI에서는 MaterialTheme.linkuColors를 사용하세요."

/** 기존 Color 확장은 테마 교체와 무관한 고정값입니다. 현재 색상은 `MaterialTheme.linkuColors`에서 읽습니다. */
@Deprecated(USE_THEME_COLORS) val Color.Companion.Blue50 get() = DefaultPalette.blue[50]
@Deprecated(USE_THEME_COLORS) val Color.Companion.Blue100 get() = DefaultPalette.blue[100]
@Deprecated(USE_THEME_COLORS) val Color.Companion.Blue200 get() = DefaultPalette.blue[200]
@Deprecated(USE_THEME_COLORS) val Color.Companion.Blue300 get() = DefaultPalette.blue[300]

/** 과거의 #FBEEFF를 유지합니다. 현재 `purple[50]`은 #FBEFFF로 값이 다릅니다. */
@Deprecated("현재 purple[50]과 값이 다릅니다. 사용 목적을 확인한 뒤 색상을 선택하세요.")
val Color.Companion.Purple50 get() = Color(0xFFFBEEFF)
@Deprecated(USE_THEME_COLORS) val Color.Companion.Purple100 get() = DefaultPalette.purple[100]
@Deprecated(USE_THEME_COLORS) val Color.Companion.Purple200 get() = DefaultPalette.purple[200]
@Deprecated(USE_THEME_COLORS) val Color.Companion.Purple300 get() = DefaultPalette.purple[300]

@Deprecated(USE_THEME_COLORS) val Color.Companion.Gray100 get() = DefaultPalette.gray[100]
@Deprecated(USE_THEME_COLORS) val Color.Companion.Gray200 get() = DefaultPalette.gray[200]
@Deprecated(USE_THEME_COLORS) val Color.Companion.Gray300 get() = DefaultPalette.gray[300]
@Deprecated(USE_THEME_COLORS) val Color.Companion.Gray400 get() = DefaultPalette.gray[400]
@Deprecated(USE_THEME_COLORS) val Color.Companion.Gray500 get() = DefaultPalette.gray[500]
@Deprecated(USE_THEME_COLORS) val Color.Companion.Gray600 get() = DefaultPalette.gray[600]
@Deprecated(USE_THEME_COLORS) val Color.Companion.Gray700 get() = DefaultPalette.gray[700]
@Deprecated(USE_THEME_COLORS) val Color.Companion.Gray800 get() = DefaultPalette.gray[800]

@Deprecated(USE_THEME_COLORS) val Color.Companion.Positive get() = DefaultPalette.positive
@Deprecated(USE_THEME_COLORS) val Color.Companion.Negative get() = DefaultPalette.negative
