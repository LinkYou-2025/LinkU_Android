package com.linku.link.presentation.viewmodel

import com.linku.core.domain.model.category.CategoryColorList
import com.linku.core.domain.model.link.TempImageFile
import com.linku.core.domain.model.user.UserInfo
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.repository.FakeCategoryRepository
import com.linku.core.domain.repository.FakeLinkuRepository
import com.linku.core.domain.repository.UpdateLinkRequest
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.testing.MainDispatcherRule
import com.linku.core.domain.testing.collectValues
import com.linku.core.domain.testing.unsupported
import com.linku.core.domain.usecase.FakeUserRepository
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

/** [LinkDetailViewModel]의 상세 조회와, 수정과 삭제의 결과를 검증합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class LinkDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val linkuRepository = FakeLinkuRepository().apply {
        onGetLinkDetail = { AppResult.Success(linkDetail(it)) }
    }
    private val categoryRepository = FakeCategoryRepository()
    private var userInfoResult: AppResult<UserInfo, DataError.Network> = AppResult.Success(userInfo(jobId = 2L))

    /** 로그인한 사용자 ID를 읽을 때 던질 예외입니다. `null`이면 읽기에 성공합니다. */
    private var userIdError: Exception? = null

    private fun TestScope.createViewModel() = LinkDetailViewModel(
        userLinkuId = LINK_ID,
        linkuRepository = linkuRepository,
        userRepository = FakeUserRepository(onGetUserInfo = { userInfoResult }),
        authPreference = object : AuthPreference by unsupported() {
            override suspend fun getUserId(): Long = userIdError?.let { throw it } ?: 1L
        },
        categoryRepository = categoryRepository,
    ).also { runCurrent() }

    // ===== 조회 =====

    @Test
    fun `이동 인자로 받은 링크와 직업, 카테고리를 조회한다`() = runTest {
        val categories = listOf(CategoryColorList(1L, "기타", "", "", "", "", ""))
        categoryRepository.onGetCategoryColor = { AppResult.Success(categories) }

        val state = createViewModel().state.value

        assertEquals(LinkDetailState(linkDetail = linkDetail(LINK_ID), jobId = 2L, categories = categories), state)
    }

    @Test
    fun `상세를 받기 전에는 오류로 표시하지 않는다`() = runTest {
        linkuRepository.onGetLinkDetail = { CompletableDeferred<Nothing>().await() }

        val state = createViewModel().state.value

        assertNull(state.linkDetail)
        assertFalse(state.isLoadFailed)
    }

    @Test
    fun `조회에 실패하면 오류로 표시하고 다시 시도할 수 있다`() = runTest {
        linkuRepository.onGetLinkDetail = { offline }
        val viewModel = createViewModel()
        assertTrue(viewModel.state.value.isLoadFailed)

        linkuRepository.onGetLinkDetail = { AppResult.Success(linkDetail(it)) }
        viewModel.onAction(LinkDetailAction.OnRetryClick)
        assertFalse(viewModel.state.value.isLoadFailed)
        runCurrent()

        assertEquals(linkDetail(LINK_ID), viewModel.state.value.linkDetail)
    }

    @Test
    fun `조회하는 중 다시 시도해도 한 번만 요청한다`() = runTest {
        linkuRepository.onGetLinkDetail = { CompletableDeferred<Nothing>().await() }
        val viewModel = createViewModel()

        viewModel.onAction(LinkDetailAction.OnRetryClick)
        runCurrent()

        assertEquals(1, linkuRepository.detailRequestCount)
    }

    @Test
    fun `직업과 카테고리를 조회하지 못해도 상세를 표시한다`() = runTest {
        userInfoResult = offline
        categoryRepository.onGetCategoryColor = { offline }

        assertEquals(LinkDetailState(linkDetail = linkDetail(LINK_ID)), createViewModel().state.value)
    }

    @Test
    fun `사용자 ID를 기기에서 읽지 못해도 상세를 표시한다`() = runTest {
        userIdError = IOException("disk")

        assertEquals(LinkDetailState(linkDetail = linkDetail(LINK_ID)), createViewModel().state.value)
    }

    // ===== 수정 =====

    @Test
    fun `바꾼 항목만 보내고 성공하면 새 내용을 표시한다`() = runTest {
        val updated = linkDetail(LINK_ID, title = "새 제목", memo = null)
        linkuRepository.onUpdateLink = { AppResult.Success(updated) }
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        // 메모를 빈 문자열로 보내면 기존 메모를 삭제함
        viewModel.onAction(edit(title = " 새 제목 ", memo = "", situationIdToUpdate = 10L))
        runCurrent()

        assertEquals(
            listOf(
                UpdateLinkRequest(
                    userLinkuId = LINK_ID,
                    image = null,
                    memo = "",
                    emotionId = null,
                    situationId = 10L,
                    categoryId = null,
                    title = "새 제목",
                )
            ),
            linkuRepository.updateRequests,
        )
        assertEquals(updated, viewModel.state.value.linkDetail)
        assertFalse(viewModel.state.value.isUpdating)
        assertEquals(listOf<LinkDetailEvent>(LinkDetailEvent.Updated), events)
    }

    @Test
    fun `이미지만 바꿔도 저장한다`() = runTest {
        val image = TempImageFile(File("image.jpg"), "image/jpeg")
        linkuRepository.onUpdateLink = { AppResult.Success(linkDetail(LINK_ID)) }
        val viewModel = createViewModel()

        viewModel.onAction(edit(image = image))
        runCurrent()

        assertEquals(image, linkuRepository.updateRequests.single().image)
    }

    @Test
    fun `바꾼 항목이 없으면 요청 없이 성공으로 다룬다`() = runTest {
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        viewModel.onAction(edit())
        runCurrent()

        assertTrue(linkuRepository.updateRequests.isEmpty())
        assertEquals(listOf<LinkDetailEvent>(LinkDetailEvent.Updated), events)
    }

    @Test
    fun `수정에 실패하면 기존 내용을 유지하고 알린다`() = runTest {
        linkuRepository.onUpdateLink = { offline }
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        viewModel.onAction(edit(title = "새 제목"))
        runCurrent()

        assertEquals(linkDetail(LINK_ID), viewModel.state.value.linkDetail)
        assertFalse(viewModel.state.value.isUpdating)
        assertEquals(listOf<LinkDetailEvent>(LinkDetailEvent.UpdateFailed), events)
    }

    @Test
    fun `지금 직업에 없는 상황은 보내지 않는다`() = runTest {
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        viewModel.onAction(edit(situationIdToUpdate = 17L))
        runCurrent()

        assertTrue(linkuRepository.updateRequests.isEmpty())
        assertEquals(listOf<LinkDetailEvent>(LinkDetailEvent.UpdateFailed), events)
    }

    @Test
    fun `상세를 받지 못했거나 이미지를 읽지 못하면 수정에 실패한다`() = runTest {
        linkuRepository.onGetLinkDetail = { offline }
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        viewModel.onAction(edit(title = "새 제목"))
        viewModel.onAction(LinkDetailAction.OnImageReadFail)
        runCurrent()

        assertTrue(linkuRepository.updateRequests.isEmpty())
        assertEquals(
            listOf<LinkDetailEvent>(LinkDetailEvent.UpdateFailed, LinkDetailEvent.UpdateFailed),
            events,
        )
    }

    @Test
    fun `수정하는 중 다시 저장하면 무시한다`() = runTest {
        linkuRepository.onUpdateLink = { CompletableDeferred<Nothing>().await() }
        val viewModel = createViewModel()

        viewModel.onAction(edit(title = "새 제목"))
        runCurrent()
        assertTrue(viewModel.state.value.isUpdating)
        viewModel.onAction(edit(title = "다른 제목"))
        runCurrent()

        assertEquals(1, linkuRepository.updateRequests.size)
    }

    // ===== 삭제 =====

    @Test
    fun `삭제하면 한 번만 요청하고 결과를 알린다`() = runTest {
        val gate = CompletableDeferred<Unit>()
        linkuRepository.onDeleteLink = {
            gate.await()
            AppResult.Success(Unit)
        }
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        viewModel.onAction(LinkDetailAction.OnDeleteConfirm)
        viewModel.onAction(LinkDetailAction.OnDeleteConfirm)
        runCurrent()
        assertTrue(viewModel.state.value.isDeleting)
        assertTrue(events.isEmpty())

        gate.complete(Unit)
        runCurrent()

        assertEquals(listOf(LINK_ID), linkuRepository.deleteRequests)
        assertFalse(viewModel.state.value.isDeleting)
        assertEquals(listOf<LinkDetailEvent>(LinkDetailEvent.Deleted), events)
    }

    @Test
    fun `삭제에 실패하면 알리고 다시 삭제할 수 있다`() = runTest {
        linkuRepository.onDeleteLink = { offline }
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        viewModel.onAction(LinkDetailAction.OnDeleteConfirm)
        runCurrent()
        assertFalse(viewModel.state.value.isDeleting)
        viewModel.onAction(LinkDetailAction.OnDeleteConfirm)
        runCurrent()

        assertEquals(
            listOf<LinkDetailEvent>(LinkDetailEvent.DeleteFailed, LinkDetailEvent.DeleteFailed),
            events,
        )
    }

    /** 저장된 값에서 넘긴 항목만 바꾼 편집을 만듭니다. */
    private fun edit(
        image: TempImageFile? = null,
        title: String = "제목",
        memo: String? = "메모",
        situationIdToUpdate: Long? = null,
    ) = LinkDetailAction.OnEditSubmit(
        image = image,
        title = title,
        memo = memo,
        categoryId = 1L,
        emotionId = 1L,
        situationIdToUpdate = situationIdToUpdate,
    )

    private companion object {
        const val LINK_ID = 7L
    }
}
