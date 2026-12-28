package com.linku.navigation

import com.linku.core.navigation.key.FileKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 화면마다 하단 바를 보일지와 시스템 바 아이콘 색을 검증합니다. */
class RouteUiPolicyTest {

    @Test
    fun `네 탭의 첫 화면에서만 하단 바를 보인다`() {
        ScreenKeys.TABS.forEach { assertTrue("$it", showsNavigationBar(it)) }
        (ScreenKeys.GRADIENT + ScreenKeys.SOCIAL_TERMS + ScreenKeys.WHITE).forEach { assertFalse("$it", showsNavigationBar(it)) }
    }

    @Test
    fun `스플래시와 로그인 첫 화면에서는 두 바의 아이콘이 모두 흰색이다`() {
        ScreenKeys.GRADIENT.forEach { key ->
            assertEquals(
                "$key",
                SystemBarIconPolicy(statusBarDarkIcons = false, navigationBarDarkIcons = false),
                systemBarIconPolicyOf(key),
            )
        }
    }

    @Test
    fun `파일 탭과 소셜 약관 동의에서는 상태 바 아이콘만 흰색이다`() {
        listOf(FileKey, ScreenKeys.SOCIAL_TERMS).forEach { key ->
            assertEquals(
                "$key",
                SystemBarIconPolicy(statusBarDarkIcons = false, navigationBarDarkIcons = true),
                systemBarIconPolicyOf(key),
            )
        }
    }

    @Test
    fun `나머지 탭과 하위 화면에서는 두 바의 아이콘이 모두 검은색이다`() {
        (ScreenKeys.TABS - FileKey + ScreenKeys.WHITE).forEach { key ->
            assertEquals(
                "$key",
                SystemBarIconPolicy(statusBarDarkIcons = true, navigationBarDarkIcons = true),
                systemBarIconPolicyOf(key),
            )
        }
    }
}
