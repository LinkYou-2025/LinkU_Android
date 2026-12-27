package com.linku.mypage.presentation.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.domain.model.AiArticleLink
import com.linku.core.designsystem.theme.ThemeProvider
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    @Test
    fun 목록_끝까지_내리면_마지막_항목이_하단_인셋보다_위에_있다() {
        val pages = flowOf(PagingData.from((1L..20L).map { link(it, title = "링크 $it") }))
        var navigationBar by mutableStateOf(0.dp)
        var keyboard by mutableStateOf(0.dp)
        compose.setContent {
            WithWindowInsets(navigationBar = navigationBar, keyboard = keyboard) {
                ThemeProvider {
                    Box(Modifier.testTag("screen")) {
                        AILinkuListScreen(
                            selectedCategory = null,
                            links = pages.collectAsLazyPagingItems(),
                            onBack = {},
                            onSelectAll = {},
                            onSelectCategory = {},
                            onLinkClick = {},
                            onDeleteLink = { _, _, _ -> },
                        )
                    }
                }
            }
        }
        waitForLink("링크 1")

        // 목록을 끝까지 내렸을 때 화면 아래에서 마지막 항목까지의 거리
        fun lastItemGap(): Dp {
            compose.onNode(hasScrollToIndexAction()).performScrollToIndex(19)
            return compose.onNodeWithTag("screen").getUnclippedBoundsInRoot().bottom -
                compose.onNodeWithText("링크 20").getUnclippedBoundsInRoot().bottom
        }

        val gapWithoutInsets = lastItemGap()
        assertTrue("$gapWithoutInsets", gapWithoutInsets >= 99.dp)
        listOf(24.dp to 0.dp, 48.dp to 0.dp, 48.dp to 300.dp).forEach { (bar, ime) ->
            navigationBar = bar
            keyboard = ime
            assertEquals((gapWithoutInsets + maxOf(bar, ime)).value, lastItemGap().value, 1f)
        }
    }

    private fun waitForLink(title: String) {
        // 초기 Paging 수집이 끝나기 전에는 목록 대신 로딩 화면이 표시될 수 있습니다.
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun link(id: Long, title: String = "요약 링크") = AiArticleLink(
        userLinkuId = id,
        linku = "https://example.com/link",
        emotionId = 1L,
        domain = "example.com",
        domainImageUrl = null,
        title = title,
        linkuImageUrl = null,
        categoryId = 4L,
        categoryName = "IT·개발",
    )
}

/**
 * 기기와 상관없이 정해 둔 인셋을 받는 창에 [content]를 그립니다.
 *
 * @param navigationBar 시스템 내비게이션 바의 높이
 * @param keyboard 키보드의 높이
 * @param content 인셋을 받을 내용
 */
@Composable
private fun WithWindowInsets(
    navigationBar: Dp = 0.dp,
    keyboard: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val insets = with(LocalDensity.current) {
        WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, navigationBar.roundToPx()))
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, keyboard.roundToPx()))
            .build()
    }
    DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets), content)
}
