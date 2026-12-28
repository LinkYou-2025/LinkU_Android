package com.linku.login.presentation.viewmodel

import com.linku.core.domain.analytics.RecordingAnalyticsLogger
import com.linku.core.domain.model.auth.Gender
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.domain.model.auth.NicknameCheckState
import com.linku.core.domain.model.auth.NicknameError
import com.linku.core.domain.model.auth.SignUpError
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.testing.MainDispatcherRule
import com.linku.core.domain.testing.collectValues
import com.linku.core.domain.usecase.FakeAuthPreference
import com.linku.core.domain.usecase.FakeAuthRepository
import com.linku.core.domain.usecase.FakeUserRepository
import com.linku.core.presentation.text.toUiText
import com.linku.login.domain.usecase.CheckNicknameUseCase
import com.linku.login.domain.usecase.ClearAuthSessionUseCase
import com.linku.login.domain.usecase.CompleteSocialProfileUseCase
import com.linku.login.domain.usecase.GetRecentLoginTypeUseCase
import com.linku.login.domain.usecase.LoginWithGoogleUseCase
import com.linku.login.domain.usecase.LoginWithKakaoUseCase
import com.linku.login.domain.usecase.RecoverAccountUseCase
import com.linku.login.presentation.viewmodel.state.SocialAuthAction
import com.linku.login.presentation.viewmodel.state.SocialAuthEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** [SocialAuthViewModel]이 소셜 로그인과 가입의 실패를 원인에 맞는 문구로 알리는지 확인합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class SocialAuthViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()
    private val analyticsLogger = RecordingAnalyticsLogger()

    private fun TestScope.createViewModel(): SocialAuthViewModel {
        val authPreference = FakeAuthPreference()
        return SocialAuthViewModel(
            loginWithKakaoUseCase = LoginWithKakaoUseCase(authRepository),
            loginWithGoogleUseCase = LoginWithGoogleUseCase(authRepository),
            completeSocialProfileUseCase = CompleteSocialProfileUseCase(authRepository),
            checkNicknameUseCase = CheckNicknameUseCase(authRepository),
            recoverAccountUseCase = RecoverAccountUseCase(FakeUserRepository(), authPreference),
            clearAuthSessionUseCase = ClearAuthSessionUseCase(authPreference),
            getRecentLoginTypeUseCase = GetRecentLoginTypeUseCase(authPreference),
            analyticsLogger = analyticsLogger,
        ).also { runCurrent() }
    }

    @Test
    fun `가입에 실패하면 원인을 알리고 고른 내용을 유지한다`() = runTest {
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)
        listOf(
            SocialAuthAction.SignUpStarted("social-token", LoginType.KAKAO),
            SocialAuthAction.NicknameChanged("링큐"),
            SocialAuthAction.GenderChanged(Gender.FEMALE),
            SocialAuthAction.InterestToggled(Interest.IT),
        ).forEach(viewModel::onAction)
        // 닉네임 입력이 0.5초 동안 멈춰야 중복 확인을 요청함
        advanceTimeBy(501)
        runCurrent()
        assertEquals(NicknameCheckState.Available, viewModel.state.value.nicknameCheckState)
        val form = viewModel.state.value.socialLoginForm

        // 중복 확인을 마친 뒤 다른 사용자가 먼저 쓴 경우와 그 밖의 실패
        val messages = mapOf(
            SignUpError.DuplicateNickname to NicknameError.Duplicated.toUiText(),
            SignUpError.Data(DataError.Network.SERVER_ERROR) to DataError.Network.SERVER_ERROR.toUiText(),
        )
        messages.keys.forEach { error ->
            authRepository.completeProfileResult = AppResult.Failure(error)
            viewModel.onAction(SocialAuthAction.CompleteProfileClicked)
            runCurrent()

            assertFalse(viewModel.state.value.isLoading)
            assertEquals(form, viewModel.state.value.socialLoginForm)
        }

        assertEquals(messages.values.map(SocialAuthEvent::ShowToast), events)
        assertTrue(analyticsLogger.events.isEmpty())
    }

    @Test
    fun `소셜 로그인에 실패하면 원인을 알린다`() = runTest {
        authRepository.kakaoResult = AppResult.Failure(DataError.Network.NO_INTERNET)
        authRepository.googleResult = AppResult.Failure(DataError.Network.TIMEOUT)
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        viewModel.onAction(SocialAuthAction.KakaoAuthenticated("kakao-token"))
        viewModel.onAction(SocialAuthAction.GoogleAuthenticated("google-token"))
        runCurrent()

        assertEquals(
            listOf(
                SocialAuthEvent.ShowToast(DataError.Network.NO_INTERNET.toUiText()),
                SocialAuthEvent.ShowToast(DataError.Network.TIMEOUT.toUiText()),
            ),
            events,
        )
        assertFalse(viewModel.state.value.isLoading)
    }
}
