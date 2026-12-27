package com.linku.login.presentation.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.designsystem.R
import com.linku.core.designsystem.util.LocalStatusBarDarkIcons
import com.linku.core.designsystem.util.SystemBarIcons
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
import com.linku.login.presentation.viewmodel.EmailAuthViewModel
import com.linku.login.presentation.viewmodel.LoginViewModel
import com.linku.login.presentation.viewmodel.SignUpViewModel
import com.linku.login.presentation.viewmodel.SocialAuthViewModel
import com.linku.login.presentation.viewmodel.state.LoginEvent
import com.linku.login.presentation.viewmodel.state.SignUpAction
import com.linku.login.presentation.viewmodel.state.SocialAuthAction
import timber.log.Timber

/**
 * 로그인과 회원가입 화면을 조립하고 현재 화면에 맞는 시스템 바 아이콘 색을 정합니다.
 *
 * @param onLoginSuccess 로그인이나 회원가입이 끝나 토큰이 저장된 뒤 호출되는 콜백
 * @param loginViewModel 이메일 로그인 상태와 로그인 이벤트를 제공하는 ViewModel
 */
@Composable
fun LoginApp(
    onLoginSuccess: () -> Unit,
    loginViewModel: LoginViewModel,
) {
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route

    // 로그인과 소셜 가입의 약관 동의 화면만 그라데이션이라 흰 아이콘을 씀.
    // 첫 라우트가 정해지기 전은 시작 화면인 로그인과 같게 다룸
    val defaultDarkIcons = when (currentRoute) {
        null, "login", "social_login_gate" -> false
        else -> true
    }

    // 기본색이 바뀌면 새 상태 객체를 만들어, 이전 화면의 onDispose가 되돌린 값이
    // 현재 화면의 아이콘 색을 덮어쓰지 못하게 함
    val statusBarDarkIcons = remember(defaultDarkIcons) { mutableStateOf(defaultDarkIcons) }

    SystemBarIcons(
        statusBarDarkIcons = statusBarDarkIcons.value,
        // 약관 동의 시트는 흰 배경이 시스템 내비게이션 바 뒤까지 이어지므로 검은 아이콘을 씀
        navigationBarDarkIcons = currentRoute == "social_login_gate" || statusBarDarkIcons.value,
    )

    CompositionLocalProvider(LocalStatusBarDarkIcons provides statusBarDarkIcons) {
        LoginNavHost(
            navController = navController,
            onLoginSuccess = onLoginSuccess,
            loginViewModel = loginViewModel,
        )
    }
}

/**
 * 로그인과 회원가입 화면을 내비게이션 그래프에 등록하고 로그인 이벤트를 처리합니다.
 *
 * @param navController 로그인 플로우 안의 화면 전환에 사용할 내비게이션 컨트롤러
 * @param onLoginSuccess 로그인이나 회원가입이 끝나 토큰이 저장된 뒤 호출되는 콜백
 * @param loginViewModel 이메일 로그인 상태와 로그인 이벤트를 제공하는 ViewModel
 */
@Composable
private fun LoginNavHost(
    navController: NavHostController,
    onLoginSuccess: () -> Unit,
    loginViewModel: LoginViewModel,
) {
    // 탈퇴 유예기간(INACTIVE) 계정 복구 모달 표시 여부. 단순 1회성 이벤트라 uiState가 아닌
    // 이벤트(ShowRecoverModal)로 받아서 여기서 remember 상태로만 관리함.
    var showRecoverModal by remember { mutableStateOf(false) }

    // 로그인 이벤트는 오직 LoginApp에서만 수집.
    // 자동 로그인 성공/실패는 SplashViewModel이 판단해 스플래시가 직접 라우팅하므로
    // 여기서는 다루지 않음 - LoginApp은 자동 로그인 시점엔 아직 컴포즈되지 않아 이 채널로 보내면
    // 이벤트가 버퍼에 쌓였다가, 로그아웃/탈퇴 후 LoginApp이 뒤늦게 재구성될 때 그 오래된 이벤트를
    // 받아 엉뚱하게 홈으로 되돌아가는 문제가 있었음.
    ObserveAsEvents(loginViewModel.events) { event ->
        when (event) {
            is LoginEvent.LoginSuccess -> onLoginSuccess()
            is LoginEvent.ShowRecoverModal -> showRecoverModal = true
        }
    }


    NavHost(
        navController = navController,
        startDestination = "auth_graph",
        // 기본 트랜지션 애니메이션 제거
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
    ) {

        // 이메일 인증으로 로그인하기.
        navigation(
            route = "auth_graph",
            startDestination = "login"
        ) {

            //authComposable: NavEntryHelper로 분리된 rememberAuthParentEntry 사용
            fun authComposable(
                route: String,
                content: @Composable (NavBackStackEntry) -> Unit
            ) {
                composable(route) { entry ->
                    val parentEntry = rememberAuthParentEntry(navController, entry)
                    if (parentEntry == null) {
                        NavigateToLoginOnError(navController) // NavEntryHelper에서 import
                    } else {
                        content(parentEntry)
                    }
                }
            }

            // 1. 로그인
            authComposable("login") { parentEntry ->
                // 추가함 :  parentEntry → auth_graph 전체를 범위로 하는 ViewModel 로그인 상태가 화면 전환 중에도 유지됨.
                val socialAuthVm: SocialAuthViewModel = hiltViewModel(parentEntry)
                val skipAnimation =
                    parentEntry.savedStateHandle.get<Boolean>("skip_login_animation") ?: false

                LaunchedEffect(skipAnimation) {
                    if (skipAnimation) parentEntry.savedStateHandle["skip_login_animation"] = false
                }

                AnimatedLoginScreen(
                    skipAnimation = skipAnimation,
                    viewModel = socialAuthVm,
                    onLoginSuccess = onLoginSuccess,
                    onNavigateToEmailLogin = {
                        parentEntry.savedStateHandle["show_terms_sheet"] = false
                        navController.navigate("email_login")
                    },
                    onNavigateToSocialOnboarding = { token, loginType ->
                        // TEMP 신규 사용자 감지 시 소셜 온보딩 하위 그래프 세션 인입
                        navController.navigate("social_auth_graph") {
                            launchSingleTop = true
                        }
                        navController.getBackStackEntry("social_auth_graph").savedStateHandle.apply {
                            set("socialToken", token)
                            // social_auth_graph는 auth_graph와 별도의 SocialAuthViewModel 인스턴스를 쓰므로
                            // 로그인 수단(카카오/구글)을 여기로 같이 넘겨야 completeSocialProfile()에서 유실 안 됨.
                            set("socialLoginType", loginType)
                        }
                    },
                    onAnimationSkipHandled = {
                        parentEntry.savedStateHandle.remove<Boolean>("skip_login_animation")
                    }
                )
            }

            // 2. 이메일 로그인 + 약관 바텀시트
            authComposable("email_login") { parentEntry ->
                Timber.tag("LoginApp").d("email_login: $parentEntry")
                val signUpVm: SignUpViewModel = hiltViewModel(parentEntry)
                val signUpUiState by signUpVm.state.collectAsStateWithLifecycle()
                val showTermsSheet by parentEntry.savedStateHandle
                    .getStateFlow("show_terms_sheet", false)
                    .collectAsStateWithLifecycle()

                BackHandler(enabled = showTermsSheet) {
                    parentEntry.savedStateHandle["show_terms_sheet"] = false
                }

                EmailLoginScreen(
                    loginViewModel = loginViewModel,
                    showRecoverModal = showRecoverModal,
                    onDismissRecoverModal = { showRecoverModal = false },
                    onSignUpClick = {
                        parentEntry.savedStateHandle["show_terms_sheet"] = true
                    },
                    onResetPasswordClick = {
                        navController.navigate("reset_password")
                    },
                    onLoginSuccess = onLoginSuccess
                )

                TermsAgreementSheet(
                    visible = showTermsSheet,
                    state = TermsAgreementState(
                        agreeTerms = signUpUiState.signUpForm.agreeTerms,
                        agreePrivacy = signUpUiState.signUpForm.agreePrivacy,
                        agreeMarketing = signUpUiState.signUpForm.agreeMarketing,
                    ),
                    event = TermsAgreementEvent(
                        onAgreeTermsChange = { signUpVm.onAction(SignUpAction.AgreeTermsChanged(it)) },
                        onAgreePrivacyChange = { signUpVm.onAction(SignUpAction.AgreePrivacyChanged(it)) },
                        onAgreeMarketingChange = { signUpVm.onAction(SignUpAction.AgreeMarketingChanged(it)) },
                        onClose = { parentEntry.savedStateHandle["show_terms_sheet"] = false },
                        onClickTerms = {
                            parentEntry.savedStateHandle["show_terms_sheet"] = false
                            navController.navigate("terms/service")
                        },
                        onClickPrivacy = {
                            parentEntry.savedStateHandle["show_terms_sheet"] = false
                            navController.navigate("terms/privacy")
                        },
                        onClickMarketing = {
                            parentEntry.savedStateHandle["show_terms_sheet"] = false
                            navController.navigate("terms/marketing")
                        },
                        onNext = {
                            navController.navigate("email_verification") {
                                launchSingleTop = true
                            }
                        },
                    )
                )
            }

            // 3. 약관 상세 - 반복되는 부분은 helper로 뺌.
            val termsSteps = listOf(
                "terms/service" to SignUpAction.AgreeTermsChanged(true),
                "terms/privacy" to SignUpAction.AgreePrivacyChanged(true),
                "terms/marketing" to SignUpAction.AgreeMarketingChanged(true)
            )

            termsSteps.forEach { (route, agreeAction) ->
                authComposable(route) { parentEntry ->
                    val vm: SignUpViewModel = hiltViewModel(parentEntry)

                    val signUpUiState by vm.state.collectAsStateWithLifecycle()

                    val onBack: () -> Unit = {
                        parentEntry.savedStateHandle["show_terms_sheet"] = true
                        navController.popBackStack()
                    }
                    BackHandler { onBack() }

                    when (route) {
                        "terms/service" -> ServiceTermsScreen(
                            alreadyAgreed = signUpUiState.signUpForm.agreeTerms,
                            onBackClicked = onBack,
                            onAgreeClicked = { vm.onAction(agreeAction); onBack() }
                        )

                        "terms/privacy" -> PrivacyTermsScreenFixed(
                            alreadyAgreed = signUpUiState.signUpForm.agreePrivacy,
                            onBackClicked = onBack,
                            onAgreeClicked = { vm.onAction(agreeAction); onBack() }
                        )

                        "terms/marketing" -> MarketingTermsScreenComposable(
                            alreadyAgreed = signUpUiState.signUpForm.agreeMarketing,
                            onBackClicked = onBack,
                            onAgreeClicked = { vm.onAction(agreeAction); onBack() }
                        )
                    }
                }
            }

            // 4. 이메일 인증
            authComposable("email_verification") { parentEntry ->
                val emailVm: EmailAuthViewModel = hiltViewModel(parentEntry)
                val signUpVm: SignUpViewModel = hiltViewModel(parentEntry)

                EmailVerificationScreen(
                    onBackClick = {
                        parentEntry.savedStateHandle["skip_login_animation"] = true
                        navController.popBackStack()
                    },
                    onNavigateToPassword = {
                        navController.navigate("sign_up_password") {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToLogin = {
                        // 이미 소셜 로그인으로 가입된 이메일 안내 후 소셜 로그인이 가능한
                        // LoginScreen("login")으로 돌아감. "login"은 auth_graph의 시작
                        // 목적지라 항상 백스택에 있으므로 popBackStack으로 되돌아갈 수 있음.
                        navController.popBackStack("login", inclusive = false)
                    },
                    viewModel = emailVm,
                    signUpViewModel = signUpVm
                )
            }

            // 5. 회원가입 단계
            authComposable("sign_up_password") { parentEntry ->
                val signUpVm: SignUpViewModel = hiltViewModel(parentEntry)

                SignUpPasswordScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onNavigateToNickname = {
                        navController.navigate("sign_up_nickname") { launchSingleTop = true }
                    },
                    signUpViewModel = signUpVm
                )
            }

            authComposable("sign_up_nickname") { parentEntry ->
                val signUpVm: SignUpViewModel = hiltViewModel(parentEntry)

                SignUpNicknameScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onNavigateToGender = {
                        navController.navigate("sign_up_gender") { launchSingleTop = true }
                    },
                    signUpViewModel = signUpVm
                )
            }

            authComposable("sign_up_gender") { parentEntry ->
                val signUpVm: SignUpViewModel = hiltViewModel(parentEntry)
                SignUpGenderScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onNavigateToJob = {
                        navController.navigate("sign_up_job") { launchSingleTop = true }
                    },
                    signUpViewModel = signUpVm
                )
            }

            authComposable("sign_up_job") { parentEntry ->
                val signUpVm: SignUpViewModel = hiltViewModel(parentEntry)

                SignUpJobScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onNavigateToPurpose = {
                        navController.navigate("sign_up_purpose") { launchSingleTop = true }
                    },
                    signUpViewModel = signUpVm
                )
            }

            authComposable("sign_up_purpose") { parentEntry ->
                val signUpVm: SignUpViewModel = hiltViewModel(parentEntry)

                InterestPurposeScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onNavigateToInterest = {
                        navController.navigate("sign_up_interest") { launchSingleTop = true }
                    },
                    signUpViewModel = signUpVm
                )
            }

            authComposable("sign_up_interest") { parentEntry ->
                val signUpVm: SignUpViewModel = hiltViewModel(parentEntry)

                InterestContentScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    // 회원가입 API 성공 시 토큰 저장(자동 로그인)까지 리포지토리에서 이미 끝난 상태.
                    // 소셜 회원가입(sign_up_interest 아래 social_interest)과 동일하게 상위의 로그인 성공 콜백을 그대로 재사용해서 홈으로 이동.
                    onSignUpSuccess = onLoginSuccess,
                    signUpViewModel = signUpVm
                )
            }

            composable("reset_password") {
                ResetPasswordScreen(
                    onNavigateToEmailLogin = {
                        navController.navigate("email_login") {
                            popUpTo("reset_password") { inclusive = true }
                        }
                    },
                    onNavigateToLogin = {
                        // 이미 소셜 로그인으로 가입된 이메일 안내 후 소셜 로그인이 가능한
                        // LoginScreen("login")으로 돌아감. "login"은 auth_graph의 시작
                        // 목적지라 항상 백스택에 있으므로 popBackStack으로 되돌아갈 수 있음.
                        navController.popBackStack("login", inclusive = false)
                    }
                )
            }
        }

        navigation(
            route = "social_auth_graph",
            startDestination = "social_login_gate"
        ) {

            fun socialComposable(
                route: String,
                content: @Composable (parentEntry: NavBackStackEntry, entry: NavBackStackEntry) -> Unit
            ) {
                composable(route) { entry ->
                    // rememberSocialParentEntry: try-catch로 안전 처리 (NavEntryHelper.kt)
                    // social_auth_graph가 백스택에 없으면 null → 로그인으로 복귀
                    val parentEntry = rememberSocialParentEntry(navController, entry)
                    if (parentEntry == null) {
                        NavigateToLoginOnError(navController)
                    } else {
                        content(parentEntry, entry)
                    }
                }
            }


            // 약관 게이트
            socialComposable("social_login_gate") { parentEntry, entry ->
                val socialAuthVm: SocialAuthViewModel = hiltViewModel(parentEntry)
                val socialAuthUiState by socialAuthVm.state.collectAsStateWithLifecycle()
                val showTermsSheet by entry.savedStateHandle
                    .getStateFlow("show_terms_sheet", true)
                    .collectAsStateWithLifecycle()

                // 약관 동의를 거부(뒤로가기)한 것은 곧 이 소셜(카카오/구글) 가입 자체를 취소한다는
                // 뜻이므로, 시트만 닫으면 버튼이 모두 비활성화된 LoginScreen만 남아 먹통처럼 보임.
                // 최초 로그인 화면으로 완전히 되돌아가 다른 수단(구글/이메일)을 바로 쓸 수 있게 함.
                BackHandler(enabled = showTermsSheet) {
                    navController.popBackStack()
                }

                LoginScreen(
                    viewModel = socialAuthVm,
                    onLoginSuccess = onLoginSuccess,
                    buttonsEnabled = false,  // 버튼 비활성화
                    onNavigateToEmailLogin = {
                        navController.navigate("email_login")
                    },
                    onNavigateToSocialOnboarding = { token, loginType ->
                        // TEMP 유저 효과 발생 시 내비게이션 흐름 및 세션 전달을 그래프가 제어합니다.
                        navController.navigate("social_auth_graph") {
                            launchSingleTop = true
                        }
                        navController.getBackStackEntry("social_auth_graph").savedStateHandle.apply {
                            set("socialToken", token)
                            set("socialLoginType", loginType)
                        }
                    },
                    logoSlot = {
                        Image(
                            painter = painterResource(id = R.drawable.img_login_logo),
                            contentDescription = "LinkU Logo",
                            modifier = Modifier
                                .width(150.dp)
                                .height(106.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                )


                TermsAgreementSheet(
                    visible = showTermsSheet,
                    state = TermsAgreementState(
                        agreeTerms = socialAuthUiState.socialLoginForm.agreeTerms,
                        agreePrivacy = socialAuthUiState.socialLoginForm.agreePrivacy,
                        agreeMarketing = socialAuthUiState.socialLoginForm.agreeMarketing,
                    ),
                    event = TermsAgreementEvent(
                        onAgreeTermsChange = { socialAuthVm.onAction(SocialAuthAction.AgreeTermsChanged(it)) },
                        onAgreePrivacyChange = { socialAuthVm.onAction(SocialAuthAction.AgreePrivacyChanged(it)) },
                        onAgreeMarketingChange = { socialAuthVm.onAction(SocialAuthAction.AgreeMarketingChanged(it)) },
                        onClose = { navController.popBackStack() },
                        onClickTerms = {
                            entry.savedStateHandle["show_terms_sheet"] = false
                            navController.navigate("social_terms/service")
                        },
                        onClickPrivacy = {
                            entry.savedStateHandle["show_terms_sheet"] = false
                            navController.navigate("social_terms/privacy")
                        },
                        onClickMarketing = {
                            entry.savedStateHandle["show_terms_sheet"] = false
                            navController.navigate("social_terms/marketing")
                        },
                        onNext = {
                            navController.navigate("social_nickname") {
                                launchSingleTop = true
                            }
                        },
                    )
                )
            }

            // 소셜 약관 상세 (auth_graph의 termsSteps와 동일한 패턴으로 반복 제거)
            val socialTermsSteps = listOf(
                "social_terms/service" to SocialAuthAction.AgreeTermsChanged(true),
                "social_terms/privacy" to SocialAuthAction.AgreePrivacyChanged(true),
                "social_terms/marketing" to SocialAuthAction.AgreeMarketingChanged(true)
            )

            socialTermsSteps.forEach { (route, agreeAction) ->
                socialComposable(route) { parentEntry, _ ->
                    val vm: SocialAuthViewModel = hiltViewModel(parentEntry)
                    val socialAuthUiState by vm.state.collectAsStateWithLifecycle()
                    val onBack: () -> Unit = {
                        navController.popBackStack()
                        navController.currentBackStackEntry
                            ?.savedStateHandle
                            ?.set("show_terms_sheet", true)
                    }
                    BackHandler { onBack() }

                    when (route) {
                        "social_terms/service" -> ServiceTermsScreen(
                            alreadyAgreed = socialAuthUiState.socialLoginForm.agreeTerms,
                            onBackClicked = onBack,
                            onAgreeClicked = { vm.onAction(agreeAction); onBack() }
                        )

                        "social_terms/privacy" -> PrivacyTermsScreenFixed(
                            alreadyAgreed = socialAuthUiState.socialLoginForm.agreePrivacy,
                            onBackClicked = onBack,
                            onAgreeClicked = { vm.onAction(agreeAction); onBack() }
                        )

                        "social_terms/marketing" -> MarketingTermsScreenComposable(
                            alreadyAgreed = socialAuthUiState.socialLoginForm.agreeMarketing,
                            onBackClicked = onBack,
                            onAgreeClicked = { vm.onAction(agreeAction); onBack() }
                        )
                    }
                }
            }

            // 소셜 회원가입 입력 플로우
            socialComposable("social_nickname") { parentEntry, _ ->
                val vm: SocialAuthViewModel = hiltViewModel(parentEntry)

                SocialNicknameScreen(
                    onBackClick = { navController.popBackStack() },
                    onNavigateToGender = {
                        navController.navigate("social_gender") {
                            launchSingleTop = true
                        }
                    },
                    viewModel = vm
                )
            }

            socialComposable("social_gender") { parentEntry, _ ->
                val vm: SocialAuthViewModel = hiltViewModel(parentEntry)
                SocialGenderScreen(
                    onBackClick = { navController.popBackStack() },
                    onNavigateToJob = {
                        navController.navigate("social_job") {
                            launchSingleTop = true
                        }
                    },
                    viewModel = vm
                )
            }

            socialComposable("social_job") { parentEntry, _ ->
                val vm: SocialAuthViewModel = hiltViewModel(parentEntry)
                SocialJobScreen(
                    onBackClick = { navController.popBackStack() },
                    onNavigateToPurpose = {
                        navController.navigate("social_purpose") {
                            launchSingleTop = true
                        }
                    },
                    viewModel = vm
                )
            }

            socialComposable("social_purpose") { parentEntry, _ ->
                val vm: SocialAuthViewModel = hiltViewModel(parentEntry)
                SocialPurposeScreen(
                    onBackClick = { navController.popBackStack() },
                    onNavigateToInterest = {
                        navController.navigate("social_interest") {
                            launchSingleTop = true
                        }
                    },
                    viewModel = vm
                )
            }

            socialComposable("social_interest") { parentEntry, _ ->
                val vm: SocialAuthViewModel = hiltViewModel(parentEntry)
                val socialToken = parentEntry.savedStateHandle.get<String>("socialToken") ?: ""
                // 로그인 화면에서 SavedStateHandle로 넘겨받음 - social_auth_graph는 auth_graph와
                // 별도의 SocialAuthViewModel 인스턴스를 쓰기 때문에 이 값을 직접 전달해야 함.
                val socialLoginType = parentEntry.savedStateHandle.get<LoginType>("socialLoginType")
                    ?: LoginType.NONE

                // 완료 버튼 클릭 시 completeSocialProfile API를 직접 호출하고, 응답 토큰으로
                // 자동 로그인 세션 저장까지 끝난 뒤 onComplete(=onLoginSuccess)로 바로 홈 이동.
                SocialInterestScreen(
                    onBackClick = { navController.popBackStack() },
                    viewModel = vm,
                    socialToken = socialToken,
                    socialLoginType = socialLoginType,
                    onComplete = onLoginSuccess
                )
            }
        }
    }
}



