package com.linku.navigation

import com.linku.core.navigation.LinkuRoute
import com.linku.curation.presentation.navigation.CurationRoute
import com.linku.login.presentation.navigation.LoginRoute

/**
 * 현재 라우트에서 하단 바를 보일지 정합니다.
 *
 * 하단 바는 네 탭의 첫 화면에서만 보이며, 어떤 경로로 들어왔든 같은 화면이면 같은 값을 돌려줍니다.
 *
 * @param route 현재 라우트 패턴. 첫 라우트가 정해지기 전이면 `null`
 * @return 하단 바를 보이면 `true`
 */
internal fun showsNavigationBar(route: String?): Boolean = when (route) {
    LinkuRoute.HOME,
    LinkuRoute.FILE,
    CurationRoute.ROOT,
    LinkuRoute.MY_PAGE -> true

    else -> false
}

/**
 * 시스템 바 아이콘의 색입니다.
 *
 * @property statusBarDarkIcons `true`면 상태 바 아이콘이 검은색, `false`면 흰색
 * @property navigationBarDarkIcons `true`면 시스템 내비게이션 바 아이콘이 검은색, `false`면 흰색
 */
internal data class SystemBarIconPolicy(
    val statusBarDarkIcons: Boolean,
    val navigationBarDarkIcons: Boolean,
)

/**
 * 현재 라우트의 배경에 맞는 시스템 바 아이콘 색을 정합니다.
 *
 * @param route 현재 라우트 패턴. 첫 라우트가 정해지기 전이면 `null`
 * @return 해당 라우트의 [SystemBarIconPolicy]
 */
internal fun systemBarIconPolicyOf(route: String?): SystemBarIconPolicy = when (route) {
    // 화면 전체가 그라데이션임. 첫 라우트가 정해지기 전도 시작 화면인 스플래시와 같게 다뤄
    // 첫 프레임에서 색이 깜빡이지 않게 함
    null,
    AppRoute.SPLASH,
    LoginRoute.ROOT -> SystemBarIconPolicy(
        statusBarDarkIcons = false,
        navigationBarDarkIcons = false,
    )

    // 상단은 그라데이션이고 아래는 흰 하단 바임
    LinkuRoute.FILE -> SystemBarIconPolicy(
        statusBarDarkIcons = false,
        navigationBarDarkIcons = true,
    )

    else -> SystemBarIconPolicy(
        statusBarDarkIcons = true,
        navigationBarDarkIcons = true,
    )
}
