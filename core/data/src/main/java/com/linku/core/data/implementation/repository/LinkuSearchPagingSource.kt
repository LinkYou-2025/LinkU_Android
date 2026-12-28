package com.linku.core.data.implementation.repository

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.linku.core.data.network.requireResult
import com.linku.core.data.network.safeApiCall
import com.linku.core.domain.model.search.LinkuSearchInfo
import com.linku.core.data.api.LinkuApi
import com.linku.core.data.mapper.toDomain
import com.linku.core.domain.result.AppErrorException
import com.linku.core.domain.result.AppResult

class LinkuSearchPagingSource(
    private val linkuApi: LinkuApi,
    private val searchQuery: String,
) : PagingSource<Long, LinkuSearchInfo>() {

    override suspend fun load(params: LoadParams<Long>): LoadResult<Long, LinkuSearchInfo> {
        val cursor = params.key ?: INITIAL_CURSOR
        val size = params.loadSize.coerceIn(MIN_PAGE_SIZE, MAX_PAGE_SIZE)
        val result = safeApiCall {
            val response = linkuApi.searchLinks(
                searchQuery = searchQuery,
                cursor = cursor,
                size = size,
            ).requireResult()
            response to response.items.orEmpty().mapNotNull { it.toDomain() }
        }

        return when (result) {
            is AppResult.Failure -> LoadResult.Error(AppErrorException(result.error))
            is AppResult.Success -> {
                val (response, items) = result.data
                LoadResult.Page(
                    data = items,
                    prevKey = null,
                    nextKey = if (response.hasNext == true) {
                        response.nextCursor?.takeUnless { it == cursor }
                    } else {
                        null
                    },
                )
            }
        }
    }

    override fun getRefreshKey(
        state: PagingState<Long, LinkuSearchInfo>,
    ): Long? = null

    private companion object {
        const val INITIAL_CURSOR = 0L
        const val MIN_PAGE_SIZE = 1
        const val MAX_PAGE_SIZE = 20
    }
}
