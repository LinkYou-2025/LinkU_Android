package com.linku.file.presentation

import com.linku.file.domain.model.ParentFolderSort
import com.linku.file.domain.repository.FakeFolderContents
import com.linku.file.presentation.viewmodel.folder.state.SharedFolderScope
import com.linku.file.presentation.viewmodel.folder.state.SharedFolderTarget
import com.linku.file.presentation.viewmodel.state.FileAction
import com.linku.file.presentation.viewmodel.state.FileState
import com.linku.file.presentation.viewmodel.state.FolderMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** 로그아웃하면 [FileViewModel]에 이전 사용자의 정보와 요청이 남지 않는지 확인합니다. */
class FileViewModelLogoutTest {

    @get:Rule
    internal val rule = FileViewModelRule()

    private val repository get() = rule.folderRepository
    private val travel = folder(id = 1L, name = "여행")
    private val jeju = folder(id = 11L, name = "제주도", parentId = 1L)

    @Test
    fun `로그아웃하면 상태 전체를 처음으로 되돌린다`() {
        repository.onGetParentFolders = { listOf(travel) }
        repository.onGetFolderContents = {
            FakeFolderContents(folders = listOf(jeju), links = listOf(link(1L), link(2L)))
        }
        repository.onGetFolderTree = { listOf(travel) }
        rule.send(
            FileAction.OnScreenShown,
            FileAction.OnParentFolderSortSelect(ParentFolderSort.UPDATED_AT),
            FileAction.OnParentFolderClick(travel),
            FileAction.OnSubFolderClick(jeju),
            FileAction.OnLocationShown,
            FileAction.OnLinksCategorizeConfirm(listOf(link(1L))),
            FileAction.OnLinkDelete(3L),
            FileAction.OnSharedLinkClick(link(4L)),
            FileAction.OnSubFolderEditClick(jeju),
            FileAction.OnShareClick,
        )
        assertNotEquals(FileState(), rule.state)

        rule.send(FileAction.OnLogout)

        assertEquals(FileState(), rule.state)
    }

    @Test
    fun `요청 중에 로그아웃하면 늦은 응답을 반영하거나 알리지 않는다`() {
        val response = CompletableDeferred<Unit>()
        repository.onGetParentFolders = { response.await(); listOf(travel) }
        repository.onGetFolderContents = { response.await(); FakeFolderContents(folders = listOf(jeju)) }
        repository.onGetSharedFolders = { response.await(); emptyList() }
        repository.onGetFolderTree = { response.await(); listOf(travel) }
        rule.onGetUserInfo = { response.await(); Result.success(userInfo("이전 사용자")) }
        rule.send(
            FileAction.OnScreenShown,
            FileAction.OnParentFolderClick(travel),
            FileAction.OnSharedScopeClick,
            FileAction.OnLocationShown,
            FileAction.OnShareClick,
        )
        assertTrue(rule.state.personal.isLoading)

        rule.send(FileAction.OnLogout)
        response.complete(Unit)

        assertEquals(FileState(), rule.state)
        assertTrue(rule.events.isEmpty())
    }

    @Test
    fun `분류 중에 로그아웃하면 남은 링크를 처리하지 않는다`() {
        val response = CompletableDeferred<Unit>()
        rule.send(FileAction.OnParentFolderClick(travel), FileAction.OnSubFolderClick(jeju))
        repository.onUpdateLinkFolder = { link, _ -> response.await(); link }

        rule.send(FileAction.OnLinksCategorizeConfirm(listOf(link(1L), link(2L))), FileAction.OnLogout)
        response.complete(Unit)

        assertEquals(listOf("updateLinkFolder:1,11"), rule.callsOf("updateLinkFolder"))
        assertEquals(FileState(), rule.state)
    }

    @Test
    fun `나가는 중에 로그아웃해도 다음 사용자가 공유폴더에서 나갈 수 있다`() {
        repository.onLeaveSharedFolder = { CompletableDeferred<Unit>().await() }
        leaveOwnedFolder()
        assertTrue(rule.state.shared.isLeaving)

        rule.send(FileAction.OnLogout)
        leaveOwnedFolder()

        assertEquals(2, rule.callsOf("leaveOwnedSharedFolder").size)
    }

    @Test
    fun `취소한 요청이 늦게 정리되어도 새 요청의 로딩을 끄지 않는다`() {
        val oldCleanup = CompletableDeferred<Unit>()
        repository.onGetParentFolders = {
            try {
                CompletableDeferred<Unit>().await()
            } finally {
                withContext(NonCancellable) { oldCleanup.await() }
            }
            emptyList()
        }
        rule.send(FileAction.OnScreenShown, FileAction.OnLogout)
        assertFalse(rule.state.personal.isLoading)

        val newResponse = CompletableDeferred<Unit>()
        repository.onGetParentFolders = { newResponse.await(); listOf(travel) }
        rule.send(FileAction.OnScreenShown)
        oldCleanup.complete(Unit)
        assertTrue(rule.state.personal.isLoading)

        newResponse.complete(Unit)
        assertFalse(rule.state.personal.isLoading)
        assertEquals(listOf(travel), rule.state.personal.parentFolders)
    }

    @Test
    fun `저장 중인 정렬은 로그아웃해도 끝까지 저장한다`() {
        val saveResponse = CompletableDeferred<Unit>()
        repository.onSetParentFolderSort = { saveResponse.await() }
        rule.send(
            FileAction.OnScreenShown,
            FileAction.OnParentFolderSortSelect(ParentFolderSort.UPDATED_AT),
            FileAction.OnLogout,
        )

        saveResponse.complete(Unit)

        assertEquals(ParentFolderSort.UPDATED_AT, repository.savedSort.value)
    }

    @Test
    fun `로그아웃한 뒤 같은 상위 폴더를 열어도 처음부터 다시 불러온다`() {
        repository.onGetFolderContents = { FakeFolderContents(folders = listOf(jeju)) }
        rule.send(FileAction.OnParentFolderClick(travel), FileAction.OnLogout)
        repository.onGetFolderContents = { CompletableDeferred<FakeFolderContents>().await() }

        rule.send(FileAction.OnParentFolderClick(travel))

        assertTrue(rule.state.personal.subFolders.isEmpty())
        assertTrue(rule.state.personal.isLoading)
    }

    @Test
    fun `탭을 다시 누르면 불러온 데이터는 두고 상위 폴더 목록으로 돌아간다`() {
        repository.onGetParentFolders = { listOf(travel) }
        rule.send(
            FileAction.OnScreenShown,
            FileAction.OnParentFolderClick(travel),
            FileAction.OnModeSelect(FolderMode.Delete),
            FileAction.OnBottomMenuExpandedChange(true),
            FileAction.OpenPersonalFolders,
        )

        assertEquals(FileState().location, rule.state.location)
        assertEquals(FileState().overlay, rule.state.overlay)
        assertEquals(FolderMode.None, rule.state.mode)
        assertEquals(listOf(travel), rule.state.personal.parentFolders)
    }

    /** 내가 공유한 폴더 목록에서 폴더 하나를 골라 나갑니다. */
    private fun leaveOwnedFolder() = rule.send(
        FileAction.OnSharedScopeClick,
        FileAction.OnSharedGroupClick(SharedFolderScope.SharedByMe),
        FileAction.OnLeaveClick(SharedFolderTarget(folderId = 7L, folderName = "캠핑")),
        FileAction.OnLeaveConfirm,
    )
}
