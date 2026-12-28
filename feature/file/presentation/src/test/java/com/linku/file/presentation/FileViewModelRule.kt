package com.linku.file.presentation

import androidx.lifecycle.viewModelScope
import com.linku.core.domain.analytics.AnalyticsEvent
import com.linku.core.domain.analytics.RecordingAnalyticsLogger
import com.linku.core.domain.model.link.LinkItemInfo
import com.linku.core.domain.repository.FakeCategoryRepository
import com.linku.core.domain.repository.FakeLinkuRepository
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.usecase.FakeUserRepository
import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.file.domain.repository.FakeFolderRepository
import com.linku.file.domain.usecase.GetFolderLinksUseCase
import com.linku.file.presentation.viewmodel.state.FileAction
import com.linku.file.presentation.viewmodel.state.FileEvent
import com.linku.file.presentation.viewmodel.state.FileState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * 가짜 저장소로 만든 [FileViewModel]을 테스트마다 새로 준비합니다.
 *
 * 메인 디스패처가 코루틴을 바로 실행하므로, 응답을 미루지 않는 한 액션을 보낸 직후의 상태를 확인할 수 있습니다.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class FileViewModelRule : TestWatcher() {
    val folderRepository = FakeFolderRepository()
    val categoryRepository = FakeCategoryRepository()

    /** 링크를 삭제하고, 다른 화면에서 삭제하거나 수정한 것처럼 알림을 보낼 때 사용 */
    val linkuRepository = FakeLinkuRepository()
    val userRepository = FakeUserRepository().apply { nickname.value = "링큐" }

    /** 화면이 받은 이벤트 */
    val events = mutableListOf<FileEvent>()

    /** 기록된 분석 이벤트 */
    val analyticsEvents: List<AnalyticsEvent> get() = analyticsLogger.events

    lateinit var viewModel: FileViewModel
        private set

    private val analyticsLogger = RecordingAnalyticsLogger()
    private lateinit var eventScope: CoroutineScope

    /** ViewModel이 사라져도 계속되는 앱 전역 스코프 */
    private lateinit var applicationScope: CoroutineScope

    val state: FileState get() = viewModel.state.value

    override fun starting(description: Description) {
        val dispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(dispatcher)
        applicationScope = CoroutineScope(SupervisorJob() + dispatcher)

        viewModel = FileViewModel(
            categoryRepository = categoryRepository,
            folderRepository = folderRepository,
            linkuRepository = linkuRepository,
            userRepository = userRepository,
            getFolderLinksUseCase = GetFolderLinksUseCase(folderRepository),
            analyticsLogger = analyticsLogger,
            applicationScope = applicationScope,
        )

        eventScope = CoroutineScope(dispatcher)
        eventScope.launch { viewModel.events.collect { events += it } }
    }

    override fun finished(description: Description) {
        eventScope.cancel()
        applicationScope.cancel()
        Dispatchers.resetMain()
    }

    /** 세션이 끝나 화면이 백스택에서 사라질 때처럼 ViewModel의 스코프를 취소합니다. */
    fun clearViewModel() = viewModel.viewModelScope.cancel()

    /** 액션을 차례로 보냅니다. */
    fun send(vararg actions: FileAction) = actions.forEach(viewModel::onAction)

    /** 지금까지 기록한 폴더 저장소 호출 가운데 [name]으로 시작하는 것만 반환합니다. */
    fun callsOf(name: String): List<String> =
        folderRepository.calls.filter { it.substringBefore(':') == name }
}

/** 네트워크에 연결되지 않아 실패한 요청의 결과입니다. */
internal val offline = AppResult.Failure(DataError.Network.NO_INTERNET)

/** 테스트에 사용할 폴더를 만듭니다. */
internal fun folder(
    id: Long,
    name: String = "폴더 $id",
    parentId: Long = 0L,
    isBookmarked: Boolean = false,
    isSharing: String? = null,
    children: List<FolderSimpleInfo> = emptyList(),
) = FolderSimpleInfo(
    folderId = id,
    folderName = name,
    parentFolderId = parentId,
    isBookmarked = isBookmarked,
    isSharing = isSharing,
    children = children,
)

/** 테스트에 사용할 링크를 만듭니다. */
internal fun link(id: Long) = LinkItemInfo(
    userLinkuId = id,
    parentFolderId = 0L,
    title = "링크 $id",
    url = "https://example.com/$id",
    linkuImageUrl = null,
    createdAt = null,
)
