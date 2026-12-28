package com.linku.mypage.presentation.navigation

import android.widget.Toast
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.navigation.AppNavigator
import com.linku.core.navigation.LocalSharedViewModelStoreOwner
import com.linku.core.navigation.key.AccountSettingKey
import com.linku.core.navigation.key.AiSummaryKey
import com.linku.core.navigation.key.AlarmListKey
import com.linku.core.navigation.key.AlarmSettingKey
import com.linku.core.navigation.key.ChangePasswordKey
import com.linku.core.navigation.key.EditProfileKey
import com.linku.core.navigation.key.FaqKey
import com.linku.core.navigation.key.InterestSelectionKey
import com.linku.core.navigation.key.LinkDetailKey
import com.linku.core.navigation.key.MarketingAgreeKey
import com.linku.core.navigation.key.MyPageAlarmSettingKey
import com.linku.core.navigation.key.MyPageKey
import com.linku.core.navigation.key.MyPageNoticeKey
import com.linku.core.navigation.key.PurposeSelectionKey
import com.linku.core.navigation.key.ServiceQuitKey
import com.linku.core.navigation.key.TermsListKey
import com.linku.core.navigation.sharedContentKey
import com.linku.core.navigation.sharedViewModelParent
import com.linku.core.presentation.mvi.ObserveAsEvents
import com.linku.mypage.presentation.CustomInfoEvent
import com.linku.mypage.presentation.EditProfileEvent
import com.linku.mypage.presentation.EditProfileViewModel
import com.linku.mypage.presentation.MarketingAgreeEvent
import com.linku.mypage.presentation.MyPageEvent
import com.linku.mypage.presentation.NotificationEvent
import com.linku.mypage.presentation.R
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
import androidx.annotation.StringRes

/**
 * 마이페이지 탭과 하위 화면, 알림 목록에서 여는 알림 설정 화면을 등록합니다.
 *
 * 로그아웃과 탈퇴 뒤의 이동은 앱이 세션 종료를 보고 처리합니다. 하위 화면은 항상 첫 화면 위에 쌓이므로, 함께
 * 쓰는 ViewModel은 부모로 지정한 첫 화면에서 얻습니다.
 *
 * @param navigator 화면을 열고 닫을 때 사용하는 [AppNavigator]
 */
fun EntryProviderScope<NavKey>.myPageEntries(navigator: AppNavigator) {
    val myPageParent = sharedViewModelParent(sharedContentKey<MyPageKey>())

    entry<MyPageKey>(clazzContentKey = { sharedContentKey<MyPageKey>() }) {
        val context = LocalContext.current
        val myPageViewModel: SharedMyPageViewModel = hiltViewModel()
        val state by myPageViewModel.state.collectAsStateWithLifecycle()

        ObserveAsEvents(myPageViewModel.events) { event ->
            Toast.makeText(context, event.messageRes, Toast.LENGTH_SHORT).show()
        }

        // 하위 화면이 바로 표시되도록 알림 설정과 마케팅 동의 상태를 첫 화면에서 미리 조회함
        // 알림 설정은 ViewModel이 만들어질 때 스스로 조회
        val notificationViewModel: SharedNotificationViewModel = hiltViewModel()
        val marketingViewModel: SharedMarketingAgreeViewModel = hiltViewModel()

        // 하위 화면에서 시작한 저장이 첫 화면으로 돌아온 뒤에 끝나면 여기서 결과를 알림
        ObserveAsEvents(notificationViewModel.events) { event ->
            if (event is NotificationEvent.ShowToast) {
                Toast.makeText(context, event.message.asString(context), Toast.LENGTH_SHORT).show()
            }
        }
        ObserveAsEvents(marketingViewModel.events) { event ->
            if (event is MarketingAgreeEvent.ShowToast) {
                Toast.makeText(context, event.message.asString(context), Toast.LENGTH_SHORT).show()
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
            onNavigateAccount = { navigator.navigate(AccountSettingKey) },
            onNavigateAlarm = { navigator.navigate(AlarmListKey) },
            onNavigateAlarmSetting = { navigator.navigate(MyPageAlarmSettingKey) },
            onNavigateQuit = { navigator.navigate(ServiceQuitKey) },
            onNavigateFAQ = { navigator.navigate(FaqKey) },
            onNavigateNotice = { navigator.navigate(MyPageNoticeKey) },
            onNavigateTerms = { navigator.navigate(TermsListKey) },
            onNavigateAISummary = { navigator.navigate(AiSummaryKey) },
            onRequestLogout = { myPageViewModel.onAction(MyPageAction.OnLogoutConfirm) }
        )
    }

    entry<AccountSettingKey>(metadata = myPageParent) {
        val myPageViewModel: SharedMyPageViewModel =
            hiltViewModel(LocalSharedViewModelStoreOwner.current)
        val state by myPageViewModel.state.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) { myPageViewModel.onAction(MyPageAction.OnSubScreenEnter) }

        // 사용자 정보를 불러오는 동안에는 빈 화면을 유지
        val loginType = state.session.loginType
        if (state.userInfo != null) {
            AccountSettingScreen(
                isSocialLogin = loginType == LoginType.KAKAO || loginType == LoginType.GOOGLE,
                onBackClick = { navigator.goBack() },
                onEditProfileClick = { navigator.navigate(EditProfileKey) },
                onChangePasswordClick = { navigator.navigate(ChangePasswordKey) },
                onCustomInfoSettingClick = { navigator.navigate(PurposeSelectionKey) }
            )
        }
    }

    entry<EditProfileKey>(metadata = myPageParent) {
        val myPageViewModel: SharedMyPageViewModel =
            hiltViewModel(LocalSharedViewModelStoreOwner.current)
        val context = LocalContext.current
        val myPageState by myPageViewModel.state.collectAsStateWithLifecycle()
        val editViewModel: EditProfileViewModel = hiltViewModel()
        val editState by editViewModel.state.collectAsStateWithLifecycle()

        ObserveAsEvents(editViewModel.events) { event ->
            when (event) {
                EditProfileEvent.Saved -> {
                    Toast.makeText(context, "사용자 정보가 변경되었습니다.", Toast.LENGTH_SHORT).show()
                    navigator.goBack()
                }

                is EditProfileEvent.SaveFailed ->
                    Toast.makeText(context, event.message.asString(context), Toast.LENGTH_SHORT).show()
            }
        }

        LaunchedEffect(editState.error) {
            editState.error?.let { msg ->
                Toast.makeText(context, msg.asString(context), Toast.LENGTH_SHORT).show()
            }
        }

        val user = editState.userInfo
        if (user != null) {
            EditProfileScreen(
                onBackClick = { navigator.goBack() },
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

    entry<ChangePasswordKey>(metadata = myPageParent) {
        val myPageViewModel: SharedMyPageViewModel =
            hiltViewModel(LocalSharedViewModelStoreOwner.current)
        val context = LocalContext.current
        val state by myPageViewModel.state.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) { myPageViewModel.onAction(MyPageAction.OnSubScreenEnter) }

        val user = state.userInfo
        if (user != null) {
            ChangePasswordScreen(
                onBackClick = { navigator.goBack() },
                userEmail = user.email,
                onClickFinish = { newPassword ->
                    // TODO: 새로운 비밀번호 변경 API 연결
                    Toast.makeText(context, "비밀번호가 변경되었습니다.", Toast.LENGTH_SHORT).show()
                    navigator.goBack()
                }
            )
        }
    }

    entry<PurposeSelectionKey>(clazzContentKey = { sharedContentKey<PurposeSelectionKey>() }) {
        val context = LocalContext.current
        val customInfoViewModel: SharedCustomInfoViewModel = hiltViewModel()
        val state by customInfoViewModel.state.collectAsStateWithLifecycle()

        ObserveAsEvents(customInfoViewModel.events) { event ->
            when (event) {
                CustomInfoEvent.PurposesSaved -> navigator.navigate(InterestSelectionKey)

                is CustomInfoEvent.SaveFailed ->
                    Toast.makeText(context, event.message.asString(context), Toast.LENGTH_SHORT).show()

                // 관심사 화면에서 저장한 결과이므로 여기서는 할 일이 없음
                CustomInfoEvent.InterestsSaved -> Unit
            }
        }

        LaunchedEffect(state.error) {
            state.error?.let { msg ->
                Toast.makeText(context, msg.asString(context), Toast.LENGTH_SHORT).show()
            }
        }

        val user = state.userInfo
        if (user != null) {
            PurposeSelectionScreen(
                onBackClick = { navigator.goBack() },
                initialSelected = user.purposes.mapNotNull { Purpose.fromDisplayName(it) }
                    .toSet(),
                onNextClick = { selected ->
                    customInfoViewModel.onAction(CustomInfoAction.OnPurposesSubmit(selected))
                }
            )
        }
    }

    entry<InterestSelectionKey>(
        metadata = sharedViewModelParent(sharedContentKey<PurposeSelectionKey>()),
    ) {
        val context = LocalContext.current
        val customInfoViewModel: SharedCustomInfoViewModel =
            hiltViewModel(LocalSharedViewModelStoreOwner.current)
        val state by customInfoViewModel.state.collectAsStateWithLifecycle()

        ObserveAsEvents(customInfoViewModel.events) { event ->
            when (event) {
                CustomInfoEvent.InterestsSaved -> {
                    Toast.makeText(context, "맞춤정보가 저장되었습니다.", Toast.LENGTH_SHORT).show()
                    // 맞춤정보 설정(목적) -> 맞춤정보 설정(관심사)으로 이어지는 별도 흐름이므로,
                    // 시작 지점(account)까지 모두 정리하고 계정 설정 화면으로 복귀.
                    navigator.goBackTo(AccountSettingKey)
                }

                is CustomInfoEvent.SaveFailed ->
                    Toast.makeText(context, event.message.asString(context), Toast.LENGTH_SHORT).show()

                // 이 화면을 연 결과이므로 여기서는 할 일이 없음
                CustomInfoEvent.PurposesSaved -> Unit
            }
        }

        LaunchedEffect(state.error) {
            state.error?.let { msg ->
                Toast.makeText(context, msg.asString(context), Toast.LENGTH_SHORT).show()
            }
        }

        val user = state.userInfo
        if (user != null) {
            InterestSelectionScreen(
                onBackClick = { navigator.goBack() },
                initialSelected = user.interests.mapNotNull { Interest.fromDisplayName(it) }
                    .toSet(),
                onFinishClick = { selected ->
                    customInfoViewModel.onAction(CustomInfoAction.OnInterestsSubmit(selected))
                }
            )
        }
    }

    entry<MyPageAlarmSettingKey>(metadata = myPageParent) {
        val notificationViewModel: SharedNotificationViewModel =
            hiltViewModel(LocalSharedViewModelStoreOwner.current)

        AlarmSettingScreen(
            onBackClick = { navigator.goBack() },
            viewModel = notificationViewModel
        )
    }

    entry<ServiceQuitKey>(metadata = myPageParent) {
        val myPageViewModel: SharedMyPageViewModel =
            hiltViewModel(LocalSharedViewModelStoreOwner.current)
        val context = LocalContext.current

        ObserveAsEvents(myPageViewModel.events) { event ->
            Toast.makeText(context, event.messageRes, Toast.LENGTH_SHORT).show()
        }

        ServiceQuitScreen(
            onBackClick = { navigator.goBack() },
            onRequestQuit = { reason ->
                if (reason.isBlank()) {
                    Toast.makeText(context, "탈퇴 사유를 입력해주세요.", Toast.LENGTH_SHORT).show()
                    return@ServiceQuitScreen
                }
                myPageViewModel.onAction(MyPageAction.OnWithdrawalConfirm(reason))
            }
        )
    }

    entry<FaqKey> {
        FaqScreen(onBackClick = { navigator.goBack() })
    }

    entry<MyPageNoticeKey> {
        NoticeScreen(onBackClick = { navigator.goBack() })
    }

    entry<TermsListKey> {
        ServiceAgreeScreen(
            onBackClick = { navigator.goBack() },
            onMarketingAgreeClick = {
                navigator.navigate(MarketingAgreeKey)
            }
        )
    }

    entry<MarketingAgreeKey>(metadata = myPageParent) {
        val context = LocalContext.current
        val marketingViewModel: SharedMarketingAgreeViewModel =
            hiltViewModel(LocalSharedViewModelStoreOwner.current)
        val marketingState by marketingViewModel.state.collectAsStateWithLifecycle()

        // 보통은 첫 화면이 이미 불러와 무시되고, 이 화면부터 복원되면 여기서 조회함
        LaunchedEffect(Unit) {
            marketingViewModel.onAction(MarketingAgreeAction.InitialLoad)
        }

        ObserveAsEvents(marketingViewModel.events) { event ->
            when (event) {
                is MarketingAgreeEvent.ShowToast ->
                    Toast.makeText(context, event.message.asString(context), Toast.LENGTH_SHORT).show()

                is MarketingAgreeEvent.LoadFailed ->
                    Toast.makeText(context, event.message.asString(context), Toast.LENGTH_SHORT).show()
            }
        }

        MarketingAgreeScreen(
            onBackClick = { navigator.goBack() },
            isChecked = marketingState.isAgreed,
            onToggleClick = {
                marketingViewModel.onAction(MarketingAgreeAction.ToggleMarketingAgree)
            },
        )
    }

    // AI 요약 링크 목록은 전용 ViewModel이 전체/카테고리별 Paging 요청을 관리합니다.
    entry<AiSummaryKey> {
        AILinkuListRoute(
            onBack = { navigator.goBack() },
            onNavigateToLinkDetail = { userLinkuId -> navigator.navigate(LinkDetailKey(userLinkuId)) },
        )
    }

    // 알림 목록은 마이페이지 밖에서도 열리므로 부모 없이 자기 ViewModel을 사용
    entry<AlarmSettingKey> {
        val notificationViewModel: SharedNotificationViewModel = hiltViewModel()

        AlarmSettingScreen(
            onBackClick = { navigator.goBack() },
            viewModel = notificationViewModel
        )
    }
}

/** 로그아웃하거나 탈퇴하지 못했을 때 토스트로 안내할 문구입니다. */
@get:StringRes
private val MyPageEvent.messageRes: Int
    get() = when (this) {
        MyPageEvent.LogoutFailed -> R.string.mypage_logout_failed
        MyPageEvent.WithdrawalFailed -> R.string.mypage_withdrawal_failed
    }
