package com.linku.mypage.presentation

import com.linku.core.domain.model.auth.NicknameCheckState
import com.linku.core.domain.model.auth.NicknameError
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.testing.MainDispatcherRule
import com.linku.core.domain.testing.collectValues
import com.linku.core.domain.usecase.FakeAuthRepository
import com.linku.core.domain.usecase.FakeUserRepository
import com.linku.core.domain.usecase.UpdateUserRequest
import com.linku.core.presentation.text.toUiText
import com.linku.mypage.presentation.action.EditProfileAction
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** [EditProfileViewModel]의 닉네임 중복 확인과 저장 결과를 확인합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditProfileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val original = userInfo(nickname = "링큐", jobId = 1L, purposes = listOf("목적"), interests = listOf("관심사"))
    private val saveRequests = mutableListOf<UpdateUserRequest>()
    private val authRepository = FakeAuthRepository()
    private val userRepository = FakeUserRepository(onGetUserInfo = { AppResult.Success(original) }).apply {
        onUpdateUserInfo = { request ->
            saveRequests += request
            AppResult.Success(Unit)
        }
    }

    private fun TestScope.createViewModel() =
        EditProfileViewModel(userRepository, authRepository, MyPageAuthPreference()).also { runCurrent() }

    /** 닉네임을 입력하고 중복 확인이 시작될 때까지 기다립니다. */
    private fun TestScope.enterNickname(viewModel: EditProfileViewModel, nickname: String) {
        viewModel.onAction(EditProfileAction.OnNicknameChange(nickname))
        advanceTimeBy(501L)
    }

    // ===== 닉네임 중복 확인 =====

    @Test
    fun `입력이 멈춘 뒤 마지막 닉네임만 확인한다`() = runTest {
        val viewModel = createViewModel()

        viewModel.onAction(EditProfileAction.OnNicknameChange("새"))
        advanceTimeBy(300L)
        viewModel.onAction(EditProfileAction.OnNicknameChange("새 이름"))
        advanceTimeBy(499L)
        assertTrue(authRepository.calls.isEmpty())
        assertEquals(NicknameCheckState.Idle, viewModel.state.value.nicknameCheckState)

        advanceTimeBy(2L)
        assertEquals(listOf("checkNickname:새 이름"), authRepository.calls)
        assertEquals(NicknameCheckState.Available, viewModel.state.value.nicknameCheckState)
    }

    @Test
    fun `중복된 닉네임과 확인하지 못한 경우를 구분한다`() = runTest {
        val viewModel = createViewModel()

        authRepository.checkNicknameResult = AppResult.Failure(NicknameError.Duplicated)
        enterNickname(viewModel, "중복 이름")
        assertEquals(NicknameCheckState.Duplicated, viewModel.state.value.nicknameCheckState)

        authRepository.checkNicknameResult = AppResult.Failure(NicknameError.Data(DataError.Network.NO_INTERNET))
        enterNickname(viewModel, "다른 이름")
        assertEquals(
            NicknameCheckState.Error(DataError.Network.NO_INTERNET),
            viewModel.state.value.nicknameCheckState,
        )
    }

    @Test
    fun `원래 닉네임이나 빈 닉네임은 확인하지 않는다`() = runTest {
        val viewModel = createViewModel()

        enterNickname(viewModel, original.nickname)
        enterNickname(viewModel, " ")

        assertTrue(authRepository.calls.isEmpty())
        assertEquals(NicknameCheckState.Idle, viewModel.state.value.nicknameCheckState)
    }

    // ===== 저장 =====

    @Test
    fun `바꾼 닉네임과 직업만 바꿔 저장하고 알린다`() = runTest {
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        viewModel.onAction(EditProfileAction.OnSubmit("새 이름", jobId = 2L))
        runCurrent()

        assertEquals(
            listOf(UpdateUserRequest("새 이름", 2L, original.purposes, original.interests)),
            saveRequests,
        )
        assertEquals(listOf<EditProfileEvent>(EditProfileEvent.Saved), events)
    }

    @Test
    fun `바뀐 것이 없으면 요청하지 않고 저장한 것으로 알린다`() = runTest {
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        viewModel.onAction(EditProfileAction.OnSubmit(original.nickname, original.jobId))
        runCurrent()

        assertTrue(saveRequests.isEmpty())
        assertEquals(listOf<EditProfileEvent>(EditProfileEvent.Saved), events)
    }

    @Test
    fun `저장하지 못하면 이유를 알린다`() = runTest {
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        // 확인한 뒤 다른 사용자가 먼저 쓴 닉네임이면 중복을, 그 밖에는 실패의 원인을 알림
        val errors = listOf(
            NicknameError.Duplicated,
            NicknameError.Data(DataError.Network.NO_INTERNET),
        )
        errors.forEach { error ->
            userRepository.onUpdateUserInfo = { AppResult.Failure(error) }
            viewModel.onAction(EditProfileAction.OnSubmit("새 이름", jobId = 1L))
            runCurrent()
        }

        assertEquals(errors.map { EditProfileEvent.SaveFailed(it.toUiText()) }, events)
    }
}
