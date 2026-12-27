package com.linku.file.presentation.viewmodel.state

import com.linku.core.designsystem.theme.color.CategoryColorStyle
import com.linku.core.domain.model.LinkItemInfo
import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.file.domain.model.ParentFolderSort
import com.linku.file.domain.usecase.AcceptSharedFolderInvitationResult
import com.linku.file.presentation.viewmodel.folder.state.SharedFolderScope
import com.linku.file.presentation.viewmodel.folder.state.SharedFolderTarget

/**
 * 파일 화면과 앱의 화면 이동에서 ViewModel에 처리를 맡기는 입력입니다.
 *
 * 폴더 이름과 링크가 들어 있으므로 로그에 남기지 않습니다.
 */
sealed interface FileAction {

    // ===== 화면과 위치 =====

    /** 파일 화면이 처음 나타남 */
    data object OnScreenShown : FileAction

    /** 현재 위치의 화면이 나타남. 위치가 바뀌거나 다른 화면에서 돌아올 때마다 발생 */
    data object OnLocationShown : FileAction

    /** 화면이 직접 닫을 메뉴가 없을 때의 뒤로 가기 */
    data object OnBack : FileAction

    /** 상단 메뉴에서 나의 폴더 선택 */
    data object OnPersonalScopeClick : FileAction

    /** 상단 메뉴에서 공유폴더 선택 */
    data object OnSharedScopeClick : FileAction

    /** 상위 폴더 카드나 메뉴 항목 클릭 */
    data class OnParentFolderClick(val folder: FolderSimpleInfo) : FileAction

    /** 하위 폴더 카드나 메뉴 항목 클릭 */
    data class OnSubFolderClick(val folder: FolderSimpleInfo) : FileAction

    /** 공유폴더 그룹 카드 클릭 */
    data class OnSharedGroupClick(val scope: SharedFolderScope) : FileAction

    /** 공유폴더 카드 클릭 */
    data class OnSharedFolderClick(val folder: SharedFolderTarget) : FileAction

    /** 공유폴더의 링크 클릭. 상세 화면으로 이동하기 전에 보냄 */
    data class OnSharedLinkClick(val link: LinkItemInfo) : FileAction

    /** 공유폴더 오류 화면의 다시 시도 클릭 */
    data object OnSharedRetryClick : FileAction

    /** 검색을 열어 나가기 모드 정리가 필요함 */
    data object OnSearchOpen : FileAction

    // ===== 메뉴와 모드 =====

    /** 나의 폴더와 공유폴더를 고르는 메뉴의 펼침 변경 */
    data class OnTopMenuExpandedChange(val expanded: Boolean) : FileAction

    /** 상위 폴더나 하위 폴더를 고르는 메뉴의 펼침 변경 */
    data class OnBottomMenuExpandedChange(val expanded: Boolean) : FileAction

    /** 플로팅 메뉴에서 모드 선택 */
    data class OnModeSelect(val mode: FolderMode) : FileAction

    // ===== 나의 폴더 =====

    /** 상위 폴더 정렬 선택 */
    data class OnParentFolderSortSelect(val sort: ParentFolderSort) : FileAction

    /** 상위 폴더의 즐겨찾기 버튼 클릭 */
    data class OnBookmarkClick(val folder: FolderSimpleInfo) : FileAction

    /** 상위 폴더의 수정 버튼 클릭 */
    data class OnCategoryEditClick(val folder: FolderSimpleInfo) : FileAction

    /** 하위 폴더의 수정 버튼 클릭 */
    data class OnSubFolderEditClick(val folder: FolderSimpleInfo) : FileAction

    /** 폴더 추가 카드 클릭 */
    data object OnAddFolderClick : FileAction

    /** 링크 추가하기 카드 클릭 */
    data object OnLinkCategorizationClick : FileAction

    /** 편집 시트 닫기 */
    data object OnSheetDismiss : FileAction

    /** 색상 변경 시트에서 확인 */
    data class OnCategoryColorConfirm(
        val colorId: Long,
        val colorStyle: CategoryColorStyle,
    ) : FileAction

    /** 폴더 추가 시트에서 확인 */
    data class OnNewFolderConfirm(val name: String) : FileAction

    /** 이름 변경 시트에서 확인 */
    data class OnFolderNameConfirm(val name: String) : FileAction

    /** 미분류 링크 시트에서 확인 */
    data class OnLinksCategorizeConfirm(val links: List<LinkItemInfo>) : FileAction

    /** 이름 중복 안내창 닫기 */
    data object OnSameNameNoticeDismiss : FileAction

    /** 하위 폴더의 비공개 전환 */
    data class OnFolderToPrivate(val folder: FolderSimpleInfo) : FileAction

    /** 하위 폴더 삭제 확인 */
    data class OnFolderDelete(val folder: FolderSimpleInfo) : FileAction

    /** 하위 폴더에 담긴 링크 삭제 확인 */
    data class OnLinkDelete(val userLinkuId: Long) : FileAction

    /** 미분류 링크 삭제 확인 */
    data class OnNotCategorizationLinkDelete(val userLinkuId: Long) : FileAction

    /** 서버에서 불러온 링크가 화면에 도착함 */
    data class OnLinksLoaded(
        val folderId: Long,
        val loadedLinkIds: Set<Long>,
    ) : FileAction

    // ===== 공유 =====

    /** 공유폴더 나가기 선택. 확인창을 엶 */
    data class OnLeaveClick(val folder: SharedFolderTarget) : FileAction

    /** 나가기 확인창에서 확인 */
    data object OnLeaveConfirm : FileAction

    /** 나가기 확인창 닫기 */
    data object OnLeaveDismiss : FileAction

    /** 폴더 공유하기 선택 */
    data object OnShareClick : FileAction

    /** 공유 시트 닫기 */
    data object OnShareSheetDismiss : FileAction

    /** 불러오지 못한 폴더 트리를 다시 요청함 */
    data object OnShareFolderTreeRetryClick : FileAction

    /** 공유할 폴더를 바꿈. 이전 폴더로 만든 링크는 더 쓰지 않음 */
    data object OnShareFolderChange : FileAction

    /**
     * 공유 링크 생성을 누름
     *
     * @property folderId 공유할 하위 폴더 ID
     */
    data class OnShareLinkCreateClick(val folderId: Long) : FileAction

    /** 링크를 만들지 못했다는 안내가 닫힘 */
    data object OnShareLinkFailureDismiss : FileAction

    // ===== 앱의 화면 이동 =====

    /** 파일 탭을 다시 누르거나 초대를 처리하지 못해 상위 폴더 목록으로 돌아감 */
    data object OpenPersonalFolders : FileAction

    /** 초대는 수락했지만 폴더를 찾을 수 없어 공유폴더 그룹을 엶 */
    data object OpenSharedFolderGroups : FileAction

    /** 초대를 수락한 공유폴더를 엶 */
    data class OpenAcceptedSharedFolder(
        val result: AcceptSharedFolderInvitationResult.Accepted,
    ) : FileAction

    /** 로그아웃이나 탈퇴로 이전 사용자의 정보를 지움 */
    data object OnLogout : FileAction
}
