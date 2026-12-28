package com.linku.navigation

import androidx.navigation.NavHostController
import com.linku.core.navigation.LinkuRoute

/**
 * 홈까지 돌아갑니다. 홈이 백스택에 없으면 홈을 첫 화면으로 엽니다.
 *
 * @param navigator 화면 전환에 사용할 내비게이션 컨트롤러
 */
internal fun openHome(navigator: NavHostController) {
    val isHomeInBackStack = navigator.popBackStack(LinkuRoute.HOME, inclusive = false)

    // 초대 링크로 앱을 시작하면 백스택에 초대 화면만 있음
    if (!isHomeInBackStack) {
        navigator.navigate(LinkuRoute.HOME) {
            popUpTo(navigator.graph.id) { inclusive = true }
        }
    }
}

/**
 * 초대로 받은 공유폴더를 볼 파일 화면을 홈 위에 엽니다.
 *
 * 탭 이동은 홈이 맨 아래에 있다고 보고 떠난 탭의 상태를 보관하므로, 파일 화면만 열지 않습니다.
 *
 * @param navigator 화면 전환에 사용할 내비게이션 컨트롤러
 */
internal fun openFileFromInvitation(navigator: NavHostController) {
    // 초대를 열기 전에 보던 파일 화면이 다음 탭 이동에서 복원되지 않게 함
    navigator.clearBackStack(LinkuRoute.FILE)
    openHome(navigator)
    navigator.navigate(LinkuRoute.FILE)
}

/**
 * 로그인 화면만 남기고 백스택을 모두 비웁니다. 이미 로그인 화면이면 다시 열지 않습니다.
 *
 * @param navigator 화면 전환에 사용할 내비게이션 컨트롤러
 */
internal fun openLogin(navigator: NavHostController) {
    if (navigator.currentDestination?.route == LinkuRoute.LOGIN) return

    navigator.navigate(LinkuRoute.LOGIN) {
        // 시작 지점인 스플래시는 로그인한 뒤 백스택에서 빠지므로 기준으로 쓰면 아무것도 지워지지 않음.
        // 그래프의 id는 항상 모든 항목의 조상이라 백스택 전체가 지워짐
        popUpTo(navigator.graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

/**
 * 세션이 끝난 뒤 이전 사용자의 화면을 모두 지우고 로그인 화면으로 이동합니다.
 *
 * @param navigator 화면 전환에 사용할 내비게이션 컨트롤러
 */
internal fun openLoginAfterSessionEnd(navigator: NavHostController) {
    // 백스택을 비워도 탭을 옮길 때 보관한 화면과 ViewModel은 따로 남아, 지우지 않으면 다음 사용자가
    // 탭을 열 때 이전 사용자의 화면이 복원됨
    navigator.clearBackStack(LinkuRoute.CURATION)
    navigator.clearBackStack(LinkuRoute.FILE)
    navigator.clearBackStack(LinkuRoute.MY_PAGE)

    openLogin(navigator)
}
