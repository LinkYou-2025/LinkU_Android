package com.linku.login.presentation.ui.screen.email

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.domain.analytics.AnalyticsEvent
import com.linku.core.domain.analytics.AnalyticsLogger
import com.linku.core.domain.model.auth.Job
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.domain.usecase.FakeAuthRepository
import com.linku.login.domain.usecase.CheckNicknameUseCase
import com.linku.login.domain.usecase.SignUpWithEmailUseCase
import com.linku.login.presentation.viewmodel.SharedSignUpViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 회원가입 단계마다 필수 입력을 마치고 "다음"을 누르면 다음 단계로 이동을 요청하는지 검증합니다. */
@RunWith(AndroidJUnit4::class)
class SignUpStepNavigationTest {
    @get:Rule
    val compose = createComposeRule()

    /** 화면이 다음 단계로 이동을 요청한 횟수입니다. */
    private var nextCount = 0

    @Test
    fun 비밀번호를_입력하고_다음을_누르면_닉네임_단계로_이동한다() {
        setContent { viewModel, onNext ->
            SignUpPasswordScreen(onBackClick = {}, onNavigateToNickname = onNext, signUpViewModel = viewModel)
        }
        assertNextDisabled()

        compose.onAllNodes(hasSetTextAction())[0].performTextInput("Test@1234")
        // 비밀번호가 규칙에 맞아야 확인 입력란이 나타남
        compose.onAllNodes(hasSetTextAction())[1].performTextInput("Test@1234")

        clickNextAndVerify()
    }

    @Test
    fun 닉네임_확인을_마치고_다음을_누르면_성별_단계로_이동한다() {
        setContent { viewModel, onNext ->
            SignUpNicknameScreen(onBackClick = {}, onNavigateToGender = onNext, signUpViewModel = viewModel)
        }
        assertNextDisabled()

        compose.onNode(hasSetTextAction()).performTextInput("링큐")
        // 입력이 0.5초 동안 멈춘 뒤 중복 확인이 끝나야 버튼이 켜짐
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodes(hasText(NEXT) and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }

        clickNextAndVerify()
    }

    @Test
    fun 성별을_고르고_다음을_누르면_직업_단계로_이동한다() {
        setContent { viewModel, onNext ->
            SignUpGenderScreen(onBackClick = {}, onNavigateToJob = onNext, signUpViewModel = viewModel)
        }
        assertNextDisabled()

        compose.onNodeWithText("여성").performClick()

        clickNextAndVerify()
    }

    @Test
    fun 직업을_고르고_다음을_누르면_목적_단계로_이동한다() {
        setContent { viewModel, onNext ->
            SignUpJobScreen(onBackClick = {}, onNavigateToPurpose = onNext, signUpViewModel = viewModel)
        }
        assertNextDisabled()

        compose.onNodeWithText(Job.getAllJobs().first().displayName).performClick()

        clickNextAndVerify()
    }

    @Test
    fun 목적을_고르고_다음을_누르면_관심사_단계로_이동한다() {
        setContent { viewModel, onNext ->
            InterestPurposeScreen(onBackClick = {}, onNavigateToInterest = onNext, signUpViewModel = viewModel)
        }
        assertNextDisabled()

        compose.onNodeWithText(Purpose.CAREER.displayName).performClick()

        clickNextAndVerify()
    }

    /**
     * 실제 ViewModel을 연결한 단계 화면을 그립니다.
     *
     * @param screen 확인할 화면. ViewModel과 다음 단계 이동 콜백을 전달받음
     */
    private fun setContent(screen: @Composable (SharedSignUpViewModel, () -> Unit) -> Unit) {
        val repository = FakeAuthRepository()
        val viewModel = SharedSignUpViewModel(
            checkNicknameUseCase = CheckNicknameUseCase(repository),
            signUpWithEmailUseCase = SignUpWithEmailUseCase(repository),
            analyticsLogger = object : AnalyticsLogger {
                override fun log(event: AnalyticsEvent) = Unit
            },
        )
        compose.setContent {
            ThemeProvider { screen(viewModel) { nextCount++ } }
        }
    }

    private fun assertNextDisabled() {
        compose.onNodeWithText(NEXT).assertIsNotEnabled()
    }

    private fun clickNextAndVerify() {
        compose.onNodeWithText(NEXT).performClick()
        compose.runOnIdle { assertEquals(1, nextCount) }
    }

    private companion object {
        const val NEXT = "다음"
    }
}
