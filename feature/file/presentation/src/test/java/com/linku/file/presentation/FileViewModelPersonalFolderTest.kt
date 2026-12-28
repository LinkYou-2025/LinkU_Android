package com.linku.file.presentation

import com.linku.core.designsystem.theme.color.CategoryColorStyle
import com.linku.core.domain.model.category.CategoryColorList
import com.linku.core.domain.model.link.LinkChange
import com.linku.core.domain.model.link.LinkItemInfo
import com.linku.core.domain.result.AppResult
import com.linku.file.domain.model.FolderNameError
import com.linku.file.domain.model.ParentFolderSort
import com.linku.file.domain.repository.FakeFolderContents
import com.linku.file.domain.repository.FakeFolderRepository
import com.linku.file.presentation.viewmodel.folder.state.FileNavigationState
import com.linku.file.presentation.viewmodel.state.FileAction
import com.linku.file.presentation.viewmodel.state.FileEvent
import com.linku.file.presentation.viewmodel.state.FileState
import com.linku.file.presentation.viewmodel.state.FolderMode
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** [FileViewModel]이 나의 폴더를 조회하고 바꾸는 동작과 실패 처리를 확인합니다. */
class FileViewModelPersonalFolderTest {

    @get:Rule
    internal val rule = FileViewModelRule()

    private val repository get() = rule.folderRepository
    private val personal get() = rule.state.personal

    private val travel = folder(id = 1L, name = "여행")
    private val music = folder(id = 2L, name = "음악")
    private val jeju = folder(id = 11L, name = "Jeju", parentId = 1L)
    private val busan = folder(id = 12L, name = "부산", parentId = 1L)
    private val jazz = folder(id = 21L, name = "재즈", parentId = 2L)

    // ===== 상위 폴더 =====

    @Test
    fun `화면에 들어오면 저장된 정렬로 한 번만 불러오고 즐겨찾기를 앞에 둔다`() {
        repository.savedSort.value = ParentFolderSort.UPDATED_AT
        val bookmarked = music.copy(isBookmarked = true)
        repository.onGetParentFolders = { AppResult.Success(listOf(travel, bookmarked)) }

        rule.send(FileAction.OnScreenShown)

        assertEquals(listOf("getParentFoldersBySort:UPDATED_AT"), rule.callsOf("getParentFoldersBySort"))
        assertEquals(listOf(bookmarked, travel), personal.parentFolders)
        assertEquals(ParentFolderSort.UPDATED_AT, personal.parentFolderSort)
        assertEquals("링큐", rule.state.nickname)
    }

    @Test
    fun `상위 폴더를 불러오는 동안만 로딩을 표시한다`() {
        val response = CompletableDeferred<Unit>()
        repository.onGetParentFolders = { response.await(); AppResult.Success(listOf(travel)) }

        rule.send(FileAction.OnScreenShown)
        assertTrue(personal.isLoading)

        response.complete(Unit)
        assertFalse(personal.isLoading)
        assertEquals(listOf(travel), personal.parentFolders)
    }

    @Test
    fun `상위 폴더를 다시 불러오지 못하면 이전 목록을 두고 한 번 알린다`() {
        repository.onGetParentFolders = { AppResult.Success(listOf(travel)) }
        rule.send(FileAction.OnScreenShown)
        repository.onGetParentFolders = { offline }

        rule.send(FileAction.OnScreenShown)

        assertEquals(listOf(travel), personal.parentFolders)
        assertFalse(personal.isLoading)
        assertEquals(listOf(FileEvent.RequestFailed), rule.events)
    }

    @Test
    fun `색상을 불러오지 못해도 알리지 않는다`() {
        rule.categoryRepository.onGetCategoryColor = { offline }

        rule.send(FileAction.OnScreenShown)

        assertTrue(personal.categoryColorMap.isEmpty())
        assertTrue(rule.events.isEmpty())
    }

    @Test
    fun `닉네임은 다시 조회하지 않고 저장소가 알리는 값을 따른다`() {
        rule.userRepository.nickname.value = "새 닉네임"
        assertEquals("새 닉네임", rule.state.nickname)

        rule.userRepository.nickname.value = null
        assertNull(rule.state.nickname)
        assertEquals(0, rule.userRepository.userInfoRequestCount)
        assertEquals(0, rule.userRepository.nicknameRequestCount)
    }

    @Test
    fun `탭을 다시 누르면 불러온 데이터는 두고 상위 폴더 목록으로 돌아간다`() {
        repository.onGetParentFolders = { AppResult.Success(listOf(travel)) }
        rule.send(
            FileAction.OnScreenShown,
            FileAction.OnParentFolderClick(travel),
            FileAction.OnModeSelect(FolderMode.Delete),
            FileAction.OnBottomMenuExpandedChange(true),
            FileAction.OnTabReselect,
        )

        assertEquals(FileState().location, rule.state.location)
        assertEquals(FileState().overlay, rule.state.overlay)
        assertEquals(FolderMode.None, rule.state.mode)
        assertEquals(listOf(travel), personal.parentFolders)
    }

    @Test
    fun `정렬을 바꾸면 새 순서로 불러온 뒤 저장한다`() {
        rule.send(FileAction.OnScreenShown)
        repository.onGetParentFolders = { AppResult.Success(listOf(music, travel)) }

        rule.send(FileAction.OnParentFolderSortSelect(ParentFolderSort.UPDATED_AT))

        assertEquals(listOf(music, travel), personal.parentFolders)
        assertEquals(ParentFolderSort.UPDATED_AT, personal.parentFolderSort)
        assertEquals(ParentFolderSort.UPDATED_AT, repository.savedSort.value)
    }

    @Test
    fun `정렬한 목록을 불러오지 못하면 이전 정렬과 목록을 두고 저장하지 않는다`() {
        repository.onGetParentFolders = { AppResult.Success(listOf(travel)) }
        rule.send(FileAction.OnScreenShown)
        repository.onGetParentFolders = { offline }

        rule.send(FileAction.OnParentFolderSortSelect(ParentFolderSort.UPDATED_AT))

        assertEquals(listOf(travel), personal.parentFolders)
        assertEquals(ParentFolderSort.NAME, personal.parentFolderSort)
        assertTrue(rule.callsOf("setParentFolderSort").isEmpty())
        assertEquals(listOf(FileEvent.RequestFailed), rule.events)

        // 실패한 정렬을 다시 고르면 새로 요청함
        repository.onGetParentFolders = { AppResult.Success(listOf(music)) }
        rule.send(FileAction.OnParentFolderSortSelect(ParentFolderSort.UPDATED_AT))
        assertEquals(listOf(music), personal.parentFolders)
    }

    @Test
    fun `정렬을 연달아 바꾸면 늦게 도착한 앞의 응답을 버린다`() {
        repository.onGetParentFolders = { AppResult.Success(listOf(travel)) }
        rule.send(FileAction.OnScreenShown)
        val lateResponse = CompletableDeferred<Unit>()
        repository.onGetParentFolders = { lateResponse.await(); AppResult.Success(listOf(music)) }

        rule.send(
            FileAction.OnParentFolderSortSelect(ParentFolderSort.UPDATED_AT),
            FileAction.OnParentFolderSortSelect(ParentFolderSort.NAME),
        )
        lateResponse.complete(Unit)

        assertEquals(listOf(travel), personal.parentFolders)
        assertEquals(ParentFolderSort.NAME, personal.parentFolderSort)
        assertEquals(ParentFolderSort.NAME, repository.savedSort.value)
        assertFalse(personal.isLoading)
        assertTrue(rule.events.isEmpty())
    }

    @Test
    fun `즐겨찾기는 요청이 성공해야 순서를 바꾼다`() {
        repository.onGetParentFolders = { AppResult.Success(listOf(travel, music)) }
        rule.send(FileAction.OnScreenShown)

        repository.onUpdateBookmark = { _, _ -> offline }
        rule.send(FileAction.OnBookmarkClick(music))
        assertEquals(listOf(travel, music), personal.parentFolders)
        assertEquals(listOf(FileEvent.RequestFailed), rule.events)

        repository.onUpdateBookmark = { _, isBookmarked -> AppResult.Success(isBookmarked) }
        rule.send(FileAction.OnBookmarkClick(music))
        assertEquals(listOf(music.copy(isBookmarked = true), travel), personal.parentFolders)
    }

    // ===== 하위 폴더 조회 =====

    @Test
    fun `다른 상위 폴더를 열면 이전 목록을 비우고 첫 항목부터 불러온다`() {
        repository.onGetFolderContents = {
            AppResult.Success(
                FakeFolderContents(folders = listOf(jeju), links = listOf(link(1L)), nextCursor = "다음"),
            )
        }
        rule.send(FileAction.OnParentFolderClick(travel), FileAction.OnBack)
        val response = CompletableDeferred<Unit>()
        repository.onGetFolderContents = {
            response.await()
            AppResult.Success(FakeFolderContents(folders = listOf(jazz)))
        }

        rule.send(FileAction.OnParentFolderClick(music))
        assertEquals(FileNavigationState.PersonalBottom(music), rule.state.location)
        assertTrue(personal.subFolders.isEmpty())
        assertTrue(personal.notCategorizationLinks.isEmpty())
        assertTrue(personal.isLoading)

        response.complete(Unit)
        assertEquals(listOf(jazz), personal.subFolders)
        assertEquals(
            listOf("getLinksFolders:1,null", "getLinksFolders:2,null"),
            rule.callsOf("getLinksFolders"),
        )
    }

    @Test
    fun `앞서 연 폴더의 늦은 응답은 나중에 연 폴더에 나타나지 않는다`() {
        val travelResponse = CompletableDeferred<Unit>()
        repository.onGetFolderContents = { folderId ->
            if (folderId == travel.folderId) {
                travelResponse.await()
                AppResult.Success(FakeFolderContents(folders = listOf(jeju)))
            } else {
                AppResult.Success(FakeFolderContents(folders = listOf(jazz)))
            }
        }

        rule.send(
            FileAction.OnParentFolderClick(travel),
            FileAction.OnBack,
            FileAction.OnParentFolderClick(music),
        )
        travelResponse.complete(Unit)

        assertEquals(listOf(jazz), personal.subFolders)
        assertFalse(personal.isLoading)
        assertTrue(rule.events.isEmpty())
    }

    @Test
    fun `하위 폴더를 불러오지 못하면 알리고 이전 폴더의 내용을 보여 주지 않는다`() {
        openTravel()
        rule.send(FileAction.OnBack)
        repository.onGetFolderContents = { offline }

        rule.send(FileAction.OnParentFolderClick(music))

        assertTrue(personal.subFolders.isEmpty())
        assertEquals(listOf(FileEvent.RequestFailed), rule.events)
    }

    @Test
    fun `같은 상위 폴더를 다시 열면 불러오는 동안 이전 목록을 유지한다`() {
        openTravel()
        rule.send(FileAction.OnBack)
        repository.onGetFolderContents = { CompletableDeferred<Nothing>().await() }

        rule.send(FileAction.OnParentFolderClick(travel))

        assertEquals(listOf(jeju, busan), personal.subFolders)
    }

    // ===== 하위 폴더 추가와 수정 =====

    @Test
    fun `하위 폴더를 추가하면 앞뒤 공백을 빼고 목록에 더한다`() {
        openTravel()

        rule.send(FileAction.OnNewFolderConfirm(" 강릉 "))

        assertEquals(listOf("createSubfolder:1,강릉"), rule.callsOf("createSubfolder"))
        assertEquals(
            folder(id = FakeFolderRepository.NEW_FOLDER_ID, name = "강릉", parentId = 1L),
            personal.subFolders.last(),
        )
    }

    @Test
    fun `추가하는 사이 다른 상위 폴더를 열면 그 목록에 넣지 않는다`() {
        openTravel()
        val response = CompletableDeferred<Unit>()
        val createSubfolder = repository.onCreateSubfolder
        repository.onCreateSubfolder = { parentId, name ->
            response.await()
            createSubfolder(parentId, name)
        }
        rule.send(FileAction.OnNewFolderConfirm("강릉"), FileAction.OnBack)
        repository.onGetFolderContents = { AppResult.Success(FakeFolderContents(folders = listOf(jazz))) }

        rule.send(FileAction.OnParentFolderClick(music))
        response.complete(Unit)

        assertEquals(listOf(jazz), personal.subFolders)
    }

    @Test
    fun `목록에 있는 이름은 대소문자가 달라도 요청하지 않고 중복을 안내한다`() {
        openTravel()

        rule.send(FileAction.OnNewFolderConfirm("JEJU"))
        assertTrue(rule.state.overlay.isSameNameNoticeVisible)

        rule.send(FileAction.OnSameNameNoticeDismiss)
        assertFalse(rule.state.overlay.isSameNameNoticeVisible)

        rule.send(FileAction.OnSubFolderEditClick(busan), FileAction.OnFolderNameConfirm("jeju"))
        assertTrue(rule.state.overlay.isSameNameNoticeVisible)

        assertTrue(rule.callsOf("createSubfolder").isEmpty())
        assertTrue(rule.callsOf("updateSubfolder").isEmpty())
    }

    @Test
    fun `추가할 때 서버가 중복을 알리면 토스트 없이 안내창을 연다`() {
        openTravel()
        repository.onCreateSubfolder = { _, _ -> AppResult.Failure(FolderNameError.Duplicated) }

        rule.send(FileAction.OnNewFolderConfirm("강릉"))

        assertTrue(rule.state.overlay.isSameNameNoticeVisible)
        assertEquals(listOf(jeju, busan), personal.subFolders)
        assertTrue(rule.events.isEmpty())
    }

    @Test
    fun `이름을 바꿀 때 서버가 중복을 알리면 토스트 없이 안내창을 열고 모드를 끝낸다`() {
        openTravel()
        repository.onUpdateSubfolder = { _, _ -> AppResult.Failure(FolderNameError.Duplicated) }

        rule.send(
            FileAction.OnModeSelect(FolderMode.Edit),
            FileAction.OnSubFolderEditClick(busan),
            FileAction.OnFolderNameConfirm("강릉"),
        )

        assertTrue(rule.state.overlay.isSameNameNoticeVisible)
        assertEquals(FolderMode.None, rule.state.mode)
        assertEquals(listOf(jeju, busan), personal.subFolders)
        assertTrue(rule.events.isEmpty())
    }

    @Test
    fun `이름을 바꾸면 목록에 반영하고 수정 모드를 끝낸다`() {
        openTravel()

        rule.send(
            FileAction.OnModeSelect(FolderMode.Edit),
            FileAction.OnSubFolderEditClick(busan),
            FileAction.OnFolderNameConfirm("강릉"),
        )

        assertEquals(listOf(jeju, busan.copy(folderName = "강릉")), personal.subFolders)
        assertEquals(FolderMode.None, rule.state.mode)
        assertFalse(rule.state.overlay.isSameNameNoticeVisible)
    }

    @Test
    fun `자기 이름의 대소문자만 바꾸는 것은 중복이 아니다`() {
        openTravel()

        rule.send(FileAction.OnSubFolderEditClick(jeju), FileAction.OnFolderNameConfirm("JEJU"))

        assertEquals("JEJU", personal.subFolders.first().folderName)
        assertFalse(rule.state.overlay.isSameNameNoticeVisible)
    }

    // ===== 요청 후 모드 종료 =====

    @Test
    fun `폴더를 삭제하면 목록에서 빼고 삭제 모드를 끝낸다`() {
        openTravel()

        rule.send(FileAction.OnModeSelect(FolderMode.Delete), FileAction.OnFolderDelete(jeju))

        assertEquals(listOf(busan), personal.subFolders)
        assertEquals(FolderMode.None, rule.state.mode)
    }

    @Test
    fun `폴더를 삭제하지 못하면 목록에 두고 모드를 끝내며 알린다`() {
        openTravel()
        repository.onDeleteSubfolder = { offline }

        rule.send(FileAction.OnModeSelect(FolderMode.Delete), FileAction.OnFolderDelete(jeju))

        assertEquals(listOf(jeju, busan), personal.subFolders)
        assertEquals(FolderMode.None, rule.state.mode)
        assertEquals(listOf(FileEvent.RequestFailed), rule.events)
    }

    @Test
    fun `비공개 전환은 공유 중인 폴더만 요청하고 모드를 끝낸다`() {
        val shared = jeju.copy(isSharing = "share")
        repository.onGetFolderContents = { AppResult.Success(FakeFolderContents(folders = listOf(shared, busan))) }
        rule.send(FileAction.OnParentFolderClick(travel))

        rule.send(FileAction.OnModeSelect(FolderMode.Edit), FileAction.OnFolderToPrivate(busan))
        assertEquals(FolderMode.None, rule.state.mode)
        rule.send(FileAction.OnModeSelect(FolderMode.Edit), FileAction.OnFolderToPrivate(shared))
        assertEquals(FolderMode.None, rule.state.mode)

        assertEquals(
            listOf("setFolderPrivatePermission:11"),
            rule.callsOf("setFolderPrivatePermission"),
        )
        assertEquals("private", personal.subFolders.first().isSharing)
    }

    @Test
    fun `색상을 바꾸면 고른 폴더의 색상만 바꾸고 수정 모드를 끝낸다`() {
        loadColors()
        val previousColors = personal.categoryColorMap

        rule.send(
            FileAction.OnModeSelect(FolderMode.Edit),
            FileAction.OnCategoryEditClick(music),
            FileAction.OnCategoryColorConfirm(3L, NEW_COLOR),
        )

        assertEquals("updateCategoryColor:2,3", rule.categoryRepository.calls.last())
        assertEquals(previousColors + ("음악" to NEW_COLOR), personal.categoryColorMap)
        assertEquals(FolderMode.None, rule.state.mode)
        assertTrue(rule.events.isEmpty())
    }

    @Test
    fun `색상을 바꾸지 못하면 이전 색상을 두고 수정 모드를 끝내며 알린다`() {
        loadColors()
        val previousColors = personal.categoryColorMap
        rule.categoryRepository.onUpdateCategoryColor = { _, _ -> offline }

        rule.send(
            FileAction.OnModeSelect(FolderMode.Edit),
            FileAction.OnCategoryEditClick(travel),
            FileAction.OnCategoryColorConfirm(3L, NEW_COLOR),
        )

        assertEquals(previousColors, personal.categoryColorMap)
        assertEquals(FolderMode.None, rule.state.mode)
        assertEquals(listOf(FileEvent.RequestFailed), rule.events)
    }

    // ===== 링크 =====

    @Test
    fun `링크 일부를 분류하지 못하면 나머지는 옮기고 한 번만 알린다`() {
        openJeju(listOf(link(1L), link(2L), link(3L), link(4L)))
        val generation = personal.linksRequest!!.generation
        val updateLinkFolder = repository.onUpdateLinkFolder
        repository.onUpdateLinkFolder = { link, folderId ->
            if (link.userLinkuId in setOf(1L, 3L)) offline else updateLinkFolder(link, folderId)
        }

        rule.send(FileAction.OnLinksCategorizeConfirm(personal.notCategorizationLinks))

        assertEquals(listOf(1L, 3L), personal.notCategorizationLinks.map { it.userLinkuId })
        assertEquals(listOf(2L, 4L), personal.categorizedLinks[11L]?.map { it.userLinkuId })
        assertEquals(listOf(FileEvent.RequestFailed), rule.events)
        assertFalse(personal.isLoading)

        // 목록은 모두 처리한 뒤 한 번만 새로고침
        assertEquals(generation + 1L, personal.linksRequest?.generation)
    }

    @Test
    fun `분류하는 사이 폴더를 떠나도 남은 링크를 처음 폴더에 끝까지 분류한다`() {
        openJeju(listOf(link(1L), link(2L)))
        val firstResponse = CompletableDeferred<Unit>()
        repository.onUpdateLinkFolder = { link, folderId ->
            if (link.userLinkuId == 1L) firstResponse.await()
            AppResult.Success(link.copy(parentFolderId = folderId))
        }

        rule.send(
            FileAction.OnLinksCategorizeConfirm(personal.notCategorizationLinks),
            FileAction.OnTabReselect,
        )
        firstResponse.complete(Unit)

        assertEquals(
            listOf("updateLinkFolder:1,11", "updateLinkFolder:2,11"),
            rule.callsOf("updateLinkFolder"),
        )
        assertTrue(personal.notCategorizationLinks.isEmpty())
    }

    @Test
    fun `서버 목록에 도착한 링크는 방금 분류한 링크에서 뺀다`() {
        openJeju(listOf(link(1L), link(2L)))
        rule.send(FileAction.OnLinksCategorizeConfirm(personal.notCategorizationLinks))

        rule.send(FileAction.OnLinksLoaded(folderId = 11L, loadedLinkIds = setOf(1L)))
        assertEquals(listOf(2L), personal.categorizedLinks[11L]?.map { it.userLinkuId })

        rule.send(FileAction.OnLinksLoaded(folderId = 11L, loadedLinkIds = setOf(1L, 2L)))
        assertTrue(personal.categorizedLinks.isEmpty())
    }

    @Test
    fun `링크를 삭제하면 다시 보이지 않게 기억하고 목록을 새로고침한다`() {
        openJeju()
        val generation = personal.linksRequest!!.generation

        rule.send(FileAction.OnLinkDelete(5L))

        assertEquals(setOf(5L), personal.deletedLinkIds)
        assertEquals(generation + 1L, personal.linksRequest?.generation)
        assertTrue(rule.events.isEmpty())
    }

    @Test
    fun `링크를 삭제하지 못하면 목록에 두고 한 번 알린다`() {
        openJeju(listOf(link(1L)))
        rule.linkuRepository.onDeleteLink = { offline }

        rule.send(FileAction.OnLinkDelete(5L))
        assertTrue(personal.deletedLinkIds.isEmpty())
        assertEquals(listOf(FileEvent.RequestFailed), rule.events)

        rule.send(FileAction.OnNotCategorizationLinkDelete(1L))
        assertEquals(listOf(link(1L)), personal.notCategorizationLinks)
        assertEquals(2, rule.events.size)
    }

    // ===== 다른 화면에서 바꾼 링크 =====

    @Test
    fun `다른 화면에서 링크를 삭제하면 모든 목록에서 뺀다`() {
        openJeju(listOf(link(1L), link(2L), link(3L)))
        rule.send(FileAction.OnLinksCategorizeConfirm(listOf(link(1L), link(2L))))

        notifyChange(LinkChange.Deleted(1L))
        notifyChange(LinkChange.Deleted(3L))

        assertEquals(setOf(1L, 3L), personal.deletedLinkIds)
        assertEquals(listOf(2L), personal.categorizedLinks[11L]?.map { it.userLinkuId })
        assertTrue(personal.notCategorizationLinks.isEmpty())
        assertTrue(rule.events.isEmpty())
    }

    @Test
    fun `삭제하기 전에 시작한 조회가 늦게 끝나도 삭제한 링크를 되살리지 않는다`() {
        val response = CompletableDeferred<Unit>()
        repository.onGetFolderContents = {
            response.await()
            AppResult.Success(FakeFolderContents(folders = listOf(jeju), links = listOf(link(1L), link(2L))))
        }
        rule.send(FileAction.OnParentFolderClick(travel))

        notifyChange(LinkChange.Deleted(1L))
        response.complete(Unit)

        assertEquals(listOf(link(2L)), personal.notCategorizationLinks)
    }

    @Test
    fun `링크 목록을 보다가 다른 화면에서 링크를 수정하면 보고 있던 목록을 다시 불러온다`() {
        openJeju(listOf(link(1L)))
        val generation = personal.linksRequest!!.generation
        val edited = link(1L).copy(title = "바꾼 제목")
        repository.onGetFolderContents = {
            AppResult.Success(FakeFolderContents(folders = listOf(jeju), links = listOf(edited)))
        }

        notifyChange(LinkChange.Updated(1L))

        assertEquals(listOf(edited), personal.notCategorizationLinks)
        assertEquals(generation + 1L, personal.linksRequest?.generation)
        assertTrue(rule.state.location is FileNavigationState.PersonalLinks)
    }

    @Test
    fun `링크를 보여 주지 않는 위치에서는 링크를 수정해도 다시 불러오지 않는다`() {
        rule.send(FileAction.OnScreenShown)
        repository.calls.clear()

        notifyChange(LinkChange.Updated(1L))

        assertTrue(repository.calls.isEmpty())
    }

    /** 여행 폴더와 음악 폴더의 색상을 불러옵니다. */
    private fun loadColors() {
        rule.categoryRepository.onGetCategoryColor = {
            AppResult.Success(listOf(categoryColor(1L, "여행"), categoryColor(2L, "음악")))
        }
        rule.send(FileAction.OnScreenShown)
        assertEquals(setOf("여행", "음악"), personal.categoryColorMap.keys)
    }

    private fun categoryColor(categoryId: Long, categoryName: String) = CategoryColorList(
        categoryId = categoryId,
        categoryName = categoryName,
        colorName = "빨강",
        colorCode1 = "#FFEEEE",
        colorCode2 = "#FFC2C2",
        colorCode3 = "#FFA0A0",
        colorCode4 = "#FF5353",
    )

    /** 다른 화면에서 링크를 바꿨을 때처럼 저장소의 알림을 보냅니다. */
    private fun notifyChange(change: LinkChange) {
        assertTrue(rule.linkuRepository.linkChanges.tryEmit(change))
    }

    /** 하위 폴더 두 개가 있는 여행 폴더를 엽니다. */
    private fun openTravel() {
        repository.onGetFolderContents = { AppResult.Success(FakeFolderContents(folders = listOf(jeju, busan))) }
        rule.send(FileAction.OnParentFolderClick(travel))
    }

    /** 여행 폴더의 하위 폴더 하나를 엽니다. */
    private fun openJeju(notCategorizationLinks: List<LinkItemInfo> = emptyList()) {
        repository.onGetFolderContents = {
            AppResult.Success(FakeFolderContents(folders = listOf(jeju), links = notCategorizationLinks))
        }
        rule.send(
            FileAction.OnParentFolderClick(travel),
            FileAction.OnSubFolderClick(jeju),
            FileAction.OnLocationShown,
        )
    }

    private companion object {
        /** 색상 선택기의 세 번째 색상입니다. [categoryColor]의 색상과 다릅니다. */
        val NEW_COLOR = CategoryColorStyle.categoryStyleList[2]
    }
}
