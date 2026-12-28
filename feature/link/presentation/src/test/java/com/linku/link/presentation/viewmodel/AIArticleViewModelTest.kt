package com.linku.link.presentation.viewmodel

import com.linku.core.domain.analytics.AnalyticsEvent
import com.linku.core.domain.analytics.RecordingAnalyticsLogger
import com.linku.core.domain.analytics.SummarySource
import com.linku.core.domain.model.aiarticle.AiArticle
import com.linku.core.domain.model.aiarticle.AiArticleError
import com.linku.core.domain.repository.AIArticleRepository
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.testing.MainDispatcherRule
import com.linku.core.domain.testing.unsupported
import com.linku.core.presentation.text.UiText
import com.linku.core.presentation.text.toUiText
import com.linku.link.presentation.R
import com.linku.link.presentation.model.AIArticleAction
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** [AIArticleViewModel]의 요약 요청과 표시할 태그, 요약의 선택을 검증합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class AIArticleViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val analyticsLogger = RecordingAnalyticsLogger()
    private var requestCount = 0
    private var onGetAiArticle: suspend () -> AppResult<AiArticle, AiArticleError> =
        { AppResult.Success(aiArticle()) }

    private val viewModel by lazy {
        AIArticleViewModel(
            aiArticleRepository = object : AIArticleRepository by unsupported() {
                override suspend fun getAiArticle(userLinkuId: Long): AppResult<AiArticle, AiArticleError> {
                    requestCount++
                    return onGetAiArticle()
                }
            },
            analyticsLogger = analyticsLogger,
        )
    }

    @Test
    fun `요약을 받기 전에는 링크에 저장된 키워드와 요약을 표시한다`() {
        viewModel.onAction(
            AIArticleAction.OnLinkContentChange(keyword = "#안드로이드, 코틀린,, #a,b,c", summary = " 저장된 요약 ")
        )

        assertEquals(listOf("안드로이드", "코틀린", "a", "b"), viewModel.state.value.displayTags)
        assertEquals("저장된 요약", viewModel.state.value.displaySummary)
    }

    @Test
    fun `저장된 키워드와 요약이 없으면 비워 둔다`() {
        viewModel.onAction(AIArticleAction.OnLinkContentChange(keyword = null, summary = null))

        assertTrue(viewModel.state.value.displayTags.isEmpty())
        assertEquals("", viewModel.state.value.displaySummary)
    }

    @Test
    fun `요청하는 동안 로딩을 표시하고 다시 눌러도 한 번만 요청한다`() = runTest {
        val gate = CompletableDeferred<Unit>()
        onGetAiArticle = {
            gate.await()
            AppResult.Success(aiArticle(summary = " 새 요약 ", tags = listOf(" 태그 ", "")))
        }

        viewModel.onAction(AIArticleAction.OnSummaryRequest(LINK_ID))
        runCurrent()
        assertTrue(viewModel.state.value.isLoading)
        viewModel.onAction(AIArticleAction.OnSummaryRequest(LINK_ID))
        gate.complete(Unit)
        runCurrent()

        assertEquals(1, requestCount)
        assertFalse(viewModel.state.value.isLoading)
        assertEquals("새 요약", viewModel.state.value.displaySummary)
        assertEquals(listOf("태그"), viewModel.state.value.displayTags)
        assertEquals(
            listOf<AnalyticsEvent>(AnalyticsEvent.AiSummaryView(SummarySource.SAVED_LINK)),
            analyticsLogger.events,
        )
    }

    @Test
    fun `새로 받은 요약은 링크 내용이 바뀌어도 유지한다`() = runTest {
        viewModel.onAction(AIArticleAction.OnSummaryRequest(LINK_ID))
        runCurrent()

        viewModel.onAction(AIArticleAction.OnLinkContentChange(keyword = "키워드", summary = "저장된 요약"))

        assertEquals("요약", viewModel.state.value.displaySummary)
        assertEquals(listOf("태그"), viewModel.state.value.displayTags)
    }

    @Test
    fun `요약이 비어 있으면 오류를 안내하고 저장된 요약을 유지한다`() = runTest {
        onGetAiArticle = { AppResult.Success(aiArticle(summary = "  ")) }
        viewModel.onAction(AIArticleAction.OnLinkContentChange(keyword = null, summary = "저장된 요약"))

        viewModel.onAction(AIArticleAction.OnSummaryRequest(LINK_ID))
        runCurrent()

        assertFalse(viewModel.state.value.isLoading)
        assertEquals(UiText.StringResource(R.string.link_ai_article_empty), viewModel.state.value.errorMessage)
        assertEquals("저장된 요약", viewModel.state.value.displaySummary)
    }

    @Test
    fun `요청에 실패하면 원인에 맞게 안내한다`() = runTest {
        val cases = listOf(
            AiArticleError.CrawlingProhibited to
                UiText.StringResource(R.string.link_ai_article_crawling_prohibited),
            AiArticleError.ContentExtractionFailed to
                UiText.StringResource(R.string.link_ai_article_extraction_failed),
            AiArticleError.TimedOut to UiText.StringResource(R.string.link_ai_article_timed_out),
            AiArticleError.GenerationFailed to
                UiText.StringResource(R.string.link_ai_article_generation_failed),
            // 원인을 알 수 있으면 공통 문구로, 알 수 없으면 요약에 맞는 문구로 안내
            AiArticleError.Data(DataError.Network.NO_INTERNET) to DataError.Network.NO_INTERNET.toUiText(),
            AiArticleError.Data(DataError.Network.UNAUTHORIZED) to DataError.Network.UNAUTHORIZED.toUiText(),
            AiArticleError.Data(DataError.Network.REJECTED) to
                UiText.StringResource(R.string.link_ai_article_load_failed),
            AiArticleError.Data(DataError.Network.UNKNOWN) to
                UiText.StringResource(R.string.link_ai_article_load_failed),
        )

        cases.forEach { (error, message) ->
            onGetAiArticle = { AppResult.Failure(error) }
            viewModel.onAction(AIArticleAction.OnSummaryRequest(LINK_ID))
            runCurrent()

            assertEquals("$error", message, viewModel.state.value.errorMessage)
            assertFalse(viewModel.state.value.isLoading)
        }
    }

    @Test
    fun `오류를 안내하고 나면 지우고 다시 요청할 수 있다`() = runTest {
        onGetAiArticle = { AppResult.Failure(AiArticleError.TimedOut) }
        viewModel.onAction(AIArticleAction.OnSummaryRequest(LINK_ID))
        runCurrent()

        viewModel.onAction(AIArticleAction.OnErrorShown)
        assertNull(viewModel.state.value.errorMessage)

        onGetAiArticle = { AppResult.Success(aiArticle()) }
        viewModel.onAction(AIArticleAction.OnSummaryRequest(LINK_ID))
        runCurrent()
        assertEquals("요약", viewModel.state.value.displaySummary)
    }

    private companion object {
        const val LINK_ID = 7L

        fun aiArticle(summary: String = "요약", tags: List<String> = listOf("태그")) = AiArticle(
            id = 1L,
            userLinkuId = LINK_ID,
            emotionId = 1L,
            emotionName = "",
            categoryName = "",
            summary = summary,
            imgUrl = null,
            memo = null,
            tags = tags,
            title = "제목",
        )
    }
}
