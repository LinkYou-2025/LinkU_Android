package com.linku.mypage.presentation.util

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

/** 시스템 알림 설정을 오간 뒤에도 현재 화면의 소유자만 새로고침을 요청해야 합니다. */
@RunWith(AndroidJUnit4::class)
class OnResumeEffectTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun observesResumeAndDetachesOnOwnerChangeAndDisposal() {
        val first = Owner()
        val second = Owner()
        val owner = mutableStateOf(first)
        val visible = mutableStateOf(true)
        var refreshes = 0
        compose.setContent {
            if (visible.value) {
                CompositionLocalProvider(LocalLifecycleOwner provides owner.value) {
                    OnResumeEffect { refreshes++ }
                }
            }
        }

        compose.runOnIdle {
            first.lifecycle.currentState = Lifecycle.State.STARTED
            assertEquals(0, refreshes)
            first.lifecycle.currentState = Lifecycle.State.RESUMED
            first.lifecycle.currentState = Lifecycle.State.STARTED
            first.lifecycle.currentState = Lifecycle.State.RESUMED
            assertEquals(2, refreshes)
            second.lifecycle.currentState = Lifecycle.State.RESUMED
            owner.value = second
        }
        compose.runOnIdle {
            assertEquals(0, first.lifecycle.observerCount)
            // 이미 활성화된 소유자에 등록하면 현재 상태까지 이벤트가 전달됩니다.
            assertEquals(3, refreshes)
            visible.value = false
        }
        compose.runOnIdle {
            assertEquals(0, second.lifecycle.observerCount)
            second.lifecycle.currentState = Lifecycle.State.STARTED
            second.lifecycle.currentState = Lifecycle.State.RESUMED
            assertEquals(3, refreshes)
        }
    }

    private class Owner : LifecycleOwner {
        override val lifecycle = LifecycleRegistry(this)
    }
}
