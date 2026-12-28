package com.linku.core.designsystem.util

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 상태 바와 시스템 내비게이션 바의 아이콘 색이 서로 영향을 주지 않고 창에 반영되는지 검증합니다. */
@RunWith(AndroidJUnit4::class)
class SystemBarIconsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun 두_바의_아이콘_색을_따로_바꾼다() {
        var statusBarDark by mutableStateOf(false)
        var navigationBarDark by mutableStateOf(false)
        compose.setContent {
            SystemBarIcons(
                statusBarDarkIcons = statusBarDark,
                navigationBarDarkIcons = navigationBarDark,
            )
        }
        assertDarkIcons(statusBar = false, navigationBar = false)

        statusBarDark = true
        assertDarkIcons(statusBar = true, navigationBar = false)

        navigationBarDark = true
        assertDarkIcons(statusBar = true, navigationBar = true)

        statusBarDark = false
        assertDarkIcons(statusBar = false, navigationBar = true)
    }

    /** 창에 실제로 적용된 두 바의 아이콘 색을 확인합니다. `true`면 검은색입니다. */
    private fun assertDarkIcons(statusBar: Boolean, navigationBar: Boolean) {
        compose.runOnIdle {
            val window = compose.activity.window
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            assertEquals(statusBar, controller.isAppearanceLightStatusBars)
            assertEquals(navigationBar, controller.isAppearanceLightNavigationBars)
        }
    }
}
