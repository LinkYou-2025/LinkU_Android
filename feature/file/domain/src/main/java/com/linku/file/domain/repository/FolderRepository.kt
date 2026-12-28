package com.linku.file.domain.repository

import androidx.paging.PagingData
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
import com.linku.file.domain.model.FolderInfo
import com.linku.file.domain.model.FolderNameError
import com.linku.file.domain.model.FolderPermission
import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.file.domain.model.SharedFolderInfo
import com.linku.file.domain.model.SharedFolderSimpleInfo
import com.linku.file.domain.model.FolderPermissionInfo
import com.linku.core.domain.model.link.LinkItemInfo
import com.linku.file.domain.model.ParentFolderSort
import com.linku.file.domain.model.OwnedSharedFolderInfo
import kotlinx.coroutines.flow.Flow

interface FolderRepository {

    // 폴더 북마크 등록/해제 (북마크 설정/해제)
    suspend fun updateBookmark(
        folderId: Long,
        isBookmarked: Boolean
    ): AppResult<Boolean, DataError.Network>

//    // 내 폴더 조회 (트리) (내 폴더 목록(트리) 조회)
//    suspend fun getMyFolders(): List<FolderTreeResponseDTO>

    // (중분류) 중분류 폴더 조회
    suspend fun getParentfolders(sort: String? = "name"): AppResult<List<FolderSimpleInfo>, DataError.Network>

    /** 기기에 저장된 상위 폴더 정렬 기준을 관찰합니다. */
    val parentFolderSort: Flow<ParentFolderSort>

    /**
     * 지정한 정렬 기준을 `sort` 쿼리로 전달해 상위 폴더 목록을 조회합니다.
     *
     * @param sort 서버에 전달할 상위 폴더 정렬 기준입니다.
     * @return 서버 정렬이 적용된 상위 폴더 목록 또는 실패의 원인입니다.
     */
    suspend fun getParentFoldersBySort(
        sort: ParentFolderSort,
    ): AppResult<List<FolderSimpleInfo>, DataError.Network>

    /**
     * 다음 화면 진입에도 유지할 상위 폴더 정렬 기준을 기기에 저장합니다.
     *
     * @param sort 저장할 상위 폴더 정렬 기준입니다.
     * @return 기기에 저장했는지 여부
     */
    suspend fun setParentFolderSort(sort: ParentFolderSort): EmptyResult<DataError.Local>

    // (소분류) 하위 폴더 조회 (중분류 내부의 하위 폴더 조회)
    suspend fun getSubfolders(
        parentFolderId: Long
    ): AppResult<List<FolderSimpleInfo>, DataError.Network>

    // (소분류) 폴더 내부 링크 조회 (커서). 성공하면 폴더와 링크를 콜백으로 전달하고 다음 커서를 반환
    suspend fun getLinksFolders(
        folderId: Long,
        limit: Int? = 20,
        cursor: String? = null,
        sort: String? = "name",
        onGetFolders: (List<FolderSimpleInfo>) -> Unit,
        onGetLinks: (List<LinkItemInfo>) -> Unit
    ): AppResult<String?, DataError.Network>

    /**
     * 지정한 폴더에 저장된 링크를 커서 기반 페이징 스트림으로 조회합니다.
     *
     * @param folderId 링크를 조회할 소분류 폴더 ID
     * @return 첫 페이지부터 다음 커서 순서로 이어지는 폴더 링크 스트림
     */
    fun getFolderLinks(folderId: Long): Flow<PagingData<LinkItemInfo>>

    // (소분류) 폴더 생성 (소분류 폴더 생성)
    suspend fun createSubfolder(
        parentFolderId: Long,
        folderName: String
    ): AppResult<FolderInfo, FolderNameError>

    // (소분류) 폴더 수정 (소분류 폴더 수정)
    suspend fun updateSubfolder(
        folderId: Long,
        folderName: String
    ): AppResult<FolderInfo, FolderNameError>

    // (소분류) 폴더 삭제 (소분류 폴더 삭제)
    suspend fun deleteSubfolder(folderId: Long): EmptyResult<DataError.Network>

    // 공유 받은 폴더 목록 조회
    suspend fun getSharedFolders(): AppResult<List<SharedFolderInfo>, DataError.Network>

    /** 현재 사용자가 소유하면서 다른 멤버와 실제로 공유 중인 폴더를 조회합니다. */
    suspend fun getOwnedSharedFolders(): AppResult<List<OwnedSharedFolderInfo>, DataError.Network>

    /** 가장 오래 참여한 멤버에게 소유권을 위임하고 소유 중이던 공유폴더에서 나갑니다. */
    suspend fun leaveOwnedSharedFolder(folderId: Long): EmptyResult<DataError.Network>

    /** 공유받은 폴더 관계를 제거해 현재 사용자의 목록에서 나갑니다. */
    suspend fun leaveReceivedSharedFolder(folderId: Long): EmptyResult<DataError.Network>

    // 폴더 공유 (뷰어 권한 설정)
    suspend fun setFolderViewerPermission(
        folderId: Long,
    ): AppResult<SharedFolderSimpleInfo, DataError.Network>

    // <임의추가> 폴더 뷰어 조회
    suspend fun getFolderViewers(folderId: Long): AppResult<List<FolderPermissionInfo>, DataError.Network>

    // <임의추가> 뷰어 권한 수정
    suspend fun updateViewerPermission(
        folderId: Long,
        userFolderId: Long,
        body: FolderPermission
    ): EmptyResult<DataError.Network>//: ShareFolderResponseDTO

    // 폴더 비공개 전환
    suspend fun setFolderPrivatePermission(
        folderId: Long,
    ): AppResult<SharedFolderSimpleInfo, DataError.Network>

    // 링크 소분류
    suspend fun updateLinkFolder(
        linku: LinkItemInfo,
        folderId: Long
    ): AppResult<LinkItemInfo, DataError.Network>

    // 폴더 트리 조회
    suspend fun getMyFolderTree(): AppResult<List<FolderSimpleInfo>, DataError.Network>

    // 공유 링크 생성
    suspend fun makeInvitationLink(folderId: Long): AppResult<String, DataError.Network>

    suspend fun deactivateInvitationLink(folderId: Long): EmptyResult<DataError.Network>
}
