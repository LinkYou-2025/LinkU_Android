package com.linku.home.presentation.ui.alarm.component

import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.paging.LoadState
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.domain.model.alarm.AlarmSummary
import com.linku.core.domain.result.AppErrorException
import com.linku.core.domain.result.DataError
import com.linku.core.presentation.text.toUiText
import com.linku.home.presentation.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 알림 목록의 첫 페이지를 불러오지 못했을 때 원인에 맞는 안내와 다시 시도 버튼이 보이는지 검증합니다. */
@RunWith(AndroidJUnit4::class)
class AlarmErrorLayoutTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** 첫 페이지를 요청한 횟수 */
    private var loadCount = 0

    @Test
    fun 네트워크가_끊기면_연결_확인을_안내하고_다시_시도한다() {
        setContent(AppErrorException(DataError.Network.NO_INTERNET))

        compose.onNodeWithText(string(R.string.alarm_load_error_network)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.alarm_load_error_network_description)).assertIsDisplayed()

        compose.onNodeWithText(RETRY).performClick()
        compose.waitUntil { loadCount == 2 }
    }

    @Test
    fun 네트워크가_아닌_이유면_원인에_맞게_안내한다() {
        setContent(AppErrorException(DataError.Network.SERVER_ERROR))

        val message = DataError.Network.SERVER_ERROR.toUiText().asString(compose.activity)
        compose.onNodeWithText(message).assertIsDisplayed()
        compose.onNodeWithText(RETRY).assertIsDisplayed()
    }

    @Test
    fun 예상하지_못한_예외면_예외_메시지_대신_앱의_문구로_안내한다() {
        setContent(IllegalStateException("내부 오류"))

        val message = DataError.Network.UNKNOWN.toUiText().asString(compose.activity)
        compose.onNodeWithText(message).assertIsDisplayed()
        compose.onNodeWithText("내부 오류").assertDoesNotExist()
        assertEquals(1, loadCount)
    }

    /** 첫 페이지가 [error]로 실패한 화면을 띄웁니다. */
    private fun setContent(error: Throwable) {
        val alarms = Pager(PagingConfig(pageSize = 20)) { FailingPagingSource(error) }.flow
        compose.setContent {
            ThemeProvider {
                val items = alarms.collectAsLazyPagingItems()
                (items.loadState.refresh as? LoadState.Error)?.let { errorState ->
                    AlarmErrorLayout(alarmPagingItems = items, errorState = errorState)
                }
            }
        }
        compose.waitUntil { loadCount == 1 }
        compose.waitForIdle()
    }

    private fun string(@StringRes id: Int) = compose.activity.getString(id)

    /** 항상 [error]로 실패하는 페이징 소스입니다. */
    private inner class FailingPagingSource(
        private val error: Throwable,
    ) : PagingSource<Int, AlarmSummary>() {
        override fun getRefreshKey(state: PagingState<Int, AlarmSummary>): Int? = null

        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, AlarmSummary> {
            loadCount++
            return LoadResult.Error(error)
        }
    }

    private companion object {
        /** 화면에 직접 적혀 있어 리소스로 읽을 수 없는 문구 */
        const val RETRY = "다시 시도"
    }
}
