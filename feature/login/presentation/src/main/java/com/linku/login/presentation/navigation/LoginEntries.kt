package com.linku.login.presentation.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.linku.core.designsystem.R
import com.linku.core.navigation.AppNavigator
import com.linku.core.navigation.LocalSharedViewModelStoreOwner
import com.linku.core.navigation.key.EmailLoginKey
import com.linku.core.navigation.key.EmailVerificationKey
import com.linku.core.navigation.key.LoginKey
import com.linku.core.navigation.key.ResetPasswordKey
import com.linku.core.navigation.key.SignUpGenderKey
import com.linku.core.navigation.key.SignUpInterestKey
import com.linku.core.navigation.key.SignUpJobKey
import com.linku.core.navigation.key.SignUpMarketingTermsKey
import com.linku.core.navigation.key.SignUpNicknameKey
import com.linku.core.navigation.key.SignUpPasswordKey
import com.linku.core.navigation.key.SignUpPrivacyTermsKey
import com.linku.core.navigation.key.SignUpPurposeKey
import com.linku.core.navigation.key.SignUpServiceTermsKey
import com.linku.core.navigation.key.SocialGenderKey
import com.linku.core.navigation.key.SocialInterestKey
import com.linku.core.navigation.key.SocialJobKey
import com.linku.core.navigation.key.SocialMarketingTermsKey
import com.linku.core.navigation.key.SocialNicknameKey
import com.linku.core.navigation.key.SocialPrivacyTermsKey
import com.linku.core.navigation.key.SocialPurposeKey
import com.linku.core.navigation.key.SocialServiceTermsKey
import com.linku.core.navigation.key.SocialTermsKey
import com.linku.core.navigation.sharedContentKey
import com.linku.core.navigation.sharedViewModelParent
import com.linku.core.presentation.mvi.ObserveAsEvents
import com.linku.login.presentation.LoginScreen
import com.linku.login.presentation.ui.animation.AnimatedLoginScreen
import com.linku.login.presentation.ui.bottom_sheet.TermsAgreementSheet
import com.linku.login.presentation.ui.model.TermsAgreementEvent
import com.linku.login.presentation.ui.model.TermsAgreementState
import com.linku.login.presentation.ui.screen.email.EmailLoginScreen
import com.linku.login.presentation.ui.screen.email.EmailVerificationScreen
import com.linku.login.presentation.ui.screen.email.InterestContentScreen
import com.linku.login.presentation.ui.screen.email.InterestPurposeScreen
import com.linku.login.presentation.ui.screen.email.ResetPasswordScreen
import com.linku.login.presentation.ui.screen.email.SignUpGenderScreen
import com.linku.login.presentation.ui.screen.email.SignUpJobScreen
import com.linku.login.presentation.ui.screen.email.SignUpNicknameScreen
import com.linku.login.presentation.ui.screen.email.SignUpPasswordScreen
import com.linku.login.presentation.ui.screen.social.SocialGenderScreen
import com.linku.login.presentation.ui.screen.social.SocialInterestScreen
import com.linku.login.presentation.ui.screen.social.SocialJobScreen
import com.linku.login.presentation.ui.screen.social.SocialNicknameScreen
import com.linku.login.presentation.ui.screen.social.SocialPurposeScreen
import com.linku.login.presentation.ui.terms.MarketingTermsScreenComposable
import com.linku.login.presentation.ui.terms.PrivacyTermsScreenFixed
import com.linku.login.presentation.ui.terms.ServiceTermsScreen
import com.linku.login.presentation.viewmodel.LoginViewModel
import com.linku.login.presentation.viewmodel.SharedEmailAuthViewModel
import com.linku.login.presentation.viewmodel.SharedSignUpViewModel
import com.linku.login.presentation.viewmodel.SocialAuthViewModel
import com.linku.login.presentation.viewmodel.state.EmailAuthAction
import com.linku.login.presentation.viewmodel.state.LoginEvent
import com.linku.login.presentation.viewmodel.state.SignUpAction
import com.linku.login.presentation.viewmodel.state.SocialAuthAction

/**
 * 로그인, 비밀번호 재설정, 이메일 회원가입, 소셜 회원가입 화면을 등록합니다.
 *
 * 이메일 가입 단계는 이메일 로그인을, 소셜 가입 단계는 소셜 약관 동의를 부모로 두고 입력을 함께 씁니다. 부모가
 * 닫히면 입력도 지워집니다.
 *
 * @param navigator 화면을 열고 닫을 때 사용하는 [AppNavigator]
 * @param onLoginSuccess 로그인이나 회원가입이 끝나 토큰이 저장된 뒤 호출되는 콜백
 */
fun EntryProviderScope<NavKey>.loginEntries(
    navigator: AppNavigator,
    onLoginSuccess: () -> Unit,
) {
    entry<LoginKey> {
        AnimatedLoginScreen(
            viewModel = hiltViewModel(),
            onLoginSuccess = onLoginSuccess,
            onNavigateToEmailLogin = { navigator.navigate(EmailLoginKey) },
            onNavigateToSocialOnboarding = { token, loginType ->
                navigator.navigate(SocialTermsKey(socialToken = token, loginType = loginType))
            },
        )
    }

    emailLoginEntry(navigator, onLoginSuccess)
    emailSignUpEntries(navigator, onLoginSuccess)
    socialSignUpEntries(navigator, onLoginSuccess)

    entry<ResetPasswordKey> {
        ResetPasswordScreen(
            onNavigateToEmailLogin = { navigator.goBack() },
            // 소셜 로그인으로 가입한 이메일이면 소셜 버튼이 있는 첫 화면으로 안내
            onNavigateToLogin = { navigator.goBackTo(LoginKey) },
        )
    }
}

/**
 * 이메일 로그인 화면을 등록합니다. 회원가입의 약관 동의 시트도 이 화면이 엽니다.
 *
 * @param navigator 화면을 열고 닫을 때 사용하는 [AppNavigator]
 * @param onLoginSuccess 로그인이 끝난 뒤 호출되는 콜백
 */
private fun EntryProviderScope<NavKey>.emailLoginEntry(
    navigator: AppNavigator,
    onLoginSuccess: () -> Unit,
) {
    entry<EmailLoginKey>(clazzContentKey = { sharedContentKey<EmailLoginKey>() }) {
        val loginViewModel: LoginViewModel = hiltViewModel()
        val signUpViewModel: SharedSignUpViewModel = hiltViewModel()
        val emailAuthViewModel: SharedEmailAuthViewModel = hiltViewModel()
        val signUpState by signUpViewModel.state.collectAsStateWithLifecycle()

        // 약관 상세나 다음 단계를 열어도 시트를 닫지 않으므로 돌아오면 그대로 열려 있음
        var isTermsSheetOpen by rememberSaveable { mutableStateOf(false) }
        // 탈퇴 유예기간인 계정으로 로그인했을 때 복구할지 묻는 안내
        var isRecoverModalOpen by rememberSaveable { mutableStateOf(false) }

        ObserveAsEvents(loginViewModel.events) { event ->
            when (event) {
                is LoginEvent.LoginSuccess -> onLoginSuccess()
                is LoginEvent.ShowRecoverModal -> isRecoverModalOpen = true
            }
        }

        BackHandler(enabled = isTermsSheetOpen) { isTermsSheetOpen = false }

        EmailLoginScreen(
            loginViewModel = loginViewModel,
            showRecoverModal = isRecoverModalOpen,
            onDismissRecoverModal = { isRecoverModalOpen = false },
            onSignUpClick = { isTermsSheetOpen = true },
            onResetPasswordClick = { navigator.navigate(ResetPasswordKey) },
            onLoginSuccess = onLoginSuccess,
        )

        TermsAgreementSheet(
            visible = isTermsSheetOpen,
            state = TermsAgreementState(
                agreeTerms = signUpState.signUpForm.agreeTerms,
                agreePrivacy = signUpState.signUpForm.agreePrivacy,
                agreeMarketing = signUpState.signUpForm.agreeMarketing,
            ),
            event = TermsAgreementEvent(
                onAgreeTermsChange = { signUpViewModel.onAction(SignUpAction.AgreeTermsChanged(it)) },
                onAgreePrivacyChange = { signUpViewModel.onAction(SignUpAction.AgreePrivacyChanged(it)) },
                onAgreeMarketingChange = { signUpViewModel.onAction(SignUpAction.AgreeMarketingChanged(it)) },
                onClose = { isTermsSheetOpen = false },
                onClickTerms = { navigator.navigate(SignUpServiceTermsKey) },
                onClickPrivacy = { navigator.navigate(SignUpPrivacyTermsKey) },
                onClickMarketing = { navigator.navigate(SignUpMarketingTermsKey) },
                onNext = {
                    // 여기서 새로 시작할 때만 비워, 초대를 처리하거나 뒤로 와도 인증하던 내용이 남게 함
                    emailAuthViewModel.onAction(EmailAuthAction.ClearStatus)
                    navigator.navigate(EmailVerificationKey)
                },
            ),
        )
    }
}

/**
 * 이메일 회원가입의 약관 상세와 입력 단계를 등록합니다.
 *
 * @param navigator 화면을 열고 닫을 때 사용하는 [AppNavigator]
 * @param onSignUpSuccess 가입이 끝나 로그인된 뒤 호출되는 콜백
 */
private fun EntryProviderScope<NavKey>.emailSignUpEntries(
    navigator: AppNavigator,
    onSignUpSuccess: () -> Unit,
) {
    val parent = sharedViewModelParent(sharedContentKey<EmailLoginKey>())
    val goBack: () -> Unit = { navigator.goBack() }
    val restartLogin: () -> Unit = { navigator.goBackTo(LoginKey) }

    // ===== 약관 상세 =====

    entry<SignUpServiceTermsKey>(metadata = parent) {
        val viewModel = sharedSignUpViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()

        ServiceTermsScreen(
            alreadyAgreed = state.signUpForm.agreeTerms,
            onBackClicked = goBack,
            onAgreeClicked = {
                viewModel.onAction(SignUpAction.AgreeTermsChanged(true))
                goBack()
            },
        )
    }

    entry<SignUpPrivacyTermsKey>(metadata = parent) {
        val viewModel = sharedSignUpViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()

        PrivacyTermsScreenFixed(
            alreadyAgreed = state.signUpForm.agreePrivacy,
            onBackClicked = goBack,
            onAgreeClicked = {
                viewModel.onAction(SignUpAction.AgreePrivacyChanged(true))
                goBack()
            },
        )
    }

    entry<SignUpMarketingTermsKey>(metadata = parent) {
        val viewModel = sharedSignUpViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()

        MarketingTermsScreenComposable(
            alreadyAgreed = state.signUpForm.agreeMarketing,
            onBackClicked = goBack,
            onAgreeClicked = {
                viewModel.onAction(SignUpAction.AgreeMarketingChanged(true))
                goBack()
            },
        )
    }

    // ===== 입력 단계 =====

    entry<EmailVerificationKey>(metadata = parent) {
        SignUpStep(onAgreementMissing = restartLogin) { signUpViewModel ->
            EmailVerificationScreen(
                onBackClick = goBack,
                onNavigateToPassword = { navigator.navigate(SignUpPasswordKey) },
                // 소셜 로그인으로 가입한 이메일이면 소셜 버튼이 있는 첫 화면으로 안내
                onNavigateToLogin = restartLogin,
                viewModel = hiltViewModel(LocalSharedViewModelStoreOwner.current),
                signUpViewModel = signUpViewModel,
            )
        }
    }

    entry<SignUpPasswordKey>(metadata = parent) {
        SignUpStep(onAgreementMissing = restartLogin) { signUpViewModel ->
            SignUpPasswordScreen(
                onBackClick = goBack,
                onNavigateToNickname = { navigator.navigate(SignUpNicknameKey) },
                signUpViewModel = signUpViewModel,
            )
        }
    }

    entry<SignUpNicknameKey>(metadata = parent) {
        SignUpStep(onAgreementMissing = restartLogin) { signUpViewModel ->
            SignUpNicknameScreen(
                onBackClick = goBack,
                onNavigateToGender = { navigator.navigate(SignUpGenderKey) },
                signUpViewModel = signUpViewModel,
            )
        }
    }

    entry<SignUpGenderKey>(metadata = parent) {
        SignUpStep(onAgreementMissing = restartLogin) { signUpViewModel ->
            SignUpGenderScreen(
                onBackClick = goBack,
                onNavigateToJob = { navigator.navigate(SignUpJobKey) },
                signUpViewModel = signUpViewModel,
            )
        }
    }

    entry<SignUpJobKey>(metadata = parent) {
        SignUpStep(onAgreementMissing = restartLogin) { signUpViewModel ->
            SignUpJobScreen(
                onBackClick = goBack,
                onNavigateToPurpose = { navigator.navigate(SignUpPurposeKey) },
                signUpViewModel = signUpViewModel,
            )
        }
    }

    entry<SignUpPurposeKey>(metadata = parent) {
        SignUpStep(onAgreementMissing = restartLogin) { signUpViewModel ->
            InterestPurposeScreen(
                onBackClick = goBack,
                onNavigateToInterest = { navigator.navigate(SignUpInterestKey) },
                signUpViewModel = signUpViewModel,
            )
        }
    }

    entry<SignUpInterestKey>(metadata = parent) {
        SignUpStep(onAgreementMissing = restartLogin) { signUpViewModel ->
            InterestContentScreen(
                onBackClick = goBack,
                onSignUpSuccess = onSignUpSuccess,
                signUpViewModel = signUpViewModel,
            )
        }
    }
}

/**
 * 소셜 회원가입의 약관 동의와 약관 상세, 입력 단계를 등록합니다.
 *
 * @param navigator 화면을 열고 닫을 때 사용하는 [AppNavigator]
 * @param onSignUpSuccess 가입이 끝나 로그인된 뒤 호출되는 콜백
 */
private fun EntryProviderScope<NavKey>.socialSignUpEntries(
    navigator: AppNavigator,
    onSignUpSuccess: () -> Unit,
) {
    val parent = sharedViewModelParent(sharedContentKey<SocialTermsKey>())
    val goBack: () -> Unit = { navigator.goBack() }
    val restartLogin: () -> Unit = { navigator.goBackTo(LoginKey) }

    entry<SocialTermsKey>(clazzContentKey = { sharedContentKey<SocialTermsKey>() }) { key ->
        val viewModel: SocialAuthViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()

        // 시트 뒤에 보이는 배경. 로그인은 이미 끝났으므로 버튼을 막음
        LoginScreen(
            viewModel = viewModel,
            buttonsEnabled = false,
            onNavigateToEmailLogin = {},
            onNavigateToSocialOnboarding = { _, _ -> },
            logoSlot = {
                Image(
                    painter = painterResource(id = R.drawable.img_login_logo),
                    contentDescription = "LinkU Logo",
                    modifier = Modifier
                        .width(150.dp)
                        .height(106.dp),
                    contentScale = ContentScale.Fit,
                )
            },
        )

        // 약관에 동의하지 않으면 가입을 취소하는 것이므로, 시트만 닫지 않고 화면을 함께 닫음
        TermsAgreementSheet(
            visible = true,
            state = TermsAgreementState(
                agreeTerms = state.socialLoginForm.agreeTerms,
                agreePrivacy = state.socialLoginForm.agreePrivacy,
                agreeMarketing = state.socialLoginForm.agreeMarketing,
            ),
            event = TermsAgreementEvent(
                onAgreeTermsChange = { viewModel.onAction(SocialAuthAction.AgreeTermsChanged(it)) },
                onAgreePrivacyChange = { viewModel.onAction(SocialAuthAction.AgreePrivacyChanged(it)) },
                onAgreeMarketingChange = { viewModel.onAction(SocialAuthAction.AgreeMarketingChanged(it)) },
                onClose = goBack,
                onClickTerms = { navigator.navigate(SocialServiceTermsKey) },
                onClickPrivacy = { navigator.navigate(SocialPrivacyTermsKey) },
                onClickMarketing = { navigator.navigate(SocialMarketingTermsKey) },
                onNext = {
                    // 가입을 요청하는 관심사 단계까지 함께 쓰는 ViewModel에 맡김
                    viewModel.onAction(
                        SocialAuthAction.SignUpStarted(
                            socialToken = key.socialToken,
                            loginType = key.loginType,
                        ),
                    )
                    navigator.navigate(SocialNicknameKey)
                },
            ),
        )
    }

    // ===== 약관 상세 =====

    entry<SocialServiceTermsKey>(metadata = parent) {
        val viewModel = sharedSocialAuthViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()

        ServiceTermsScreen(
            alreadyAgreed = state.socialLoginForm.agreeTerms,
            onBackClicked = goBack,
            onAgreeClicked = {
                viewModel.onAction(SocialAuthAction.AgreeTermsChanged(true))
                goBack()
            },
        )
    }

    entry<SocialPrivacyTermsKey>(metadata = parent) {
        val viewModel = sharedSocialAuthViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()

        PrivacyTermsScreenFixed(
            alreadyAgreed = state.socialLoginForm.agreePrivacy,
            onBackClicked = goBack,
            onAgreeClicked = {
                viewModel.onAction(SocialAuthAction.AgreePrivacyChanged(true))
                goBack()
            },
        )
    }

    entry<SocialMarketingTermsKey>(metadata = parent) {
        val viewModel = sharedSocialAuthViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()

        MarketingTermsScreenComposable(
            alreadyAgreed = state.socialLoginForm.agreeMarketing,
            onBackClicked = goBack,
            onAgreeClicked = {
                viewModel.onAction(SocialAuthAction.AgreeMarketingChanged(true))
                goBack()
            },
        )
    }

    // ===== 입력 단계 =====

    entry<SocialNicknameKey>(metadata = parent) {
        SocialSignUpStep(onAgreementMissing = restartLogin) { viewModel ->
            SocialNicknameScreen(
                onBackClick = goBack,
                onNavigateToGender = { navigator.navigate(SocialGenderKey) },
                viewModel = viewModel,
            )
        }
    }

    entry<SocialGenderKey>(metadata = parent) {
        SocialSignUpStep(onAgreementMissing = restartLogin) { viewModel ->
            SocialGenderScreen(
                onBackClick = goBack,
                onNavigateToJob = { navigator.navigate(SocialJobKey) },
                viewModel = viewModel,
            )
        }
    }

    entry<SocialJobKey>(metadata = parent) {
        SocialSignUpStep(onAgreementMissing = restartLogin) { viewModel ->
            SocialJobScreen(
                onBackClick = goBack,
                onNavigateToPurpose = { navigator.navigate(SocialPurposeKey) },
                viewModel = viewModel,
            )
        }
    }

    entry<SocialPurposeKey>(metadata = parent) {
        SocialSignUpStep(onAgreementMissing = restartLogin) { viewModel ->
            SocialPurposeScreen(
                onBackClick = goBack,
                onNavigateToInterest = { navigator.navigate(SocialInterestKey) },
                viewModel = viewModel,
            )
        }
    }

    entry<SocialInterestKey>(metadata = parent) {
        SocialSignUpStep(onAgreementMissing = restartLogin) { viewModel ->
            SocialInterestScreen(
                onBackClick = goBack,
                viewModel = viewModel,
                onComplete = onSignUpSuccess,
            )
        }
    }
}

/** 이메일 로그인 화면이 가진 회원가입 ViewModel을 얻습니다. */
@Composable
private fun sharedSignUpViewModel(): SharedSignUpViewModel =
    hiltViewModel(LocalSharedViewModelStoreOwner.current)

/** 소셜 약관 동의 화면이 가진 소셜 가입 ViewModel을 얻습니다. */
@Composable
private fun sharedSocialAuthViewModel(): SocialAuthViewModel =
    hiltViewModel(LocalSharedViewModelStoreOwner.current)

/**
 * 이메일 가입의 입력 단계 하나를 그립니다.
 *
 * @param onAgreementMissing 필수 약관에 동의한 기록이 없을 때의 콜백
 * @param content 단계 화면. 함께 쓰는 회원가입 ViewModel을 전달받음
 */
@Composable
private fun SignUpStep(
    onAgreementMissing: () -> Unit,
    content: @Composable (SharedSignUpViewModel) -> Unit,
) {
    val viewModel = sharedSignUpViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    RequireAgreement(
        isAgreed = state.signUpForm.agreeTerms && state.signUpForm.agreePrivacy,
        onMissing = onAgreementMissing,
    ) {
        content(viewModel)
    }
}

/**
 * 소셜 가입의 입력 단계 하나를 그립니다.
 *
 * @param onAgreementMissing 필수 약관에 동의한 기록이 없을 때의 콜백
 * @param content 단계 화면. 함께 쓰는 소셜 가입 ViewModel을 전달받음
 */
@Composable
private fun SocialSignUpStep(
    onAgreementMissing: () -> Unit,
    content: @Composable (SocialAuthViewModel) -> Unit,
) {
    val viewModel = sharedSocialAuthViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    RequireAgreement(
        isAgreed = state.socialLoginForm.agreeTerms && state.socialLoginForm.agreePrivacy,
        onMissing = onAgreementMissing,
    ) {
        content(viewModel)
    }
}

/**
 * 필수 약관에 동의한 기록이 있을 때만 가입 단계를 그립니다.
 *
 * 시스템이 앱을 종료했다가 되살리면 화면 기록은 남지만 ViewModel의 입력은 사라집니다. 비밀번호를 저장해 두지
 * 않으므로 이어서 가입할 수 없어, 처음부터 다시 시작하게 합니다.
 *
 * @param isAgreed 필수 약관에 모두 동의했는지 여부
 * @param onMissing 동의한 기록이 없을 때의 콜백
 * @param content 가입 단계 화면
 */
@Composable
private fun RequireAgreement(
    isAgreed: Boolean,
    onMissing: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (isAgreed) {
        content()
    } else {
        LaunchedEffect(Unit) { onMissing() }
    }
}
