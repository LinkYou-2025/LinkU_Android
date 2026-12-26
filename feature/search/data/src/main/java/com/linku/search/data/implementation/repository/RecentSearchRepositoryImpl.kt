package com.linku.search.data.implementation.repository

import com.linku.search.domain.model.RecentQuery
import com.linku.search.domain.repository.RecentSearchRepository
import com.linku.search.data.api.SearchHistoryApi
import com.linku.core.data.api.safeApiCall
import com.linku.core.data.api.safeApiCallUnit
import com.linku.search.data.mapper.toDomain
import javax.inject.Inject

class RecentSearchRepositoryImpl @Inject constructor(
    private val searchHistoryApi: SearchHistoryApi
) : RecentSearchRepository {

    override suspend fun getRecentQueries(): Result<List<RecentQuery>> =
        safeApiCall {
            searchHistoryApi.getRecentKeywords()
        }.map { response ->
            response.map { it.toDomain() }
        }

    override suspend fun remove(searchHistoryId: Long): Result<Unit> =
        safeApiCallUnit {
            searchHistoryApi.deleteKeyword(searchHistoryId)
        }

    override suspend fun clear(): Result<Unit> =
        safeApiCallUnit {
            searchHistoryApi.deleteAllKeywords()
        }
}
