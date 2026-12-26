package com.linku.file.data.implementation.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.linku.file.domain.model.FolderInfo
import com.linku.file.domain.model.FolderPermission
import com.linku.file.domain.model.FolderPermissionInfo
import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.core.domain.model.LinkItemInfo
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
import com.linku.core.data.api.safeApiCall
import com.linku.core.data.api.safeApiCallUnit
import com.linku.file.data.mapper.toDomain
import com.linku.file.data.mapper.toRequestDto
import com.linku.file.data.preference.FolderSortPreference
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import timber.log.Timber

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
    ): Boolean {
        Timber.tag("FolderRepositoryImpl").d("updateBookmark folderId: $folderId, isBookmarked: $isBookmarked")

        var folderResponse = false

        try {
            Timber.tag("FolderRepositoryImpl").d("updateBookmark try")

            safeApiCall(
                apiCall = {
                    folderApi.updateBookmark(
                        folderId,
                        UpdateBookmarkRequestDTO(isBookmarked)
                    )
                }
            ).onSuccess {
                folderResponse = it.isBookmarked
            }.onFailure {
                throw it
            }

            Timber.tag("FolderRepositoryImpl").d("updateBookmark response: $folderResponse")
        } catch (e: Exception) {
            Timber.tag("FolderRepositoryImpl").d(e, "updateBookmark error")
            throw e
        }

        Timber.tag("FolderRepositoryImpl").d("updateBookmark return: $folderResponse")

        return folderResponse
    }

    // 중분류 폴더 조회
    override suspend fun getParentfolders(sort: String?): List<FolderSimpleInfo> {
        Timber.tag("FolderRepositoryImpl").d("getParentfolders")

        var folderList: List<FolderSimpleInfo> = emptyList()

        try {
            Timber.tag("FolderRepositoryImpl").d("getParentfolders try")

            safeApiCall(
                apiCall = { folderApi.getParentfolders(sort ?: ParentFolderSort.NAME.query) }
            ).onSuccess { dtoList ->
                folderList = dtoList.map { it.toDomain() }
            }.onFailure {
                throw it
            }

            Timber.tag("FolderRepositoryImpl").d("getParentfolders response: $folderList")
        } catch (e: Exception) {
            Timber.tag("FolderRepositoryImpl").d(e, "getParentfolders error")
            throw e
        }

        Timber.tag("FolderRepositoryImpl").d("getParentfolders return: $folderList")

        return folderList
    }

    override suspend fun getParentFoldersBySort(
        sort: ParentFolderSort,
    ): List<FolderSimpleInfo> {
        Timber.tag("FolderRepositoryImpl").d("getParentFoldersBySort sort: ${sort.query}")

        return safeApiCall {
            folderApi.getParentFoldersBySort(sort.query)
        }.map { dtoList ->
            dtoList.map { it.toDomain() }
        }.getOrThrow()
    }

    override suspend fun setParentFolderSort(sort: ParentFolderSort) {
        folderSortPreference.setParentFolderSort(sort)
    }

    // 소분류 폴더 조회
    override suspend fun getSubfolders(
        parentFolderId: Long
    ): List<FolderSimpleInfo> {
        Timber.tag("FolderRepositoryImpl").d("getSubfolders parentFolderId: $parentFolderId")

        var folderList: List<FolderSimpleInfo> = emptyList()

        try {
            Timber.tag("FolderRepositoryImpl").d("getSubfolders try")

            safeApiCall(
                apiCall = { folderApi.getSubfolders(parentFolderId) }
            ).onSuccess { dto ->
                folderList = dto.map { it.toDomain(parentFolderIdFallback = parentFolderId) }
            }.onFailure {
                throw it
            }

            Timber.tag("FolderRepositoryImpl").d("getSubfolders response: $folderList")
        } catch (e: Exception) {
            Timber.tag("FolderRepositoryImpl").d(e, "getSubfolders error")
            throw e
        }

        Timber.tag("FolderRepositoryImpl").d("getSubfolders return: $folderList")

        return folderList
    }

    // (중/소분류) 폴더 내부 폴더, 링크 조회
    override suspend fun getLinksFolders(
        folderId: Long,
        limit: Int?,
        cursor: String?,
        sort: String?,
        onGetFolders: (List<FolderSimpleInfo>) -> Unit,
        onGetLinks: (List<LinkItemInfo>) -> Unit
    ): String? {
        Timber.tag("FolderRepositoryImpl").d("getLinksFolders folderId: $folderId, limit: $limit, cursor: $cursor")

        var nextCursor: String? = null

        try {
            Timber.tag("FolderRepositoryImpl").d("getLinksFolders try")

            safeApiCall(
                apiCall = { folderApi.getLinksFolders(folderId, limit, cursor, sort) }
            ).onSuccess { response ->
                Timber.tag("FolderRepositoryImpl").d("getLinksFolders response: $response")

                onGetFolders(response.folders.map { it.toDomain(folderId) })

                Timber.tag("FolderRepositoryImpl").d("getLinksFolders well done onGetFolders(${response.folders})")

                onGetLinks(response.links.map { it.toDomain(folderId) })

                Timber.tag("FolderRepositoryImpl").d("getLinksFolders well done onGetLinks(${response.links})")

                nextCursor = response.nextCursor
            }.onFailure {
                throw it
            }
        } catch (e: Exception) {
            Timber.tag("FolderRepositoryImpl").d(e, "getLinksFolders error")
            throw e
        }

        Timber.tag("FolderRepositoryImpl").d("getLinksFolders next cursor: $nextCursor")

        Timber.tag("FolderRepositoryImpl").d("getLinksFolders return")

        return nextCursor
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
    ): FolderInfo {
        Timber.tag("FolderRepositoryImpl").d("createSubfolder parentFolderId: $parentFolderId, folderName: $folderName")

        lateinit var response: FolderInfo

        try {
            Timber.tag("FolderRepositoryImpl").d("createSubfolder try")

            safeApiCall(
                apiCall = {
                    folderApi.createSubfolder(
                        parentFolderId,
                        FolderCreateRequestDTO(folderName)
                    )
                }
            ).onSuccess {
                response = it.toDomain()
                Timber.tag("FolderRepositoryImpl").d("createSubfolder response: $response")
            }.onFailure {
                throw it
            }
        } catch (e: Exception) {
            Timber.tag("FolderRepositoryImpl").d(e, "createSubfolder error")
            throw e
        }

        Timber.tag("FolderRepositoryImpl").d("createSubfolder return: $response")

        return response
    }

    // 하위 폴더 수정
    override suspend fun updateSubfolder(
        folderId: Long,
        folderName: String
    ): FolderInfo {
        Timber.tag("FolderRepositoryImpl").d("updateSubfolder folderId: $folderId, folderName: $folderName")

        lateinit var response: FolderInfo

        try {
            Timber.tag("FolderRepositoryImpl").d("updateSubfolder try")

            safeApiCall(
                apiCall = {
                    folderApi.updateSubfolder(
                        folderId,
                        FolderUpdateRequestDTO(folderName)
                    )
                }
            ).onSuccess {
                response = it.toDomain()
                Timber.tag("FolderRepositoryImpl").d("updateSubfolder response: $response")
            }.onFailure {
                throw it
            }
        } catch (e: Exception) {
            Timber.tag("FolderRepositoryImpl").d(e, "updateSubfolder error")
            throw e
        }

        Timber.tag("FolderRepositoryImpl").d("updateSubfolder return: $response")

        return response
    }

    // 하위 폴더 삭제
    override suspend fun deleteSubfolder(folderId: Long) {
        Timber.tag("FolderRepositoryImpl").d("deleteSubfolder folderId: $folderId")

        try {
            Timber.tag("FolderRepositoryImpl").d("deleteSubfolder try")

            safeApiCallUnit { folderApi.deleteSubfolder(folderId) }
                .onFailure { throw it }

            Timber.tag("FolderRepositoryImpl").d("deleteSubfolder well done")
        } catch (e: Exception) {
            Timber.tag("FolderRepositoryImpl").d(e, "deleteSubfolder error")
            throw e
        }

        Timber.tag("FolderRepositoryImpl").d("deleteSubfolder return")
    }

    // 공유 받은 폴더 목록 조회
    override suspend fun getSharedFolders(): List<SharedFolderInfo> {
        Timber.tag("FolderRepositoryImpl").d("getSharedFolders")

        var folderList: List<SharedFolderInfo> = emptyList()

        try {
            Timber.tag("FolderRepositoryImpl").d("getSharedFolders try")

            safeApiCall(
                apiCall = { folderApi.getSharedFolders() }
            ).onSuccess { dtoList ->
                folderList = dtoList.map { it.toDomain() }
            }.onFailure {
                throw it
            }
        } catch (e: Exception) {
            Timber.tag("FolderRepositoryImpl").d(e, "error")
            throw e
        }

        return folderList
    }

    override suspend fun getOwnedSharedFolders(): List<OwnedSharedFolderInfo> {
        return safeApiCall { folderApi.getMySharedFolders() }
            .getOrThrow()
            .map { response ->
                OwnedSharedFolderInfo(
                    folderId = response.folderId,
                    folderName = response.folderName,
                    memberCount = response.memberCount,
                )
            }
    }

    override suspend fun leaveOwnedSharedFolder(folderId: Long) {
        Timber.tag("FolderRepositoryImpl").d("leaveOwnedSharedFolder folderId: $folderId")

        safeApiCallUnit { folderApi.leaveOwnedSharedFolder(folderId) }
            .getOrThrow()
    }

    override suspend fun leaveReceivedSharedFolder(folderId: Long) {
        Timber.tag("FolderRepositoryImpl").d("leaveReceivedSharedFolder folderId: $folderId")

        try {
            Timber.tag("FolderRepositoryImpl").d("leaveReceivedSharedFolder try")

            safeApiCallUnit { folderApi.leaveReceivedSharedFolder(folderId) }
                .onFailure { throw it }

            Timber.tag("FolderRepositoryImpl").d("leaveReceivedSharedFolder well done")
        } catch (e: Exception) {
            Timber.tag("FolderRepositoryImpl").d(e, "leaveReceivedSharedFolder error")
            throw e
        }

        Timber.tag("FolderRepositoryImpl").d("leaveReceivedSharedFolder return")
    }

    // 폴더 공유(뷰어 권한 설정)
    override suspend fun setFolderViewerPermission(folderId: Long): SharedFolderSimpleInfo {
        Timber.tag("FolderRepositoryImpl").d("setFolderViewerPermission folderId: $folderId")

        lateinit var response: SharedFolderSimpleInfo

        try {
            Timber.tag("FolderRepositoryImpl").d("setFolderViewerPermission try")

            safeApiCall(
                apiCall = { folderApi.setFolderViewerPermission(folderId) }
            ).onSuccess {
                response = it.toDomain()
                Timber.tag("FolderRepositoryImpl").d("setFolderViewerPermission response: $response")
            }.onFailure {
                throw it
            }
        } catch (e: Exception) {
            Timber.tag("FolderRepositoryImpl").d(e, "setFolderViewerPermission error")
            throw e
        }

        Timber.tag("FolderRepositoryImpl").d("setFolderViewerPermission return: $response")

        return response
    }

    // 폴더 비공개 전환
    override suspend fun setFolderPrivatePermission(folderId: Long): SharedFolderSimpleInfo {
        Timber.tag("FolderRepositoryImpl").d("setFolderPrivatePermission folderId: $folderId")

        lateinit var response: SharedFolderSimpleInfo

        try {
            Timber.tag("FolderRepositoryImpl").d("setFolderPrivatePermission try")

            safeApiCall(
                apiCall = { folderApi.setFolderPrivate(folderId) }
            ).onSuccess {
                response = it.toDomain()
                Timber.tag("FolderRepositoryImpl").d("setFolderPrivatePermission response: $response")
            }.onFailure {
                throw it
            }
        } catch (e: Exception) {
            Timber.tag("FolderRepositoryImpl").d(e, "setFolderPrivatePermission error")
            throw e
        }

        Timber.tag("FolderRepositoryImpl").d("setFolderPrivatePermission return: $response")

        return response
    }

    // 폴더 뷰어 전체 조회
    override suspend fun getFolderViewers(folderId: Long): List<FolderPermissionInfo> {
        Timber.tag("FolderRepositoryImpl").d("getFolderViewers folderId: $folderId")

        var response: List<FolderPermissionInfo> = emptyList()

        try {
            Timber.tag("FolderRepositoryImpl").d("getFolderViewers try")

            safeApiCall(
                apiCall = { folderApi.getFolderViewers(folderId) }
            ).onSuccess { dtoList ->
                response = dtoList.map { it.toDomain() }
            }.onFailure {
                throw it
            }
        } catch (e: Exception) {
            Timber.tag("FolderRepositoryImpl").d(e, "getFolderViewers error")
            throw e
        }

        return response
    }

    // 뷰어 권한 수정
    override suspend fun updateViewerPermission(
        folderId: Long,
        userFolderId: Long,
        body: FolderPermission
    ) {
        Timber.tag("FolderRepositoryImpl").d("updateViewerPermission folderId: $folderId, userFolderId: $userFolderId, body: $body")

        try {
            Timber.tag("FolderRepositoryImpl").d("updateViewerPermission try")

            safeApiCall(
                apiCall = {
                    folderApi.updateViewerPermission(
                        folderId, userFolderId,
                        body.toRequestDto()
                    )
                }
            ).onSuccess {
                Timber.tag("FolderRepositoryImpl").d("updateViewerPermission well done")
            }.onFailure {
                throw it
            }
        } catch (e: Exception) {
            Timber.tag("FolderRepositoryImpl").d(e, "updateViewerPermission error")
            throw e
        }

        Timber.tag("FolderRepositoryImpl").d("updateViewerPermission return")
    }

    /**
     * 링크를 지정한 폴더로 이동합니다.
     *
     * @param linku 이동할 링크 정보
     * @param folderId 이동 대상 폴더 ID
     * @return 이동 요청에 사용한 링크 정보
     */
    override suspend fun updateLinkFolder(
        linku: LinkItemInfo,
        folderId: Long
    ): LinkItemInfo {
        Timber.tag("FolderRepositoryImpl").d("updateLinkFolder linku: $linku, folderId: $folderId")

        try {
            Timber.tag("FolderRepositoryImpl").d("updateLinkFolder try")

            safeApiCall(
                apiCall = {
                    linkuApi.updateLinkFolder(
                        linku.userLinkuId,
                        UpdateLinkFolderDTO(folderId)
                    )
                }
            ).onSuccess { result ->
                Timber.tag("FolderRepositoryImpl").d("updateLinkFolder response: $result")
            }.onFailure {
                throw it
            }
        } catch (e: Exception) {
            Timber.tag("FolderRepositoryImpl").d(e, "updateLinkFolder error")
            throw e
        }

        Timber.tag("FolderRepositoryImpl").d("updateLinkFolder return: $linku")
        return linku //TODO: 지민님께 왜 result를 안 던지고 이걸 던진 이유 물어보기!
    }

    /**
     * 링크 삭제 응답의 공통 성공 여부와 서버 오류 코드를 검사합니다.
     *
     * @param userLinkuId 삭제할 사용자 저장 링크 ID
     */
    override suspend fun deleteLink(userLinkuId: Long) {
        Timber.tag("FolderRepositoryImpl").d("deleteLink userLinkuId: $userLinkuId")

        safeApiCallUnit {
            linkuApi.deleteLink(userLinkuId = userLinkuId)
        }.getOrThrow()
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
    override suspend fun getMyFolderTree(): List<FolderSimpleInfo> {
        Timber.tag("FolderRepositoryImpl").d("getMyFolderTree")

        var tree: List<FolderSimpleInfo> = emptyList()

        try {
            Timber.tag("FolderRepositoryImpl").d("getMyFolderTree try")

            safeApiCall(
                apiCall = {
                    Timber.tag("FolderRepositoryImpl").d("getMyFolderTree getMyFolders api")
                    folderApi.getMyFolders()
                }
            ).onSuccess {
                tree = folderTreeConverter(it)
                Timber.tag("FolderRepositoryImpl").d("getMyFolderTree response: $tree")
            }.onFailure {
                throw it
            }
        } catch (e: Exception) {
            Timber.tag("FolderRepositoryImpl").d(e, "getMyFolderTree error")
            throw e
        }

        Timber.tag("FolderRepositoryImpl").d("getMyFolderTree return: $tree")

        return tree
    }

    /**
     * 지정한 폴더를 공유할 수 있는 초대 토큰을 서버에서 생성합니다.
     *
     * 서버 요청 실패 시 [safeApiCall]이 변환한 예외를 호출자에게 그대로 전파합니다.
     *
     * @param folderId 초대 토큰을 생성할 폴더의 식별자
     * @return 서버에서 발급한 공유 폴더 초대 토큰
     * @throws Exception 초대 토큰 생성 요청이 실패한 경우
     */
    override suspend fun makeInvitationLink(folderId: Long): String {
        Timber.tag("FolderRepositoryImpl").d("makeInvitationLink folderId: $folderId")

        var link = ""

        // 초대 토큰은 공유 폴더 접근 자격 정보이므로 로그에는 실제 값 대신 성공 여부만 남깁니다.
        try {
            Timber.tag("FolderRepositoryImpl").d("makeInvitationLink try")

            safeApiCall(
                apiCall = {
                    Timber.tag("FolderRepositoryImpl").d("makeInvitationLink makeInvitationLinkApi api")
                    folderApi.makeInvitationLinkApi(folderId)
                }
            ).onSuccess {
                link = it
                Timber.tag("FolderRepositoryImpl").d("makeInvitationLink response: true")
            }.onFailure {
                throw it
            }
        } catch (e: Exception) {
            Timber.tag("FolderRepositoryImpl").e(e, "makeInvitationLink error")
            throw e
        }

        Timber.tag("FolderRepositoryImpl").d("makeInvitationLink return: true")

        return link
    }

    override suspend fun deactivateInvitationLink(folderId: Long) {
        Timber.tag("FolderRepositoryImpl").d("deactivateInvitationLink folderId: $folderId")

        try {
            Timber.tag("FolderRepositoryImpl").d("deactivateInvitationLink try")

            safeApiCallUnit { folderApi.deactivateInvitationLink(folderId) }
                .onFailure { throw it }

            Timber.tag("FolderRepositoryImpl").d("deactivateInvitationLink well done")
        } catch (e: Exception) {
            Timber.tag("FolderRepositoryImpl").e(e, "deactivateInvitationLink error")
            throw e
        }

        Timber.tag("FolderRepositoryImpl").d("deactivateInvitationLink return")
    }

    private companion object {
        const val FOLDER_LINK_PAGE_SIZE = 20
    }
}
