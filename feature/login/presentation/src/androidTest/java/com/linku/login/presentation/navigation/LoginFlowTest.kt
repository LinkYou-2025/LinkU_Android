package com.linku.login.presentation.navigation

import androidx.activity.compose.setContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.util.LocalStatusBarDarkIcons
import com.linku.core.domain.model.auth.EmailCodeError
import com.linku.core.domain.model.auth.EmailVerifyError
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.Job
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.domain.model.auth.SignUpError
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.usecase.FakeAuthRepository
import com.linku.core.navigation.AppNavigator
import com.linku.core.navigation.NavigationState
import com.linku.core.navigation.key.EmailLoginKey
import com.linku.core.navigation.key.EmailVerificationKey
import com.linku.core.navigation.key.InvitationKey
import com.linku.core.navigation.key.LoginKey
import com.linku.core.navigation.key.ResetPasswordKey
import com.linku.core.navigation.key.SignUpGenderKey
import com.linku.core.navigation.key.SignUpInterestKey
import com.linku.core.navigation.key.SignUpNicknameKey
import com.linku.core.navigation.key.SignUpPasswordKey
import com.linku.core.navigation.key.SignUpServiceTermsKey
import com.linku.core.navigation.key.SocialInterestKey
import com.linku.core.navigation.key.SocialNicknameKey
import com.linku.core.navigation.key.SocialTermsKey
import com.linku.core.navigation.rememberNavigationEntries
import com.linku.core.navigation.rememberNavigationState
import com.linku.login.presentation.HiltTestActivity
import com.linku.login.presentation.R
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 로그인과 회원가입 화면을 실제로 조작해 이동과 입력 유지, 입력 정리를 검증합니다.
 *
 * 화면과 ViewModel, 화면 기록은 실제 구현을 쓰고 저장소만 가짜로 바꿉니다.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class LoginFlowTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<HiltTestActivity>()

    @Inject
    lateinit var authRepository: FakeAuthRepository

    private lateinit var navigation: NavigationState
    private lateinit var navigator: AppNavigator

    /** 로그인이나 가입이 끝났다고 앱에 알린 횟수 */
    private var successCount = 0

    /** 화면을 다시 만든 뒤에도 같은 자리에 그려 저장한 상태를 찾도록 한 곳에 둔 내용 */
    private val content: @Composable () -> Unit = {
        navigation = rememberNavigationState(LoginKey)
        navigator = remember(navigation) { AppNavigator(navigation) }

        ThemeProvider {
            CompositionLocalProvider(LocalStatusBarDarkIcons provides remember { mutableStateOf(true) }) {
                NavDisplay(
                    entries = rememberNavigationEntries(
                        state = navigation,
                        entryProvider = entryProvider {
                            loginEntries(navigator = navigator, onLoginSuccess = { successCount++ })
                            // 초대는 다른 기능의 화면이므로 위를 덮는 빈 화면으로 대신함
                            entry<InvitationKey> {}
                        },
                    ),
                    transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
                    popTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
                    predictivePopTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
                    onBack = { navigator.goBack() },
                )
            }
        }
    }

    @Before
    fun setUp() = hilt.inject()

    // ===== 이메일 회원가입 =====

    @Test
    fun 약관_상세를_보고_돌아오면_시트가_그대로_열려_있고_동의한_약관만_반영된다() {
        compose.setContent(content)
        openTermsSheet()

        // 동의하지 않고 돌아옴
        compose.onNodeWithText(SERVICE_TERMS).performClick()
        assertScreen(SignUpServiceTermsKey)
        compose.onNodeWithText(AGREE).assertIsNotEnabled()
        compose.onNodeWithContentDescription("뒤로가기").performClick()
        assertScreen(EmailLoginKey)
        compose.onNodeWithText(AGREE_ALL).assertIsDisplayed()

        // 끝까지 읽고 동의함
        compose.onNodeWithText(SERVICE_TERMS).performClick()
        compose.onNode(hasScrollAction())
            .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, Float.MAX_VALUE) }
        compose.onNodeWithText(AGREE).performClick()
        assertScreen(EmailLoginKey)
        compose.onNodeWithText(NEXT).assertIsNotEnabled()

        // 이미 동의한 약관은 다시 끝까지 읽지 않아도 됨
        compose.onNodeWithText(SERVICE_TERMS).performClick()
        compose.onNodeWithText(AGREE).assertIsEnabled()
    }

    @Test
    fun 단계를_차례로_마치면_입력한_내용으로_가입하고_뒤로_가면_입력이_남아_있다() {
        compose.setContent(content)
        startEmailSignUp()
        verifyEmail()
        enterPassword()
        enterNickname()
        assertScreen(SignUpGenderKey)

        // 닉네임, 비밀번호, 이메일 단계로 되돌아가도 입력이 남음
        pressBack()
        compose.onNode(hasSetTextAction()).assertTextContains(NICKNAME)
        pressBack()
        assertScreen(SignUpPasswordKey)
        compose.onNodeWithText(NEXT).assertIsEnabled()
        pressBack()
        assertScreen(EmailVerificationKey)
        compose.onNodeWithText(EMAIL).assertIsDisplayed()

        // 인증한 이메일은 다시 인증하지 않고 이어서 가입
        compose.onNodeWithText("인증하기").performClick()
        assertEquals(1, authRepository.calls.count { it.startsWith("verifyEmailCode") })
        clickNext()
        clickNext()
        selectProfile()

        assertScreen(SignUpInterestKey)
        clickNext()
        compose.runOnIdle {
            assertEquals(1, successCount)
            val request = authRepository.calls.last()
            assertTrue(request.startsWith("signUp:$NICKNAME,$EMAIL,$PASSWORD,FEMALE,"))
        }
    }

    @Test
    fun 닉네임이_중복되어_가입에_실패하면_같은_단계에_남고_입력한_닉네임이_유지된다() {
        authRepository.signUpResult = AppResult.Failure(SignUpError.DuplicateNickname)
        compose.setContent(content)
        startEmailSignUp()
        verifyEmail()
        enterPassword()
        enterNickname()
        selectProfile()

        clickNext()

        assertScreen(SignUpInterestKey)
        assertEquals(0, successCount)

        // 목적, 직업, 성별을 거쳐 닉네임 단계로 되돌아감
        repeat(4) { pressBack() }
        assertScreen(SignUpNicknameKey)
        compose.onNode(hasSetTextAction()).assertTextContains(NICKNAME)
    }

    @Test
    fun 서버가_인증_코드의_만료를_알리면_안내하고_다시_요청할_수_있다() {
        authRepository.verifyEmailCodeResult = AppResult.Failure(EmailVerifyError.Expired)
        compose.setContent(content)
        startEmailSignUp()
        compose.onNode(hasSetTextAction()).performTextInput(EMAIL)
        compose.onNodeWithText(SEND_CODE).performClick()
        compose.onNode(hasSetTextAction()).performTextInput("123456")
        compose.onNodeWithText("인증하기").performClick()

        assertScreen(EmailVerificationKey)
        compose.onNodeWithText(compose.activity.getString(R.string.login_email_code_expired))
            .assertIsDisplayed()

        compose.onNodeWithText("재요청").performClick()
        compose.runOnIdle {
            assertEquals(2, authRepository.calls.count { it.startsWith("sendEmailCode") })
        }
    }

    @Test
    fun 이미_소셜로_가입한_이메일이면_로그인_첫_화면으로_돌아간다() {
        authRepository.sendEmailCodeResult =
            AppResult.Failure(EmailCodeError.SocialAccount(listOf(LoginType.KAKAO)))
        compose.setContent(content)
        startEmailSignUp()

        compose.onNode(hasSetTextAction()).performTextInput(EMAIL)
        compose.onNodeWithText(SEND_CODE).performClick()
        compose.onNodeWithText("카카오 로그인 하러가기").performClick()

        assertScreen(LoginKey)
    }

    // ===== 비밀번호 재설정 =====

    @Test
    fun 재설정_메일을_보내고_이메일_로그인으로_돌아와_뒤로_가면_로그인_첫_화면이_열린다() {
        compose.setContent(content)
        openEmailLogin()
        compose.onNodeWithText("비밀번호 재설정").performClick()
        assertScreen(ResetPasswordKey)

        compose.onNode(hasSetTextAction()).performTextInput(EMAIL)
        compose.onNodeWithText("메일 보내기").performClick()
        compose.onNodeWithText("로그인 하러가기").performClick()
        assertScreen(EmailLoginKey)

        pressBack()
        assertScreen(LoginKey)
    }

    // ===== 가입 입력의 정리 =====

    @Test
    fun 가입을_그만두고_다시_시작하면_약관과_입력이_비어_있다() {
        compose.setContent(content)
        startEmailSignUp()
        verifyEmail()

        // 비밀번호, 이메일 단계를 닫고 시트와 이메일 로그인까지 닫음
        repeat(4) { pressBack() }
        assertScreen(LoginKey)

        openTermsSheet()
        compose.onNodeWithText(NEXT).assertIsNotEnabled()
        compose.onNodeWithText(AGREE_ALL).performClick()
        clickNext()
        compose.onNodeWithText(SEND_CODE).assertIsNotEnabled()
        compose.onNodeWithText(EMAIL).assertDoesNotExist()
    }

    @Test
    fun 가입하는_중에_앱이_종료되면_로그인_첫_화면에서_다시_시작한다() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent(content)
        startEmailSignUp()
        verifyEmail()
        enterPassword()
        assertScreen(SignUpNicknameKey)

        restoration.emulateSavedInstanceStateRestore()

        assertScreen(LoginKey)
        openTermsSheet()
        compose.onNodeWithText(NEXT).assertIsNotEnabled()
    }

    @Test
    fun 가입하는_중에_화면_설정이_바뀌어도_단계와_입력이_남아_있다() {
        compose.setContent(content)
        startEmailSignUp()
        verifyEmail()
        enterPassword()
        compose.onNode(hasSetTextAction()).performTextInput(NICKNAME)

        compose.activityRule.scenario.recreate()
        compose.activityRule.scenario.onActivity { it.setContent(content = content) }

        assertScreen(SignUpNicknameKey)
        compose.onNode(hasSetTextAction()).assertTextContains(NICKNAME)
        pressBack()
        compose.onNodeWithText(NEXT).assertIsEnabled()
    }

    @Test
    fun 가입하는_중에_연_초대에서_로그인이_필요하면_보던_단계와_입력으로_돌아온다() {
        compose.setContent(content)
        startEmailSignUp()
        verifyEmail()
        enterPassword()
        compose.onNode(hasSetTextAction()).performTextInput(NICKNAME)

        compose.runOnIdle { navigator.openInvitation("invitation-token") }
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
        compose.runOnIdle { navigator.openLogin() }

        assertScreen(SignUpNicknameKey)
        compose.onNode(hasSetTextAction()).assertTextContains(NICKNAME)
    }

    // ===== 소셜 회원가입 =====

    @Test
    fun 소셜_가입_단계를_마치면_인증한_계정으로_가입한다() {
        compose.setContent(content)
        startSocialSignUp(SocialTermsKey("kakao-token", LoginType.KAKAO))
        enterNickname()
        selectProfile()
        assertScreen(SocialInterestKey)

        compose.onNodeWithText("완료").performClick()

        compose.runOnIdle {
            assertEquals(1, successCount)
            val request = authRepository.calls.last()
            assertTrue(request.startsWith("completeSocialProfile:kakao-token,$NICKNAME,FEMALE,"))
            assertTrue(request.endsWith("KAKAO"))
        }
    }

    @Test
    fun 소셜_가입을_그만두고_다른_계정으로_시작하면_약관과_입력이_비어_있다() {
        compose.setContent(content)
        startSocialSignUp(SocialTermsKey("kakao-token", LoginType.KAKAO))
        compose.onNode(hasSetTextAction()).performTextInput(NICKNAME)

        // 닉네임 단계와 약관 동의를 차례로 닫음
        pressBack()
        compose.onNodeWithText(NEXT).assertIsEnabled()
        pressBack()
        assertScreen(LoginKey)

        compose.runOnIdle { navigator.navigate(SocialTermsKey("google-token", LoginType.GOOGLE)) }
        compose.onNodeWithText(NEXT).assertIsNotEnabled()
        compose.onNodeWithText(AGREE_ALL).performClick()
        clickNext()
        assertScreen(SocialNicknameKey)
        compose.onNodeWithText(NICKNAME).assertDoesNotExist()
    }

    // ===== 화면 조작 =====

    private fun openEmailLogin() {
        compose.onNodeWithText("이메일로 시작하기").performClick()
        assertScreen(EmailLoginKey)
    }

    private fun openTermsSheet() {
        openEmailLogin()
        compose.onNodeWithText("회원가입").performClick()
        compose.onNodeWithText(AGREE_ALL).assertIsDisplayed()
    }

    private fun startEmailSignUp() {
        openTermsSheet()
        compose.onNodeWithText(AGREE_ALL).performClick()
        clickNext()
        assertScreen(EmailVerificationKey)
    }

    private fun startSocialSignUp(key: SocialTermsKey) {
        compose.runOnIdle { navigator.navigate(key) }
        compose.onNodeWithText(AGREE_ALL).performClick()
        clickNext()
        assertScreen(SocialNicknameKey)
    }

    private fun verifyEmail() {
        compose.onNode(hasSetTextAction()).performTextInput(EMAIL)
        compose.onNodeWithText(SEND_CODE).performClick()
        // 코드를 보낸 뒤에는 이메일을 고칠 수 없어 코드 입력란만 남음
        compose.onNode(hasSetTextAction()).performTextInput("123456")
        compose.onNodeWithText("인증하기").performClick()
        assertScreen(SignUpPasswordKey)
    }

    private fun enterPassword() {
        compose.onAllNodes(hasSetTextAction())[0].performTextInput(PASSWORD)
        // 비밀번호가 규칙에 맞아야 확인 입력란이 나타남
        compose.onAllNodes(hasSetTextAction())[1].performTextInput(PASSWORD)
        clickNext()
    }

    private fun enterNickname() {
        compose.onNode(hasSetTextAction()).performTextInput(NICKNAME)
        clickNext()
    }

    /** 성별, 직업, 목적 단계를 마치고 관심사 하나를 고릅니다. */
    private fun selectProfile() {
        listOf("여성", Job.getAllJobs().first().displayName, Purpose.CAREER.displayName).forEach { option ->
            compose.onNodeWithText(option).performClick()
            clickNext()
        }
        compose.onNodeWithText(Interest.BUSINESS.displayName).performClick()
    }

    /** "다음"을 누릅니다. 닉네임 단계는 입력이 0.5초 멈춘 뒤 중복 확인이 끝나야 버튼이 켜지므로 기다립니다. */
    private fun clickNext() {
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodes(hasText(NEXT) and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(NEXT).performClick()
        compose.waitForIdle()
    }

    private fun pressBack() {
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun assertScreen(expected: NavKey) =
        compose.runOnIdle { assertEquals(expected, navigation.currentKey) }

    private companion object {
        const val EMAIL = "new@example.com"
        const val PASSWORD = "Test@1234"
        const val NICKNAME = "링큐"
        const val SERVICE_TERMS = "이용약관"
        const val AGREE = "약관에 동의합니다"
        const val AGREE_ALL = "약관 전체동의"
        const val NEXT = "다음"
        const val SEND_CODE = "인증메일 발송"
    }
}
