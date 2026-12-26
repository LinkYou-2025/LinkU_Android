package com.linku.curation.presentation.ui.recommend_list

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.curation.domain.model.LinkType
import com.linku.curation.domain.model.RecommendLink
import com.linku.core.designsystem.theme.ThemeProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 큐레이션은 링크 종류와 원본을 유지하고 공통 카드의 더보기 메뉴를 숨깁니다. */
@RunWith(AndroidJUnit4::class)
class CurationRecommendedLinksPagerTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun passesOriginalLinksAndUsesWebsiteLabelForExternalBlankDomain() {
        val saved = RecommendLink(
            userLinkuId = 207L,
            title = "저장한 링크",
            url = "https://example.com/saved",
            imageUrl = "",
            domain = "BLOG",
            domainImageUrl = "",
            categories = listOf("태그1", "태그2", "태그3"),
            type = LinkType.Internal(207L),
        )
        val external = saved.copy(
            userLinkuId = null,
            title = "외부 추천",
            domain = "",
            url = "https://example.com/external",
            type = LinkType.External("https://example.com/external"),
        )
        val opened = mutableListOf<RecommendLink>()
        compose.setContent {
            ThemeProvider {
                CurationRecommendedLinksPager(
                    links = listOf(saved, external),
                    linksPerPage = 2,
                    onLinkClick = { opened.add(it) },
                )
            }
        }

        compose.onNodeWithContentDescription("더보기").assertDoesNotExist()
        compose.onNodeWithText("태그3").assertDoesNotExist()
        compose.onNodeWithText("웹사이트").assertIsDisplayed()
        compose.onNodeWithText(saved.title).performClick()
        compose.onNodeWithText(external.title).performClick()
        compose.runOnIdle { assertEquals(listOf(saved, external), opened) }
    }
}
