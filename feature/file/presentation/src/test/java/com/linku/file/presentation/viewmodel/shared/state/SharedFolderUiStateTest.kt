package com.linku.file.presentation.viewmodel.shared.state

import com.linku.file.domain.model.FolderSimpleInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SharedFolderUiStateTest {

    @Test
    fun `조회된 폴더 목록은 Empty와 구분되는 Content 상태로 유지된다`() {
        val folder = FolderSimpleInfo(
            folderId = 7L,
            folderName = "여행",
            parentFolderId = 0L,
            isBookmarked = false,
        )
        val successfulResult: SharedFolderListState =
            SharedFolderLoadState.Content(listOf(folder))

        assertEquals(
            SharedFolderLoadState.Content<List<FolderSimpleInfo>>(listOf(folder)),
            successfulResult,
        )
        assertNotEquals(SharedFolderLoadState.Empty, successfulResult)
    }
}
