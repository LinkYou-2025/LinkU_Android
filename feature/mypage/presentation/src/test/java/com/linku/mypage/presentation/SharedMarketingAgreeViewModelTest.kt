package com.linku.mypage.presentation

import com.linku.core.domain.repository.UserRepository
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
import com.linku.core.domain.usecase.FakeUserRepository
import com.linku.core.presentation.text.UiText
import com.linku.mypage.presentation.action.MarketingAgreeAction
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** [SharedMarketingAgreeViewModel]이 동의 변경을 하나씩 처리하고, 동의 상태를 겹치지 않게 불러오는지 검증합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class SharedMarketingAgreeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: GatedUserRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = GatedUserRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `연달아 누르면 앞선 요청이 끝난 뒤 다음 요청을 보낸다`() = runTest(testDispatcher) {
        val viewModel = loadedViewModel()
        val events = collectEvents(viewModel)

        viewModel.onAction(MarketingAgreeAction.ToggleMarketingAgree)
        viewModel.onAction(MarketingAgreeAction.ToggleMarketingAgree)
        runCurrent()

        // 첫 요청이 끝나지 않았으므로 두 번째 입력은 화면에도 반영하지 않음
        assertEquals(1, repository.updates.size)
        assertTrue(viewModel.state.value.isAgreed)

        repository.updates[0].complete(AppResult.Success(Unit))
        runCurrent()
        assertEquals(2, repository.updates.size)
        assertFalse(viewModel.state.value.isAgreed)

        repository.updates[1].complete(AppResult.Success(Unit))
        runCurrent()
        assertEquals(2, repository.updates.size)
        assertFalse(viewModel.state.value.isAgreed)
        assertEquals(
            listOf(
                MarketingAgreeEvent.ShowToast(UiText.StringResource(R.string.mypage_marketing_agreed)),
                MarketingAgreeEvent.ShowToast(UiText.StringResource(R.string.mypage_marketing_revoked)),
            ),
            events,
        )
    }

    @Test
    fun `변경에 실패하면 이전 값으로 되돌리고 알린다`() = runTest(testDispatcher) {
        val viewModel = loadedViewModel()
        val events = collectEvents(viewModel)

        viewModel.onAction(MarketingAgreeAction.ToggleMarketingAgree)
        runCurrent()
        assertTrue(viewModel.state.value.isAgreed)

        repository.updates.single().complete(AppResult.Failure(DataError.Network.TIMEOUT))
        runCurrent()

        assertFalse(viewModel.state.value.isAgreed)
        assertEquals(
            listOf(
                MarketingAgreeEvent.ShowToast(
                    UiText.StringResource(R.string.mypage_marketing_update_failed),
                ),
            ),
            events,
        )
    }

    @Test
    fun `동의 상태를 불러오지 못하면 변경을 요청하지 않는다`() = runTest(testDispatcher) {
        repository.agreedResult = offline
        val viewModel = SharedMarketingAgreeViewModel(repository)

        viewModel.onAction(MarketingAgreeAction.ToggleMarketingAgree)
        runCurrent()

        assertTrue(repository.updates.isEmpty())
        assertFalse(viewModel.state.value.isLoaded)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `이미 불러온 뒤의 InitialLoad는 다시 요청하지 않는다`() = runTest(testDispatcher) {
        val viewModel = loadedViewModel()

        viewModel.onAction(MarketingAgreeAction.InitialLoad)
        runCurrent()

        assertEquals(1, repository.loadCount)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `불러오는 중의 InitialLoad는 다시 요청하지 않는다`() = runTest(testDispatcher) {
        val gate = CompletableDeferred<Unit>()
        repository.loadGate = gate
        val viewModel = SharedMarketingAgreeViewModel(repository)

        // 큐에서 처리되기 전에 겹친 요청과 응답을 기다리는 동안의 요청을 모두 확인
        viewModel.onAction(MarketingAgreeAction.InitialLoad)
        viewModel.onAction(MarketingAgreeAction.InitialLoad)
        runCurrent()
        viewModel.onAction(MarketingAgreeAction.InitialLoad)
        runCurrent()
        assertTrue(viewModel.state.value.isLoading)

        gate.complete(Unit)
        runCurrent()

        assertEquals(1, repository.loadCount)
        assertTrue(viewModel.state.value.isLoaded)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `실패한 뒤의 InitialLoad는 다시 요청한다`() = runTest(testDispatcher) {
        repository.agreedResult = offline
        val viewModel = SharedMarketingAgreeViewModel(repository)
        viewModel.onAction(MarketingAgreeAction.InitialLoad)
        runCurrent()
        assertFalse(viewModel.state.value.isLoaded)
        assertFalse(viewModel.state.value.isLoading)

        repository.agreedResult = AppResult.Success(true)
        viewModel.onAction(MarketingAgreeAction.InitialLoad)
        runCurrent()

        assertEquals(2, repository.loadCount)
        assertTrue(viewModel.state.value.isLoaded)
        assertTrue(viewModel.state.value.isAgreed)
    }

    /** 동의하지 않은 상태를 불러온 ViewModel을 만듭니다. */
    private fun TestScope.loadedViewModel(): SharedMarketingAgreeViewModel {
        val viewModel = SharedMarketingAgreeViewModel(repository)
        viewModel.onAction(MarketingAgreeAction.InitialLoad)
        runCurrent()
        assertTrue(viewModel.state.value.isLoaded)
        return viewModel
    }

    /** 테스트가 끝날 때까지 받은 이벤트를 순서대로 모읍니다. */
    private fun TestScope.collectEvents(viewModel: SharedMarketingAgreeViewModel): List<MarketingAgreeEvent> {
        val events = mutableListOf<MarketingAgreeEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        return events
    }

    /** 변경 요청의 응답 시점을 테스트가 정하는 [UserRepository]입니다. */
    private class GatedUserRepository : UserRepository by FakeUserRepository() {
        var agreedResult: AppResult<Boolean, DataError.Network> = AppResult.Success(false)

        /** 동의 상태 조회의 응답을 늦출 때 지정. 완료하면 [agreedResult]가 돌아감 */
        var loadGate: CompletableDeferred<Unit>? = null

        /** 동의 상태를 조회한 횟수 */
        var loadCount = 0
            private set

        /** 받은 순서대로 쌓인 변경 요청. 완료하면 응답이 돌아감 */
        val updates = mutableListOf<CompletableDeferred<EmptyResult<DataError.Network>>>()

        override suspend fun checkMarketingTermsAgreed(): AppResult<Boolean, DataError.Network> {
            loadCount++
            loadGate?.await()
            return agreedResult
        }

        override suspend fun updateMarketingTerms(): EmptyResult<DataError.Network> =
            CompletableDeferred<EmptyResult<DataError.Network>>().also { updates += it }.await()
    }
}
