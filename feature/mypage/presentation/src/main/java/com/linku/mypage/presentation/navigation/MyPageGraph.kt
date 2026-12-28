package com.linku.mypage.presentation.navigation

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.navigation.AppNavigator
import com.linku.core.navigation.LinkuRoute
import com.linku.core.presentation.mvi.ObserveAsEvents
import com.linku.mypage.presentation.CustomInfoEvent
import com.linku.mypage.presentation.EditProfileEvent
import com.linku.mypage.presentation.EditProfileViewModel
import com.linku.mypage.presentation.MarketingAgreeEvent
import com.linku.mypage.presentation.NotificationEvent
import com.linku.mypage.presentation.SharedCustomInfoViewModel
import com.linku.mypage.presentation.SharedMarketingAgreeViewModel
import com.linku.mypage.presentation.SharedMyPageViewModel
import com.linku.mypage.presentation.SharedNotificationViewModel
import com.linku.mypage.presentation.action.CustomInfoAction
import com.linku.mypage.presentation.action.EditProfileAction
import com.linku.mypage.presentation.action.MarketingAgreeAction
import com.linku.mypage.presentation.action.MyPageAction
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
 * 다른 모듈의 화면으로는 [appNavigator]로 이동하고, 로그아웃과 탈퇴 뒤의 이동은 앱이 세션 종료를 보고 처리합니다.
 * 하위 화면은 항상 첫 화면 위에 쌓이므로, 함께 쓰는 ViewModel은 첫 화면의 백스택 항목에서 얻습니다.
 *
 * @param navigator 마이페이지 모듈 안의 화면 전환에 사용할 내비게이션 컨트롤러
 * @param appNavigator 다른 모듈의 화면으로 이동할 때 사용하는 [AppNavigator]
 */
fun NavGraphBuilder.myPageGraph(
    navigator: NavHostController,
    appNavigator: AppNavigator,
) {
    composable(LinkuRoute.MY_PAGE) {
        val context = LocalContext.current
        val myPageViewModel: SharedMyPageViewModel = hiltViewModel()
        val state by myPageViewModel.state.collectAsStateWithLifecycle()

        ObserveAsEvents(myPageViewModel.events) { event ->
            Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
        }

        // 하위 화면이 바로 표시되도록 알림 설정과 마케팅 동의 상태를 첫 화면에서 미리 조회함
        // 알림 설정은 ViewModel이 만들어질 때 스스로 조회
        val notificationViewModel: SharedNotificationViewModel = hiltViewModel()
        val marketingViewModel: SharedMarketingAgreeViewModel = hiltViewModel()

        // 하위 화면에서 시작한 저장이 첫 화면으로 돌아온 뒤에 끝나면 여기서 결과를 알림
        ObserveAsEvents(notificationViewModel.events) { event ->
            if (event is NotificationEvent.ShowToast) {
                Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
            }
        }
        ObserveAsEvents(marketingViewModel.events) { event ->
            if (event is MarketingAgreeEvent.ShowToast) {
                Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
            }
        }

        // 하위 화면에서 돌아올 때마다 다시 실행되어 닉네임과 개수, 읽지 않은 알림을 최신으로 유지
        LaunchedEffect(Unit) {
            myPageViewModel.onAction(MyPageAction.OnEnter)
            marketingViewModel.onAction(MarketingAgreeAction.InitialLoad)
        }

        val user = state.userInfo

        MyPageScreen(
            nickname = user?.nickname ?: state.cachedNickname ?: "",
            email = user?.email ?: "",
            isUnreadAlarmExists = state.isUnreadAlarmExists,
            myLinku = user?.myLinku ?: 0L,
            myFolder = user?.myFolder ?: 0L,
            myAiLinku = user?.myAiLinku ?: 0L,
            loginType = state.session.loginType,
            isHeaderLoading = user == null,
            onNavigateAccount = { navigator.navigate(MyPageRoute.ACCOUNT) },
            onNavigateAlarm = appNavigator::navigateToAlarm,
            onNavigateAlarmSetting = { navigator.navigate(MyPageRoute.ALARM_SETTING) },
            onNavigateQuit = { navigator.navigate(MyPageRoute.QUIT) },
            onNavigateFAQ = { navigator.navigate(MyPageRoute.FAQ) },
            onNavigateNotice = { navigator.navigate(MyPageRoute.NOTICE) },
            onNavigateTerms = { navigator.navigate(MyPageRoute.TERMS) },
            onNavigateAISummary = { navigator.navigate(MyPageRoute.AI_SUMMARY) },
            onRequestLogout = { myPageViewModel.onAction(MyPageAction.OnLogoutConfirm) }
        )
    }

    composable(MyPageRoute.ACCOUNT) { entry ->
        val myPageViewModel: SharedMyPageViewModel =
            hiltViewModel(navigator.rememberEntry(LinkuRoute.MY_PAGE, entry))
        val state by myPageViewModel.state.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) { myPageViewModel.onAction(MyPageAction.OnSubScreenEnter) }

        // 사용자 정보를 불러오는 동안에는 빈 화면을 유지
        val loginType = state.session.loginType
        if (state.userInfo != null) {
            AccountSettingScreen(
                isSocialLogin = loginType == LoginType.KAKAO || loginType == LoginType.GOOGLE,
                onBackClick = { navigator.popBackStack() },
                onEditProfileClick = { navigator.navigate(MyPageRoute.EDIT_PROFILE) },
                onChangePasswordClick = { navigator.navigate(MyPageRoute.CHANGE_PASSWORD) },
                onCustomInfoSettingClick = { navigator.navigate(MyPageRoute.PURPOSE_SELECTION) }
            )
        }
    }

    composable(MyPageRoute.EDIT_PROFILE) { entry ->
        val myPageViewModel: SharedMyPageViewModel =
            hiltViewModel(navigator.rememberEntry(LinkuRoute.MY_PAGE, entry))
        val context = LocalContext.current
        val myPageState by myPageViewModel.state.collectAsStateWithLifecycle()
        val editViewModel: EditProfileViewModel = hiltViewModel()
        val editState by editViewModel.state.collectAsStateWithLifecycle()

        ObserveAsEvents(editViewModel.events) { event ->
            when (event) {
                EditProfileEvent.Saved -> {
                    Toast.makeText(context, "사용자 정보가 변경되었습니다.", Toast.LENGTH_SHORT).show()
                    navigator.popBackStack()
                }

                is EditProfileEvent.SaveFailed ->
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
            }
        }

        LaunchedEffect(editState.error) {
            editState.error?.let { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }

        val user = editState.userInfo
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
                    editViewModel.onAction(EditProfileAction.OnNicknameChange(input))
                },
                nicknameCheckState = editState.nicknameCheckState,
                onSubmit = { newNickname, newJobId ->
                    editViewModel.onAction(EditProfileAction.OnSubmit(newNickname, newJobId))
                },
                userInfo = user,
                userSocialLoginType = myPageState.session.loginType
            )
        }
    }

    composable(MyPageRoute.CHANGE_PASSWORD) { entry ->
        val myPageViewModel: SharedMyPageViewModel =
            hiltViewModel(navigator.rememberEntry(LinkuRoute.MY_PAGE, entry))
        val context = LocalContext.current
        val state by myPageViewModel.state.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) { myPageViewModel.onAction(MyPageAction.OnSubScreenEnter) }

        val user = state.userInfo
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
        val customInfoViewModel: SharedCustomInfoViewModel = hiltViewModel()
        val state by customInfoViewModel.state.collectAsStateWithLifecycle()

        ObserveAsEvents(customInfoViewModel.events) { event ->
            when (event) {
                // 빠르게 두 번 눌러도 관심사 화면이 겹쳐 쌓이지 않게 함
                CustomInfoEvent.PurposesSaved ->
                    navigator.navigate(MyPageRoute.INTEREST_SELECTION) { launchSingleTop = true }

                is CustomInfoEvent.SaveFailed ->
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()

                // 관심사 화면에서 저장한 결과이므로 여기서는 할 일이 없음
                CustomInfoEvent.InterestsSaved -> Unit
            }
        }

        LaunchedEffect(state.error) {
            state.error?.let { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }

        val user = state.userInfo
        if (user != null) {
            PurposeSelectionScreen(
                onBackClick = { navigator.popBackStack() },
                initialSelected = user.purposes.mapNotNull { Purpose.fromDisplayName(it) }
                    .toSet(),
                onNextClick = { selected ->
                    customInfoViewModel.onAction(CustomInfoAction.OnPurposesSubmit(selected))
                }
            )
        }
    }

    composable(MyPageRoute.INTEREST_SELECTION) { entry ->
        val context = LocalContext.current
        val customInfoViewModel: SharedCustomInfoViewModel =
            hiltViewModel(navigator.rememberEntry(MyPageRoute.PURPOSE_SELECTION, entry))
        val state by customInfoViewModel.state.collectAsStateWithLifecycle()

        ObserveAsEvents(customInfoViewModel.events) { event ->
            when (event) {
                CustomInfoEvent.InterestsSaved -> {
                    Toast.makeText(context, "맞춤정보가 저장되었습니다.", Toast.LENGTH_SHORT).show()
                    // 맞춤정보 설정(목적) -> 맞춤정보 설정(관심사)으로 이어지는 별도 흐름이므로,
                    // 시작 지점(account)까지 모두 정리하고 계정 설정 화면으로 복귀.
                    navigator.popBackStack(MyPageRoute.ACCOUNT, inclusive = false)
                }

                is CustomInfoEvent.SaveFailed ->
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()

                // 이 화면을 연 결과이므로 여기서는 할 일이 없음
                CustomInfoEvent.PurposesSaved -> Unit
            }
        }

        LaunchedEffect(state.error) {
            state.error?.let { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }

        val user = state.userInfo
        if (user != null) {
            InterestSelectionScreen(
                onBackClick = { navigator.popBackStack() },
                initialSelected = user.interests.mapNotNull { Interest.fromDisplayName(it) }
                    .toSet(),
                onFinishClick = { selected ->
                    customInfoViewModel.onAction(CustomInfoAction.OnInterestsSubmit(selected))
                }
            )
        }
    }

    composable(MyPageRoute.ALARM_SETTING) { entry ->
        val notificationViewModel: SharedNotificationViewModel =
            hiltViewModel(navigator.rememberEntry(LinkuRoute.MY_PAGE, entry))

        AlarmSettingScreen(
            onBackClick = { navigator.popBackStack() },
            viewModel = notificationViewModel
        )
    }

    composable(MyPageRoute.QUIT) { entry ->
        val myPageViewModel: SharedMyPageViewModel =
            hiltViewModel(navigator.rememberEntry(LinkuRoute.MY_PAGE, entry))
        val context = LocalContext.current

        ObserveAsEvents(myPageViewModel.events) { event ->
            Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
        }

        ServiceQuitScreen(
            onBackClick = { navigator.popBackStack() },
            onRequestQuit = { reason ->
                if (reason.isBlank()) {
                    Toast.makeText(context, "탈퇴 사유를 입력해주세요.", Toast.LENGTH_SHORT).show()
                    return@ServiceQuitScreen
                }
                myPageViewModel.onAction(MyPageAction.OnWithdrawalConfirm(reason))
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
        val marketingViewModel: SharedMarketingAgreeViewModel =
            hiltViewModel(navigator.rememberEntry(LinkuRoute.MY_PAGE, entry))
        val marketingState by marketingViewModel.state.collectAsStateWithLifecycle()

        // 보통은 첫 화면이 이미 불러와 무시되고, 이 화면부터 복원되면 여기서 조회함
        LaunchedEffect(Unit) {
            marketingViewModel.onAction(MarketingAgreeAction.InitialLoad)
        }

        ObserveAsEvents(marketingViewModel.events) { event ->
            when (event) {
                is MarketingAgreeEvent.ShowToast ->
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()

                is MarketingAgreeEvent.LoadFailed ->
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
        )
    }

    composable(LinkuRoute.ALARM_SETTING) {
        val notificationViewModel: SharedNotificationViewModel = hiltViewModel()

        AlarmSettingScreen(
            onBackClick = { navigator.popBackStack() },
            viewModel = notificationViewModel
        )
    }
}

/**
 * 함께 쓰는 ViewModel을 얻을 기준 화면의 백스택 항목을 기억합니다.
 *
 * @param route 기준 화면의 경로. 현재 화면보다 아래에 쌓여 있어야 함
 * @param entry 현재 화면의 백스택 항목. 화면이 닫히는 동안 다시 찾지 않도록 기억의 기준으로 사용
 * @return 기준 화면의 백스택 항목
 */
@Composable
private fun NavHostController.rememberEntry(route: String, entry: NavBackStackEntry): NavBackStackEntry =
    remember(entry) { getBackStackEntry(route) }
