package com.linku.mypage.presentation

import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.NicknameError
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.domain.model.user.UserInfo
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.testing.MainDispatcherRule
import com.linku.core.domain.testing.collectValues
import com.linku.core.domain.usecase.FakeUserRepository
import com.linku.core.domain.usecase.UpdateUserRequest
import com.linku.core.presentation.text.UiText
import com.linku.core.presentation.text.toUiText
import com.linku.mypage.presentation.action.CustomInfoAction
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** [SharedCustomInfoViewModel]이 목적과 관심사를 단계별로 저장하고 알리는지 확인합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class SharedCustomInfoViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val savedInfo = userInfo(
        purposes = listOf(Purpose.STUDY.displayName),
        interests = listOf(Interest.IT.displayName),
    )
    private val saveRequests = mutableListOf<UpdateUserRequest>()

    /** 사용자 정보 조회가 돌려줄 결과 */
    private var userInfoResult: AppResult<UserInfo, DataError.Network> = AppResult.Success(savedInfo)
    private val userRepository = FakeUserRepository(onGetUserInfo = { userInfoResult }).apply {
        onUpdateUserInfo = { request ->
            saveRequests += request
            AppResult.Success(Unit)
        }
    }

    private fun createViewModel(userId: Long? = 1L) =
        SharedCustomInfoViewModel(userRepository, MyPageAuthPreference(userId = userId))

    @Test
    fun `목적을 저장하고 관심사로 넘어가도 다시 조회하지 않고 저장한 값을 쓴다`() = runTest {
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        viewModel.onAction(CustomInfoAction.OnPurposesSubmit(setOf(Purpose.WORK)))
        runCurrent()
        assertEquals(listOf<CustomInfoEvent>(CustomInfoEvent.PurposesSaved), events)
        assertEquals(listOf(Purpose.WORK.displayName), viewModel.state.value.userInfo?.purposes)

        viewModel.onAction(CustomInfoAction.OnInterestsSubmit(setOf(Interest.DESIGN)))
        runCurrent()
        assertEquals(listOf(CustomInfoEvent.PurposesSaved, CustomInfoEvent.InterestsSaved), events)

        // 관심사를 저장할 때 방금 저장한 목적을 이전 값으로 되돌리지 않아야 함
        assertEquals(
            UpdateUserRequest(
                nickname = savedInfo.nickname,
                jobId = savedInfo.jobId,
                purposes = listOf(Purpose.WORK.displayName),
                interests = listOf(Interest.DESIGN.displayName),
            ),
            saveRequests.last(),
        )
        assertEquals(1, userRepository.userInfoRequestCount)
    }

    @Test
    fun `바뀐 것이 없으면 요청하지 않고 다음 단계로 넘어간다`() = runTest {
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        viewModel.onAction(CustomInfoAction.OnPurposesSubmit(setOf(Purpose.STUDY)))
        viewModel.onAction(CustomInfoAction.OnInterestsSubmit(setOf(Interest.IT)))
        runCurrent()

        assertEquals(listOf(CustomInfoEvent.PurposesSaved, CustomInfoEvent.InterestsSaved), events)
        assertTrue(saveRequests.isEmpty())
    }

    @Test
    fun `저장하지 못하면 이유를 알리고 이전 값을 유지한다`() = runTest {
        userRepository.onUpdateUserInfo = { AppResult.Failure(NicknameError.Data(offline.error)) }
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        viewModel.onAction(CustomInfoAction.OnPurposesSubmit(setOf(Purpose.WORK)))
        runCurrent()

        assertEquals(listOf<CustomInfoEvent>(CustomInfoEvent.SaveFailed(offline.error.toUiText())), events)
        assertEquals(savedInfo, viewModel.state.value.userInfo)
    }

    @Test
    fun `조회하지 못하면 이유를 남기고 저장을 받지 않는다`() = runTest {
        userInfoResult = offline
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        viewModel.onAction(CustomInfoAction.OnPurposesSubmit(setOf(Purpose.WORK)))
        runCurrent()

        assertNull(viewModel.state.value.userInfo)
        assertEquals(offline.error.toUiText(), viewModel.state.value.error)
        assertTrue(events.isEmpty())
        assertTrue(saveRequests.isEmpty())
    }

    @Test
    fun `로그인하지 않았으면 조회하지 않는다`() = runTest {
        val viewModel = createViewModel(userId = null)
        runCurrent()

        assertEquals(UiText.StringResource(R.string.mypage_login_required), viewModel.state.value.error)
        assertEquals(0, userRepository.userInfoRequestCount)
    }
}
