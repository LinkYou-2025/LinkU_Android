package com.linku.navigation

import com.linku.core.navigation.LinkuRoute
import com.linku.curation.presentation.navigation.CurationRoute
import com.linku.link.presentation.navigation.LinkRoute
import com.linku.login.presentation.navigation.LoginRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 라우트마다 하단 바를 보일지와 시스템 바 아이콘 색을 검증합니다. */
class RouteUiPolicyTest {

    @Test
    fun `네 탭의 첫 화면에서만 하단 바를 보인다`() {
        TAB_ROUTES.forEach { assertTrue(it, showsNavigationBar(it)) }
        SUB_ROUTES.forEach { assertFalse(it, showsNavigationBar(it)) }
    }

    @Test
    fun `스플래시와 로그인과 라우트가 정해지기 전에는 하단 바를 숨긴다`() {
        GRADIENT_ROUTES.forEach { assertFalse("$it", showsNavigationBar(it)) }
    }

    @Test
    fun `스플래시와 로그인과 라우트가 정해지기 전에는 두 바의 아이콘이 모두 흰색이다`() {
        GRADIENT_ROUTES.forEach { route ->
            assertEquals(
                "$route",
                SystemBarIconPolicy(statusBarDarkIcons = false, navigationBarDarkIcons = false),
                systemBarIconPolicyOf(route),
            )
        }
    }

    @Test
    fun `파일 탭에서는 상태 바 아이콘만 흰색이다`() {
        assertEquals(
            SystemBarIconPolicy(statusBarDarkIcons = false, navigationBarDarkIcons = true),
            systemBarIconPolicyOf(LinkuRoute.FILE),
        )
    }

    @Test
    fun `나머지 탭과 하위 화면에서는 두 바의 아이콘이 모두 검은색이다`() {
        (TAB_ROUTES - LinkuRoute.FILE + SUB_ROUTES).forEach { route ->
            assertEquals(
                route,
                SystemBarIconPolicy(statusBarDarkIcons = true, navigationBarDarkIcons = true),
                systemBarIconPolicyOf(route),
            )
        }
    }

    private companion object {
        val TAB_ROUTES = listOf(
            LinkuRoute.HOME,
            LinkuRoute.FILE,
            CurationRoute.ROOT,
            LinkuRoute.MY_PAGE,
        )

        /** 화면 전체가 그라데이션인 라우트. `null`은 첫 라우트가 정해지기 전 */
        val GRADIENT_ROUTES = listOf(null, AppRoute.SPLASH, LoginRoute.ROOT)

        /** 탭의 첫 화면이 아닌 모든 라우트. 모듈 밖에서 볼 수 없는 라우트는 문자열로 적음 */
        val SUB_ROUTES = listOf(
            LinkuRoute.ALARM,
            LinkuRoute.ALARM_SETTING,
            LinkuRoute.Notice.PATTERN,
            LinkRoute.SAVE_LINK_PATTERN,
            LinkRoute.SHARED_LINK_DETAIL_PATTERN,
            LinkRoute.LINK_DETAIL_PATTERN,
            CurationRoute.DETAIL_PATTERN,
            CurationRoute.KEYWORD_DETAIL_PATTERN,
            CurationRoute.KEYWORD_LINKS_PATTERN,
            CurationRoute.REMIND,
            CurationRoute.MONTHLY_PATTERN,
            "open?token={token}",
            "mypage/account",
            "mypage/edit_profile",
            "mypage/change_password",
            "mypage/purpose_selection",
            "mypage/interest_selection",
            "mypage/alarm_setting",
            "mypage/quit",
            "mypage/faq",
            "mypage/notice",
            "mypage/terms",
            "mypage/marketing_agree",
            "mypage/ai_summary",
        )
    }
}
