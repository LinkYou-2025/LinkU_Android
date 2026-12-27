package com.linku.mypage.presentation.navigation

import android.widget.Toast
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.navigation.AppNavigator
import com.linku.core.navigation.LinkuRoute
import com.linku.core.presentation.mvi.ObserveAsEvents
import com.linku.mypage.presentation.MarketingAgreeEvent
import com.linku.mypage.presentation.MarketingAgreeViewModel
import com.linku.mypage.presentation.MyPageEditViewModel
import com.linku.mypage.presentation.MyPageViewModel
import com.linku.mypage.presentation.NotificationViewModel
import com.linku.mypage.presentation.action.MarketingAgreeAction
import com.linku.mypage.presentation.intent.EditUserInfoIntent
import com.linku.mypage.presentation.screen.AILinkuListRoute
import com.linku.mypage.presentation.screen.AccountSettingScreen
import com.linku.mypage.presentation.screen.AlarmSettingScreen
import com.linku.mypage.presentation.screen.ChangePasswordScreen
import com.linku.mypage.presentation.screen.EditProfileScreen
import com.linku.mypage.presentation.screen.FaqScreen
import com.linku.mypage.presentation.screen.InterestSelectionScreen
import com.linku.mypage.presentation.screen.MarketingAgreeScreen
import com.linku.mypage.presentation.screen.MyPageScreen
import com.linku.mypage.presentation.screen.NoticeScreen
import com.linku.mypage.presentation.screen.PurposeSelectionScreen
import com.linku.mypage.presentation.screen.ServiceAgreeScreen
import com.linku.mypage.presentation.screen.ServiceQuitScreen

/**
 * 마이페이지 탭과 하위 화면, 알림 설정 화면을 내비게이션 그래프에 등록합니다.
 *
 * 다른 모듈의 화면으로 이동하는 동작과 앱 전역 UI 상태는 호출한 쪽이 넘겨주는 콜백으로 이어받습니다.
 * 하위 화면은 항상 첫 화면 위에 쌓이므로, 함께 쓰는 ViewModel은 첫 화면의 백스택 항목에서 얻습니다.
 *
 * @param navigator 마이페이지 모듈 안의 화면 전환에 사용할 내비게이션 컨트롤러
 * @param appNavigator 다른 모듈의 화면으로 이동할 때 사용하는 [AppNavigator]
 * @param myPageViewModel 마이페이지 상태를 제공하는 [MyPageViewModel]
 * @param onImmersiveTransitionChange 로그아웃, 탈퇴 버튼을 누른 즉시 시스템 바를 몰입 모드로 전환하거나
 * 되돌리는 함수
 * @param onLogoutToLogin 로그아웃이나 탈퇴가 끝난 뒤 로그인 화면으로 돌아가는 함수
 * @param onDeleteLink 링크를 삭제하는 함수
 */
fun NavGraphBuilder.myPageGraph(
    navigator: NavHostController,
    appNavigator: AppNavigator,
    myPageViewModel: MyPageViewModel,
    onImmersiveTransitionChange: (Boolean) -> Unit,
    onLogoutToLogin: () -> Unit,
    onDeleteLink: (
        userLinkuId: Long,
        onSuccess: () -> Unit,
        onFailed: (Throwable) -> Unit,
    ) -> Unit,
) {
    composable(LinkuRoute.MY_PAGE) {
        val context = LocalContext.current
        val uiState by myPageViewModel.uiState.collectAsStateWithLifecycle()
        val session by myPageViewModel.sessionState.collectAsStateWithLifecycle()

        // 하위 화면이 바로 표시되도록 알림 설정과 마케팅 동의 상태를 첫 화면에서 미리 조회함
        // 알림 설정은 ViewModel이 만들어질 때 스스로 조회
        hiltViewModel<NotificationViewModel>()
        val marketingViewModel: MarketingAgreeViewModel = hiltViewModel()

        // 하위 화면에서 돌아올 때마다 다시 실행되어 닉네임과 개수, 읽지 않은 알림을 최신으로 유지
        LaunchedEffect(Unit) {
            myPageViewModel.loadUserInfo()
            myPageViewModel.checkUnreadAlarm()
            marketingViewModel.onAction(MarketingAgreeAction.InitialLoad)
        }

        val user = uiState.userInfo

        MyPageScreen(
            nickname = user?.nickname ?: uiState.cachedNickname ?: "",
            email = user?.email ?: "",
            isUnreadAlarmExists = uiState.isUnreadAlarmExists,
            myLinku = user?.myLinku ?: 0L,
            myFolder = user?.myFolder ?: 0L,
            myAiLinku = user?.myAiLinku ?: 0L,
            loginType = session.loginType,
            isHeaderLoading = user == null,
            onNavigateAccount = { navigator.navigate(MyPageRoute.ACCOUNT) },
            onNavigateAlarm = appNavigator::navigateToAlarm,
            onNavigateAlarmSetting = { navigator.navigate(MyPageRoute.ALARM_SETTING) },
            onNavigateQuit = { navigator.navigate(MyPageRoute.QUIT) },
            onNavigateFAQ = { navigator.navigate(MyPageRoute.FAQ) },
            onNavigateNotice = { navigator.navigate(MyPageRoute.NOTICE) },
            onNavigateTerms = { navigator.navigate(MyPageRoute.TERMS) },
            onNavigateAISummary = { navigator.navigate(MyPageRoute.AI_SUMMARY) },
            onRequestLogout = {
                onImmersiveTransitionChange(true)
                myPageViewModel.logout(
                    onSuccess = {
                        Toast.makeText(context, "로그아웃 되었습니다.", Toast.LENGTH_SHORT).show()
                        onLogoutToLogin()
                    },
                    onError = { msg ->
                        // 실패 시 계속 MyPage에 남으므로 몰입 모드를 되돌림
                        onImmersiveTransitionChange(false)
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                )
            }
        )
    }

    composable(MyPageRoute.ACCOUNT) {
        val uiState by myPageViewModel.uiState.collectAsStateWithLifecycle()
        val session by myPageViewModel.sessionState.collectAsStateWithLifecycle()

        // 앱이 종료됐다가 이 화면부터 복원되면 첫 화면이 조회하지 않으므로 직접 조회
        LaunchedEffect(Unit) {
            if (uiState.userInfo == null) myPageViewModel.loadUserInfo()
        }

        // 사용자 정보를 불러오는 동안에는 빈 화면을 유지
        if (uiState.userInfo != null) {
            AccountSettingScreen(
                isSocialLogin = session.loginType == LoginType.KAKAO || session.loginType == LoginType.GOOGLE,
                onBackClick = { navigator.popBackStack() },
                onEditProfileClick = { navigator.navigate(MyPageRoute.EDIT_PROFILE) },
                onChangePasswordClick = { navigator.navigate(MyPageRoute.CHANGE_PASSWORD) },
                onCustomInfoSettingClick = { navigator.navigate(MyPageRoute.PURPOSE_SELECTION) }
            )
        }
    }

    composable(MyPageRoute.EDIT_PROFILE) {
        val context = LocalContext.current
        val session by myPageViewModel.sessionState.collectAsStateWithLifecycle()
        val editViewModel: MyPageEditViewModel = hiltViewModel()
        val editUiState by editViewModel.uiEditState.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            editViewModel.loadUserInfo()
        }

        LaunchedEffect(editUiState.error) {
            editUiState.error?.let { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }

        val user = editUiState.userInfo
        if (user != null) {
            EditProfileScreen(
                onBackClick = { navigator.popBackStack() },
//                onPickProfileImage = {
//                    // TODO: 이미지 picker 연결
//                },
//                onChangeProfileImage = {
//                    // TODO: 프로필 이미지 변경 API 연결
//                },
                onNicknameInputChanged = { input ->
                    editViewModel.onNicknameChanged(input, originalNickname = user.nickname)
                },
                nicknameCheckState = editUiState.nicknameCheckState,
                onSubmit = { newNickname, newJobId ->
                    editViewModel.onEditUserInfoIntent(
                        EditUserInfoIntent.UpdateNickname(
                            newNickname
                        )
                    )
                    editViewModel.onEditUserInfoIntent(EditUserInfoIntent.UpdateJobId(newJobId))
                    editViewModel.editUserInfo(
                        onSuccess = {
                            myPageViewModel.loadUserInfo()
                            Toast.makeText(context, "사용자 정보가 변경되었습니다.", Toast.LENGTH_SHORT)
                                .show()
                            navigator.popBackStack()
                        },
                        onError = { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    )
                },
                userInfo = user,
                userSocialLoginType = session.loginType
            )
        }
    }

    composable(MyPageRoute.CHANGE_PASSWORD) {
        val context = LocalContext.current
        val uiState by myPageViewModel.uiState.collectAsStateWithLifecycle()

        // 앱이 종료됐다가 이 화면부터 복원되면 첫 화면이 조회하지 않으므로 직접 조회
        LaunchedEffect(Unit) {
            if (uiState.userInfo == null) myPageViewModel.loadUserInfo()
        }

        val user = uiState.userInfo
        if (user != null) {
            ChangePasswordScreen(
                onBackClick = { navigator.popBackStack() },
                userEmail = user.email,
                onClickFinish = { newPassword ->
                    // TODO: 새로운 비밀번호 변경 API 연결
                    Toast.makeText(context, "비밀번호가 변경되었습니다.", Toast.LENGTH_SHORT).show()
                    navigator.popBackStack()
                }
            )
        }
    }

    composable(MyPageRoute.PURPOSE_SELECTION) {
        val context = LocalContext.current
        val editViewModel: MyPageEditViewModel = hiltViewModel()
        val editUiState by editViewModel.uiEditState.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            editViewModel.loadUserInfo()
        }

        LaunchedEffect(editUiState.error) {
            editUiState.error?.let { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }

        val user = editUiState.userInfo
        if (user != null) {
            PurposeSelectionScreen(
                onBackClick = { navigator.popBackStack() },
                initialSelected = user.purposes.mapNotNull { Purpose.fromDisplayName(it) }
                    .toSet(),
                onNextClick = { selected ->
                    val current =
                        user.purposes.mapNotNull { Purpose.fromDisplayName(it) }.toSet()
                    val diff = (current - selected) + (selected - current)
                    diff.forEach {
                        editViewModel.onEditUserInfoIntent(EditUserInfoIntent.UpdatePurpose(it))
                    }
                    editViewModel.editUserInfo(
                        onSuccess = {
                            myPageViewModel.loadUserInfo()
                            navigator.navigate(MyPageRoute.INTEREST_SELECTION)
                        },
                        onError = { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            )
        }
    }

    composable(MyPageRoute.INTEREST_SELECTION) {
        val context = LocalContext.current
        val editViewModel: MyPageEditViewModel = hiltViewModel()
        val editUiState by editViewModel.uiEditState.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            editViewModel.loadUserInfo()
        }

        LaunchedEffect(editUiState.error) {
            editUiState.error?.let { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }

        val user = editUiState.userInfo
        if (user != null) {
            InterestSelectionScreen(
                onBackClick = { navigator.popBackStack() },
                initialSelected = user.interests.mapNotNull { Interest.fromDisplayName(it) }
                    .toSet(),
                onFinishClick = { selected ->
                    val current =
                        user.interests.mapNotNull { Interest.fromDisplayName(it) }.toSet()
                    val diff = (current - selected) + (selected - current)
                    diff.forEach {
                        editViewModel.onEditUserInfoIntent(EditUserInfoIntent.UpdateInterest(it))
                    }
                    editViewModel.editUserInfo(
                        onSuccess = {
                            myPageViewModel.loadUserInfo()
                            Toast.makeText(context, "맞춤정보가 저장되었습니다.", Toast.LENGTH_SHORT).show()
                            // 맞춤정보 설정(목적) -> 맞춤정보 설정(관심사)으로 이어지는 별도 흐름이므로,
                            // 시작 지점(account)까지 모두 정리하고 계정 설정 화면으로 복귀.
                            navigator.popBackStack(MyPageRoute.ACCOUNT, inclusive = false)
                        },
                        onError = { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            )
        }
    }

    composable(MyPageRoute.ALARM_SETTING) { entry ->
        val rootEntry = remember(entry) { navigator.getBackStackEntry(LinkuRoute.MY_PAGE) }
        val notificationViewModel: NotificationViewModel = hiltViewModel(rootEntry)

        AlarmSettingScreen(
            onBackClick = { navigator.popBackStack() },
            viewModel = notificationViewModel
        )
    }

    composable(MyPageRoute.QUIT) {
        val context = LocalContext.current

        ServiceQuitScreen(
            onBackClick = { navigator.popBackStack() },
            onRequestQuit = { reason ->
                if (reason.isBlank()) {
                    Toast.makeText(context, "탈퇴 사유를 입력해주세요.", Toast.LENGTH_SHORT).show()
                    return@ServiceQuitScreen
                }
                onImmersiveTransitionChange(true)
                myPageViewModel.leaveUser(
                    reason = reason,
                    onSuccess = {
                        Toast.makeText(context, "탈퇴 처리가 완료되었습니다.", Toast.LENGTH_SHORT).show()

                        // 마이페이지를 포함한 백스택 전체를 지우고 로그인 화면으로 이동
                        onLogoutToLogin()
                    },
                    onError = { msg ->
                        // 실패 시 계속 MyPage에 남으므로 몰입 모드를 되돌림
                        onImmersiveTransitionChange(false)
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                )
            }
        )
    }

    composable(MyPageRoute.FAQ) {
        FaqScreen(onBackClick = { navigator.popBackStack() })
    }

    composable(MyPageRoute.NOTICE) {
        NoticeScreen(onBackClick = { navigator.popBackStack() })
    }

    composable(MyPageRoute.TERMS) {
        ServiceAgreeScreen(
            onBackClick = { navigator.popBackStack() },
            onMarketingAgreeClick = {
                navigator.navigate(MyPageRoute.MARKETING_AGREE)
            }
        )
    }

    composable(MyPageRoute.MARKETING_AGREE) { entry ->
        val context = LocalContext.current
        val rootEntry = remember(entry) { navigator.getBackStackEntry(LinkuRoute.MY_PAGE) }
        val marketingViewModel: MarketingAgreeViewModel = hiltViewModel(rootEntry)
        val marketingState by marketingViewModel.state.collectAsStateWithLifecycle()

        // 보통은 첫 화면이 이미 불러와 무시되고, 이 화면부터 복원되면 여기서 조회함
        LaunchedEffect(Unit) {
            marketingViewModel.onAction(MarketingAgreeAction.InitialLoad)
        }

        ObserveAsEvents(marketingViewModel.events) { event ->
            when (event) {
                is MarketingAgreeEvent.ShowToast ->
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
            }
        }

        MarketingAgreeScreen(
            onBackClick = { navigator.popBackStack() },
            isChecked = marketingState.isAgreed,
            onToggleClick = {
                marketingViewModel.onAction(MarketingAgreeAction.ToggleMarketingAgree)
            },
        )
    }

    // AI 요약 링크 목록은 전용 ViewModel이 전체/카테고리별 Paging 요청을 관리합니다.
    composable(MyPageRoute.AI_SUMMARY) {
        AILinkuListRoute(
            onBack = { navigator.popBackStack() },
            onNavigateToLinkDetail = appNavigator::navigateToLinkDetail,
            onDeleteLink = onDeleteLink,
        )
    }

    composable(LinkuRoute.ALARM_SETTING) {
        val notificationViewModel: NotificationViewModel = hiltViewModel()

        AlarmSettingScreen(
            onBackClick = { navigator.popBackStack() },
            viewModel = notificationViewModel
        )
    }
}
