package com.linku.file.presentation.viewmodel

import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
import com.linku.file.domain.model.ParentFolderSort
import com.linku.file.domain.repository.FakeFolderRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 정렬 기준을 고른 순서대로 저장하고 읽는 [ParentFolderSortSaver]의 규칙을 확인합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class ParentFolderSortSaverTest {
    private val repository = FakeFolderRepository()
    private val scope = TestScope(UnconfinedTestDispatcher())
    private val saver = ParentFolderSortSaver(repository, scope)

    @Test
    fun `연달아 저장하면 앞선 저장이 끝난 뒤 이어서 저장한다`() {
        val firstSave = CompletableDeferred<EmptyResult<DataError.Local>>()
        repository.onSetParentFolderSort = { sort ->
            if (sort == ParentFolderSort.UPDATED_AT) firstSave.await() else AppResult.Success(Unit)
        }

        saver.save(ParentFolderSort.UPDATED_AT)
        saver.save(ParentFolderSort.NAME)
        assertEquals(listOf("setParentFolderSort:UPDATED_AT"), repository.calls)

        firstSave.complete(AppResult.Success(Unit))
        assertEquals(
            listOf("setParentFolderSort:UPDATED_AT", "setParentFolderSort:NAME"),
            repository.calls,
        )
        assertEquals(ParentFolderSort.NAME, repository.savedSort.value)
    }

    @Test
    fun `저장하는 중에 읽으면 저장이 끝난 값을 돌려준다`() {
        val save = CompletableDeferred<EmptyResult<DataError.Local>>()
        repository.onSetParentFolderSort = { save.await() }
        saver.save(ParentFolderSort.UPDATED_AT)

        val read = scope.async { saver.read() }
        assertFalse(read.isCompleted)

        save.complete(AppResult.Success(Unit))
        assertEquals(ParentFolderSort.UPDATED_AT, read.getCompleted())
    }

    @Test
    fun `저장에 실패한 정렬만 다시 저장해야 한다고 알린다`() {
        val save = CompletableDeferred<EmptyResult<DataError.Local>>()
        repository.onSetParentFolderSort = { save.await() }

        saver.save(ParentFolderSort.UPDATED_AT)
        assertFalse(saver.needsSave(ParentFolderSort.UPDATED_AT))

        save.complete(AppResult.Failure(DataError.Local.UNKNOWN))
        assertTrue(saver.needsSave(ParentFolderSort.UPDATED_AT))

        repository.onSetParentFolderSort = { AppResult.Success(Unit) }
        saver.save(ParentFolderSort.UPDATED_AT)
        assertFalse(saver.needsSave(ParentFolderSort.UPDATED_AT))
    }

    @Test
    fun `앞선 저장이 실패해도 다음 저장을 실행한다`() {
        val firstSave = CompletableDeferred<EmptyResult<DataError.Local>>()
        repository.onSetParentFolderSort = { sort ->
            if (sort == ParentFolderSort.UPDATED_AT) firstSave.await() else AppResult.Success(Unit)
        }
        saver.save(ParentFolderSort.UPDATED_AT)
        saver.save(ParentFolderSort.NAME)

        firstSave.complete(AppResult.Failure(DataError.Local.UNKNOWN))

        assertEquals(ParentFolderSort.NAME, repository.savedSort.value)
        assertFalse(saver.needsSave(ParentFolderSort.NAME))
    }
}
