package com.linku.mypage.presentation

import com.linku.core.domain.error.ApiError
import com.linku.core.domain.model.auth.NicknameCheckState
import com.linku.core.domain.testing.MainDispatcherRule
import com.linku.core.domain.testing.collectValues
import com.linku.core.domain.usecase.FakeAuthRepository
import com.linku.core.domain.usecase.FakeUserRepository
import com.linku.core.domain.usecase.UpdateUserRequest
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
    private val userRepository = FakeUserRepository(onGetUserInfo = { Result.success(original) }).apply {
        onUpdateUserInfo = { request ->
            saveRequests += request
            Result.success(Unit)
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

        authRepository.checkNicknameResult = Result.failure(ApiError.User.DuplicateNickname("중복"))
        enterNickname(viewModel, "중복 이름")
        assertEquals(NicknameCheckState.Duplicated, viewModel.state.value.nicknameCheckState)

        authRepository.checkNicknameResult = Result.failure(IllegalStateException("확인 실패"))
        enterNickname(viewModel, "다른 이름")
        assertEquals(NicknameCheckState.Error("확인 실패"), viewModel.state.value.nicknameCheckState)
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
        userRepository.onUpdateUserInfo = { Result.failure(IllegalStateException("저장 실패")) }
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        viewModel.onAction(EditProfileAction.OnSubmit("새 이름", jobId = 1L))
        runCurrent()

        assertEquals(listOf<EditProfileEvent>(EditProfileEvent.SaveFailed("저장 실패")), events)
    }
}
