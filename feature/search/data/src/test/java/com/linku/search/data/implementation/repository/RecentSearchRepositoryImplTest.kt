package com.linku.search.data.implementation.repository

import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.search.data.api.SearchHistoryApi
import com.linku.core.data.api.dto.BaseResponse
import com.linku.search.data.api.dto.SearchHistoryItemResponseDTO
import com.linku.search.domain.model.RecentQuery
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RecentSearchRepositoryImplTest {

    private lateinit var api: FakeSearchHistoryApi
    private lateinit var repository: RecentSearchRepositoryImpl

    @Before
    fun setUp() {
        api = FakeSearchHistoryApi()
        repository = RecentSearchRepositoryImpl(api)
    }

    @Test
    fun `최근 검색어 목록을 도메인 모델로 반환한다`() = runTest {
        api.recentKeywordsResponse = BaseResponse(
            isSuccess = true,
            code = "COMMON200",
            message = "성공",
            result = listOf(
                SearchHistoryItemResponseDTO(
                    searchHistoryId = 1L,
                    keyword = "Compose"
                )
            )
        )

        assertEquals(
            AppResult.Success(listOf(RecentQuery(searchHistoryId = 1L, keyword = "Compose"))),
            repository.getRecentQueries(),
        )
    }

    @Test
    fun `검색 기록 ID로 단일 삭제를 요청한다`() = runTest {
        val result = repository.remove(searchHistoryId = 32L)

        assertEquals(AppResult.Success(Unit), result)
        assertEquals(32L, api.deletedSearchHistoryId)
    }

    @Test
    fun `검색 기록 전체 삭제를 요청한다`() = runTest {
        val result = repository.clear()

        assertEquals(AppResult.Success(Unit), result)
        assertTrue(api.deleteAllCalled)
    }

    @Test
    fun `서버가 거절한 조회는 실패로 반환한다`() = runTest {
        api.recentKeywordsResponse = BaseResponse(
            isSuccess = false,
            code = "LINKU4043",
            message = "검색 기록이 존재하지 않습니다.",
            result = emptyList()
        )

        assertEquals(
            AppResult.Failure(DataError.Network.UNKNOWN),
            repository.getRecentQueries(),
        )
    }

    private class FakeSearchHistoryApi : SearchHistoryApi {
        var recentKeywordsResponse = BaseResponse(
            isSuccess = true,
            code = "COMMON200",
            message = "성공",
            result = emptyList<SearchHistoryItemResponseDTO>()
        )
        var deletedSearchHistoryId: Long? = null
        var deleteAllCalled: Boolean = false

        override suspend fun getRecentKeywords(): BaseResponse<List<SearchHistoryItemResponseDTO>> =
            recentKeywordsResponse

        override suspend fun deleteAllKeywords(): BaseResponse<Map<String, Any?>?> {
            deleteAllCalled = true
            return successUnitResponse()
        }

        override suspend fun deleteKeyword(searchHistoryId: Long): BaseResponse<Map<String, Any?>?> {
            deletedSearchHistoryId = searchHistoryId
            return successUnitResponse()
        }

        private fun successUnitResponse(): BaseResponse<Map<String, Any?>?> =
            BaseResponse(
                isSuccess = true,
                code = "COMMON200",
                message = "성공",
                result = null
            )
    }
}
