package com.linku.core.presentation.mvi

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.assertEquals
import org.junit.Test

/** [BaseViewModel]의 상태 갱신과 이벤트 전달을 검증합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class BaseViewModelTest {

    @Test
    fun `처음에는 생성자로 받은 상태를 보여 준다`() {
        assertEquals(TestState(count = 3), TestViewModel(TestState(count = 3)).state.value)
    }

    @Test
    fun `상태를 여러 번 갱신하면 직전 상태에 이어서 반영한다`() {
        val viewModel = TestViewModel()

        viewModel.onAction(TestAction.Increase)
        viewModel.onAction(TestAction.Increase)

        assertEquals(2, viewModel.state.value.count)
    }

    @Test
    fun `이벤트를 발생한 순서대로 한 번씩 전달한다`() = runTest {
        val viewModel = TestViewModel()
        val received = mutableListOf<String>()
        backgroundScope.launch { viewModel.events.collect { received += it } }
        runCurrent()

        viewModel.onAction(TestAction.Send("첫째"))
        viewModel.onAction(TestAction.Send("둘째"))
        runCurrent()

        assertEquals(listOf("첫째", "둘째"), received)
    }

    @Test
    fun `수집하는 곳이 없으면 이벤트를 모두 보관했다가 전달한다`() = runTest {
        val viewModel = TestViewModel()
        // 채널의 기본 버퍼(64개)보다 많이 쌓여도 버리지 않아야 함
        val sent = List(100) { it.toString() }

        sent.forEach { viewModel.onAction(TestAction.Send(it)) }

        assertEquals(sent, viewModel.events.take(sent.size).toList())
    }

    @Test
    fun `이미 전달한 이벤트는 다시 수집해도 전달하지 않는다`() = runTest {
        val viewModel = TestViewModel()
        viewModel.onAction(TestAction.Send("첫째"))
        assertEquals("첫째", viewModel.events.first())

        // 수집을 멈춘 사이에 생긴 이벤트만 남아 있어야 함
        viewModel.onAction(TestAction.Send("둘째"))
        val received = mutableListOf<String>()
        backgroundScope.launch { viewModel.events.collect { received += it } }
        runCurrent()

        assertEquals(listOf("둘째"), received)
    }

    /** 테스트용 화면 상태입니다. */
    private data class TestState(val count: Int = 0)

    /** 테스트용 입력입니다. */
    private sealed interface TestAction {
        /** 상태의 숫자를 1 늘림 */
        data object Increase : TestAction

        /** 받은 문자열을 이벤트로 보냄 */
        data class Send(val event: String) : TestAction
    }

    /** 보호된 함수를 액션으로 부를 수 있게 한 테스트용 ViewModel입니다. */
    private class TestViewModel(
        initialState: TestState = TestState(),
    ) : BaseViewModel<TestState, TestAction, String>(initialState) {
        override fun onAction(action: TestAction) {
            when (action) {
                TestAction.Increase -> updateState { copy(count = count + 1) }
                is TestAction.Send -> sendEvent(action.event)
            }
        }
    }
}
