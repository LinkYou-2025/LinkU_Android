package com.linku.home.presentation.paging

import androidx.paging.PagingSource.LoadParams
import androidx.paging.PagingSource.LoadResult
import com.linku.core.domain.model.link.LinkSimpleInfo
import com.linku.core.domain.model.link.RecommendationPage
import com.linku.core.domain.repository.FakeLinkuRepository
import com.linku.core.domain.result.AppErrorException
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** [RecommendationPagingSource]가 다음 커서를 이어 요청하고, 실패와 잘못된 커서를 오류로 알리는지 확인합니다. */
class RecommendationPagingSourceTest {

    private val requestedCursors = mutableListOf<String?>()
    private val linkuRepository = FakeLinkuRepository()

    /** [cursor]로 한 페이지를 불러옵니다. 서버는 [response]로 응답합니다. */
    private suspend fun load(
        cursor: String?,
        response: AppResult<RecommendationPage, DataError.Network>,
    ): LoadResult<String, LinkSimpleInfo> {
        linkuRepository.onRecommendLinks = { requested ->
            requestedCursors += requested
            response
        }
        val pagingSource = RecommendationPagingSource(
            linkuRepository = linkuRepository,
            situationId = 1L,
            emotionId = 1L,
            pageSize = PAGE_SIZE,
        )
        val params = if (cursor == null) {
            LoadParams.Refresh<String>(key = null, loadSize = PAGE_SIZE, placeholdersEnabled = false)
        } else {
            LoadParams.Append(key = cursor, loadSize = PAGE_SIZE, placeholdersEnabled = false)
        }
        return pagingSource.load(params)
    }

    /** 다음 페이지가 [hasNext]이고 다음 커서가 [nextCursor]인 빈 응답을 만듭니다. */
    private fun page(nextCursor: String?, hasNext: Boolean) =
        AppResult.Success(RecommendationPage(items = emptyList(), nextCursor = nextCursor, hasNext = hasNext))

    /** 오류로 끝난 결과에서 화면이 문구를 정할 때 쓰는 원인을 꺼냅니다. */
    private fun LoadResult<String, LinkSimpleInfo>.error() =
        ((this as LoadResult.Error).throwable as AppErrorException).error

    @Test
    fun `다음 페이지가 있으면 받은 커서로 이어서 요청하게 한다`() = runTest {
        val result = load(cursor = null, response = page(nextCursor = "next", hasNext = true))

        assertEquals("next", (result as LoadResult.Page).nextKey)
        assertEquals(listOf<String?>(null), requestedCursors)
    }

    @Test
    fun `마지막 페이지면 커서가 있어도 더 요청하지 않는다`() = runTest {
        val result = load(cursor = "last", response = page(nextCursor = "last", hasNext = false))

        assertNull((result as LoadResult.Page).nextKey)
        assertEquals(listOf<String?>("last"), requestedCursors)
    }

    @Test
    fun `저장소의 실패를 그대로 알린다`() = runTest {
        val result = load(cursor = null, response = AppResult.Failure(DataError.Network.NO_INTERNET))

        assertEquals(DataError.Network.NO_INTERNET, result.error())
    }

    @Test
    fun `다음 페이지가 있다면서 커서가 없거나 그대로면 오류로 알린다`() = runTest {
        listOf(null, " ", "same").forEach { nextCursor ->
            val result = load(cursor = "same", response = page(nextCursor, hasNext = true))

            assertEquals("$nextCursor", DataError.Network.UNKNOWN, result.error())
        }
    }

    private companion object {
        const val PAGE_SIZE = 10
    }
}
