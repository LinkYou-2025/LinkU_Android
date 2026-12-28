package com.linku.login.presentation.viewmodel

import com.linku.core.domain.model.auth.LoginError
import com.linku.core.domain.model.auth.LoginResult
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.testing.MainDispatcherRule
import com.linku.core.domain.testing.collectValues
import com.linku.core.domain.usecase.FakeAuthPreference
import com.linku.core.domain.usecase.FakeAuthRepository
import com.linku.core.domain.usecase.FakeUserRepository
import com.linku.core.presentation.text.UiText
import com.linku.core.presentation.text.toUiText
import com.linku.login.domain.usecase.ClearAuthSessionUseCase
import com.linku.login.domain.usecase.LoginWithEmailUseCase
import com.linku.login.domain.usecase.RecoverAccountUseCase
import com.linku.login.presentation.R
import com.linku.login.presentation.model.LoginStatus
import com.linku.login.presentation.viewmodel.state.LoginAction
import com.linku.login.presentation.viewmodel.state.LoginEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** [LoginViewModel]이 로그인과 계정 복구의 실패를 원인에 맞는 문구로 바꾸는지 확인합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authPreference = FakeAuthPreference()

    private fun createViewModel(
        loginResponse: AppResult<LoginResult, LoginError>,
        userRepository: FakeUserRepository = FakeUserRepository(),
    ) = LoginViewModel(
        loginWithEmailUseCase = LoginWithEmailUseCase(FakeAuthRepository(loginResponse)),
        recoverAccountUseCase = RecoverAccountUseCase(userRepository, authPreference),
        clearAuthSessionUseCase = ClearAuthSessionUseCase(authPreference),
    )

    /** 이메일과 비밀번호를 입력하고 로그인을 요청합니다. */
    private fun TestScope.login(viewModel: LoginViewModel) {
        viewModel.onAction(LoginAction.EmailChanged("test@example.com"))
        viewModel.onAction(LoginAction.PasswordChanged("Test@1234"))
        viewModel.onAction(LoginAction.LoginClicked)
        runCurrent()
    }

    @Test
    fun `로그인에 실패하면 원인을 알리고 입력을 유지한다`() = runTest {
        val messages = mapOf(
            LoginError.InvalidCredentials to UiText.StringResource(R.string.login_invalid_credentials),
            LoginError.Inactive to UiText.StringResource(R.string.login_inactive_account),
            LoginError.Data(DataError.Network.NO_INTERNET) to DataError.Network.NO_INTERNET.toUiText(),
            LoginError.Data(DataError.Local.UNKNOWN) to DataError.Local.UNKNOWN.toUiText(),
        )

        messages.forEach { (error, message) ->
            val viewModel = createViewModel(AppResult.Failure(error))
            val events = collectValues(viewModel.events)
            login(viewModel)

            assertEquals(LoginStatus.Error(message), viewModel.state.value.loginStatus)
            assertEquals("test@example.com", viewModel.state.value.email)
            assertTrue(events.isEmpty())
        }
    }

    @Test
    fun `입력을 고치면 실패 안내를 지운다`() = runTest {
        val viewModel = createViewModel(AppResult.Failure(LoginError.InvalidCredentials))
        login(viewModel)

        viewModel.onAction(LoginAction.PasswordChanged("Test@12345"))

        assertEquals(LoginStatus.Idle, viewModel.state.value.loginStatus)
    }

    @Test
    fun `계정을 복구하지 못하면 임시 토큰을 지우고 비활성 계정으로 안내한다`() = runTest {
        val inactive = LoginResult(
            userId = 7L,
            accessToken = "access",
            refreshToken = null,
            status = "INACTIVE",
            inactiveDate = null,
        )
        val viewModel = createViewModel(
            loginResponse = AppResult.Success(inactive),
            userRepository = FakeUserRepository(AppResult.Failure(DataError.Network.SERVER_ERROR)),
        )
        val events = collectValues(viewModel.events)
        login(viewModel)

        viewModel.onAction(LoginAction.RecoverAccountClicked)
        runCurrent()

        assertEquals(
            LoginStatus.Error(UiText.StringResource(R.string.login_inactive_account)),
            viewModel.state.value.loginStatus,
        )
        assertEquals(listOf<LoginEvent>(LoginEvent.ShowRecoverModal), events)
        assertTrue(authPreference.cleared)
    }
}
