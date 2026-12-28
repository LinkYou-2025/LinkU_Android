package com.linku.search.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.linku.core.domain.result.DataError
import com.linku.core.presentation.text.toUiText
import com.linku.search.presentation.model.RecentSearchItem
import com.linku.search.presentation.model.SearchResultItem
import com.linku.search.presentation.model.SearchState
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.util.LocalStatusBarDarkIcons
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 실제 시트의 입력 이벤트와 페이징 표시, 호스트가 공급한 상태의 복원을 검사합니다. */
@RunWith(AndroidJUnit4::class)
class SearchBarTopSheetTest {
    @get:Rule
    val compose = createComposeRule()

    private val darkIcons = mutableStateOf(false)

    /** 원문 길이를 먼저 제한하고, 완료 콜백과 디바운스에는 공백을 제거한 질의를 전달합니다. */
    @Test
    fun rawInputAndImeDoneKeepSeparateDebouncedAndImmediateCallbacks() {
        val events = mutableListOf<String>()
        val results = flowOf(PagingData.empty<SearchResultItem>())
        setSheetContent {
            SearchBarTopSheet(
                visible = true,
                onDismiss = {},
                onQueryChange = { events += "검색 $it" },
                onQuerySave = { events += "저장 $it" },
                onQueryDelete = {},
                onQueryClear = {},
                onLinkClick = {},
                searchResults = results,
            )
        }

        val input = compose.onNode(hasSetTextAction())
        input.performClick()
        compose.runOnIdle { events.clear() }
        compose.mainClock.autoAdvance = false
        try {
            input.performTextReplacement(" 가 ")
            compose.mainClock.advanceTimeBy(64)
            input.performImeAction()
            compose.runOnIdle { assertTrue(events.isEmpty()) }

            val query = "123456789012345678"
            val raw = " $query "
            input.performTextReplacement("${raw}초과")
            compose.mainClock.advanceTimeBy(64)
            input.assertTextEquals(raw)
            input.performImeAction()
            val immediate = listOf("검색 $query", "저장 $query")
            compose.runOnIdle { assertEquals(immediate, events) }

            // IME 완료는 입력 변경의 800ms 디바운스를 취소하지 않습니다.
            compose.mainClock.advanceTimeBy(704)
            compose.runOnIdle { assertEquals(immediate, events) }
            compose.mainClock.advanceTimeBy(128)
            compose.runOnIdle { assertEquals(immediate + "검색 $query", events) }
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    /** 추가 로드 실패 중에도 기존 결과를 선택할 수 있고 닫으면 호스트의 아이콘 설정이 복원됩니다. */
    @Test
    fun historySelectionShowsExistingResultAndRetryThenClosingRestoresHostIcons() {
        val visible = mutableStateOf(true)
        val clicks = mutableListOf<Long>()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val historyError = DataError.Network.NO_INTERNET.toUiText()
        val history = SearchState(
            recentQueries = listOf(RecentSearchItem(searchHistoryId = 10L, keyword = "검색")),
            errorMessage = historyError,
        )
        val notLoading = LoadState.NotLoading(endOfPaginationReached = false)
        val results = flowOf(
            PagingData.from(
                data = listOf(SearchResultItem(id = 42L, title = "검색 링크", domainImageUrl = null)),
                sourceLoadStates = LoadStates(
                    refresh = notLoading,
                    prepend = notLoading,
                    append = LoadState.Error(IllegalStateException("추가 로드 실패")),
                ),
            )
        )
        setSheetContent {
            SearchBarTopSheet(
                visible = visible.value,
                onDismiss = {},
                onQueryChange = {},
                onQueryDelete = {},
                onQueryClear = {},
                onLinkClick = { clicks += it },
                searchResults = results,
                state = history,
            )
        }

        compose.runOnIdle { assertTrue(darkIcons.value) }
        compose.onNodeWithText(historyError.asString(context)).assertIsDisplayed()
        compose.onNodeWithText("검색").performClick()
        compose.onNodeWithText(historyError.asString(context)).assertDoesNotExist()
        val retry = context.getString(R.string.search_results_append_error_retry)
        compose.onNodeWithText(retry).assertIsDisplayed().assertHasClickAction()
        compose.onNodeWithText("검색 링크").performClick()
        compose.runOnIdle {
            assertEquals(listOf(42L), clicks)
            visible.value = false
        }
        compose.runOnIdle {
            assertFalse(darkIcons.value)
            visible.value = true
        }
        compose.onNodeWithText("최근 검색").assertIsDisplayed()
    }

    /** 입력창은 상태 바 아래 8dp에서 시작하고 높이가 42dp이므로, 글자의 가운데가 상태 바에서 29dp 아래입니다. */
    @Test
    fun 입력창은_상태_바_높이만큼_내려간다() {
        var inset by mutableStateOf(0.dp)
        val results = flowOf(PagingData.empty<SearchResultItem>())
        setSheetContent {
            WithWindowInsets(statusBar = inset) {
                SearchBarTopSheet(
                    visible = true,
                    onDismiss = {},
                    onQueryChange = {},
                    onQueryDelete = {},
                    onQueryClear = {},
                    onLinkClick = {},
                    searchResults = results,
                )
            }
        }

        listOf(24.dp, 38.dp, 52.dp).forEach {
            inset = it
            val input = compose.onNode(hasSetTextAction()).getUnclippedBoundsInRoot()
            assertEquals((it + 29.dp).value, ((input.top + input.bottom) / 2).value, 1f)
        }
    }

    private fun setSheetContent(content: @Composable () -> Unit) {
        compose.setContent {
            ThemeProvider {
                CompositionLocalProvider(LocalStatusBarDarkIcons provides darkIcons) {
                    content()
                }
            }
        }
    }
}

/**
 * 기기와 상관없이 정해 둔 인셋을 받는 창에 [content]를 그립니다.
 *
 * @param statusBar 상태 바의 높이
 * @param content 인셋을 받을 내용
 */
@Composable
private fun WithWindowInsets(
    statusBar: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val insets = with(LocalDensity.current) {
        WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, statusBar.roundToPx(), 0, 0))
            .build()
    }
    DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets), content)
}
