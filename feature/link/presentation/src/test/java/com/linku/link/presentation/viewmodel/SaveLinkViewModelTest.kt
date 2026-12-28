package com.linku.link.presentation.viewmodel

import com.linku.core.domain.analytics.AnalyticsEvent
import com.linku.core.domain.analytics.RecordingAnalyticsLogger
import com.linku.core.domain.model.category.CategoryType
import com.linku.core.domain.model.link.TempImageFile
import com.linku.core.domain.model.user.UserInfo
import com.linku.core.domain.model.link.LinkCheckResult
import com.linku.core.domain.model.link.SaveLinkError
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.repository.FakeLinkuRepository
import com.linku.core.domain.repository.SaveLinkRequest
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.testing.MainDispatcherRule
import com.linku.core.domain.testing.collectValues
import com.linku.core.domain.testing.unsupported
import com.linku.core.domain.usecase.FakeUserRepository
import com.linku.core.presentation.text.UiText
import com.linku.core.presentation.text.toUiText
import com.linku.link.domain.usecase.CheckLinkUseCase
import com.linku.link.presentation.R
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.io.IOException
import androidx.annotation.StringRes

/** [SaveLinkViewModel]이 받은 URL을 반영하고 링크를 저장하는 동작을 검증합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class SaveLinkViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val linkuRepository = FakeLinkuRepository()
    private val analyticsLogger = RecordingAnalyticsLogger()
    private var userInfoResult: AppResult<UserInfo, DataError.Network> = AppResult.Success(userInfo(jobId = 2L))
    private val userRepository = FakeUserRepository(onGetUserInfo = { userInfoResult })

    /** 저장한 뒤 다시 권하지 않도록 기록한 URL과 사용자 ID입니다. */
    private val rememberedUrls = mutableListOf<Pair<String, Long>>()
    private var rememberError: Exception? = null
    private var userIdError: Exception? = null

    private fun TestScope.createViewModel() = SaveLinkViewModel(
        linkuRepository = linkuRepository,
        userRepository = userRepository,
        authPreference = object : AuthPreference by unsupported() {
            override suspend fun getUserId(): Long = userIdError?.let { throw it } ?: 1L
            override suspend fun saveLastSavedLinkUrl(url: String, savedAtMillis: Long, userId: Long): Boolean {
                rememberError?.let { throw it }
                rememberedUrls += url to userId
                return true
            }
        },
        checkLinkUseCase = CheckLinkUseCase(linkuRepository),
        analyticsLogger = analyticsLogger,
    ).also { runCurrent() }

    // ===== 받은 URL =====

    @Test
    fun `새 URL을 받으면 작성하던 내용을 새 URL만 채운 내용으로 바꾼다`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAction(SaveLinkAction.OnUrlReceive(URL))
        viewModel.fillInputs()

        viewModel.onAction(SaveLinkAction.OnUrlReceive(OTHER_URL))

        assertEquals(SaveLinkState(url = OTHER_URL, jobId = 2L), viewModel.state.value)
    }

    @Test
    fun `같은 URL을 다시 받으면 작성하던 내용을 유지한다`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAction(SaveLinkAction.OnUrlReceive(URL))
        viewModel.fillInputs()
        val written = viewModel.state.value

        viewModel.onAction(SaveLinkAction.OnUrlReceive(URL))

        assertEquals(written, viewModel.state.value)
    }

    @Test
    fun `받은 URL 없이 열려도 직접 입력한 내용을 지우지 않는다`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAction(SaveLinkAction.OnUrlChange(URL))

        viewModel.onAction(SaveLinkAction.OnUrlReceive(""))

        assertEquals(URL, viewModel.state.value.url)
    }

    @Test
    fun `저장하는 중 새 URL을 받으면 저장을 취소하고 새 화면에 머문다`() = runTest {
        linkuRepository.onSaveNewLink = { CompletableDeferred<Nothing>().await() }
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)
        viewModel.onAction(SaveLinkAction.OnUrlReceive(URL))
        viewModel.onAction(SaveLinkAction.OnSaveClick)
        runCurrent()
        assertTrue(viewModel.state.value.isSaving)

        viewModel.onAction(SaveLinkAction.OnUrlReceive(OTHER_URL))
        runCurrent()

        assertEquals(SaveLinkState(url = OTHER_URL, jobId = 2L), viewModel.state.value)
        assertTrue(events.isEmpty())
        assertTrue(rememberedUrls.isEmpty())
    }

    // ===== 입력 =====

    @Test
    fun `같은 상황을 다시 누르면 선택을 해제하고 다른 상황을 누르면 바꾼다`() = runTest {
        val viewModel = createViewModel()

        viewModel.onAction(SaveLinkAction.OnSituationClick(9L))
        viewModel.onAction(SaveLinkAction.OnSituationClick(10L))
        assertEquals(10L, viewModel.state.value.selectedSituationId)

        viewModel.onAction(SaveLinkAction.OnSituationClick(10L))
        assertNull(viewModel.state.value.selectedSituationId)
    }

    @Test
    fun `고른 이미지를 뺄 수 있다`() = runTest {
        val viewModel = createViewModel()

        viewModel.onAction(SaveLinkAction.OnImageSelect(IMAGE))
        assertEquals(IMAGE, viewModel.state.value.image)

        viewModel.onAction(SaveLinkAction.OnImageDelete)
        assertNull(viewModel.state.value.image)
    }

    @Test
    fun `보관된 직업으로 시작하고 조회에 실패하면 그대로 쓴다`() = runTest {
        userRepository.cachedUserInfo.value = userInfo(jobId = 3L)
        userInfoResult = offline

        assertEquals(3L, createViewModel().state.value.jobId)
    }

    // ===== 저장 =====

    @Test
    fun `저장하면 입력한 내용을 보내고 상세로 이동한다`() = runTest {
        linkuRepository.onSaveNewLink = { AppResult.Success(savedLink(userLinkuId = 7L, categoryId = 1L)) }
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)
        viewModel.onAction(SaveLinkAction.OnUrlReceive(URL))
        viewModel.fillInputs()

        viewModel.onAction(SaveLinkAction.OnSaveClick)
        runCurrent()

        assertEquals(
            listOf(SaveLinkRequest(IMAGE, URL, "제목", "메모", emotionId = 1L, situationId = 9L)),
            linkuRepository.saveRequests,
        )
        assertEquals(
            listOf(toast(R.string.link_save_success), SaveLinkEvent.NavigateToLinkDetail(7L)),
            events,
        )
        assertEquals(listOf(URL to 1L), rememberedUrls)
        assertEquals(1, analyticsLogger.events.size)
        assertFalse(viewModel.state.value.isSaving)
    }

    @Test
    fun `비워 둔 제목과 메모는 보내지 않고 분류가 없으면 기타로 기록한다`() = runTest {
        linkuRepository.onSaveNewLink = { AppResult.Success(savedLink(userLinkuId = 7L)) }
        val viewModel = createViewModel()
        viewModel.onAction(SaveLinkAction.OnUrlChange("  $URL  "))
        viewModel.onAction(SaveLinkAction.OnTitleChange("  "))

        viewModel.onAction(SaveLinkAction.OnSaveClick)
        runCurrent()

        assertEquals(
            listOf(SaveLinkRequest(null, URL, null, null, emotionId = null, situationId = null)),
            linkuRepository.saveRequests,
        )
        assertEquals(listOf(AnalyticsEvent.LinkSaved(CategoryType.ETC)), analyticsLogger.events)
    }

    @Test
    fun `저장하는 중 다시 누르면 한 번만 저장하고 안내한다`() = runTest {
        val gate = CompletableDeferred<Unit>()
        linkuRepository.onSaveNewLink = {
            gate.await()
            AppResult.Success(savedLink(userLinkuId = 7L))
        }
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)
        viewModel.onAction(SaveLinkAction.OnUrlReceive(URL))

        viewModel.onAction(SaveLinkAction.OnSaveClick)
        runCurrent()
        assertFalse(viewModel.state.value.isSaveButtonEnabled)
        viewModel.onAction(SaveLinkAction.OnSaveClick)
        runCurrent()

        assertEquals(1, linkuRepository.saveRequests.size)
        assertEquals(listOf<SaveLinkEvent>(toast(R.string.link_save_in_progress)), events)

        gate.complete(Unit)
        runCurrent()
        assertEquals(SaveLinkEvent.NavigateToLinkDetail(7L), events.last())
    }

    @Test
    fun `잘못된 URL은 요청 없이 안내한다`() = runTest {
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        listOf("", "링크 아님", "$URL $OTHER_URL").forEach { url ->
            viewModel.onAction(SaveLinkAction.OnUrlChange(url))
            viewModel.onAction(SaveLinkAction.OnSaveClick)
        }
        runCurrent()

        assertTrue(linkuRepository.saveRequests.isEmpty())
        assertEquals(
            listOf<SaveLinkEvent>(
                toast(R.string.link_save_invalid_url),
                toast(R.string.link_save_invalid_url),
                toast(R.string.link_save_multiple_links),
            ),
            events,
        )
        assertFalse(viewModel.state.value.isSaving)
    }

    @Test
    fun `서버가 링크를 거절하면 원인을 안내하고 저장하지 않는다`() = runTest {
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)
        viewModel.onAction(SaveLinkAction.OnUrlReceive(URL))

        SAVE_FAILURES.forEach { (error, message) ->
            linkuRepository.onCheckLink = { AppResult.Failure(error) }

            viewModel.onAction(SaveLinkAction.OnSaveClick)
            runCurrent()

            assertEquals("$error", SaveLinkEvent.ShowToast(message), events.last())
            assertFalse(viewModel.state.value.isSaving)
        }
        assertEquals(SAVE_FAILURES.size, events.size)
        assertTrue(linkuRepository.saveRequests.isEmpty())
    }

    @Test
    fun `이미 저장한 링크도 다시 저장할 수 있다`() = runTest {
        linkuRepository.onCheckLink = { AppResult.Success(LinkCheckResult.AlreadySaved) }
        linkuRepository.onSaveNewLink = { AppResult.Success(savedLink(userLinkuId = 7L)) }
        val viewModel = createViewModel()
        viewModel.onAction(SaveLinkAction.OnUrlReceive(URL))

        viewModel.onAction(SaveLinkAction.OnSaveClick)
        runCurrent()

        assertEquals(1, linkuRepository.saveRequests.size)
    }

    @Test
    fun `저장에 실패하면 작성한 내용을 유지해 다시 저장할 수 있다`() = runTest {
        linkuRepository.onSaveNewLink = { AppResult.Failure(SaveLinkError.Data(DataError.Network.UNKNOWN)) }
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)
        viewModel.onAction(SaveLinkAction.OnUrlReceive(URL))
        viewModel.fillInputs()
        val written = viewModel.state.value

        viewModel.onAction(SaveLinkAction.OnSaveClick)
        runCurrent()

        assertEquals(written, viewModel.state.value)
        assertEquals(
            listOf<SaveLinkEvent>(toast(R.string.link_save_failed)),
            events,
        )
        assertTrue(rememberedUrls.isEmpty())

        linkuRepository.onSaveNewLink = { AppResult.Success(savedLink(userLinkuId = 7L)) }
        viewModel.onAction(SaveLinkAction.OnSaveClick)
        runCurrent()
        assertEquals(SaveLinkEvent.NavigateToLinkDetail(7L), events.last())
    }

    @Test
    fun `저장을 요청한 뒤 실패해도 원인을 안내한다`() = runTest {
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)
        viewModel.onAction(SaveLinkAction.OnUrlReceive(URL))

        SAVE_FAILURES.forEach { (error, message) ->
            linkuRepository.onSaveNewLink = { AppResult.Failure(error) }

            viewModel.onAction(SaveLinkAction.OnSaveClick)
            runCurrent()

            assertEquals("$error", SaveLinkEvent.ShowToast(message), events.last())
        }
        assertTrue(rememberedUrls.isEmpty())
        assertTrue(analyticsLogger.events.isEmpty())
    }

    @Test
    fun `사용자 ID를 기기에서 읽지 못해도 저장한다`() = runTest {
        userIdError = IOException("disk")
        linkuRepository.onSaveNewLink = { AppResult.Success(savedLink(userLinkuId = 7L)) }
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)
        viewModel.onAction(SaveLinkAction.OnUrlReceive(URL))

        viewModel.onAction(SaveLinkAction.OnSaveClick)
        runCurrent()

        assertEquals(SaveLinkEvent.NavigateToLinkDetail(7L), events.last())
        assertTrue(rememberedUrls.isEmpty())
    }

    @Test
    fun `저장한 URL을 기록하지 못해도 성공으로 다룬다`() = runTest {
        rememberError = IllegalStateException("disk")
        linkuRepository.onSaveNewLink = { AppResult.Success(savedLink(userLinkuId = 7L)) }
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)
        viewModel.onAction(SaveLinkAction.OnUrlReceive(URL))

        viewModel.onAction(SaveLinkAction.OnSaveClick)
        runCurrent()

        assertEquals(SaveLinkEvent.NavigateToLinkDetail(7L), events.last())
    }

    /** URL을 뺀 모든 입력을 채웁니다. */
    private fun SaveLinkViewModel.fillInputs() {
        onAction(SaveLinkAction.OnImageSelect(IMAGE))
        onAction(SaveLinkAction.OnTitleChange("제목"))
        onAction(SaveLinkAction.OnMemoChange("메모"))
        onAction(SaveLinkAction.OnEmotionSelect(1L))
        onAction(SaveLinkAction.OnSituationClick(9L))
    }

    private companion object {
        /** 링크를 확인하거나 저장하지 못한 이유와 안내 문구입니다. */
        val SAVE_FAILURES = listOf(
            SaveLinkError.VideoNotAllowed to UiText.StringResource(R.string.link_save_video_not_allowed),
            SaveLinkError.InvalidUrl to UiText.StringResource(R.string.link_save_invalid_url),
            SaveLinkError.Data(DataError.Network.NO_INTERNET) to DataError.Network.NO_INTERNET.toUiText(),
            SaveLinkError.Data(DataError.Network.TIMEOUT) to DataError.Network.TIMEOUT.toUiText(),
            SaveLinkError.Data(DataError.Network.REJECTED) to UiText.StringResource(R.string.link_save_failed),
        )

        const val URL = "https://example.com/a"
        const val OTHER_URL = "https://example.com/b"
        val IMAGE = TempImageFile(File("image.jpg"), "image/jpeg")

        fun toast(@StringRes messageRes: Int) = SaveLinkEvent.ShowToast(UiText.StringResource(messageRes))
    }
}
