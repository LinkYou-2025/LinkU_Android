package com.linku.file.presentation

import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.file.presentation.viewmodel.state.FileAction
import com.linku.file.presentation.viewmodel.state.FolderMode
import com.linku.file.presentation.viewmodel.state.ShareFolderTreeStatus
import com.linku.file.presentation.viewmodel.state.ShareLinkState
import com.linku.file.presentation.viewmodel.state.ShareSheetState
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * [FileViewModel]이 공유 시트의 폴더 트리와 링크 생성 상태를 바꾸는 규칙을 확인합니다.
 *
 * 링크 생성 성공은 `Uri`가 필요해 계측 테스트에서 확인합니다.
 */
class FileViewModelShareSheetTest {

    @get:Rule
    internal val rule = FileViewModelRule()

    private val repository get() = rule.folderRepository
    private val sheet get() = rule.state.shareSheet

    private val folderTree = listOf(folder(id = 1L, children = listOf(folder(id = 11L, parentId = 1L))))

    // ===== 폴더 트리 =====

    @Test
    fun `시트를 열면 모드와 상단 메뉴를 닫고 폴더 트리를 불러온다`() {
        val response = CompletableDeferred<Unit>()
        repository.onGetFolderTree = { response.await(); AppResult.Success(folderTree) }
        rule.send(
            FileAction.OnModeSelect(FolderMode.Edit),
            FileAction.OnTopMenuExpandedChange(true),
        )

        rule.send(FileAction.OnShareClick)
        assertEquals(ShareSheetState(), sheet)
        assertEquals(FolderMode.None, rule.state.mode)
        assertFalse(rule.state.overlay.topMenuExpanded)

        response.complete(Unit)
        assertEquals(ShareSheetState(folderTree, ShareFolderTreeStatus.Loaded), sheet)
        assertTrue(sheet!!.hasShareableFolder)
    }

    @Test
    fun `처음 불러오기에 실패하면 실패로 두고 다시 불러올 수 있다`() {
        repository.onGetFolderTree = { offline }

        rule.send(FileAction.OnShareClick)
        assertEquals(ShareFolderTreeStatus.Failed, sheet?.folderTreeStatus)

        repository.onGetFolderTree = { AppResult.Success(folderTree) }
        rule.send(FileAction.OnShareFolderTreeRetryClick)
        assertEquals(ShareSheetState(folderTree, ShareFolderTreeStatus.Loaded), sheet)

        // 실패는 시트가 보여 주므로 토스트로는 알리지 않음
        assertTrue(rule.events.isEmpty())
    }

    @Test
    fun `이전에 불러온 트리가 있으면 다시 불러오지 못해도 그 트리에서 고를 수 있다`() {
        repository.onGetFolderTree = { AppResult.Success(folderTree) }
        rule.send(FileAction.OnShareClick, FileAction.OnShareSheetDismiss)
        repository.onGetFolderTree = { offline }

        rule.send(FileAction.OnShareClick)

        assertEquals(ShareSheetState(folderTree, ShareFolderTreeStatus.Loaded), sheet)
    }

    // ===== 링크 생성 =====

    @Test
    fun `링크를 만들지 못하면 실패를 보이고 안내가 닫히면 다시 만들 수 있다`() {
        openLoadedSheet()
        repository.onMakeInvitationLink = { offline }

        rule.send(FileAction.OnShareLinkCreateClick(folderId = 11L))
        assertEquals(ShareLinkState.Failed, sheet?.link)

        rule.send(FileAction.OnShareLinkFailureDismiss)
        assertEquals(ShareLinkState.None, sheet?.link)

        rule.send(FileAction.OnShareLinkCreateClick(folderId = 11L))
        assertEquals(2, rule.callsOf("makeInvitationLink").size)
        assertTrue(rule.analyticsEvents.isEmpty())
        assertTrue(rule.events.isEmpty())
    }

    @Test
    fun `서버가 빈 토큰을 주면 실패로 처리한다`() {
        openLoadedSheet()
        repository.onMakeInvitationLink = { AppResult.Success(" ") }

        rule.send(FileAction.OnShareLinkCreateClick(folderId = 11L))

        assertEquals(ShareLinkState.Failed, sheet?.link)
    }

    @Test
    fun `만드는 중에 다시 눌러도 한 번만 요청한다`() {
        openLoadedSheet()
        repository.onMakeInvitationLink = { CompletableDeferred<Nothing>().await() }

        rule.send(
            FileAction.OnShareLinkCreateClick(folderId = 11L),
            FileAction.OnShareLinkCreateClick(folderId = 11L),
        )

        assertEquals(ShareLinkState.Creating, sheet?.link)
        assertEquals(1, rule.callsOf("makeInvitationLink").size)
    }

    @Test
    fun `만드는 중에 폴더를 바꾸면 이전 결과를 버리고 새로 만들 수 있다`() {
        openLoadedSheet()
        val response = CompletableDeferred<AppResult<String, DataError.Network>>()
        repository.onMakeInvitationLink = { response.await() }
        rule.send(FileAction.OnShareLinkCreateClick(folderId = 11L))

        rule.send(FileAction.OnShareFolderChange)
        response.complete(offline)
        assertEquals(ShareLinkState.None, sheet?.link)

        repository.onMakeInvitationLink = { CompletableDeferred<Nothing>().await() }
        rule.send(FileAction.OnShareLinkCreateClick(folderId = 12L))
        assertEquals(ShareLinkState.Creating, sheet?.link)
        assertEquals("makeInvitationLink:12", rule.callsOf("makeInvitationLink").last())
    }

    // ===== 닫기 =====

    @Test
    fun `만드는 중에 닫았다가 다시 열면 이전 결과가 나타나지 않는다`() {
        openLoadedSheet()
        val response = CompletableDeferred<AppResult<String, DataError.Network>>()
        repository.onMakeInvitationLink = { response.await() }
        rule.send(FileAction.OnShareLinkCreateClick(folderId = 11L))

        rule.send(FileAction.OnShareSheetDismiss)
        assertNull(sheet)

        rule.send(FileAction.OnShareClick)
        response.complete(offline)
        assertEquals(ShareLinkState.None, sheet?.link)
    }

    @Test
    fun `뒤로 가기로 닫아도 시트의 요청을 취소한다`() {
        val response = CompletableDeferred<Unit>()
        repository.onGetFolderTree = { response.await(); AppResult.Success(folderTree) }
        rule.send(FileAction.OnShareClick, FileAction.OnBack)

        response.complete(Unit)

        assertNull(sheet)
        assertTrue(rule.state.personal.folderTree.isEmpty())
    }

    /** 폴더 트리를 불러온 공유 시트를 엽니다. */
    private fun openLoadedSheet() {
        repository.onGetFolderTree = { AppResult.Success(folderTree) }
        rule.send(FileAction.OnShareClick)
    }
}
