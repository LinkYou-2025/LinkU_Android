package com.linku.link.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.linku.core.domain.analytics.AnalyticsEvent
import com.linku.core.domain.analytics.SummarySource
import com.linku.core.domain.result.onFailure
import com.linku.core.domain.result.onSuccess
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.core.presentation.text.UiText
import com.linku.link.presentation.R
import com.linku.link.presentation.model.AIArticleAction
import com.linku.link.presentation.model.AIArticleState
import com.linku.core.domain.model.aiarticle.AiArticle
import com.linku.core.domain.repository.AIArticleRepository
import com.linku.core.domain.analytics.AnalyticsLogger
import com.linku.link.presentation.util.toUiText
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

            aiArticleRepository.getAiArticle(userLinkuId).onSuccess { aiArticle ->
                if (aiArticle.summary.isBlank()) {
                    updateState {
                        copy(
                            isLoading = false,
                            errorMessage = UiText.StringResource(R.string.link_ai_article_empty)
                        )
                    }
                    return@onSuccess
                }

                updateDisplayContent(
                    aiArticle = aiArticle,
                    isLoading = false,
                    clearError = true,
                )
            }.onFailure { error ->
                updateState { copy(isLoading = false, errorMessage = error.toUiText()) }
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

    private companion object {
        const val MAX_TAG_COUNT = 4
    }
}
