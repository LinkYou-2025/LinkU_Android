package com.linku.search.domain.repository

import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
import com.linku.search.domain.model.RecentQuery

/** 최근 검색 기록을 조회하고 삭제하는 저장소 계약입니다. */
interface RecentSearchRepository {

    /** 최근 검색 기록을 조회합니다. */
    suspend fun getRecentQueries(): AppResult<List<RecentQuery>, DataError.Network>

    /**
     * 검색 기록 하나를 삭제합니다.
     *
     * @param searchHistoryId 삭제할 검색 기록 ID
     */
    suspend fun remove(searchHistoryId: Long): EmptyResult<DataError.Network>

    /** 검색 기록을 모두 삭제합니다. */
    suspend fun clear(): EmptyResult<DataError.Network>
}
