package com.linku.file.presentation

import com.linku.core.domain.result.AppResult
import com.linku.file.domain.model.ParentFolderSort
import com.linku.file.domain.repository.FakeFolderContents
import com.linku.file.presentation.viewmodel.state.FileAction
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** 로그아웃해 파일 화면이 백스택에서 사라져도 이미 시작한 저장을 끝까지 마치는지 확인합니다. */
class FileViewModelLogoutTest {

    @get:Rule
    internal val rule = FileViewModelRule()

    private val repository get() = rule.folderRepository

    @Test
    fun `저장 중인 정렬은 로그아웃해도 끝까지 저장한다`() {
        val saveResponse = CompletableDeferred<Unit>()
        repository.onSetParentFolderSort = { AppResult.Success(saveResponse.await()) }
        rule.send(
            FileAction.OnScreenShown,
            FileAction.OnParentFolderSortSelect(ParentFolderSort.UPDATED_AT),
        )

        rule.clearViewModel()
        saveResponse.complete(Unit)

        assertEquals(ParentFolderSort.UPDATED_AT, repository.savedSort.value)
    }

    @Test
    fun `분류 중인 링크는 화면이 사라져도 끝까지 분류한다`() {
        val travel = folder(id = 1L, name = "여행")
        val jeju = folder(id = 11L, name = "제주도", parentId = 1L)
        val links = listOf(link(1L), link(2L))
        val firstResponse = CompletableDeferred<Unit>()
        repository.onGetFolderContents = { AppResult.Success(FakeFolderContents(folders = listOf(jeju), links = links)) }
        repository.onUpdateLinkFolder = { link, _ -> firstResponse.await(); AppResult.Success(link) }
        rule.send(
            FileAction.OnParentFolderClick(travel),
            FileAction.OnSubFolderClick(jeju),
            FileAction.OnLinksCategorizeConfirm(links),
        )

        rule.clearViewModel()
        firstResponse.complete(Unit)

        assertEquals(
            listOf("updateLinkFolder:1,11", "updateLinkFolder:2,11"),
            rule.callsOf("updateLinkFolder"),
        )
    }
}
