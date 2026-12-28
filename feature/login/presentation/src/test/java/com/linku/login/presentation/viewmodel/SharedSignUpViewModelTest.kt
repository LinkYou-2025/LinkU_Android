package com.linku.login.presentation.viewmodel

import com.linku.core.domain.analytics.AnalyticsEvent
import com.linku.core.domain.analytics.AnalyticsLogger
import com.linku.core.domain.analytics.SignUpMethod
import com.linku.core.domain.model.auth.Gender
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.NicknameCheckState
import com.linku.core.domain.model.auth.NicknameError
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.domain.model.auth.SignUpEmailResult
import com.linku.core.domain.model.auth.SignUpError
import com.linku.core.domain.repository.AuthRepository
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.usecase.FakeAuthRepository
import com.linku.core.presentation.R as CoreR
import com.linku.core.presentation.text.UiText
import com.linku.core.presentation.text.toUiText
import com.linku.login.domain.usecase.CheckNicknameUseCase
import com.linku.login.domain.usecase.SignUpWithEmailUseCase
import com.linku.login.presentation.R
import com.linku.login.presentation.model.SignUpStatus
import com.linku.login.presentation.viewmodel.state.SignUpAction
import com.linku.login.presentation.viewmodel.state.SignUpEvent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** [SharedSignUpViewModel]의 중복 요청 방지와 진행 상태, 결과 이벤트를 검증합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class SharedSignUpViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: GatedAuthRepository
    private lateinit var analyticsLogger: RecordingAnalyticsLogger

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = GatedAuthRepository()
        analyticsLogger = RecordingAnalyticsLogger()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `요청 중에 다시 눌러도 한 번만 요청한다`() = runTest(testDispatcher) {
        val viewModel = filledViewModel()

        // 요청이 시작되기 전과 응답을 기다리는 동안 모두 눌러 봄
        viewModel.onAction(SignUpAction.SignUpClicked)
        viewModel.onAction(SignUpAction.SignUpClicked)
        runCurrent()
        viewModel.onAction(SignUpAction.SignUpClicked)
        runCurrent()

        assertEquals(1, repository.signUps.size)
        assertEquals(SignUpStatus.Loading, viewModel.state.value.signUpStatus)
    }

    @Test
    fun `가입에 성공하면 성공 상태와 홈 이동 이벤트를 한 번 전달한다`() = runTest(testDispatcher) {
        val viewModel = filledViewModel()
        val events = collectEvents(viewModel)

        viewModel.onAction(SignUpAction.SignUpClicked)
        runCurrent()
        assertTrue(events.isEmpty())

        repository.signUps.single().complete(AppResult.Success(SIGN_UP_RESULT))
        runCurrent()

        assertEquals(SignUpStatus.Success, viewModel.state.value.signUpStatus)
        assertEquals(listOf(SignUpEvent.NavigateToHome), events)
        assertEquals(listOf(AnalyticsEvent.SignUp(SignUpMethod.EMAIL)), analyticsLogger.events)
    }

    @Test
    fun `가입에 실패하면 원인을 알리고 다시 요청할 수 있다`() = runTest(testDispatcher) {
        val viewModel = filledViewModel()
        val events = collectEvents(viewModel)
        val message = UiText.StringResource(CoreR.string.common_error_timeout)

        viewModel.onAction(SignUpAction.SignUpClicked)
        runCurrent()
        repository.signUps[0].complete(AppResult.Failure(SignUpError.Data(DataError.Network.TIMEOUT)))
        runCurrent()

        assertEquals(SignUpStatus.Error(message), viewModel.state.value.signUpStatus)
        assertEquals(listOf(SignUpEvent.ShowToast(message)), events)

        viewModel.onAction(SignUpAction.SignUpClicked)
        runCurrent()
        assertEquals(2, repository.signUps.size)
        assertEquals(SignUpStatus.Loading, viewModel.state.value.signUpStatus)
    }

    @Test
    fun `입력이 빠졌으면 요청하지 않고 채운 뒤에는 요청한다`() = runTest(testDispatcher) {
        val viewModel = filledViewModel()
        viewModel.onAction(SignUpAction.AgreeTermsChanged(false))

        viewModel.onAction(SignUpAction.SignUpClicked)
        runCurrent()
        assertTrue(repository.signUps.isEmpty())
        assertEquals(
            SignUpStatus.Error(UiText.StringResource(R.string.login_sign_up_terms_required)),
            viewModel.state.value.signUpStatus,
        )

        viewModel.onAction(SignUpAction.AgreeTermsChanged(true))
        viewModel.onAction(SignUpAction.SignUpClicked)
        runCurrent()
        assertEquals(1, repository.signUps.size)
    }

    @Test
    fun `이메일이 중복되면 이메일 중복을 알리고 같은 단계에 머무른다`() = runTest(testDispatcher) {
        assertSignUpFailure(
            error = SignUpError.DuplicateEmail,
            message = UiText.StringResource(R.string.login_email_already_registered),
        )
    }

    @Test
    fun `닉네임이 중복되면 닉네임 중복을 알리고 같은 단계에 머무른다`() = runTest(testDispatcher) {
        assertSignUpFailure(
            error = SignUpError.DuplicateNickname,
            message = NicknameError.Duplicated.toUiText(),
        )
    }

    @Test
    fun `닉네임 확인 결과에 따라 중복과 확인 실패를 구분한다`() = runTest(testDispatcher) {
        val viewModel = filledViewModel()

        repository.checkNicknameResult = AppResult.Failure(NicknameError.Duplicated)
        checkNickname(viewModel, "중복")
        assertEquals(NicknameCheckState.Duplicated, viewModel.state.value.nicknameStep.nicknameCheckState)

        repository.checkNicknameResult =
            AppResult.Failure(NicknameError.Data(DataError.Network.NO_INTERNET))
        checkNickname(viewModel, "실패")
        assertEquals(
            NicknameCheckState.Error(DataError.Network.NO_INTERNET),
            viewModel.state.value.nicknameStep.nicknameCheckState,
        )
    }

    /** 가입이 [error]로 실패했을 때 [message]만 알리고 홈으로 이동하지 않는지 확인합니다. */
    private fun TestScope.assertSignUpFailure(error: SignUpError, message: UiText) {
        val viewModel = filledViewModel()
        val events = collectEvents(viewModel)

        viewModel.onAction(SignUpAction.SignUpClicked)
        runCurrent()
        repository.signUps.single().complete(AppResult.Failure(error))
        runCurrent()

        assertEquals(SignUpStatus.Error(message), viewModel.state.value.signUpStatus)
        assertEquals(listOf(SignUpEvent.ShowToast(message)), events)
    }

    /** 닉네임을 입력하고 중복 확인이 끝날 때까지 기다립니다. */
    private fun TestScope.checkNickname(viewModel: SharedSignUpViewModel, nickname: String) {
        viewModel.onAction(SignUpAction.NicknameChanged(nickname))
        // 닉네임 입력이 0.5초 동안 멈춰야 중복 확인을 요청함
        advanceTimeBy(501)
        runCurrent()
    }

    /** 가입에 필요한 값을 모두 입력하고 닉네임 확인까지 마친 ViewModel을 만듭니다. */
    private fun TestScope.filledViewModel(): SharedSignUpViewModel {
        val viewModel = SharedSignUpViewModel(
            checkNicknameUseCase = CheckNicknameUseCase(repository),
            signUpWithEmailUseCase = SignUpWithEmailUseCase(repository),
            analyticsLogger = analyticsLogger,
        )
        listOf(
            SignUpAction.EmailVerified("test@example.com"),
            SignUpAction.AgreeTermsChanged(true),
            SignUpAction.AgreePrivacyChanged(true),
            SignUpAction.PasswordChanged("Test@1234"),
            SignUpAction.ConfirmPasswordChanged("Test@1234"),
            SignUpAction.NicknameChanged("링큐"),
            SignUpAction.GenderChanged(Gender.FEMALE),
            SignUpAction.JobSelected(1),
            SignUpAction.PurposeToggled(Purpose.STUDY),
            SignUpAction.InterestToggled(Interest.IT),
        ).forEach(viewModel::onAction)

        // 닉네임 입력이 0.5초 동안 멈춰야 중복 확인을 요청함
        advanceTimeBy(501)
        runCurrent()
        assertEquals(NicknameCheckState.Available, viewModel.state.value.nicknameStep.nicknameCheckState)
        return viewModel
    }

    /** 테스트가 끝날 때까지 받은 이벤트를 순서대로 모읍니다. */
    private fun TestScope.collectEvents(viewModel: SharedSignUpViewModel): List<SignUpEvent> {
        val events = mutableListOf<SignUpEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        return events
    }

    /** 회원가입의 응답 시점을 테스트가 정하는 [AuthRepository]입니다. */
    private class GatedAuthRepository(
        private val fake: FakeAuthRepository = FakeAuthRepository(),
    ) : AuthRepository by fake {
        /** 닉네임 확인이 돌려줄 결과 */
        var checkNicknameResult by fake::checkNicknameResult

        /** 받은 순서대로 쌓인 가입 요청. 완료하면 응답이 돌아감 */
        val signUps = mutableListOf<CompletableDeferred<AppResult<SignUpEmailResult, SignUpError>>>()

        override suspend fun signUpWithEmail(
            nickname: String,
            email: String,
            password: String,
            gender: Gender,
            jobId: Int,
            purposeList: List<Purpose>,
            interestList: List<Interest>,
            termsMap: Map<String, Boolean>,
        ): AppResult<SignUpEmailResult, SignUpError> =
            CompletableDeferred<AppResult<SignUpEmailResult, SignUpError>>().also { signUps += it }.await()
    }

    /** 기록한 분석 이벤트를 모으는 [AnalyticsLogger]입니다. */
    private class RecordingAnalyticsLogger : AnalyticsLogger {
        val events = mutableListOf<AnalyticsEvent>()

        override fun log(event: AnalyticsEvent) {
            events += event
        }
    }

    private companion object {
        val SIGN_UP_RESULT =
            SignUpEmailResult(userId = 1L, createdAt = "now", accessToken = "a", refreshToken = "r")
    }
}
