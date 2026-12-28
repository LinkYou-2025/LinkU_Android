package com.linku.file.presentation.deeplink

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import com.linku.file.presentation.navigation.FileInitialLocation

/**
 * 공유폴더 초대 화면과 이 화면을 여는 딥링크를 내비게이션 그래프에 등록합니다.
 *
 * 초대의 수락과 안내는 이 모듈이 맡고, 결과에 따른 이동은 호출한 쪽이 콜백으로 이어받습니다. 초대 화면이
 * 가려지면 콜백을 부르지 않으므로, 초대를 연달아 열면 마지막 초대의 결과만 전달됩니다.
 *
 * @param deepLinkHost https 앱 링크로 인식할 서버 호스트
 * @param onOpenFile 초대를 수락했을 때의 콜백. 파일 화면이 처음 열 위치를 전달함
 * @param onLoginRequired 로그인이 필요할 때의 콜백. 로그인한 뒤 다시 처리할 초대 토큰을 전달함
 * @param onFailed 초대를 수락하지 못했을 때의 콜백. 로그인한 상태인지 여부를 전달함
 */
fun NavGraphBuilder.invitationGraph(
    deepLinkHost: String,
    onOpenFile: (FileInitialLocation) -> Unit,
    onLoginRequired: (token: String) -> Unit,
    onFailed: (isLoggedIn: Boolean) -> Unit,
) {
    composable(
        route = InvitationRoute.PATTERN,
        arguments = listOf(invitationTokenArgument()),
        deepLinks = listOf(
            navDeepLink { uriPattern = openDeepLinkUriPattern(deepLinkHost) },
            navDeepLink { uriPattern = InvitationRoute.CUSTOM_SCHEME_URI_PATTERN },
        ),
    ) {
        InvitationRoot(
            viewModel = hiltViewModel(),
            onOpenFile = onOpenFile,
            onLoginRequired = onLoginRequired,
            onFailed = onFailed,
        )
    }
}
