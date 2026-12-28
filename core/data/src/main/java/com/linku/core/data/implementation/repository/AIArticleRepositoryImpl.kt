package com.linku.core.data.implementation.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.linku.core.data.mapper.toAiArticleError
import com.linku.core.data.network.requireResult
import com.linku.core.data.network.safeApiCall
import com.linku.core.domain.model.aiarticle.AiArticle
import com.linku.core.domain.model.aiarticle.AiArticleError
import com.linku.core.domain.model.aiarticle.AiArticleLink
import com.linku.core.domain.model.category.CategoryType
import com.linku.core.domain.repository.AIArticleRepository
import com.linku.core.data.api.AIArticleApi
import com.linku.core.domain.result.AppResult
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/**
 * [AIArticleApi]를 통해 AI 요약 상세와 요약된 링크 목록을 제공하는 저장소 구현체입니다.
 *
 * @property aiArticleApi AI 요약 및 링크 서버 API
 */
class AIArticleRepositoryImpl @Inject constructor(
    private val aiArticleApi: AIArticleApi,
) : AIArticleRepository {

    /** 선택한 링크의 AI 요약 상세를 조회합니다. */
    override suspend fun getAiArticle(userLinkuId: Long): AppResult<AiArticle, AiArticleError> =
        safeApiCall(toError = { it.toAiArticleError() }) {
            val dto = aiArticleApi.getAiArticle(userLinkuId = userLinkuId).requireResult()

            AiArticle(
                id = dto.id,
                userLinkuId = requireNotNull(dto.userLinkuId) {
                    "AI 요약 응답에 userLinkuId가 없습니다."
                },
                emotionId = dto.emotionId,
                emotionName = dto.emotionName,
                categoryName = dto.categoryName,
                summary = dto.summary.orEmpty(),
                imgUrl = dto.imgUrl,
                memo = dto.memo,
                tags = dto.tags
                    ?.split(",")
                    ?.map { tag -> tag.trim() }
                    ?.filter { tag -> tag.isNotBlank() }
                    .orEmpty(),
                title = dto.title
            )
        }

    /**
     * AI 요약이 생성된 저장 링크를 커서 페이징 스트림으로 조회합니다.
     *
     * @param category 필터링할 카테고리. `null`이면 모든 카테고리를 조회합니다.
     */
    override fun getAiArticleLinks(
        category: CategoryType?,
    ): Flow<PagingData<AiArticleLink>> =
        Pager(
            config = PagingConfig(
                pageSize = AI_ARTICLE_LINK_PAGE_SIZE,
                initialLoadSize = AI_ARTICLE_LINK_PAGE_SIZE,
                enablePlaceholders = false,
            ),
            pagingSourceFactory = {
                // 필터가 바뀐 경우 새 Pager가 독립된 PagingSource를 생성하여 커서를 첫 페이지부터 시작합니다.
                AiArticleLinkPagingSource(
                    aiArticleApi = aiArticleApi,
                    category = category,
                )
            },
        ).flow

    private companion object {
        const val AI_ARTICLE_LINK_PAGE_SIZE = 10
    }
}
