package com.linku.file.presentation.deeplink

import androidx.lifecycle.SavedStateHandle
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 로그인 후 이어서 처리할 딥링크 상태의 저장, 복원 및 일회성 소비 계약을 검증합니다.
 */
class DeepLinkHandlerViewModelTest {

    /**
     * 지정한 [SavedStateHandle]을 사용하는 딥링크 상태 ViewModel을 생성합니다.
     *
     * @param savedStateHandle 테스트할 보류 딥링크 상태 저장소
     * @return 전달한 저장소를 사용하는 [DeepLinkHandlerViewModel]
     */
    private fun createViewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
    ): DeepLinkHandlerViewModel = DeepLinkHandlerViewModel(savedStateHandle)

    @Test
    fun `pending invitation token defaults to an empty string`() {
        val viewModel = createViewModel()

        assertEquals("", viewModel.consumePendingInvitation())
    }

    @Test
    fun `blank invitation token is not stored`() {
        val viewModel = createViewModel()

        viewModel.setPendingInvitation("   ")

        assertEquals("", viewModel.consumePendingInvitation())
    }

    @Test
    fun `pending invitation token is consumed only once`() {
        val viewModel = createViewModel()

        viewModel.setPendingInvitation("invitation-token")

        assertEquals("invitation-token", viewModel.consumePendingInvitation())
        assertEquals("", viewModel.consumePendingInvitation())
    }

    @Test
    fun `clearing pending deep links removes the pending invitation`() {
        val viewModel = createViewModel()

        viewModel.setPendingInvitation("invitation-token")

        viewModel.clearPendingDeepLinks()

        assertEquals("", viewModel.consumePendingInvitation())
    }

    @Test
    fun `pending invitation token is restored from saved state`() {
        val savedStateHandle = SavedStateHandle()

        createViewModel(savedStateHandle).setPendingInvitation("invitation-token")

        assertEquals(
            "invitation-token",
            createViewModel(savedStateHandle).consumePendingInvitation()
        )
    }
}
