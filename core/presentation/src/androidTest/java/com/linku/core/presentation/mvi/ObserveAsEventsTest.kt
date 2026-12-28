package com.linku.core.presentation.mvi

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** [ObserveAsEvents]가 화면이 보일 때만 이벤트를 한 번씩 처리하는지 검증합니다. */
@RunWith(AndroidJUnit4::class)
class ObserveAsEventsTest {
    @get:Rule
    val compose = createComposeRule()

    private val viewModel = TestViewModel()
    private val owner = Owner()
    private val visible = mutableStateOf(true)
    private val handled = mutableListOf<String>()

    @Test
    fun 화면이_보이지_않을_때_생긴_이벤트는_다시_보일_때_한_번만_처리한다() {
        setContent()
        moveTo(Lifecycle.State.RESUMED)
        send("보이는 동안")
        assertHandled("보이는 동안")

        // 앱이 백그라운드로 간 상태
        moveTo(Lifecycle.State.CREATED)
        send("가려진 동안 1")
        send("가려진 동안 2")
        assertHandled("보이는 동안")

        moveTo(Lifecycle.State.RESUMED)
        assertHandled("보이는 동안", "가려진 동안 1", "가려진 동안 2")

        // 다시 오가도 이미 처리한 이벤트를 반복하지 않아야 함
        moveTo(Lifecycle.State.CREATED)
        moveTo(Lifecycle.State.RESUMED)
        assertHandled("보이는 동안", "가려진 동안 1", "가려진 동안 2")
    }

    @Test
    fun 화면을_다시_만들어도_처리한_이벤트를_반복하지_않는다() {
        setContent()
        moveTo(Lifecycle.State.RESUMED)
        send("처리함")
        assertHandled("처리함")

        compose.runOnIdle { visible.value = false }
        send("화면이 없는 동안")
        assertHandled("처리함")

        compose.runOnIdle { visible.value = true }
        assertHandled("처리함", "화면이 없는 동안")
    }

    /** 생명주기를 테스트가 정하는 화면에서 이벤트를 수집합니다. */
    private fun setContent() = compose.setContent {
        if (visible.value) {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                ObserveAsEvents(viewModel.events) { handled += it }
            }
        }
    }

    private fun moveTo(state: Lifecycle.State) =
        compose.runOnIdle { owner.lifecycle.currentState = state }

    private fun send(event: String) = compose.runOnIdle { viewModel.onAction(event) }

    private fun assertHandled(vararg events: String) =
        compose.runOnIdle { assertEquals(events.toList(), handled) }

    /** 받은 문자열을 그대로 이벤트로 보내는 테스트용 ViewModel입니다. */
    private class TestViewModel : BaseViewModel<Unit, String, String>(Unit) {
        override fun onAction(action: String) = sendEvent(action)
    }

    private class Owner : LifecycleOwner {
        override val lifecycle = LifecycleRegistry(this)
    }
}
