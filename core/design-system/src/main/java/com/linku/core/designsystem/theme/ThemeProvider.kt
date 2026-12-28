package com.linku.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.linku.core.designsystem.theme.color.Basic
import com.linku.core.designsystem.theme.color.ThemeColorScheme
import com.linku.core.designsystem.theme.font.Paperlogy
import com.linku.core.designsystem.theme.font.ThemeFontScheme
import com.linku.core.designsystem.theme.font.getTypography
import com.linku.core.designsystem.util.LocalFigmaDimens
import com.linku.core.designsystem.util.rememberFigmaDimens

/** 색상 공급 지점입니다. 공급자가 없으면 [Basic]을 사용하며 기존 `current` 접근도 같은 값을 읽습니다. */
val LocalColorTheme = staticCompositionLocalOf<ThemeColorScheme> { Basic }

/** 글꼴 공급 지점입니다. 기본값은 [Paperlogy]입니다. 이 Local만 교체하면 Material Typography는 유지됩니다. */
val LocalFontTheme = staticCompositionLocalOf<ThemeFontScheme> { Paperlogy }

/** 일반 Compose UI에서 가장 가까운 [LocalColorTheme]의 색상과 그라데이션을 읽는 권장 경로입니다. */
val MaterialTheme.linkuColors: ThemeColorScheme
    @Composable get() = LocalColorTheme.current

/** 현재 [LocalFontTheme]의 글꼴을 읽습니다. Material의 텍스트 스타일은 `MaterialTheme.typography`를 사용합니다. */
val MaterialTheme.linkuFont: ThemeFontScheme
    @Composable get() = LocalFontTheme.current

/**
 * 링큐 색상, 글꼴과 화면 기준 배율을 공급합니다. 중첩해도 생략한 인자는 [Basic]과 [Paperlogy]로
 * 돌아갑니다. 바깥 테마의 한쪽을 유지하려면 해당 인자에 현재 공급값을 넘깁니다.
 *
 * 상위 Material 색상·형상은 상속하고, 상위 Typography 또는 [fontScheme]이 바뀌면 글꼴을 다시
 * 적용합니다. 상위 Density의 밀도는 따라가되 내부 글꼴 배율은 1로 유지합니다.
 * 시스템 바의 표시 정책과 상태 공급은 호스트에서 별도로 처리합니다.
 *
 * [Basic]과 [Paperlogy] 직접 참조는 기본 공급, 명시적인 Preview·테스트나 고정 규격에 사용합니다.
 * 일반 UI는 `MaterialTheme.linkuColors`와 `MaterialTheme.linkuFont`를 우선합니다.
 */
@Composable
fun ThemeProvider(
    colorScheme: ThemeColorScheme = Basic,
    fontScheme: ThemeFontScheme = Paperlogy,
    content: @Composable () -> Unit,
) {
    val currentTypography = MaterialTheme.typography

    // scaler 함수 생성
    val figmaScale = rememberFigmaDimens()

    val typography = remember(key1 = fontScheme, key2 = currentTypography) {
        getTypography(
            currentTypography = currentTypography,
            font = fontScheme.font,
        )
    }

    // 기기의 시스템 글자 크기 설정(접근성 폰트 확대 등)을 무시하고, 앱이 지정한 sp 값 그대로 렌더링되도록 고정
    val currentDensity = LocalDensity.current
    val fixedFontScaleDensity = remember(currentDensity) {
        Density(density = currentDensity.density, fontScale = 1f)
    }

    CompositionLocalProvider(
        LocalColorTheme provides colorScheme,
        LocalFontTheme provides fontScheme,
        LocalFigmaDimens provides figmaScale,
        LocalDensity provides fixedFontScaleDensity
    ) {
        MaterialTheme(
            typography = typography,
            content = content
        )
    }
}
