package com.linku.file.data.implementation.repository

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.linku.core.data.network.requireResult
import com.linku.core.data.network.safeApiCall
import com.linku.core.domain.model.link.LinkItemInfo
import com.linku.core.domain.result.AppErrorException
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.file.data.api.FolderApi
import com.linku.file.data.mapper.toDomain

/**
 * 한 소분류 폴더에 저장된 링크를 서버의 문자열 커서 순서로 불러오는 [PagingSource]입니다.
 *
 * 첫 요청에는 `null` 커서를 전달합니다. 응답의 다음 커서가 `null`이면 마지막 페이지이며,
 * 공백이거나 현재 커서와 같으면 무한 append를 막기 위해 로드 실패로 처리합니다.
 *
 * @property folderApi 폴더 내부 링크 조회 API
 * @property folderId 링크를 조회할 소분류 폴더 ID
 * @property sort 서버에 전달할 링크 정렬 기준
 * @property includeLinks 폴더 응답에 링크 목록을 포함할지 여부
 */
internal class FolderLinksPagingSource(
    private val folderApi: FolderApi,
    private val folderId: Long,
    private val sort: String = DEFAULT_SORT,
    private val includeLinks: Boolean = true,
) : PagingSource<String, LinkItemInfo>() {

    /** 현재 커서에 해당하는 링크 페이지를 조회하고 다음 커서를 Paging 키로 연결합니다. */
    override suspend fun load(
        params: LoadParams<String>,
    ): LoadResult<String, LinkItemInfo> {
        val cursor = params.key
        val result = safeApiCall {
            val response = folderApi.getLinksFolders(
                folderId = folderId,
                limit = params.loadSize,
                cursor = cursor,
                sort = sort,
                includeLinks = includeLinks,
            ).requireResult()
            response.nextCursor to response.links.map { link -> link.toDomain(folderId) }
        }

        return when (result) {
            is AppResult.Failure -> LoadResult.Error(AppErrorException(result.error))
            is AppResult.Success -> {
                val (nextCursor, links) = result.data
                if (nextCursor != null && (nextCursor.isBlank() || nextCursor == cursor)) {
                    LoadResult.Error(AppErrorException(DataError.Network.UNKNOWN))
                } else {
                    LoadResult.Page(
                        data = links,
                        prevKey = null,
                        nextKey = nextCursor,
                    )
                }
            }
        }
    }

    /** 새로고침 시 이전 커서를 복원하지 않고 첫 페이지부터 다시 조회합니다. */
    override fun getRefreshKey(
        state: PagingState<String, LinkItemInfo>,
    ): String? = null

    private companion object {
        const val DEFAULT_SORT = "name"
    }
}
