package com.linku.file.presentation

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.domain.analytics.AnalyticsEvent
import com.linku.core.domain.analytics.ShareMethod
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.file.presentation.deeplink.buildInvitationLink
import com.linku.file.presentation.viewmodel.state.ShareLinkState
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 공유 시트에서 폴더를 고르고 공유 링크를 만드는 흐름을 실제 [FileViewModel]로 검증합니다. */
@RunWith(AndroidJUnit4::class)
class ShareBottomSheetTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val screen by lazy { FileScreenTestEnvironment(compose) }

    @Before
    fun setUp() {
        screen.folderRepository.onGetFolderTree = {
            AppResult.Success(
                listOf(
                    testFolder(1L, "여행", children = listOf(testFolder(11L, "제주도", parentId = 1L))),
                    testFolder(2L, "맛집", children = listOf(testFolder(21L, "성수동", parentId = 2L))),
                )
            )
        }
    }

    @Test
    fun 폴더를_골라_링크를_만들면_만든_링크와_복사_공유_버튼이_보인다() {
        openShareSheet()
        selectFolder()
        generateButton().assertIsEnabled()

        clickGenerate()

        screen.text(checkNotNull(buildInvitationLink("token-11"))).assertIsDisplayed()
        screen.text(screen.string(R.string.share_bottom_sheet_copy_link)).assertIsDisplayed()
        screen.text(screen.string(R.string.share_bottom_sheet_share_link)).assertIsDisplayed()
        assertEquals(listOf("makeInvitationLink:11"), screen.callsOf("makeInvitationLink"))
        assertEquals(
            listOf(AnalyticsEvent.FolderShared(ShareMethod.DEEPLINK)),
            screen.analyticsEvents.filterIsInstance<AnalyticsEvent.FolderShared>(),
        )
    }

    @Test
    fun 링크를_만들지_못하면_안내가_닫힌_뒤_다시_만들_수_있다() {
        screen.folderRepository.onMakeInvitationLink = { AppResult.Failure(DataError.Network.NO_INTERNET) }
        openShareSheet()
        selectFolder()

        clickGenerate()

        // 안내가 보이는 동안에는 다시 만들 수 없음
        val failureMessage = screen.string(R.string.share_bottom_sheet_generation_failed)
        screen.text(failureMessage).assertIsDisplayed()
        generateButton().assertIsNotEnabled()

        // 안내는 3초 뒤에 스스로 닫힘
        compose.mainClock.advanceTimeBy(FAILURE_MESSAGE_MILLIS)
        compose.waitForIdle()
        compose.onAllNodesWithText(failureMessage).assertCountEquals(0)
        assertEquals(ShareLinkState.None, screen.state.shareSheet?.link)

        screen.folderRepository.onMakeInvitationLink = { AppResult.Success("retried") }
        clickGenerate()

        screen.text(checkNotNull(buildInvitationLink("retried"))).assertIsDisplayed()
        assertEquals(2, screen.callsOf("makeInvitationLink").size)
    }

    /** 상위 폴더 목록의 플로팅 메뉴에서 공유 시트를 엽니다. */
    private fun openShareSheet() {
        screen.launch()
        screen.openFloatingMenu()
        screen.click(screen.string(R.string.file_floating_menu_share_folder))
    }

    /** 여행 폴더 아래의 제주도 폴더를 골라 적용합니다. */
    private fun selectFolder() {
        screen.click(screen.string(R.string.share_bottom_sheet_folder_placeholder))
        screen.click("여행")
        screen.click("제주도")
        screen.click(screen.string(R.string.share_bottom_sheet_apply))
    }

    private fun generateButton() =
        screen.text(screen.string(R.string.share_bottom_sheet_generate_link))

    private fun clickGenerate() =
        screen.click(screen.string(R.string.share_bottom_sheet_generate_link))

    private companion object {
        /** 안내가 보이는 3초에 사라지는 애니메이션 시간을 더한 값입니다. */
        const val FAILURE_MESSAGE_MILLIS = 4_000L
    }
}
