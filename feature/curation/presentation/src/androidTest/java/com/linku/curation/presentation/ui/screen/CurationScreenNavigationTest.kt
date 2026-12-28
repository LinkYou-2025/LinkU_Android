package com.linku.curation.presentation.ui.screen

import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.curation.domain.model.CurationDetail
import com.linku.curation.domain.model.History
import com.linku.curation.domain.model.KeyWord
import com.linku.curation.domain.model.LinkByKeyWord
import com.linku.curation.domain.model.MyLatestCuration
import com.linku.curation.domain.model.MyTopTag
import com.linku.curation.domain.model.RecommendLink
import com.linku.curation.domain.model.SectionItem
import com.linku.curation.domain.model.UnreadLink
import com.linku.curation.domain.repository.CurationRepository
import com.linku.curation.domain.usecase.CurationMainUseCase
import com.linku.curation.presentation.viewModel.CurationViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** 큐레이션 홈의 카드와 연도 기록이 알맞은 이동 콜백을 부르는지 검증합니다. */
@RunWith(AndroidJUnit4::class)
class CurationScreenNavigationTest {
    @get:Rule
    val compose = createComposeRule()

    /** 화면이 요청한 이동을 순서대로 기록합니다. */
    private val navigations = mutableListOf<String>()

    @Test
    fun 카드를_누르면_카드에_맞는_이동을_요청한다() {
        setContent(MyLatestCuration(curationId = 7L, month = "2025-12", thumbnailUrl = null))

        clickCheckOut(MONTHLY_TITLE)
        swipeToNextCard()
        clickCheckOut(KEYWORD_TITLE)
        swipeToNextCard()
        clickCheckOut(REMIND_TITLE)

        assertNavigations("monthly:2025-12,7", "keyword:2025-12", "remind")
    }

    @Test
    fun 연도_기록을_누르면_최신_큐레이션의_연도로_이동을_요청한다() {
        setContent(MyLatestCuration(curationId = 7L, month = "2025-12", thumbnailUrl = null))

        compose.onNodeWithText(HISTORY_TITLE).performScrollTo().performClick()

        assertNavigations("history:2025")
    }

    @Test
    fun 최신_큐레이션이_없으면_빈_값과_올해로_이동을_요청한다() {
        setContent(MyLatestCuration(curationId = null, month = null, thumbnailUrl = null))

        clickCheckOut(MONTHLY_TITLE)
        compose.onNodeWithText(HISTORY_TITLE).performScrollTo().performClick()

        assertNavigations("monthly:,0", "history:${LocalDate.now().year}")
    }

    /** 큐레이션 홈을 그리고 카드가 보일 때까지 기다립니다. */
    private fun setContent(latest: MyLatestCuration) {
        val viewModel = CurationViewModel(CurationMainUseCase(FakeCurationRepository(latest)))
        compose.setContent {
            ThemeProvider {
                CurationScreen(
                    nickname = "링큐",
                    viewModel = viewModel,
                    onMonthlyDetailClick = { month, id -> navigations += "monthly:$month,$id" },
                    onKeywordDetailClick = { month -> navigations += "keyword:$month" },
                    onRemindClick = { navigations += "remind" },
                    onCurationHistoryClick = { year -> navigations += "history:$year" },
                )
            }
        }
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodesWithText(MONTHLY_TITLE).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun swipeToNextCard() {
        // 카드 너비의 절반을 넘게 끌면 관성까지 더해져 두 장이 넘어감
        compose.onNode(hasScrollToIndexAction()).performTouchInput {
            swipeLeft(startX = width * 0.6f, endX = width * 0.3f)
        }
        compose.waitForIdle()
    }

    /**
     * 카드의 "보러가기"를 누릅니다.
     *
     * 옆 카드의 버튼도 화면에 걸쳐 있으므로, 제목의 오른쪽에서 가장 가까운 버튼을 고릅니다.
     * 페이저가 재사용하려고 남겨 둔 노드는 화면에 배치되지 않으므로 제외합니다.
     *
     * @param title 누를 카드의 제목
     */
    private fun clickCheckOut(title: String) {
        val titleLeft = compose.onAllNodesWithText(title).fetchSemanticsNodes()
            .single { it.layoutInfo.isPlaced && it.positionInRoot.x >= 0f }
            .positionInRoot.x
        val buttons = compose.onAllNodesWithText("보러가기")
        val index = buttons.fetchSemanticsNodes()
            .withIndex()
            .filter { it.value.layoutInfo.isPlaced && it.value.positionInRoot.x > titleLeft }
            .minBy { it.value.positionInRoot.x }
            .index
        buttons[index].performClick()
    }

    private fun assertNavigations(vararg expected: String) =
        compose.runOnIdle { assertEquals(expected.toList(), navigations) }

    /** 카드 세 장과 지정한 최신 큐레이션을 돌려주는 [CurationRepository]입니다. */
    private class FakeCurationRepository(
        private val latest: MyLatestCuration,
    ) : CurationRepository {
        override suspend fun getSections(month: String?): AppResult<List<SectionItem>, DataError.Network> = AppResult.Success(
            listOf(MONTHLY_TITLE, KEYWORD_TITLE, REMIND_TITLE).mapIndexed { index, title ->
                SectionItem(section = index + 1, title = title, description = "설명", imageUrl = "")
            }
        )

        override suspend fun getLatestCuration(): AppResult<MyLatestCuration, DataError.Network> = AppResult.Success(latest)

        override suspend fun getRecommendLinks(curationId: Long): AppResult<List<RecommendLink>, DataError.Network> = unused()
        override suspend fun getHistory(year: Int?): AppResult<List<History>, DataError.Network> = unused()
        override suspend fun getCurationDetail(curationId: Long): AppResult<CurationDetail, DataError.Network> = unused()
        override suspend fun getUnreadLink(): AppResult<List<UnreadLink>, DataError.Network> = unused()
        override suspend fun getMyTopTags(month: String, limit: Int): AppResult<List<MyTopTag>, DataError.Network> = unused()
        override suspend fun getJobTopKeywords(month: String, limit: Int): AppResult<List<KeyWord>, DataError.Network> = unused()
        override suspend fun getLinksByKeyword(keyword: String): AppResult<List<LinkByKeyWord>, DataError.Network> = unused()

        private fun unused(): Nothing = error("이 테스트에서 사용하지 않는 호출입니다.")
    }

    private companion object {
        const val MONTHLY_TITLE = "월간 카드"
        const val KEYWORD_TITLE = "키워드 카드"
        const val REMIND_TITLE = "리마인드 카드"
        const val HISTORY_TITLE = "월간 큐레이션 모아보기"
    }
}
