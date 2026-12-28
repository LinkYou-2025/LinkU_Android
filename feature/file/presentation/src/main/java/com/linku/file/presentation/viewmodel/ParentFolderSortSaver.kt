package com.linku.file.presentation.viewmodel

import com.linku.file.domain.model.ParentFolderSort
import com.linku.file.domain.repository.FolderRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * 상위 폴더의 정렬 기준을 고른 순서대로 기기에 저장하고 읽습니다.
 *
 * 앞선 저장이 끝난 뒤 다음 저장과 읽기를 실행해, 마지막에 고른 정렬이 저장되고 저장 중인 정렬이
 * 옛 값으로 읽히지 않게 합니다. 메인 스레드에서만 사용합니다.
 *
 * @param folderRepository 정렬 기준을 저장하고 읽는 저장소
 * @param scope 저장을 끝까지 실행할 스코프. 화면이 사라지거나 로그아웃해도 저장은 취소되지 않아야 하므로
 * 화면의 스코프를 넘기지 않음
 */
internal class ParentFolderSortSaver(
    private val folderRepository: FolderRepository,
    private val scope: CoroutineScope,
) {
    /** 마지막으로 시작한 저장. 다음 저장과 읽기가 이 작업을 기다림 */
    private var saveJob: Job? = null

    /** 기기에 마지막으로 저장된 정렬 */
    private var savedSort = ParentFolderSort.NAME

    /** 진행 중인 저장이 끝난 뒤 저장된 정렬을 읽습니다. */
    suspend fun read(): ParentFolderSort {
        saveJob?.join()
        return folderRepository.parentFolderSort.first().also { savedSort = it }
    }

    /**
     * 앞선 저장이 끝난 뒤 이어서 저장합니다. 실패하면 다음에 [needsSave]로 다시 저장할 수 있습니다.
     *
     * @param sort 화면에 적용한 정렬 기준
     */
    fun save(sort: ParentFolderSort) {
        val previousSave = saveJob
        saveJob = scope.launch {
            previousSave?.join()

            try {
                folderRepository.setParentFolderSort(sort)
                savedSort = sort
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.tag("ParentFolderSortSaver").e(e, "정렬 저장 실패")
            }
        }
    }

    /**
     * 저장하지 못한 정렬인지 확인합니다.
     *
     * @param sort 확인할 정렬 기준
     * @return 기기에 저장된 값과 다르고 진행 중인 저장도 없으면 `true`
     */
    fun needsSave(sort: ParentFolderSort): Boolean =
        sort != savedSort && saveJob?.isActive != true
}
