package com.linku.core.designsystem.card

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import coil.EventListener
import coil.ImageLoader
import coil.compose.LocalImageLoader
import coil.intercept.Interceptor
import coil.request.ErrorResult
import coil.request.ImageRequest
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.R
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.ConcurrentLinkedQueue

/** 카드 본문의 클릭 계약과 로딩·실패 시 실제로 표시되는 이미지를 검사합니다. */
@RunWith(AndroidJUnit4::class)
class LinkCardItemTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun skeletonAndNullCallbackAreNotClickableButEmptyCallbackIs() {
        val loading = mutableStateOf(true)
        val clickable = mutableStateOf(false)
        val emptyAction: () -> Unit = {}
        compose.setContent {
            ThemeProvider {
                val modifier = Modifier.testTag("card")
                if (loading.value) {
                    LinkCardItemSkeleton(modifier)
                } else {
                    LinkCardItem(
                        hasAiSummary = false,
                        linkTitle = "제목",
                        isExternalLink = false,
                        isMoreVisible = false,
                        modifier = modifier,
                        onCardClick = if (clickable.value) emptyAction else null,
                    )
                }
            }
        }

        val card = compose.onNodeWithTag("card")
        val height = card.assertHasNoClickAction().getUnclippedBoundsInRoot().height
        compose.runOnIdle { loading.value = false }
        card.assertHasNoClickAction()
        assertEquals(height, card.getUnclippedBoundsInRoot().height)
        compose.runOnIdle { clickable.value = true }
        card.assertHasClickAction()
    }

    /** 더보기 접근성 설명과 삭제 문구가 각각 해당 메뉴의 클릭 동작에 연결되는지 확인합니다. */
    @Test
    fun cardMenuUsesItsOwnDescriptionAndDeleteAction() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val showMenu = mutableStateOf(false)
        var deletions = 0
        compose.setContent {
            ThemeProvider {
                LinkCardItem(
                    hasAiSummary = false,
                    linkTitle = "제목",
                    isExternalLink = false,
                    isDeleteMenuVisible = showMenu.value,
                    onMoreClick = { showMenu.value = true },
                    onDeleteClick = { deletions++ },
                )
            }
        }

        val delete = compose.onNodeWithText(context.getString(R.string.link_card_delete_action))
        delete.assertDoesNotExist()
        compose.onNodeWithContentDescription(context.getString(R.string.link_card_more_content_description))
            .performClick()
        delete.performClick()
        compose.runOnIdle { assertEquals(1, deletions) }
    }

    @Test
    @Suppress("DEPRECATION")
    fun thumbnailAndDomainKeepTheirOwnPlaceholdersWhenRequestsFail() {
        val started = ConcurrentLinkedQueue<Any>()
        val failed = ConcurrentLinkedQueue<Any>()
        val release = CompletableDeferred<Unit>()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // Coil 2의 이 컴포지션에만 로더를 공급해 전역 설정과 실제 네트워크를 사용하지 않습니다.
        val loader = ImageLoader.Builder(context)
            .components {
                add(Interceptor { chain ->
                    started.add(chain.request.data)
                    release.await()
                    ErrorResult(null, chain.request, IllegalStateException("이미지 오류"))
                })
            }
            .eventListener(object : EventListener {
                override fun onError(request: ImageRequest, result: ErrorResult) {
                    failed.add(request.data)
                }
            })
            .build()
        try {
            compose.setContent {
                CompositionLocalProvider(LocalImageLoader provides loader) {
                    ThemeProvider {
                        LinkCardItem(
                            hasAiSummary = false,
                            linkTitle = "제목",
                            isExternalLink = false,
                            linkImageUrl = "thumbnail",
                            domainImageUrl = "domain",
                            domainName = "BLOG",
                            modifier = Modifier.testTag("card"),
                        )
                    }
                }
            }

            val models = setOf("thumbnail", "domain")
            compose.waitUntil(5_000) { started.containsAll(models) }
            assertDefaultImages()
            release.complete(Unit)
            compose.waitUntil(5_000) { failed.containsAll(models) }
            assertDefaultImages()
        } finally {
            release.cancel()
            loader.shutdown()
        }
    }

    private fun assertDefaultImages() {
        val card = compose.onNodeWithTag("card")
        val bounds = card.fetchSemanticsNode().boundsInRoot
        val domain = compose.onNodeWithText("BLOG").fetchSemanticsNode().boundsInRoot
        val pixels = card.captureToImage().toPixelMap()
        with(compose.density) {
            // 썸네일은 가운데 로고를 피하고, 도메인 원은 실제 텍스트 행의 중심에 맞춥니다.
            assertEquals(Color(0xFFF5F6F9), pixels[30.dp.roundToPx(), pixels.height / 2])
            val iconX = (domain.left - bounds.left).toInt() - 17.dp.roundToPx()
            assertEquals(Color(0xFFE9EAEE), pixels[iconX, (domain.center.y - bounds.top).toInt()])
        }
    }
}
