package com.linku.file.domain.repository

import androidx.paging.PagingData
import com.linku.core.domain.model.LinkItemInfo
import com.linku.file.domain.model.FolderInfo
import com.linku.file.domain.model.FolderPermission
import com.linku.file.domain.model.FolderPermissionInfo
import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.file.domain.model.OwnedSharedFolderInfo
import com.linku.file.domain.model.ParentFolderSort
import com.linku.file.domain.model.SharedFolderInfo
import com.linku.file.domain.model.SharedFolderSimpleInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

/**
 * 상위 폴더 하나를 열었을 때 돌려줄 하위 폴더와 미분류 링크입니다.
 *
 * @property folders 하위 폴더 목록
 * @property links 하위 폴더로 분류하지 않은 링크 목록
 * @property nextCursor 다음 페이지 커서. 마지막 페이지면 `null`
 */
data class FakeFolderContents(
    val folders: List<FolderSimpleInfo> = emptyList(),
    val links: List<LinkItemInfo> = emptyList(),
    val nextCursor: String? = null,
)

/**
 * 호출을 기록하고 테스트가 정한 결과를 돌려주는 [FolderRepository]입니다.
 *
 * `on`으로 시작하는 속성을 바꿔 함수별 결과를 정합니다. 람다 안에서 예외를 던지면 요청 실패를,
 * `CompletableDeferred`를 기다리면 늦은 응답을 재현할 수 있습니다.
 */
class FakeFolderRepository : FolderRepository {
    /** `함수명:인자` 형태로 기록한 호출 목록입니다. */
    val calls = mutableListOf<String>()

    /** 기기에 저장된 정렬 기준입니다. */
    val savedSort = MutableStateFlow(ParentFolderSort.NAME)

    var onGetParentFolders: suspend (ParentFolderSort) -> List<FolderSimpleInfo> = { emptyList() }
    var onSetParentFolderSort: suspend (ParentFolderSort) -> Unit = {}
    var onGetFolderContents: suspend (folderId: Long) -> FakeFolderContents = { FakeFolderContents() }
    var onGetFolderLinks: (folderId: Long) -> Flow<PagingData<LinkItemInfo>> = { flowOf(PagingData.empty()) }
    var onUpdateBookmark: suspend (folderId: Long, isBookmarked: Boolean) -> Boolean = { _, value -> value }
    var onCreateSubfolder: suspend (parentFolderId: Long, folderName: String) -> FolderInfo =
        { parentFolderId, folderName -> folderInfo(NEW_FOLDER_ID, folderName, parentFolderId) }
    var onUpdateSubfolder: suspend (folderId: Long, folderName: String) -> FolderInfo =
        { folderId, folderName -> folderInfo(folderId, folderName, parentFolderId = 0L) }
    var onDeleteSubfolder: suspend (folderId: Long) -> Unit = {}
    var onSetFolderPrivate: suspend (folderId: Long) -> Unit = {}
    var onUpdateLinkFolder: suspend (link: LinkItemInfo, folderId: Long) -> LinkItemInfo =
        { link, folderId -> link.copy(parentFolderId = folderId) }
    var onDeleteLink: suspend (userLinkuId: Long) -> Unit = {}
    var onGetSharedFolders: suspend () -> List<SharedFolderInfo> = { emptyList() }
    var onGetOwnedSharedFolders: suspend () -> List<OwnedSharedFolderInfo> = { emptyList() }
    var onLeaveSharedFolder: suspend (folderId: Long) -> Unit = {}
    var onGetFolderTree: suspend () -> List<FolderSimpleInfo> = { emptyList() }
    var onMakeInvitationLink: suspend (folderId: Long) -> String = { "token-$it" }

    override val parentFolderSort: Flow<ParentFolderSort> = savedSort

    override suspend fun getParentFoldersBySort(sort: ParentFolderSort): List<FolderSimpleInfo> {
        calls += "getParentFoldersBySort:$sort"
        return onGetParentFolders(sort)
    }

    override suspend fun setParentFolderSort(sort: ParentFolderSort) {
        calls += "setParentFolderSort:$sort"
        onSetParentFolderSort(sort)
        savedSort.value = sort
    }

    override suspend fun getLinksFolders(
        folderId: Long,
        limit: Int?,
        cursor: String?,
        sort: String?,
        onGetFolders: (List<FolderSimpleInfo>) -> Unit,
        onGetLinks: (List<LinkItemInfo>) -> Unit,
    ): String? {
        calls += "getLinksFolders:$folderId,$cursor"
        val contents = onGetFolderContents(folderId)
        onGetFolders(contents.folders)
        onGetLinks(contents.links)
        return contents.nextCursor
    }

    override fun getFolderLinks(folderId: Long): Flow<PagingData<LinkItemInfo>> {
        calls += "getFolderLinks:$folderId"
        return onGetFolderLinks(folderId)
    }

    override suspend fun updateBookmark(folderId: Long, isBookmarked: Boolean): Boolean {
        calls += "updateBookmark:$folderId,$isBookmarked"
        return onUpdateBookmark(folderId, isBookmarked)
    }

    override suspend fun createSubfolder(parentFolderId: Long, folderName: String): FolderInfo {
        calls += "createSubfolder:$parentFolderId,$folderName"
        return onCreateSubfolder(parentFolderId, folderName)
    }

    override suspend fun updateSubfolder(folderId: Long, folderName: String): FolderInfo {
        calls += "updateSubfolder:$folderId,$folderName"
        return onUpdateSubfolder(folderId, folderName)
    }

    override suspend fun deleteSubfolder(folderId: Long) {
        calls += "deleteSubfolder:$folderId"
        onDeleteSubfolder(folderId)
    }

    override suspend fun setFolderPrivatePermission(folderId: Long): SharedFolderSimpleInfo {
        calls += "setFolderPrivatePermission:$folderId"
        onSetFolderPrivate(folderId)
        return SharedFolderSimpleInfo(
            folderId = folderId,
            userId = 0L,
            permission = FolderPermission.entries.first(),
            sharedAt = "",
        )
    }

    override suspend fun updateLinkFolder(linku: LinkItemInfo, folderId: Long): LinkItemInfo {
        calls += "updateLinkFolder:${linku.userLinkuId},$folderId"
        return onUpdateLinkFolder(linku, folderId)
    }

    override suspend fun deleteLink(userLinkuId: Long) {
        calls += "deleteLink:$userLinkuId"
        onDeleteLink(userLinkuId)
    }

    override suspend fun getSharedFolders(): List<SharedFolderInfo> {
        calls += "getSharedFolders"
        return onGetSharedFolders()
    }

    override suspend fun getOwnedSharedFolders(): List<OwnedSharedFolderInfo> {
        calls += "getOwnedSharedFolders"
        return onGetOwnedSharedFolders()
    }

    override suspend fun leaveOwnedSharedFolder(folderId: Long) {
        calls += "leaveOwnedSharedFolder:$folderId"
        onLeaveSharedFolder(folderId)
    }

    override suspend fun leaveReceivedSharedFolder(folderId: Long) {
        calls += "leaveReceivedSharedFolder:$folderId"
        onLeaveSharedFolder(folderId)
    }

    override suspend fun getMyFolderTree(): List<FolderSimpleInfo> {
        calls += "getMyFolderTree"
        return onGetFolderTree()
    }

    override suspend fun makeInvitationLink(folderId: Long): String {
        calls += "makeInvitationLink:$folderId"
        return onMakeInvitationLink(folderId)
    }

    override suspend fun getParentfolders(sort: String?): List<FolderSimpleInfo> = notUsed()
    override suspend fun getSubfolders(parentFolderId: Long): List<FolderSimpleInfo> = notUsed()
    override suspend fun setFolderViewerPermission(folderId: Long): SharedFolderSimpleInfo = notUsed()
    override suspend fun getFolderViewers(folderId: Long): List<FolderPermissionInfo> = notUsed()
    override suspend fun updateViewerPermission(
        folderId: Long,
        userFolderId: Long,
        body: FolderPermission,
    ) = notUsed()

    override suspend fun deactivateInvitationLink(folderId: Long) = notUsed()

    /** 파일 화면이 부르지 않아야 하는 호출입니다. */
    private fun notUsed(): Nothing = error("이 테스트에서 사용하지 않는 호출입니다.")

    /** 생성, 수정 응답으로 돌려줄 폴더 정보를 만듭니다. */
    private fun folderInfo(folderId: Long, folderName: String, parentFolderId: Long) = FolderInfo(
        folderId = folderId,
        folderName = folderName,
        categoryId = 0L,
        categoryName = "",
        parentFolderId = parentFolderId,
        createdAt = null,
        updatedAt = null,
    )

    companion object {
        /** [createSubfolder]가 기본으로 돌려주는 새 폴더의 ID입니다. */
        const val NEW_FOLDER_ID = 999L
    }
}
