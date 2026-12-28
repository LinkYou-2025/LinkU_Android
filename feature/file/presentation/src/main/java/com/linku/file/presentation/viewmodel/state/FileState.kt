package com.linku.file.presentation.viewmodel.state

import com.linku.core.designsystem.theme.color.CategoryColorStyle
import com.linku.core.domain.model.link.LinkItemInfo
import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.file.domain.model.ParentFolderSort
import com.linku.file.presentation.viewmodel.folder.state.FileNavigationState
import com.linku.file.presentation.viewmodel.folder.state.SharedFolderScope
import com.linku.file.presentation.viewmodel.folder.state.SharedFolderTarget
import com.linku.file.presentation.viewmodel.shared.state.SharedFolderDetailState
import com.linku.file.presentation.viewmodel.shared.state.SharedFolderGroupsState
import com.linku.file.presentation.viewmodel.shared.state.SharedFolderListState
import com.linku.file.presentation.viewmodel.shared.state.SharedFolderLoadState

/**
 * 파일 화면이 그릴 상태입니다.
 *
 * 닉네임과 폴더 이름이 들어 있으므로 통째로 로그에 남기지 않습니다. 링크 목록은 페이지 단위로 불러오므로
 * 이 상태와 별도로 공개합니다.
 *
 * @property location 지금 보고 있는 폴더 위치
 * @property mode 켜져 있는 수정, 삭제, 나가기 모드. 동시에 하나만 켜짐
 * @property nickname 사용자 닉네임. 아직 불러오지 못했으면 `null`
 * @property personal 나의 폴더의 데이터
 * @property shared 공유폴더의 데이터와 나가기 진행 상태
 * @property overlay 상단 메뉴, 편집 시트, 안내창의 열림 상태
 * @property shareSheet 공유 시트의 상태. 닫혀 있으면 `null`
 */
internal data class FileState(
    val location: FileNavigationState = FileNavigationState.PersonalTop,
    val mode: FolderMode = FolderMode.None,
    val nickname: String? = null,
    val personal: PersonalFolderState = PersonalFolderState(),
    val shared: SharedFolderState = SharedFolderState(),
    val overlay: FileOverlayState = FileOverlayState(),
    val shareSheet: ShareSheetState? = null,
) {
    /** 하위 폴더나 링크 목록을 보고 있을 때의 상위 폴더. 그 외 위치에서는 `null` */
    val selectedParentFolder: FolderSimpleInfo?
        get() = when (location) {
            is FileNavigationState.PersonalBottom -> location.parentFolder
            is FileNavigationState.PersonalLinks -> location.parentFolder
            else -> null
        }

    /** 링크 목록을 보고 있을 때의 하위 폴더. 그 외 위치에서는 `null` */
    val selectedSubFolder: FolderSimpleInfo?
        get() = (location as? FileNavigationState.PersonalLinks)?.folder

    /** 화면 위에 펼쳐져 나머지를 어둡게 덮는 폴더 메뉴가 열려 있는지 여부 */
    val isFolderMenuExpanded: Boolean
        get() = overlay.bottomMenuExpanded && selectedParentFolder != null
}

/** 폴더 카드를 눌렀을 때의 동작을 바꾸는 모드입니다. */
internal enum class FolderMode {
    /** 폴더를 열어 보는 기본 상태 */
    None,

    /** 폴더의 색상, 이름, 즐겨찾기를 수정 */
    Edit,

    /** 하위 폴더를 길게 눌러 삭제 */
    Delete,

    /** 공유폴더를 길게 눌러 나가기 */
    Leave,
}

/**
 * 나의 폴더 영역의 데이터입니다.
 *
 * @property serverParentFolders 서버가 정렬한 순서 그대로의 상위 폴더 목록. 화면에는 [parentFolders]를 사용
 * @property parentFolderSort 상위 폴더 목록에 적용된 정렬 기준
 * @property categoryColorMap 상위 폴더 이름별 색상. 불러오지 못했으면 빈 맵
 * @property subFolders 마지막으로 연 상위 폴더의 하위 폴더 목록
 * @property notCategorizationLinks 마지막으로 연 상위 폴더에서 아직 분류하지 않은 링크 목록
 * @property linksRequest 링크 목록의 조회 조건. 조회할 폴더가 없으면 `null`
 * @property categorizedLinks 방금 분류해 서버 목록에서 아직 확인하지 못한 링크. 하위 폴더 ID별로 보관
 * @property deletedLinkIds 삭제에 성공한 링크 ID. 새로고침에 실패해도 삭제한 링크가 다시 보이지 않게 함
 * @property isLoading 진행 중인 폴더나 링크 요청이 있는지 여부
 * @property folderTree 마지막으로 불러온 전체 폴더 트리. 공유 시트에서 다시 불러오기에 실패하면 사용
 */
internal data class PersonalFolderState(
    val serverParentFolders: List<FolderSimpleInfo> = emptyList(),
    val parentFolderSort: ParentFolderSort = ParentFolderSort.NAME,
    val categoryColorMap: Map<String, CategoryColorStyle> = emptyMap(),
    val subFolders: List<FolderSimpleInfo> = emptyList(),
    val notCategorizationLinks: List<LinkItemInfo> = emptyList(),
    val linksRequest: FolderLinksRequest? = null,
    val categorizedLinks: Map<Long, List<LinkItemInfo>> = emptyMap(),
    val deletedLinkIds: Set<Long> = emptySet(),
    val isLoading: Boolean = false,
    val folderTree: List<FolderSimpleInfo> = emptyList(),
) {
    /** 서버가 정렬한 순서를 유지하면서 즐겨찾기한 폴더를 앞에 둔 상위 폴더 목록입니다. */
    val parentFolders: List<FolderSimpleInfo> =
        serverParentFolders.sortedByDescending { it.isBookmarked }
}

/**
 * 하위 폴더 링크 목록의 조회 조건입니다.
 *
 * @property folderId 링크를 조회할 하위 폴더 ID
 * @property generation 같은 폴더를 다시 조회할 때 새 요청으로 구분하는 번호. 조회할 때마다 1씩 증가
 */
internal data class FolderLinksRequest(
    val folderId: Long,
    val generation: Long,
)

/**
 * 공유폴더 영역의 데이터입니다.
 *
 * @property groups 공유폴더 그룹의 조회 상태
 * @property list 한 그룹에 속한 폴더 목록의 조회 상태
 * @property detail 공유폴더에 담긴 링크 목록의 조회 상태
 * @property leaveTarget 나가기 확인창에 띄운 폴더. 확인창이 닫혀 있으면 `null`
 * @property isLeaving 나가기 요청이 진행 중인지 여부
 */
internal data class SharedFolderState(
    val groups: SharedFolderGroupsState = SharedFolderLoadState.Initial,
    val list: SharedFolderListState = SharedFolderLoadState.Initial,
    val detail: SharedFolderDetailState = SharedFolderLoadState.Initial,
    val leaveTarget: SharedFolderLeaveTarget? = null,
    val isLeaving: Boolean = false,
)

/**
 * 나가려는 공유폴더입니다.
 *
 * @property scope 폴더의 소유 관계. 호출할 API가 달라짐
 * @property folder 나갈 폴더
 */
internal data class SharedFolderLeaveTarget(
    val scope: SharedFolderScope,
    val folder: SharedFolderTarget,
)

/**
 * 폴더 목록 위에 겹쳐 보이는 메뉴와 시트의 열림 상태입니다.
 *
 * @property topMenuExpanded 나의 폴더와 공유폴더를 고르는 메뉴가 펼쳐졌는지 여부
 * @property bottomMenuExpanded 상위 폴더나 하위 폴더를 고르는 메뉴가 펼쳐졌는지 여부
 * @property openSheet 열려 있는 편집 시트. 모두 닫혀 있으면 `null`
 * @property folderToEdit 색상이나 이름을 수정할 폴더. 시트가 닫히는 동안에도 내용이 유지되도록 시트를
 * 닫은 뒤에도 남겨 둠
 * @property isSameNameNoticeVisible 이미 있는 폴더 이름이라는 안내창이 열려 있는지 여부
 */
internal data class FileOverlayState(
    val topMenuExpanded: Boolean = false,
    val bottomMenuExpanded: Boolean = false,
    val openSheet: FileSheet? = null,
    val folderToEdit: FolderSimpleInfo? = null,
    val isSameNameNoticeVisible: Boolean = false,
)

/** 나의 폴더에서 여는 편집 시트입니다. */
internal enum class FileSheet {
    /** 상위 폴더의 색상 변경 */
    CategoryEdit,

    /** 하위 폴더 추가 */
    NewFolder,

    /** 하위 폴더의 이름 변경 */
    FolderEdit,

    /** 미분류 링크를 하위 폴더에 추가 */
    LinkCategorization,
}

/**
 * 공유 시트의 상태입니다. 시트를 열 때마다 새로 만들어 이전 링크가 남지 않게 합니다.
 *
 * @property folderTree 공유할 폴더를 고를 폴더 트리. 새로 불러오기 전에는 마지막으로 불러온 트리
 * @property folderTreeStatus 폴더 트리의 조회 상태
 * @property link 선택한 폴더의 공유 링크 생성 상태
 */
internal data class ShareSheetState(
    val folderTree: List<FolderSimpleInfo> = emptyList(),
    val folderTreeStatus: ShareFolderTreeStatus = ShareFolderTreeStatus.Loading,
    val link: ShareLinkState = ShareLinkState.None,
) {
    /** 하위 폴더만 공유할 수 있으므로, 하위 폴더가 하나라도 있는지 여부입니다. */
    val hasShareableFolder: Boolean = folderTree.any { it.children.isNotEmpty() }
}

/** 공유 시트의 폴더 트리 조회 상태입니다. */
internal enum class ShareFolderTreeStatus {
    /** 조회 중. 폴더를 선택할 수 없음 */
    Loading,

    /** 조회를 마침. 실패했어도 마지막으로 불러온 트리가 있으면 여기에 해당 */
    Loaded,

    /** 조회에 실패했고 대신 보여 줄 트리도 없음 */
    Failed,
}

/** 공유 링크의 생성 상태입니다. */
internal sealed interface ShareLinkState {
    /** 아직 만들지 않음 */
    data object None : ShareLinkState

    /** 만드는 중 */
    data object Creating : ShareLinkState

    /**
     * 만들기를 마침
     *
     * @property link 복사하거나 다른 앱으로 보낼 전체 링크
     */
    data class Created(val link: String) : ShareLinkState

    /** 만들지 못함. 실패 안내가 닫히면 [None]으로 돌아감 */
    data object Failed : ShareLinkState
}
