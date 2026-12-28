package com.linku.home.presentation

import androidx.paging.AsyncPagingDataDiffer
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListUpdateCallback
import com.linku.core.domain.analytics.AnalyticsEvent
import com.linku.core.domain.analytics.RecordingAnalyticsLogger
import com.linku.core.domain.model.link.LinkChange
import com.linku.core.domain.model.link.LinkSimpleInfo
import com.linku.core.domain.model.link.RecommendationPage
import com.linku.core.domain.model.user.UserInfo
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.repository.FakeAlarmRepository
import com.linku.core.domain.repository.FakeLinkuRepository
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.testing.MainDispatcherRule
import com.linku.core.domain.testing.collectValues
import com.linku.core.domain.testing.unsupported
import com.linku.core.domain.usecase.FakeUserRepository
import com.linku.home.presentation.model.ClipboardLinkCandidate
import com.linku.home.presentation.model.RecentLinksLoadStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** [HomeViewModel]의 최근 링크와 추천 링크, 클립보드 안내가 입력과 링크 변경에 맞게 바뀌는지 확인합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    /** 사용자가 저장한 링크 수 */
    private var myLinkCount = 10L
    private val linkuRepository = FakeLinkuRepository().apply { onGetRecentLinks = { AppResult.Success(emptyList()) } }
    private val userRepository = FakeUserRepository(onGetUserInfo = { AppResult.Success(userInfo(myLinkCount)) })
    private val authPreference = ClipboardAuthPreference()
    private val alarmRepository = FakeAlarmRepository()
    private val analyticsLogger = RecordingAnalyticsLogger()

    private fun TestScope.createViewModel() = HomeViewModel(
        linkuRepository = linkuRepository,
        userRepository = userRepository,
        authPreference = authPreference,
        alarmRepository = alarmRepository,
        analyticsLogger = analyticsLogger,
    ).also { runCurrent() }

    /** 최근 링크를 불러온 홈을 준비합니다. */
    private fun TestScope.createLoadedViewModel(vararg links: LinkSimpleInfo): HomeViewModel {
        linkuRepository.onGetRecentLinks = { AppResult.Success(links.toList()) }
        return createViewModel().also { viewModel ->
            viewModel.onAction(HomeAction.OnResume)
            runCurrent()
        }
    }

    // ===== 최근 링크 =====

    @Test
    fun `화면이 보이면 최근 링크와 사용자 정보를 불러온다`() = runTest {
        val response = CompletableDeferred<Unit>()
        linkuRepository.onGetRecentLinks = { response.await(); AppResult.Success(listOf(link(1L))) }
        val viewModel = createViewModel()

        viewModel.onAction(HomeAction.OnResume)
        runCurrent()
        assertTrue(viewModel.state.value.recentLinks.isInitialLoading)
        assertEquals(JOB_ID, viewModel.state.value.jobId)

        response.complete(Unit)
        runCurrent()
        assertEquals(listOf(link(1L)), viewModel.state.value.recentLinks.links)
        assertEquals(RecentLinksLoadStatus.Success, viewModel.state.value.recentLinks.loadStatus)
    }

    @Test
    fun `최근 링크가 없으면 로딩이나 오류가 아닌 빈 목록으로 보인다`() = runTest {
        val recentLinks = createLoadedViewModel().state.value.recentLinks

        assertTrue(recentLinks.links.isEmpty())
        assertEquals(RecentLinksLoadStatus.Success, recentLinks.loadStatus)
    }

    @Test
    fun `처음 불러오지 못하면 오류로 보이고 다시 시도하면 불러온다`() = runTest {
        linkuRepository.onGetRecentLinks = { offline }
        val viewModel = createViewModel()
        viewModel.onAction(HomeAction.OnResume)
        runCurrent()
        assertTrue(viewModel.state.value.recentLinks.isInitialError)

        linkuRepository.onGetRecentLinks = { AppResult.Success(listOf(link(1L))) }
        viewModel.onAction(HomeAction.OnRecentLinksRetry)
        runCurrent()
        assertEquals(listOf(link(1L)), viewModel.state.value.recentLinks.links)
    }

    @Test
    fun `다시 불러오지 못해도 보이던 링크를 유지한다`() = runTest {
        val viewModel = createLoadedViewModel(link(1L))
        linkuRepository.onGetRecentLinks = { offline }

        viewModel.onAction(HomeAction.OnResume)
        runCurrent()

        assertEquals(listOf(link(1L)), viewModel.state.value.recentLinks.links)
        assertFalse(viewModel.state.value.recentLinks.isInitialError)
    }

    // ===== 다른 화면에서 바꾼 링크 =====

    @Test
    fun `링크가 삭제되면 응답을 기다리지 않고 목록에서 빼고 저장한 링크 수를 다시 조회한다`() = runTest {
        val viewModel = createLoadedViewModel(link(1L), link(2L))
        linkuRepository.onGetRecentLinks = { awaitCancellation() }
        myLinkCount = 2L

        linkuRepository.linkChanges.emit(LinkChange.Deleted(1L))
        runCurrent()

        assertEquals(listOf(link(2L)), viewModel.state.value.recentLinks.links)
        assertEquals(2, linkuRepository.recentLinksRequestCount)
        assertTrue(viewModel.state.value.needMoreForRecommendation)
    }

    @Test
    fun `삭제하기 전에 시작한 조회가 늦게 끝나도 삭제한 링크를 되살리지 않는다`() = runTest {
        val oldResponse = CompletableDeferred<Unit>()
        linkuRepository.onGetRecentLinks = {
            // 취소를 받지 못하고 뒤늦게 끝나는 응답
            withContext(NonCancellable) { oldResponse.await() }
            AppResult.Success(listOf(link(1L), link(2L)))
        }
        val viewModel = createViewModel()
        viewModel.onAction(HomeAction.OnResume)
        runCurrent()

        // 서버가 삭제하기 전의 목록을 돌려주는 경우도 함께 확인
        linkuRepository.onGetRecentLinks = { AppResult.Success(listOf(link(1L), link(2L))) }
        linkuRepository.linkChanges.emit(LinkChange.Deleted(1L))
        runCurrent()
        assertEquals(listOf(link(2L)), viewModel.state.value.recentLinks.links)

        oldResponse.complete(Unit)
        runCurrent()
        assertEquals(listOf(link(2L)), viewModel.state.value.recentLinks.links)
        assertEquals(RecentLinksLoadStatus.Success, viewModel.state.value.recentLinks.loadStatus)
    }

    @Test
    fun `링크가 수정되면 최근 링크를 다시 불러온다`() = runTest {
        val viewModel = createLoadedViewModel(link(1L))
        val edited = link(1L).copy(title = "바꾼 제목")
        linkuRepository.onGetRecentLinks = { AppResult.Success(listOf(edited)) }

        linkuRepository.linkChanges.emit(LinkChange.Updated(1L))
        runCurrent()

        assertEquals(listOf(edited), viewModel.state.value.recentLinks.links)
    }

    // ===== 홈에서 삭제 =====

    @Test
    fun `링크를 삭제하는 동안 다른 삭제를 받지 않고 끝나면 목록에서 빼고 알린다`() = runTest {
        val viewModel = createLoadedViewModel(link(1L), link(2L))
        val events = collectValues(viewModel.events)
        val response = CompletableDeferred<Unit>()
        linkuRepository.onDeleteLink = { response.await(); AppResult.Success(Unit) }

        viewModel.onAction(HomeAction.OnLinkDelete(1L))
        viewModel.onAction(HomeAction.OnLinkDelete(2L))
        runCurrent()
        assertEquals(1L, viewModel.state.value.deletingLinkId)
        assertEquals(listOf(1L), linkuRepository.deleteRequests)

        response.complete(Unit)
        runCurrent()
        assertNull(viewModel.state.value.deletingLinkId)
        assertEquals(listOf(link(2L)), viewModel.state.value.recentLinks.links)
        assertEquals(listOf<HomeEvent>(HomeEvent.LinkDeleted), events)
    }

    @Test
    fun `링크를 삭제하지 못하면 목록에 두고 알린다`() = runTest {
        val viewModel = createLoadedViewModel(link(1L))
        val events = collectValues(viewModel.events)
        linkuRepository.onDeleteLink = { offline }

        viewModel.onAction(HomeAction.OnLinkDelete(1L))
        runCurrent()

        assertEquals(listOf(link(1L)), viewModel.state.value.recentLinks.links)
        assertNull(viewModel.state.value.deletingLinkId)
        assertEquals(listOf<HomeEvent>(HomeEvent.LinkDeleteFailed), events)
    }

    // ===== 추천 링크 =====

    @Test
    fun `저장한 링크가 부족하면 추천을 조회하지 않고 안내한다`() = runTest {
        myLinkCount = 2L
        val viewModel = createLoadedViewModel()
        val recommended = collectRecommendedLinks(viewModel)

        // 조회하면 실패하도록 추천 결과를 정하지 않음
        viewModel.onAction(HomeAction.OnRecommendClick(EMOTION_ID, SITUATION_ID))
        runCurrent()

        assertTrue(viewModel.state.value.isRecommendMode)
        assertTrue(viewModel.state.value.needMoreForRecommendation)
        assertTrue(recommended().isEmpty())
    }

    @Test
    fun `추천 링크도 삭제하면 빼고 수정하면 다시 불러온다`() = runTest {
        val viewModel = createLoadedViewModel()
        val recommended = collectRecommendedLinks(viewModel)
        linkuRepository.onRecommendLinks = { recommendations(link(1L), link(2L)) }
        viewModel.onAction(HomeAction.OnRecommendClick(EMOTION_ID, SITUATION_ID))
        runCurrent()
        assertEquals(listOf(link(1L), link(2L)), recommended())

        linkuRepository.linkChanges.emit(LinkChange.Deleted(1L))
        runCurrent()
        assertEquals(listOf(link(2L)), recommended())

        val edited = link(2L).copy(title = "바꾼 제목")
        linkuRepository.onRecommendLinks = { recommendations(edited) }
        linkuRepository.linkChanges.emit(LinkChange.Updated(2L))
        runCurrent()
        assertEquals(listOf(edited), recommended())

        viewModel.onAction(HomeAction.OnRecommendModeExit)
        runCurrent()
        assertFalse(viewModel.state.value.isRecommendMode)
        assertTrue(recommended().isEmpty())
    }

    @Test
    fun `추천이 표시된 것은 요청마다 한 번만 기록한다`() = runTest {
        linkuRepository.onRecommendLinks = { recommendations(link(1L)) }
        val viewModel = createLoadedViewModel()

        viewModel.onAction(HomeAction.OnRecommendClick(EMOTION_ID, SITUATION_ID))
        viewModel.onAction(HomeAction.OnRecommendationShow)
        viewModel.onAction(HomeAction.OnRecommendationShow)
        assertEquals(1, analyticsLogger.events.count { it is AnalyticsEvent.RecommendationShown })

        viewModel.onAction(HomeAction.OnRecommendClick(EMOTION_ID, SITUATION_ID))
        viewModel.onAction(HomeAction.OnRecommendationShow)
        assertEquals(2, analyticsLogger.events.count { it is AnalyticsEvent.RecommendationShown })
    }

    // ===== 알림과 클립보드 =====

    @Test
    fun `홈에 들어오면 읽지 않은 알림을 확인하고 실패하면 이전 표시를 유지한다`() = runTest {
        alarmRepository.unreadResult = AppResult.Success(true)
        val viewModel = createViewModel()
        viewModel.onAction(HomeAction.OnEnter)
        runCurrent()
        assertTrue(viewModel.state.value.hasUnreadAlarm)

        alarmRepository.unreadResult = offline
        viewModel.onAction(HomeAction.OnEnter)
        runCurrent()
        assertTrue(viewModel.state.value.hasUnreadAlarm)
    }

    @Test
    fun `클립보드 링크는 복사할 때마다 한 번만 안내한다`() = runTest {
        val copied = ClipboardLinkCandidate("https://example.com/a", copiedAtMillis = 10L)
        val viewModel = createViewModel()
        viewModel.onAction(HomeAction.OnClipboardCandidateChange(copied))
        runCurrent()
        assertEquals(copied, viewModel.state.value.clipboardCandidate)

        viewModel.onAction(HomeAction.OnClipboardBannerDismiss(copied))
        assertNull(viewModel.state.value.clipboardCandidate)
        viewModel.onAction(HomeAction.OnClipboardCandidateChange(copied))
        runCurrent()
        assertNull(viewModel.state.value.clipboardCandidate)

        val copiedAgain = copied.copy(copiedAtMillis = 20L)
        viewModel.onAction(HomeAction.OnClipboardCandidateChange(copiedAgain))
        runCurrent()
        assertEquals(copiedAgain, viewModel.state.value.clipboardCandidate)
    }

    @Test
    fun `복사한 뒤 이미 저장한 링크는 안내하지 않는다`() = runTest {
        authPreference.isSavedAfterCopy = true
        val viewModel = createViewModel()

        viewModel.onAction(
            HomeAction.OnClipboardCandidateChange(ClipboardLinkCandidate("https://example.com/a", 10L)),
        )
        runCurrent()

        assertNull(viewModel.state.value.clipboardCandidate)
        assertTrue(authPreference.presentedLinks.isEmpty())
    }

    /** 추천 목록을 수집하고, 화면에 보이는 링크를 읽는 함수를 돌려줍니다. */
    private fun TestScope.collectRecommendedLinks(viewModel: HomeViewModel): () -> List<LinkSimpleInfo> {
        val differ = AsyncPagingDataDiffer(
            diffCallback = object : DiffUtil.ItemCallback<LinkSimpleInfo>() {
                override fun areItemsTheSame(oldItem: LinkSimpleInfo, newItem: LinkSimpleInfo) =
                    oldItem.userLinkuId == newItem.userLinkuId

                override fun areContentsTheSame(oldItem: LinkSimpleInfo, newItem: LinkSimpleInfo) =
                    oldItem == newItem
            },
            updateCallback = object : ListUpdateCallback {
                override fun onInserted(position: Int, count: Int) = Unit
                override fun onRemoved(position: Int, count: Int) = Unit
                override fun onMoved(fromPosition: Int, toPosition: Int) = Unit
                override fun onChanged(position: Int, count: Int, payload: Any?) = Unit
            },
            mainDispatcher = mainDispatcherRule.testDispatcher,
            workerDispatcher = mainDispatcherRule.testDispatcher,
        )
        backgroundScope.launch { viewModel.recommendedLinks.collectLatest(differ::submitData) }
        runCurrent()
        return { differ.snapshot().items }
    }

    private fun link(userLinkuId: Long) = LinkSimpleInfo(
        userLinkuId = userLinkuId,
        categoryId = null,
        memo = null,
        emotionId = null,
        title = "링크 $userLinkuId",
        domain = "example.com",
        domainImageUrl = null,
        linkuImageUrl = null,
        aiArticleExists = false,
    )

    private fun recommendations(vararg links: LinkSimpleInfo) =
        AppResult.Success(RecommendationPage(items = links.toList(), nextCursor = null, hasNext = false))

    private fun userInfo(myLinku: Long) = UserInfo(
        nickname = "닉네임",
        email = "user@example.com",
        gender = "FEMALE",
        jobId = JOB_ID,
        jobName = "직업",
        myLinku = myLinku,
        myFolder = 0L,
        myAiLinku = 0L,
    )

    /** 안내한 클립보드 링크를 메모리에 기록하는 [AuthPreference]입니다. */
    private class ClipboardAuthPreference : AuthPreference by unsupported() {
        val presentedLinks = mutableSetOf<Pair<String, Long>>()
        var isSavedAfterCopy = false

        override suspend fun getUserId(): Long? = 1L

        override suspend fun wasClipboardLinkPresented(url: String, copiedAtMillis: Long, userId: Long) =
            url to copiedAtMillis in presentedLinks

        override suspend fun wasLinkSavedAfterClipboardCopy(url: String, copiedAtMillis: Long, userId: Long) =
            isSavedAfterCopy

        override suspend fun savePresentedClipboardLink(url: String, copiedAtMillis: Long, userId: Long): Boolean {
            presentedLinks += url to copiedAtMillis
            return true
        }
    }

    private companion object {
        val offline = AppResult.Failure(DataError.Network.NO_INTERNET)
        const val JOB_ID = 3L
        const val EMOTION_ID = 1L
        const val SITUATION_ID = 1L
    }
}
