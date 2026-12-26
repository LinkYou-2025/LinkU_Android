package com.linku.mypage.presentation.screen

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.domain.model.AiArticleLink
import com.linku.core.designsystem.theme.ThemeProvider
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 실제 목록에서 카드, 삭제 메뉴, 확인 모달, 실패 안내까지의 연결을 확인합니다. */
@RunWith(AndroidJUnit4::class)
class AILinkuListScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun cancelSkipsDeleteAndFailureRestoresInteractionForTheSelectedLink() {
        val selected = link(743L)
        val pages = flowOf(PagingData.from(listOf(selected)))
        val opened = mutableListOf<Long>()
        val deleted = mutableListOf<Long>()
        lateinit var failDelete: (Throwable) -> Unit
        compose.setContent {
            ThemeProvider {
                AILinkuListScreen(
                    selectedCategory = null,
                    links = pages.collectAsLazyPagingItems(),
                    onBack = {},
                    onSelectAll = {},
                    onSelectCategory = {},
                    onLinkClick = { opened.add(it) },
                    onDeleteLink = { id, _, onFailed ->
                        deleted.add(id)
                        failDelete = onFailed
                    },
                )
            }
        }

        fun openConfirmation() {
            compose.onNodeWithContentDescription("더보기").performClick()
            compose.onNodeWithText("삭제하기").performClick()
            compose.onNodeWithText("해당 링크를 삭제하시겠습니까?").assertIsDisplayed()
        }

        waitForLink(selected.title)
        compose.onNodeWithText(selected.title).performClick()
        openConfirmation()
        compose.onNodeWithText("취소하기").performClick()
        compose.runOnIdle { assertEquals(emptyList<Long>(), deleted) }

        openConfirmation()
        compose.onNodeWithText("삭제하기").performClick()
        compose.onNodeWithText("해당 링크를 삭제하시겠습니까?").assertDoesNotExist()
        compose.onNodeWithText(selected.title).assertHasNoClickAction()
        compose.onNodeWithContentDescription("더보기").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(listOf(743L), opened)
            assertEquals(listOf(743L), deleted)
            failDelete(IllegalStateException("삭제 실패"))
        }
        compose.onNodeWithText("링크를 삭제하지 못했어요. 다시 시도해 주세요.").assertIsDisplayed()
        compose.onNodeWithText(selected.title).assertHasClickAction()
        compose.onNodeWithContentDescription("더보기").assertHasClickAction()
    }

    @Test
    fun nonPositiveIdOffersNeitherDetailNorDelete() {
        val invalid = link(0L)
        val pages = flowOf(PagingData.from(listOf(invalid)))
        compose.setContent {
            ThemeProvider {
                AILinkuListScreen(
                    selectedCategory = null,
                    links = pages.collectAsLazyPagingItems(),
                    onBack = {},
                    onSelectAll = {},
                    onSelectCategory = {},
                    onLinkClick = { error("유효하지 않은 ID로 상세 이동") },
                    onDeleteLink = { _, _, _ -> error("유효하지 않은 ID로 삭제") },
                )
            }
        }
        waitForLink(invalid.title)
        compose.onNodeWithText(invalid.title).assertIsDisplayed().assertHasNoClickAction()
        compose.onNodeWithContentDescription("더보기").assertDoesNotExist()
        compose.onNodeWithText("삭제하기").assertDoesNotExist()
    }

    private fun waitForLink(title: String) {
        // 초기 Paging 수집이 끝나기 전에는 목록 대신 로딩 화면이 표시될 수 있습니다.
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun link(id: Long) = AiArticleLink(
        userLinkuId = id,
        linku = "https://example.com/link",
        emotionId = 1L,
        domain = "example.com",
        domainImageUrl = null,
        title = "요약 링크",
        linkuImageUrl = null,
        categoryId = 4L,
        categoryName = "IT·개발",
    )
}
