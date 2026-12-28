package com.linku.file.presentation

import com.linku.core.domain.model.link.LinkChange
import com.linku.core.domain.model.link.LinkItemInfo
import com.linku.core.domain.result.AppResult
import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.file.domain.model.OwnedSharedFolderInfo
import com.linku.file.domain.model.SharedFolderInfo
import com.linku.file.domain.repository.FakeFolderContents
import com.linku.file.presentation.navigation.FileInitialLocation
import com.linku.file.presentation.viewmodel.folder.state.FileNavigationState
import com.linku.file.presentation.viewmodel.folder.state.SharedFolderScope
import com.linku.file.presentation.viewmodel.folder.state.toSharedFolderTarget
import com.linku.file.presentation.viewmodel.shared.state.SharedFolderGroupsContent
import com.linku.file.presentation.viewmodel.shared.state.SharedFolderLoadState
import com.linku.file.presentation.viewmodel.state.FileAction
import com.linku.file.presentation.viewmodel.state.FileEvent
import com.linku.file.presentation.viewmodel.state.FolderMode
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** [FileViewModel]이 공유폴더를 조회하고 나가는 동작과 초대받은 폴더를 여는 동작을 확인합니다. */
class FileViewModelSharedFolderTest {

    @get:Rule
    internal val rule = FileViewModelRule()

    private val repository get() = rule.folderRepository
    private val shared get() = rule.state.shared

    private val scope = SharedFolderScope.SharedWithMeBy(ownerUserId = 42L, ownerNickname = "공유자")
    private val camping = folder(id = 7L, name = "캠핑")
    private val hiking = folder(id = 8L, name = "등산")
    private val listLocation = FileNavigationState.SharedFolderList(scope)

    // ===== 조회 =====

    @Test
    fun `그룹은 불러오는 동안 로딩을 보이고 내가 공유한 폴더와 받은 폴더를 함께 담는다`() {
        val response = CompletableDeferred<Unit>()
        val owned = listOf(OwnedSharedFolderInfo(folderId = 3L, folderName = "요리", memberCount = 2))
        val received = listOf(sharedInfo(camping))
        repository.onGetOwnedSharedFolders = { AppResult.Success(owned) }
        repository.onGetSharedFolders = { response.await(); AppResult.Success(received) }

        rule.send(FileAction.OnSharedScopeClick, FileAction.OnLocationShown)
        assertEquals(SharedFolderLoadState.Loading, shared.groups)

        response.complete(Unit)
        assertEquals(
            SharedFolderLoadState.Content(SharedFolderGroupsContent(owned, received)),
            shared.groups,
        )
    }

    @Test
    fun `그룹은 둘 다 비어도 내용으로 보이고 하나라도 실패하면 오류다`() {
        rule.send(FileAction.OnSharedScopeClick, FileAction.OnLocationShown)
        assertEquals(
            SharedFolderLoadState.Content(SharedFolderGroupsContent(emptyList(), emptyList())),
            shared.groups,
        )

        repository.onGetOwnedSharedFolders = { offline }
        rule.send(FileAction.OnSharedRetryClick)
        assertTrue(shared.groups is SharedFolderLoadState.Error)
    }

    @Test
    fun `폴더 목록은 빈 상태, 오류, 내용을 구분하고 다시 시도할 수 있다`() {
        openList()
        assertEquals(SharedFolderLoadState.Empty, shared.list)

        repository.onGetSharedFolders = { offline }
        rule.send(FileAction.OnSharedRetryClick)
        assertTrue(shared.list is SharedFolderLoadState.Error)

        repository.onGetSharedFolders = { AppResult.Success(listOf(sharedInfo(camping))) }
        rule.send(FileAction.OnSharedRetryClick)
        assertEquals(SharedFolderLoadState.Content(listOf(camping)), shared.list)

        // 화면에 오류가 보이므로 토스트로는 알리지 않음
        assertTrue(rule.events.isEmpty())
    }

    @Test
    fun `상세는 폴더에 담긴 링크를 처음부터 불러오고 빈 상태와 오류를 구분한다`() {
        openDetail(links = listOf(link(1L)))
        assertEquals(SharedFolderLoadState.Content(listOf(link(1L))), shared.detail)
        assertEquals("getLinksFolders:7,null", rule.callsOf("getLinksFolders").single())

        repository.onGetFolderContents = { AppResult.Success(FakeFolderContents()) }
        rule.send(FileAction.OnSharedRetryClick)
        assertEquals(SharedFolderLoadState.Empty, shared.detail)

        repository.onGetFolderContents = { offline }
        rule.send(FileAction.OnSharedRetryClick)
        assertTrue(shared.detail is SharedFolderLoadState.Error)
    }

    // ===== 나가기 =====

    @Test
    fun `나가기에 성공하면 폴더를 빼고 확인창과 모드를 닫는다`() {
        openList(camping, hiking)
        repository.onLeaveSharedFolder = {
            repository.onGetSharedFolders = { AppResult.Success(listOf(sharedInfo(hiking))) }
            AppResult.Success(Unit)
        }

        leaveCamping()

        assertEquals(listOf("leaveReceivedSharedFolder:7"), rule.callsOf("leaveReceivedSharedFolder"))
        assertEquals(SharedFolderLoadState.Content(listOf(hiking)), shared.list)
        assertNull(shared.leaveTarget)
        assertFalse(shared.isLeaving)
        assertEquals(FolderMode.None, rule.state.mode)
        assertTrue(rule.events.isEmpty())
    }

    @Test
    fun `내가 공유한 폴더는 소유자용 요청으로 나간다`() {
        repository.onGetOwnedSharedFolders = {
            AppResult.Success(listOf(OwnedSharedFolderInfo(folderId = 7L, folderName = "캠핑", memberCount = 2)))
        }
        rule.send(
            FileAction.OnSharedScopeClick,
            FileAction.OnSharedGroupClick(SharedFolderScope.SharedByMe),
            FileAction.OnLocationShown,
        )

        leaveCamping()

        assertEquals(listOf("leaveOwnedSharedFolder:7"), rule.callsOf("leaveOwnedSharedFolder"))
        assertTrue(rule.callsOf("leaveReceivedSharedFolder").isEmpty())
    }

    @Test
    fun `나가지 못하면 확인창과 폴더를 두고 알린다`() {
        openList(camping, hiking)
        repository.onLeaveSharedFolder = { offline }

        leaveCamping()

        assertEquals(camping.toSharedFolderTarget(), shared.leaveTarget?.folder)
        assertFalse(shared.isLeaving)
        assertEquals(SharedFolderLoadState.Content(listOf(camping, hiking)), shared.list)
        assertEquals(FolderMode.Leave, rule.state.mode)
        assertEquals(listOf(FileEvent.LeaveFailed), rule.events)
    }

    @Test
    fun `나간 뒤 목록을 갱신하지 못하면 나간 폴더만 빼고 알린다`() {
        openList(camping, hiking)
        repository.onGetSharedFolders = { offline }

        leaveCamping()

        assertEquals(SharedFolderLoadState.Content(listOf(hiking)), shared.list)
        assertNull(shared.leaveTarget)
        assertEquals(listOf(FileEvent.LeaveRefreshFailed), rule.events)
    }

    @Test
    fun `갱신한 목록에 나간 폴더가 남아 있으면 넣지 않고 알린다`() {
        openList(camping, hiking)

        leaveCamping()

        assertEquals(SharedFolderLoadState.Content(listOf(hiking)), shared.list)
        assertEquals(listOf(FileEvent.LeaveRefreshFailed), rule.events)
    }

    @Test
    fun `나가는 중에는 다시 확인하거나 뒤로 가도 요청과 확인창을 그대로 둔다`() {
        openList(camping, hiking)
        repository.onLeaveSharedFolder = { CompletableDeferred<Nothing>().await() }

        leaveCamping()
        rule.send(FileAction.OnLeaveConfirm, FileAction.OnBack)

        assertEquals(1, rule.callsOf("leaveReceivedSharedFolder").size)
        assertTrue(shared.isLeaving)
        assertNotNull(shared.leaveTarget)
    }

    @Test
    fun `상세에서 나가면 갱신한 목록으로 돌아가고 한 번만 다시 불러오지 않는다`() {
        openList(camping, hiking)
        openDetail()
        repository.onLeaveSharedFolder = {
            repository.onGetSharedFolders = { AppResult.Success(listOf(sharedInfo(hiking))) }
            AppResult.Success(Unit)
        }

        leaveCamping()
        assertEquals(listLocation, rule.state.location)
        val callCount = rule.callsOf("getSharedFolders").size

        rule.send(FileAction.OnLocationShown)
        assertEquals(callCount, rule.callsOf("getSharedFolders").size)
        assertEquals(SharedFolderLoadState.Content(listOf(hiking)), shared.list)

        rule.send(FileAction.OnLocationShown)
        assertEquals(callCount + 1, rule.callsOf("getSharedFolders").size)
    }

    @Test
    fun `받아 둔 목록 없이 상세에서 나가면 폴더 목록을 불러온다`() {
        repository.onGetSharedFolders = { AppResult.Success(listOf(sharedInfo(camping))) }
        rule.send(openAcceptedCamping(), FileAction.OnLocationShown)
        repository.onGetSharedFolders = { offline }

        leaveCamping()
        repository.onGetSharedFolders = { AppResult.Success(listOf(sharedInfo(hiking))) }
        rule.send(FileAction.OnLocationShown)

        assertEquals(SharedFolderLoadState.Content(listOf(hiking)), shared.list)
    }

    // ===== 다른 화면에서 바꾼 링크 =====

    @Test
    fun `상세를 보다가 다른 화면에서 링크를 삭제하거나 수정하면 상세에 반영한다`() {
        openDetail(links = listOf(link(1L), link(2L)))

        rule.linkuRepository.linkChanges.tryEmit(LinkChange.Deleted(1L))
        assertEquals(SharedFolderLoadState.Content(listOf(link(2L))), shared.detail)

        val edited = link(2L).copy(title = "바꾼 제목")
        repository.onGetFolderContents = { AppResult.Success(FakeFolderContents(links = listOf(link(1L), edited))) }
        rule.linkuRepository.linkChanges.tryEmit(LinkChange.Updated(2L))
        assertEquals(SharedFolderLoadState.Content(listOf(edited)), shared.detail)
    }

    // ===== 초대 =====

    @Test
    fun `초대를 수락하면 보고 있던 메뉴와 시트를 닫고 공유받은 폴더를 연다`() {
        rule.send(FileAction.OnTopMenuExpandedChange(true), openAcceptedCamping())

        assertEquals(
            FileNavigationState.SharedFolderDetail(scope, camping.toSharedFolderTarget()),
            rule.state.location,
        )
        assertFalse(rule.state.overlay.topMenuExpanded)
    }

    @Test
    fun `공유폴더 그룹을 열도록 전달하면 그룹 목록으로 이동한다`() {
        rule.send(FileAction.OpenInitialLocation(FileInitialLocation.SharedFolderGroups))

        assertEquals(FileNavigationState.SharedFolderGroups, rule.state.location)
    }

    /** 공유받은 폴더 목록을 엽니다. */
    private fun openList(vararg folders: FolderSimpleInfo) {
        repository.onGetSharedFolders = { AppResult.Success(listOf(sharedInfo(*folders))) }
        rule.send(
            FileAction.OnSharedScopeClick,
            FileAction.OnSharedGroupClick(scope),
            FileAction.OnLocationShown,
        )
    }

    /** 폴더 목록에서 캠핑 폴더의 상세를 엽니다. 목록이 열려 있지 않으면 목록부터 엽니다. */
    private fun openDetail(links: List<LinkItemInfo> = emptyList()) {
        if (rule.state.location != listLocation) openList(camping)
        repository.onGetFolderContents = { AppResult.Success(FakeFolderContents(links = links)) }
        rule.send(
            FileAction.OnSharedFolderClick(camping.toSharedFolderTarget()),
            FileAction.OnLocationShown,
        )
    }

    /** 나가기 모드에서 캠핑 폴더를 골라 확인을 누릅니다. */
    private fun leaveCamping() = rule.send(
        FileAction.OnModeSelect(FolderMode.Leave),
        FileAction.OnLeaveClick(camping.toSharedFolderTarget()),
        FileAction.OnLeaveConfirm,
    )

    /** 초대를 수락한 뒤 캠핑 폴더를 열도록 전달하는 액션을 만듭니다. */
    private fun openAcceptedCamping() = FileAction.OpenInitialLocation(
        FileInitialLocation.SharedFolder(
            ownerUserId = scope.ownerUserId,
            ownerNickname = scope.ownerNickname,
            folderId = camping.folderId,
            folderName = camping.folderName,
        ),
    )

    /** 공유자 한 명이 공유한 폴더 묶음을 만듭니다. */
    private fun sharedInfo(vararg folders: FolderSimpleInfo) =
        SharedFolderInfo(userId = 42L, nickname = "공유자", folders = folders.toList())
}
