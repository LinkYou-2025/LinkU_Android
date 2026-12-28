package com.linku.core.data.implementation.repository

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.linku.core.data.network.requireResult
import com.linku.core.data.network.safeApiCall
import com.linku.core.domain.model.aiarticle.AiArticleLink
import com.linku.core.domain.model.category.CategoryType
import com.linku.core.data.api.AIArticleApi
import com.linku.core.data.mapper.toDomain
import com.linku.core.domain.result.AppErrorException
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError

/**
 * AI 요약이 생성된 저장 링크를 서버 커서 기반으로 불러오는 [PagingSource]입니다.
 *
 * 첫 요청에는 `null` 커서를 그대로 전달하여 쿼리에서 생략합니다. 다음 페이지가 있다는
 * 응답에 정수형 커서가 없거나 기존 커서가 반복되면 무한 요청을 막기 위해 로드 실패로
 * 처리합니다.
 *
 * @property aiArticleApi AI 요약 링크 목록 API
 * @property category 필터링할 카테고리. `null`이면 전체 조회
 */
internal class AiArticleLinkPagingSource(
    private val aiArticleApi: AIArticleApi,
    private val category: CategoryType?,
) : PagingSource<Long, AiArticleLink>() {

    /** 현재 커서에 해당하는 AI 요약 링크 페이지를 로드합니다. */
    override suspend fun load(
        params: LoadParams<Long>,
    ): LoadResult<Long, AiArticleLink> {
        val cursor = params.key
        val result = safeApiCall {
            val page = aiArticleApi.getAiArticleLinks(
                categoryId = category?.id,
                cursor = cursor,
                limit = params.loadSize,
            ).requireResult()
            page to page.linkuList.map { item -> item.toDomain() }
        }

        return when (result) {
            is AppResult.Failure -> LoadResult.Error(AppErrorException(result.error))
            is AppResult.Success -> {
                val (page, items) = result.data
                val nextCursor = page.nextCursor

                when {
                    !page.hasNext -> LoadResult.Page(
                        data = items,
                        prevKey = null,
                        nextKey = null,
                    )
                    // hasNext가 true이면 서버가 반환한 커서가 다음 요청으로 진행할 수 있어야 합니다.
                    nextCursor == null || nextCursor == cursor ->
                        LoadResult.Error(AppErrorException(DataError.Network.UNKNOWN))
                    else -> LoadResult.Page(
                        data = items,
                        prevKey = null,
                        nextKey = nextCursor,
                    )
                }
            }
        }
    }

    /** 새로고침 시 첫 페이지부터 최신 저장 순으로 다시 조회합니다. */
    override fun getRefreshKey(
        state: PagingState<Long, AiArticleLink>,
    ): Long? = null
}
