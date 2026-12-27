package com.linku.file.presentation.viewmodel.state

import com.linku.core.domain.model.LinkItemInfo
import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.file.presentation.viewmodel.folder.state.FileNavigationState
import com.linku.file.presentation.viewmodel.folder.state.SharedFolderScope
import com.linku.file.presentation.viewmodel.folder.state.SharedFolderTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 폴더 위치, 모드, 뒤로 가기를 바꾸는 [FileState]의 순수 함수를 확인합니다. */
class FileStateTransitionsTest {

    private val parentFolder = folder(id = 1L, name = "여행")
    private val subFolder = folder(id = 11L, name = "제주도")
    private val sharedScope = SharedFolderScope.SharedWithMeBy(
        ownerUserId = 42L,
        ownerNickname = "공유자",
    )
    private val sharedFolder = SharedFolderTarget(folderId = 7L, folderName = "캠핑")

    private val personalBottom = FileNavigationState.PersonalBottom(parentFolder)
    private val personalLinks = FileNavigationState.PersonalLinks(parentFolder, subFolder)
    private val sharedList = FileNavigationState.SharedFolderList(sharedScope)
    private val sharedDetail = FileNavigationState.SharedFolderDetail(sharedScope, sharedFolder)

    // ===== 위치 이동 =====

    @Test
    fun `처음에는 닫을 것이 없는 상위 폴더 목록이다`() {
        val state = FileState()

        assertEquals(FileNavigationState.PersonalTop, state.location)
        assertFalse(state.canHandleBack)
    }

    @Test
    fun `위치를 옮기면 상단 메뉴와 나가기 확인창을 닫는다`() {
        val state = FileState(
            location = sharedDetail,
            shared = SharedFolderState(
                leaveTarget = SharedFolderLeaveTarget(sharedScope, sharedFolder),
            ),
            overlay = FileOverlayState(topMenuExpanded = true, bottomMenuExpanded = true),
        )

        val moved = state.moveTo(FileNavigationState.SharedFolderGroups)

        assertEquals(FileNavigationState.SharedFolderGroups, moved.location)
        assertFalse(moved.overlay.topMenuExpanded)
        assertFalse(moved.overlay.bottomMenuExpanded)
        assertNull(moved.shared.leaveTarget)
    }

    @Test
    fun `공유폴더로 옮기면 선택한 나의 폴더가 없다`() {
        val state = FileState(location = personalLinks)
        assertEquals(parentFolder, state.selectedParentFolder)
        assertEquals(subFolder, state.selectedSubFolder)

        val moved = state.moveTo(sharedList)

        assertNull(moved.selectedParentFolder)
        assertNull(moved.selectedSubFolder)
    }

    // ===== 위치에 맞는 모드 =====

    @Test
    fun `모드는 쓸 수 있는 위치에서만 유지된다`() {
        val availableLocations = mapOf(
            FolderMode.Edit to setOf(FileNavigationState.PersonalTop, personalBottom),
            FolderMode.Delete to setOf(personalBottom),
            FolderMode.Leave to setOf(sharedList),
        )
        val locations = listOf(
            FileNavigationState.PersonalTop,
            personalBottom,
            personalLinks,
            FileNavigationState.SharedFolderGroups,
            sharedList,
            sharedDetail,
        )

        availableLocations.forEach { (mode, available) ->
            locations.forEach { location ->
                val expected = if (location in available) mode else FolderMode.None

                assertEquals(
                    "$mode → $location",
                    expected,
                    FileState(mode = mode).moveTo(location).mode,
                )
            }
        }
    }

    // ===== 뒤로 가기 =====

    @Test
    fun `뒤로 가기는 확인창, 공유 시트, 상단 메뉴, 모드, 위치의 순서로 하나씩 처리한다`() {
        val state = FileState(
            location = sharedList,
            mode = FolderMode.Leave,
            shared = SharedFolderState(
                leaveTarget = SharedFolderLeaveTarget(sharedScope, sharedFolder),
            ),
            overlay = FileOverlayState(topMenuExpanded = true, bottomMenuExpanded = true),
            shareSheet = ShareSheetState(sessionId = 1L),
        )

        val dialogClosed = state.goBack()
        assertEquals(state.copy(shared = SharedFolderState()), dialogClosed)

        val sheetClosed = dialogClosed.goBack()
        assertEquals(dialogClosed.copy(shareSheet = null), sheetClosed)

        val topMenuClosed = sheetClosed.goBack()
        assertEquals(FileOverlayState(bottomMenuExpanded = true), topMenuClosed.overlay)
        assertEquals(FolderMode.Leave, topMenuClosed.mode)

        val bottomMenuClosed = topMenuClosed.goBack()
        assertEquals(FileOverlayState(), bottomMenuClosed.overlay)
        assertEquals(FolderMode.Leave, bottomMenuClosed.mode)

        val modeEnded = bottomMenuClosed.goBack()
        assertEquals(FolderMode.None, modeEnded.mode)
        assertEquals(sharedList, modeEnded.location)

        val moved = modeEnded.goBack()
        assertEquals(FileNavigationState.SharedFolderGroups, moved.location)
        assertFalse(moved.canHandleBack)
    }

    @Test
    fun `나가기 요청 중에는 뒤로 가기로 확인창을 닫지 않는다`() {
        val state = FileState(
            location = sharedDetail,
            shared = SharedFolderState(
                leaveTarget = SharedFolderLeaveTarget(sharedScope, sharedFolder),
                isLeaving = true,
            ),
        )

        assertTrue(state.canHandleBack)
        assertEquals(state, state.goBack())
    }

    @Test
    fun `링크 목록에서 뒤로 가면 하위 폴더를 거쳐 상위 폴더로 이동한다`() {
        val first = FileState(location = personalLinks).goBack()
        assertEquals(personalBottom, first.location)

        val second = first.goBack()
        assertEquals(FileNavigationState.PersonalTop, second.location)
        assertFalse(second.canHandleBack)
        assertEquals(second, second.goBack())
    }

    @Test
    fun `공유폴더 상세에서 뒤로 가면 같은 범위의 목록을 거쳐 그룹으로 이동한다`() {
        val first = FileState(location = sharedDetail).goBack()
        assertEquals(sharedList, first.location)

        val second = first.goBack()
        assertEquals(FileNavigationState.SharedFolderGroups, second.location)
        assertFalse(second.canHandleBack)
        assertEquals(second, second.goBack())
    }

    @Test
    fun `닫을 것이 하나라도 있으면 최상위 위치에서도 뒤로 가기를 처리한다`() {
        val states = listOf(
            FileState(mode = FolderMode.Edit),
            FileState(shareSheet = ShareSheetState(sessionId = 1L)),
            FileState(overlay = FileOverlayState(topMenuExpanded = true)),
            FileState(overlay = FileOverlayState(bottomMenuExpanded = true)),
        )

        states.forEach { state -> assertTrue(state.canHandleBack) }
    }

    // ===== 탭 재선택 =====

    @Test
    fun `탭을 다시 누르면 메뉴와 시트를 닫고 데이터는 유지한 채 상위 폴더로 돌아간다`() {
        val personal = PersonalFolderState(serverParentFolders = listOf(parentFolder))
        val shared = SharedFolderState(selectedLink = link())
        val state = FileState(
            location = sharedDetail,
            nickname = "링큐",
            personal = personal,
            shared = shared,
            overlay = FileOverlayState(
                topMenuExpanded = true,
                openSheet = FileSheet.CategoryEdit,
                folderToEdit = parentFolder,
            ),
            shareSheet = ShareSheetState(sessionId = 1L),
        )

        assertEquals(
            FileState(nickname = "링큐", personal = personal),
            state.returnToPersonalTop(),
        )
    }

    @Test
    fun `탭을 다시 누를 때 모드는 상위 폴더 목록의 규칙을 따른다`() {
        val editing = FileState(location = personalBottom, mode = FolderMode.Edit)
        val deleting = FileState(location = personalBottom, mode = FolderMode.Delete)

        assertEquals(FolderMode.Edit, editing.returnToPersonalTop().mode)
        assertEquals(FolderMode.None, deleting.returnToPersonalTop().mode)
    }

    // ===== 상위 폴더 순서 =====

    @Test
    fun `즐겨찾기한 폴더를 앞에 두고 풀면 서버가 정한 자리로 돌아간다`() {
        val folders = listOf(
            folder(id = 1L, name = "가"),
            folder(id = 2L, name = "나"),
            folder(id = 3L, name = "다").copy(isBookmarked = true),
        )
        val state = PersonalFolderState(serverParentFolders = folders)
        assertEquals(listOf(3L, 1L, 2L), state.parentFolders.map { it.folderId })

        val unbookmarked = state.copy(
            serverParentFolders = state.serverParentFolders.map { it.copy(isBookmarked = false) },
        )

        assertEquals(listOf(1L, 2L, 3L), unbookmarked.parentFolders.map { it.folderId })
    }

    private fun folder(id: Long, name: String) = FolderSimpleInfo(
        folderId = id,
        folderName = name,
        parentFolderId = 0L,
        isBookmarked = false,
    )

    private fun link() = LinkItemInfo(
        userLinkuId = 101L,
        parentFolderId = 7L,
        title = "링크",
        url = "https://example.com",
        linkuImageUrl = null,
        createdAt = null,
    )
}
