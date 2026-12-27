package com.linku.file.presentation.viewmodel.shared.state

import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.core.domain.model.LinkItemInfo
import com.linku.file.domain.model.OwnedSharedFolderInfo
import com.linku.file.domain.model.SharedFolderInfo

/** 서버 조회의 성공 빈 결과를 로딩 및 오류와 구분하는 화면 상태입니다. */
sealed interface SharedFolderLoadState<out T> {
    data object Initial : SharedFolderLoadState<Nothing>
    data object Loading : SharedFolderLoadState<Nothing>
    data class Content<T>(val value: T) : SharedFolderLoadState<T>
    data object Empty : SharedFolderLoadState<Nothing>
    data class Error(val message: String?) : SharedFolderLoadState<Nothing>
}

/** 공유폴더 그룹 화면에 함께 표시할 소유 폴더와 받은 사용자 그룹입니다. */
data class SharedFolderGroupsContent(
    val ownedFolders: List<OwnedSharedFolderInfo>,
    val receivedGroups: List<SharedFolderInfo>,
)

typealias SharedFolderGroupsState = SharedFolderLoadState<SharedFolderGroupsContent>
typealias SharedFolderListState = SharedFolderLoadState<List<FolderSimpleInfo>>
typealias SharedFolderDetailState = SharedFolderLoadState<List<LinkItemInfo>>
