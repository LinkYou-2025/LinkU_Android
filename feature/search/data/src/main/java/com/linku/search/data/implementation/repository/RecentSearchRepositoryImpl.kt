package com.linku.search.data.implementation.repository

import com.linku.core.data.network.requireResult
import com.linku.core.data.network.requireSuccess
import com.linku.core.data.network.safeApiCall
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
import com.linku.search.data.api.SearchHistoryApi
import com.linku.search.data.mapper.toDomain
import com.linku.search.domain.model.RecentQuery
import com.linku.search.domain.repository.RecentSearchRepository
import javax.inject.Inject

/**
 * 서버에 저장된 검색 기록을 조회하고 삭제하는 [RecentSearchRepository] 구현입니다.
 *
 * @property searchHistoryApi 검색 기록 API
 */
class RecentSearchRepositoryImpl @Inject constructor(
    private val searchHistoryApi: SearchHistoryApi
) : RecentSearchRepository {

    override suspend fun getRecentQueries(): AppResult<List<RecentQuery>, DataError.Network> =
        safeApiCall {
            searchHistoryApi.getRecentKeywords().requireResult().map { it.toDomain() }
        }

    override suspend fun remove(searchHistoryId: Long): EmptyResult<DataError.Network> =
        safeApiCall { searchHistoryApi.deleteKeyword(searchHistoryId).requireSuccess() }

    override suspend fun clear(): EmptyResult<DataError.Network> =
        safeApiCall { searchHistoryApi.deleteAllKeywords().requireSuccess() }
}
