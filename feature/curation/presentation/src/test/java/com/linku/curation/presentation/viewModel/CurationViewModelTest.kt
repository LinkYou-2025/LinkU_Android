package com.linku.curation.presentation.viewModel

import androidx.lifecycle.viewModelScope
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.testing.MainDispatcherRule
import com.linku.core.domain.testing.unsupported
import com.linku.core.presentation.text.UiText
import com.linku.curation.domain.model.MyLatestCuration
import com.linku.curation.domain.model.SectionItem
import com.linku.curation.domain.repository.CurationRepository
import com.linku.curation.domain.usecase.CurationMainUseCase
import com.linku.curation.presentation.R
import com.linku.curation.presentation.viewModel.action.CurationAction
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/** [CurationViewModel]이 조회 실패는 알리고 화면을 닫아 취소된 조회는 알리지 않는지 확인합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class CurationViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    /** 카드 문구 조회가 돌려줄 결과 */
    private var onGetSections: suspend () -> AppResult<List<SectionItem>, DataError.Network> =
        { AppResult.Success(emptyList()) }

    private fun createViewModel() = CurationViewModel(
        CurationMainUseCase(
            object : CurationRepository by unsupported() {
                override suspend fun getSections(month: String?) = onGetSections()
                override suspend fun getLatestCuration() =
                    AppResult.Success(MyLatestCuration(curationId = 1L, month = "2026-01", thumbnailUrl = null))
            }
        )
    )

    @Test
    fun `불러오지 못하면 알리고 다시 시도하면 불러온다`() = runTest {
        onGetSections = { AppResult.Failure(DataError.Network.NO_INTERNET) }
        val viewModel = createViewModel()
        runCurrent()
        assertEquals(
            UiText.StringResource(R.string.curation_main_load_failed),
            viewModel.state.value.errorMessage,
        )

        onGetSections = { AppResult.Success(emptyList()) }
        viewModel.onAction(CurationAction.Retry)
        runCurrent()
        assertNull(viewModel.state.value.errorMessage)
        assertNotNull(viewModel.state.value.curationMain)
    }

    @Test
    fun `불러오는 중에 화면을 닫으면 실패로 알리지 않는다`() = runTest {
        onGetSections = { awaitCancellation() }
        val viewModel = createViewModel()
        runCurrent()

        viewModel.viewModelScope.cancel()
        runCurrent()

        assertNull(viewModel.state.value.errorMessage)
    }
}
