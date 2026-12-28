package com.linku.file.data.implementation.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.linku.core.data.network.requireResult
import com.linku.core.data.network.requireSuccess
import com.linku.core.data.network.safeApiCall
import com.linku.core.data.network.safeLocalCall
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
import com.linku.core.domain.result.map
import com.linku.file.data.mapper.toFolderNameError
import com.linku.file.domain.model.FolderInfo
import com.linku.file.domain.model.FolderNameError
import com.linku.file.domain.model.FolderPermission
import com.linku.file.domain.model.FolderPermissionInfo
import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.core.domain.model.link.LinkItemInfo
import com.linku.file.domain.model.OwnedSharedFolderInfo
import com.linku.file.domain.model.ParentFolderSort
import com.linku.file.domain.model.SharedFolderInfo
import com.linku.file.domain.model.SharedFolderSimpleInfo
import com.linku.file.domain.repository.FolderRepository
import com.linku.file.data.api.FolderApi
import com.linku.core.data.api.LinkuApi
import com.linku.file.data.api.dto.FolderCreateRequestDTO
import com.linku.file.data.api.dto.FolderTreeResponseDTO
import com.linku.file.data.api.dto.FolderUpdateRequestDTO
import com.linku.file.data.api.dto.UpdateBookmarkRequestDTO
import com.linku.core.data.api.dto.folder.UpdateLinkFolderDTO
import com.linku.file.data.mapper.toDomain
import com.linku.file.data.mapper.toRequestDto
import com.linku.file.data.preference.FolderSortPreference
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class FolderRepositoryImpl @Inject constructor(
    private val folderApi: FolderApi,
    private val linkuApi: LinkuApi,
    private val folderSortPreference: FolderSortPreference,
) : FolderRepository {

    override val parentFolderSort: Flow<ParentFolderSort> =
        folderSortPreference.parentFolderSort

    // 폴더 북마크 등록/해제
    override suspend fun updateBookmark(
        folderId: Long,
        isBookmarked: Boolean
    ): AppResult<Boolean, DataError.Network> = safeApiCall {
        folderApi.updateBookmark(folderId, UpdateBookmarkRequestDTO(isBookmarked))
            .requireResult()
            .isBookmarked
    }

    // 중분류 폴더 조회
    override suspend fun getParentfolders(
        sort: String?,
    ): AppResult<List<FolderSimpleInfo>, DataError.Network> = safeApiCall {
        folderApi.getParentfolders(sort ?: ParentFolderSort.NAME.query)
            .requireResult()
            .map { it.toDomain() }
    }

    override suspend fun getParentFoldersBySort(
        sort: ParentFolderSort,
    ): AppResult<List<FolderSimpleInfo>, DataError.Network> = safeApiCall {
        folderApi.getParentFoldersBySort(sort.query).requireResult().map { it.toDomain() }
    }

    override suspend fun setParentFolderSort(sort: ParentFolderSort): EmptyResult<DataError.Local> =
        safeLocalCall { folderSortPreference.setParentFolderSort(sort) }

    // 소분류 폴더 조회
    override suspend fun getSubfolders(
        parentFolderId: Long
    ): AppResult<List<FolderSimpleInfo>, DataError.Network> = safeApiCall {
        folderApi.getSubfolders(parentFolderId)
            .requireResult()
            .map { it.toDomain(parentFolderIdFallback = parentFolderId) }
    }

    // (중/소분류) 폴더 내부 폴더, 링크 조회
    override suspend fun getLinksFolders(
        folderId: Long,
        limit: Int?,
        cursor: String?,
        sort: String?,
        onGetFolders: (List<FolderSimpleInfo>) -> Unit,
        onGetLinks: (List<LinkItemInfo>) -> Unit
    ): AppResult<String?, DataError.Network> = safeApiCall {
        val response = folderApi.getLinksFolders(folderId, limit, cursor, sort).requireResult()
        Triple(
            response.folders.map { it.toDomain(folderId) },
            response.links.map { it.toDomain(folderId) },
            response.nextCursor,
        )
    }.map { (folders, links, nextCursor) ->
        // 링크를 변환하지 못했을 때 폴더만 바뀌지 않도록 모두 변환한 뒤 전달
        onGetFolders(folders)
        onGetLinks(links)
        nextCursor
    }

    /** 지정한 소분류 폴더의 저장 링크를 독립된 커서 페이징 스트림으로 제공합니다. */
    override fun getFolderLinks(folderId: Long): Flow<PagingData<LinkItemInfo>> =
        Pager(
            config = PagingConfig(
                pageSize = FOLDER_LINK_PAGE_SIZE,
                initialLoadSize = FOLDER_LINK_PAGE_SIZE,
                enablePlaceholders = false,
            ),
            pagingSourceFactory = {
                FolderLinksPagingSource(
                    folderApi = folderApi,
                    folderId = folderId,
                )
            },
        ).flow

    // 하위 폴더 생성
    override suspend fun createSubfolder(
        parentFolderId: Long,
        folderName: String
    ): AppResult<FolderInfo, FolderNameError> = safeApiCall(toError = { it.toFolderNameError() }) {
        folderApi.createSubfolder(parentFolderId, FolderCreateRequestDTO(folderName))
            .requireResult()
            .toDomain()
    }

    // 하위 폴더 수정
    override suspend fun updateSubfolder(
        folderId: Long,
        folderName: String
    ): AppResult<FolderInfo, FolderNameError> = safeApiCall(toError = { it.toFolderNameError() }) {
        folderApi.updateSubfolder(folderId, FolderUpdateRequestDTO(folderName))
            .requireResult()
            .toDomain()
    }

    // 하위 폴더 삭제
    override suspend fun deleteSubfolder(folderId: Long): EmptyResult<DataError.Network> =
        safeApiCall { folderApi.deleteSubfolder(folderId).requireSuccess() }

    // 공유 받은 폴더 목록 조회
    override suspend fun getSharedFolders(): AppResult<List<SharedFolderInfo>, DataError.Network> =
        safeApiCall { folderApi.getSharedFolders().requireResult().map { it.toDomain() } }

    override suspend fun getOwnedSharedFolders(): AppResult<List<OwnedSharedFolderInfo>, DataError.Network> =
        safeApiCall {
            folderApi.getMySharedFolders().requireResult().map { response ->
                OwnedSharedFolderInfo(
                    folderId = response.folderId,
                    folderName = response.folderName,
                    memberCount = response.memberCount,
                )
            }
        }

    override suspend fun leaveOwnedSharedFolder(folderId: Long): EmptyResult<DataError.Network> =
        safeApiCall { folderApi.leaveOwnedSharedFolder(folderId).requireSuccess() }

    override suspend fun leaveReceivedSharedFolder(folderId: Long): EmptyResult<DataError.Network> =
        safeApiCall { folderApi.leaveReceivedSharedFolder(folderId).requireSuccess() }

    // 폴더 공유(뷰어 권한 설정)
    override suspend fun setFolderViewerPermission(
        folderId: Long,
    ): AppResult<SharedFolderSimpleInfo, DataError.Network> =
        safeApiCall { folderApi.setFolderViewerPermission(folderId).requireResult().toDomain() }

    // 폴더 비공개 전환
    override suspend fun setFolderPrivatePermission(
        folderId: Long,
    ): AppResult<SharedFolderSimpleInfo, DataError.Network> =
        safeApiCall { folderApi.setFolderPrivate(folderId).requireResult().toDomain() }

    // 폴더 뷰어 전체 조회
    override suspend fun getFolderViewers(
        folderId: Long,
    ): AppResult<List<FolderPermissionInfo>, DataError.Network> =
        safeApiCall { folderApi.getFolderViewers(folderId).requireResult().map { it.toDomain() } }

    // 뷰어 권한 수정
    override suspend fun updateViewerPermission(
        folderId: Long,
        userFolderId: Long,
        body: FolderPermission
    ): EmptyResult<DataError.Network> = safeApiCall {
        folderApi.updateViewerPermission(folderId, userFolderId, body.toRequestDto())
            .requireSuccess()
    }

    /**
     * 링크를 지정한 폴더로 이동합니다.
     *
     * @param linku 이동할 링크 정보
     * @param folderId 이동 대상 폴더 ID
     * @return 이동 요청에 사용한 링크 정보 또는 실패의 원인
     */
    override suspend fun updateLinkFolder(
        linku: LinkItemInfo,
        folderId: Long
    ): AppResult<LinkItemInfo, DataError.Network> = safeApiCall {
        linkuApi.updateLinkFolder(linku.userLinkuId, UpdateLinkFolderDTO(folderId)).requireResult()
        linku //TODO: 지민님께 왜 result를 안 던지고 이걸 던진 이유 물어보기!
    }

    private fun folderTreeConverter(
        response: List<FolderTreeResponseDTO>?
    ): List<FolderSimpleInfo> = if (response.isNullOrEmpty()) emptyList() else response.map {
        FolderSimpleInfo(
            folderId = it.folderId,
            folderName = it.folderName,
            parentFolderId = it.categoryId,
            isBookmarked = it.isBookmarked,
            children = folderTreeConverter(it.children)
        )
    }

    // 폴더 트리 조회
    override suspend fun getMyFolderTree(): AppResult<List<FolderSimpleInfo>, DataError.Network> =
        safeApiCall { folderTreeConverter(folderApi.getMyFolders().requireResult()) }

    /**
     * 지정한 폴더를 공유할 수 있는 초대 토큰을 서버에서 생성합니다.
     *
     * 초대 토큰은 공유 폴더 접근 자격 정보이므로 로그에 남기지 않습니다.
     *
     * @param folderId 초대 토큰을 생성할 폴더의 식별자
     * @return 서버에서 발급한 공유 폴더 초대 토큰 또는 실패의 원인
     */
    override suspend fun makeInvitationLink(folderId: Long): AppResult<String, DataError.Network> =
        safeApiCall { folderApi.makeInvitationLinkApi(folderId).requireResult() }

    override suspend fun deactivateInvitationLink(folderId: Long): EmptyResult<DataError.Network> =
        safeApiCall { folderApi.deactivateInvitationLink(folderId).requireSuccess() }

    private companion object {
        const val FOLDER_LINK_PAGE_SIZE = 20
    }
}
