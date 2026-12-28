package com.linku.file.presentation

import android.view.accessibility.AccessibilityEvent
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.linku.core.domain.model.link.LinkItemInfo
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.file.domain.model.FolderNameError
import com.linku.file.domain.model.SharedFolderInfo
import com.linku.file.domain.repository.FakeFolderContents
import com.linku.file.presentation.viewmodel.folder.state.FileNavigationState
import com.linku.file.presentation.viewmodel.state.FileSheet
import com.linku.file.presentation.viewmodel.state.FolderMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 파일 화면의 뒤로 가기, 모드별 폴더 입력, 다시 시도와 안내를 실제 [FileViewModel]로 검증합니다. */
@RunWith(AndroidJUnit4::class)
class FileScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val screen by lazy { FileScreenTestEnvironment(compose) }

    @Before
    fun setUp() {
        screen.folderRepository.onGetParentFolders = {
            AppResult.Success(listOf(testFolder(1L, PARENT_FOLDER)))
        }
        screen.folderRepository.onGetFolderContents = {
            AppResult.Success(FakeFolderContents(folders = listOf(testFolder(11L, SUB_FOLDER, parentId = 1L))))
        }
        screen.folderRepository.onGetSharedFolders = {
            AppResult.Success(listOf(SharedFolderInfo(42L, OWNER, listOf(testFolder(31L, SHARED_FOLDER)))))
        }
    }

    // ===== 뒤로 가기 =====

    @Test
    fun 나의_폴더에서_뒤로_가면_상단_메뉴와_모드와_위치를_하나씩_되돌린다() {
        openSubFolders()
        selectFloatingMenu(R.string.file_floating_menu_edit_folder)
        screen.click(screen.string(R.string.file_scope_personal))
        assertTrue(screen.state.overlay.topMenuExpanded)

        pressBack()
        assertFalse(screen.state.overlay.topMenuExpanded)
        assertEquals(FolderMode.Edit, screen.state.mode)

        pressBack()
        assertEquals(FolderMode.None, screen.state.mode)
        assertTrue(screen.state.location is FileNavigationState.PersonalBottom)

        pressBack()
        assertEquals(FileNavigationState.PersonalTop, screen.state.location)

        // 더 되돌릴 것이 없으면 뒤로 가기를 가로채지 않고 앱의 화면 이동에 맡김
        assertFalse(compose.activity.onBackPressedDispatcher.hasEnabledCallbacks())
    }

    @Test
    fun 플로팅_메뉴가_펼쳐져_있으면_뒤로_가기는_메뉴만_접는다() {
        openSubFolders()
        selectFloatingMenu(R.string.file_floating_menu_delete_folder)
        screen.openFloatingMenu()
        val menuItem = screen.string(R.string.file_floating_menu_edit_folder)
        screen.text(menuItem).assertIsDisplayed()

        pressBack()

        compose.onAllNodesWithText(menuItem).assertCountEquals(0)
        assertEquals(FolderMode.Delete, screen.state.mode)
    }

    @Test
    fun 공유폴더_상세에서_뒤로_가면_메뉴와_확인창과_공유_시트를_닫은_뒤_목록으로_간다() {
        openSharedFolderList()
        screen.click(SHARED_FOLDER)
        val leaveLabel = screen.string(R.string.shared_folder_leave)

        // 상세 메뉴
        screen.openDetailMenu()
        screen.text(leaveLabel).assertIsDisplayed()
        pressBack()
        compose.onAllNodesWithText(leaveLabel).assertCountEquals(0)
        assertTrue(screen.state.location is FileNavigationState.SharedFolderDetail)

        // 나가기 확인창
        screen.openDetailMenu()
        screen.click(leaveLabel)
        screen.text(screen.string(R.string.shared_folder_leave_dialog_title)).assertIsDisplayed()
        pressBack()
        assertNull(screen.state.shared.leaveTarget)
        assertTrue(screen.state.location is FileNavigationState.SharedFolderDetail)

        // 공유 시트
        screen.openDetailMenu()
        screen.click(screen.string(R.string.file_floating_menu_share_folder))
        screen.text(screen.string(R.string.share_bottom_sheet_folder_name)).assertIsDisplayed()
        pressBack()
        assertNull(screen.state.shareSheet)
        assertTrue(screen.state.location is FileNavigationState.SharedFolderDetail)

        // 위치
        pressBack()
        assertTrue(screen.state.location is FileNavigationState.SharedFolderList)
        pressBack()
        assertEquals(FileNavigationState.SharedFolderGroups, screen.state.location)
    }

    // ===== 앱의 하단 바 =====

    @Test
    fun 공유폴더에서_파일_탭을_다시_누르면_나의_폴더로_돌아간다() {
        openSharedFolderList()

        compose.runOnIdle { screen.tabReselections.tryEmit(Unit) }
        compose.waitForIdle()

        assertEquals(FileNavigationState.PersonalTop, screen.state.location)
        screen.text(PARENT_FOLDER).assertIsDisplayed()
    }

    @Test
    fun 폴더_메뉴를_펼친_채_화면을_떠나면_하단_바의_딤이_사라진다() {
        openSubFolders()
        assertEquals(false, screen.isFolderMenuExpanded)

        // 상단에 표시된 경로를 누르면 폴더를 고르는 메뉴가 펼쳐짐
        screen.click(PARENT_FOLDER)
        assertEquals(true, screen.isFolderMenuExpanded)

        screen.leave()
        assertEquals(false, screen.isFolderMenuExpanded)
    }

    // ===== 모드별 폴더 입력 =====

    @Test
    fun 기본_모드에서_폴더를_누르면_폴더를_연다() {
        openSubFolders()
        assertTrue(screen.state.location is FileNavigationState.PersonalBottom)

        screen.click(SUB_FOLDER)

        assertEquals(SUB_FOLDER, screen.state.selectedSubFolder?.folderName)
    }

    @Test
    fun 수정_모드에서_상위_폴더를_누르면_색상_변경_시트를_연다() {
        screen.launch()
        selectFloatingMenu(R.string.file_floating_menu_edit_folder)

        screen.click(PARENT_FOLDER)

        assertEquals(FileSheet.CategoryEdit, screen.state.overlay.openSheet)
        assertEquals(FileNavigationState.PersonalTop, screen.state.location)
    }

    @Test
    fun 수정_모드에서_하위_폴더_카드를_눌러도_폴더를_열지_않는다() {
        openSubFolders()
        selectFloatingMenu(R.string.file_floating_menu_edit_folder)

        screen.click(SUB_FOLDER)

        assertTrue(screen.state.location is FileNavigationState.PersonalBottom)
    }

    @Test
    fun 삭제_모드에서는_하위_폴더를_길게_눌러야_삭제_확인창을_연다() {
        openSubFolders()
        selectFloatingMenu(R.string.file_floating_menu_delete_folder)
        val dialogTitle = screen.string(R.string.file_delete_folder_dialog_title)

        screen.text(SUB_FOLDER).performTouchInput { click() }
        compose.waitForIdle()
        compose.onAllNodesWithText(dialogTitle).assertCountEquals(0)
        assertTrue(screen.state.location is FileNavigationState.PersonalBottom)

        longPress(SUB_FOLDER)
        screen.text(dialogTitle).assertIsDisplayed()

        screen.click(screen.string(R.string.file_delete_folder_dialog_confirm))
        assertEquals(listOf("deleteSubfolder:11"), screen.callsOf("deleteSubfolder"))
    }

    @Test
    fun 기본_모드에서_공유폴더를_누르면_상세를_연다() {
        openSharedFolderList()

        screen.click(SHARED_FOLDER)

        assertTrue(screen.state.location is FileNavigationState.SharedFolderDetail)
    }

    @Test
    fun 나가기_모드에서는_공유폴더를_길게_눌러야_나가기_확인창을_연다() {
        openSharedFolderList()
        selectFloatingMenu(R.string.shared_folder_leave)

        screen.click(SHARED_FOLDER)
        assertNull(screen.state.shared.leaveTarget)
        assertTrue(screen.state.location is FileNavigationState.SharedFolderList)

        longPress(SHARED_FOLDER)
        screen.text(screen.string(R.string.shared_folder_leave_dialog_title)).assertIsDisplayed()

        screen.click(screen.string(R.string.shared_folder_leave_dialog_confirm))
        assertEquals(
            listOf("leaveReceivedSharedFolder:31"),
            screen.callsOf("leaveReceivedSharedFolder"),
        )
    }

    // ===== 다시 시도와 안내 =====

    @Test
    fun 공유폴더를_불러오지_못하면_다시_시도로_목록을_불러온다() {
        val loadedGroups = screen.folderRepository.onGetSharedFolders
        screen.folderRepository.onGetSharedFolders = { AppResult.Failure(DataError.Network.NO_INTERNET) }
        openSharedFolderGroups()
        screen.text(screen.string(R.string.shared_folder_load_failed)).assertIsDisplayed()

        screen.folderRepository.onGetSharedFolders = loadedGroups
        screen.click(screen.string(R.string.shared_folder_retry))

        screen.text(ownerGroupLabel()).assertIsDisplayed()
    }

    @Test
    fun 폴더의_링크를_불러오지_못하면_다시_시도로_링크를_불러온다() {
        var canLoad = false
        screen.folderRepository.onGetFolderLinks = { folderId ->
            Pager(PagingConfig(pageSize = 20)) {
                testLinkSource(folderId, canLoad = { canLoad })
            }.flow
        }
        openSubFolders()
        screen.click(SUB_FOLDER)
        waitForText(screen.string(R.string.classified_links_load_failed))

        canLoad = true
        screen.click(screen.string(R.string.classified_links_retry))

        waitForText(LINK_TITLE)
    }

    @Test
    fun 이미_있는_이름으로_폴더를_추가하면_중복_안내창을_띄우고_확인으로_닫는다() {
        openSubFolders()
        enterNewFolderName(SUB_FOLDER)

        screen.click("저장")
        screen.text(SAME_NAME_TITLE).assertIsDisplayed()

        screen.click("확인")
        compose.onAllNodesWithText(SAME_NAME_TITLE).assertCountEquals(0)
        assertEquals(emptyList<String>(), screen.callsOf("createSubfolder"))
    }

    @Test
    fun 요청이_실패하면_실패를_토스트로_알린다() {
        screen.folderRepository.onCreateSubfolder = { _, _ ->
            AppResult.Failure(FolderNameError.Data(DataError.Network.NO_INTERNET))
        }
        openSubFolders()
        enterNewFolderName("캠핑")
        val message = screen.string(R.string.file_request_failed)

        // 토스트는 화면의 노드가 아니므로 접근성 서비스에 전달되는 알림으로 확인하고, 없으면 시간 초과로 실패함
        InstrumentationRegistry.getInstrumentation().uiAutomation.executeAndWaitForEvent(
            { screen.click("저장") },
            { event ->
                event.eventType == AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED &&
                    event.text.any { it.toString() == message }
            },
            TOAST_TIMEOUT_MILLIS,
        )
    }

    // ===== 화면 조작 =====

    /** 상위 폴더 하나를 열어 하위 폴더 목록으로 이동합니다. */
    private fun openSubFolders() {
        screen.launch()
        screen.click(PARENT_FOLDER)
    }

    /** 상단 메뉴에서 공유폴더를 골라 그룹 목록으로 이동합니다. */
    private fun openSharedFolderGroups() {
        screen.launch()
        screen.click(screen.string(R.string.file_scope_personal))
        screen.click(screen.string(R.string.file_scope_shared))
    }

    /** 공유받은 그룹을 열어 공유폴더 목록으로 이동합니다. */
    private fun openSharedFolderList() {
        openSharedFolderGroups()
        screen.click(ownerGroupLabel())
    }

    private fun ownerGroupLabel() = screen.string(R.string.shared_folder_received_group, OWNER)

    private fun selectFloatingMenu(labelRes: Int) {
        screen.openFloatingMenu()
        screen.click(screen.string(labelRes))
    }

    /** 폴더 추가 시트를 열어 [name]을 입력합니다. */
    private fun enterNewFolderName(name: String) {
        screen.click("폴더 추가하기")
        compose.onNode(hasSetTextAction()).performTextInput(name)
        compose.waitForIdle()
    }

    private fun longPress(text: String) {
        screen.text(text).performTouchInput { longClick() }
        compose.waitForIdle()
    }

    /** 현재 포커스를 가진 창에 시스템 뒤로 가기를 보냅니다. */
    private fun pressBack() {
        Espresso.pressBack()
        compose.waitForIdle()
    }

    /** 페이징처럼 Compose 밖에서 도착하는 결과가 보일 때까지 기다립니다. */
    private fun waitForText(text: String) = compose.waitUntil(timeoutMillis = 5_000) {
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }

    private companion object {
        const val PARENT_FOLDER = "여행"
        const val SUB_FOLDER = "제주도"
        const val SHARED_FOLDER = "주말 등산"
        const val OWNER = "세나"
        const val LINK_TITLE = "제주 여행 코스"
        const val SAME_NAME_TITLE = "이미 존재하는 폴더명입니다."

        /** 앞선 테스트가 띄운 토스트가 차례로 사라질 때까지 기다릴 수 있는 시간입니다. */
        const val TOAST_TIMEOUT_MILLIS = 15_000L

        /**
         * 처음에는 실패하고 [canLoad]가 `true`가 되면 링크 하나를 돌려주는 페이징 소스를 만듭니다.
         *
         * @param folderId 링크가 속한 폴더 ID
         * @param canLoad 조회할 때마다 확인하는 성공 여부
         */
        fun testLinkSource(folderId: Long, canLoad: () -> Boolean) =
            object : PagingSource<String, LinkItemInfo>() {
                override fun getRefreshKey(state: PagingState<String, LinkItemInfo>): String? = null

                override suspend fun load(
                    params: LoadParams<String>,
                ): LoadResult<String, LinkItemInfo> = if (canLoad()) {
                    LoadResult.Page(
                        data = listOf(
                            LinkItemInfo(
                                userLinkuId = 101L,
                                parentFolderId = folderId,
                                title = LINK_TITLE,
                                url = "https://example.com/101",
                                linkuImageUrl = null,
                                createdAt = null,
                            ),
                        ),
                        prevKey = null,
                        nextKey = null,
                    )
                } else {
                    LoadResult.Error(IllegalStateException("조회 실패"))
                }
            }
    }
}
