package com.linku.link.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.linku.core.domain.analytics.AnalyticsEvent
import com.linku.core.domain.analytics.SummarySource
import com.linku.core.domain.error.ApiError
import com.linku.core.domain.error.NetworkError
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.link.presentation.model.AIArticleAction
import com.linku.link.presentation.model.AIArticleState
import com.linku.core.domain.model.AiArticle
import com.linku.core.domain.repository.AIArticleRepository
import com.linku.core.domain.analytics.AnalyticsLogger
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 링크 상세에서 AI 요약을 요청하고 표시할 태그와 요약을 정하는 ViewModel입니다.
 *
 * @param aiArticleRepository AI 요약을 요청
 * @param analyticsLogger AI 요약의 열람을 기록
 */
@HiltViewModel
internal class AIArticleViewModel @Inject constructor(
    private val aiArticleRepository: AIArticleRepository,
    private val analyticsLogger: AnalyticsLogger,
) : BaseViewModel<AIArticleState, AIArticleAction, Nothing>(AIArticleState()) {

    private var linkKeyword: String? = null
    private var linkSummary: String? = null

    override fun onAction(action: AIArticleAction) {
        when (action) {
            is AIArticleAction.OnLinkContentChange -> setLinkContent(action.keyword, action.summary)
            is AIArticleAction.OnSummaryRequest -> getAiArticle(action.userLinkuId)
            AIArticleAction.OnErrorShown -> updateState { copy(errorMessage = null) }
        }
    }

    private fun setLinkContent(
        keyword: String?,
        summary: String?,
    ) {
        linkKeyword = keyword
        linkSummary = summary

        updateDisplayContent(
            aiArticle = state.value.aiArticle,
        )
    }

    private fun getAiArticle(userLinkuId: Long) {
        if (state.value.isLoading) return

        analyticsLogger.log(AnalyticsEvent.AiSummaryView(SummarySource.SAVED_LINK))

        viewModelScope.launch {
            updateState {
                copy(
                    isLoading = true,
                    errorMessage = null
                )
            }

            runCatching {
                aiArticleRepository.getAiArticle(userLinkuId)
            }.onSuccess { aiArticle ->
                if (aiArticle.summary.isBlank()) {
                    updateState {
                        copy(
                            isLoading = false,
                            errorMessage = "AI 요약 결과가 비어 있어요. 다시 시도해 주세요."
                        )
                    }
                    return@onSuccess
                }

                updateDisplayContent(
                    aiArticle = aiArticle,
                    isLoading = false,
                    clearError = true,
                )
            }.onFailure { throwable ->
                updateState {
                    copy(
                        isLoading = false,
                        errorMessage = throwable.toAiArticleErrorMessage(),
                    )
                }
            }
        }
    }

    private fun updateDisplayContent(
        aiArticle: AiArticle?,
        isLoading: Boolean = state.value.isLoading,
        clearError: Boolean = false,
    ) {
        updateState {
            copy(
                isLoading = isLoading,
                aiArticle = aiArticle,
                displayTags = aiArticle
                    ?.tags
                    ?.map { tag -> tag.trim() }
                    ?.filter { tag -> tag.isNotBlank() }
                    ?.take(MAX_TAG_COUNT)
                    ?.takeIf { tags -> tags.isNotEmpty() }
                    ?: linkKeyword.toTags(),
                displaySummary = aiArticle
                    ?.summary
                    ?.trim()
                    ?.takeIf { summary -> summary.isNotBlank() }
                    ?: linkSummary
                        ?.trim()
                        .orEmpty(),
                errorMessage = if (clearError) null else errorMessage,
            )
        }
    }

    private fun String?.toTags(): List<String> {
        return orEmpty()
            .split(",")
            .map { keyword -> keyword.trim().removePrefix("#") }
            .filter { keyword -> keyword.isNotBlank() }
            .take(MAX_TAG_COUNT)
    }

    private fun Throwable.toAiArticleErrorMessage(): String {
        val causeError = cause

        val error: Throwable = when {
            this is ApiError || this is NetworkError -> this

            causeError is ApiError ||
                    causeError is NetworkError -> causeError

            else -> this
        }

        return when (error) {
            is ApiError.Crawler.ContentExtractionProhibited -> {
                "해당 사이트는 크롤링이 금지되어 AI 요약을 만들 수 없어요."
            }

            is ApiError.OpenAi.InvalidResponse,
            is ApiError.OpenAi.ParseError,
            is ApiError.AiArticle.InternalServerError,
            is ApiError.Common.InternalServer -> {
                "AI 요약에 실패했어요. 잠시 후 다시 시도해 주세요."
            }

            is ApiError.Crawler.ContentExtractionFailed -> {
                "웹페이지 내용을 불러오지 못해 AI 요약을 만들 수 없어요."
            }

            is ApiError.Gemini.Timeout,
            is NetworkError.Timeout -> {
                "AI 요약 요청 시간이 초과되었어요. 다시 시도해 주세요."
            }

            is NetworkError.NoConnection -> {
                error.displayMessage
            }

            is ApiError -> {
                error.displayMessage
            }

            else -> {
                error.message
                    ?.takeIf { it.isNotBlank() }
                    ?: "AI 요약을 불러오지 못했어요. 다시 시도해 주세요."
            }
        }
    }

    private companion object {
        const val MAX_TAG_COUNT = 4
    }
}
