package com.linku.search.domain.repository

import com.linku.search.domain.model.RecentQuery

interface RecentSearchRepository {
    suspend fun getRecentQueries(): Result<List<RecentQuery>>
    suspend fun remove(searchHistoryId: Long): Result<Unit>
    suspend fun clear(): Result<Unit>
}
