package com.linku.home.presentation.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.linku.core.domain.model.link.LinkSimpleInfo
import com.linku.core.domain.repository.LinkuRepository
import com.linku.core.domain.result.AppErrorException
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError

class RecommendationPagingSource(
    private val linkuRepository: LinkuRepository,
    private val situationId: Long,
    private val emotionId: Long,
    private val pageSize: Int,
) : PagingSource<String, LinkSimpleInfo>() {

    override suspend fun load(
        params: LoadParams<String>,
    ): PagingSource.LoadResult<String, LinkSimpleInfo> {
        val cursor = params.key

        val result = linkuRepository.recommendLinks(
            situationId = situationId,
            emotionId = emotionId,
            cursor = cursor,
            size = pageSize,
        )

        return when (result) {
            is AppResult.Failure -> LoadResult.Error(AppErrorException(result.error))
            is AppResult.Success -> {
                val page = result.data
                val nextCursor = page.nextCursor

                when {
                    !page.hasNext -> LoadResult.Page(
                        data = page.items,
                        prevKey = null,
                        nextKey = null,
                    )

                    // 다음 페이지가 있다면서 커서가 없거나 그대로이면 같은 요청이 반복되므로 실패로 처리
                    nextCursor.isNullOrBlank() || nextCursor == cursor ->
                        LoadResult.Error(AppErrorException(DataError.Network.UNKNOWN))

                    else -> LoadResult.Page(
                        data = page.items,
                        prevKey = null,
                        nextKey = nextCursor,
                    )
                }
            }
        }
    }

    override fun getRefreshKey(
        state: PagingState<String, LinkSimpleInfo>,
    ): String? {
        /*
         * 현재 API는 이전 cursor를 제공하지 않습니다.
         * refresh 시 첫 페이지부터 다시 요청합니다.
         */
        return null
    }
}
