package com.linku.file.presentation.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.domain.model.link.LinkItemInfo
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.theme.color.CategoryColorStyle
import com.linku.file.presentation.ui.bottom.sheet.LinkCategorizationLinkItem
import com.linku.file.presentation.ui.item.LinkItemLayout
import com.linku.file.presentation.ui.link.SaveLinkResultScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 같은 입력을 실제 카드와 분류 시트 행에 전달하고, 편집 메뉴는 저장 콜백까지 확인합니다. */
@RunWith(AndroidJUnit4::class)
class LinkDisplayMappingTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun 카드와_분류_시트가_www와_로고_없는_호스트를_표시하고_파싱_실패만_대체한다() {
        val url = mutableStateOf("  //WWW.TISTORY.COM:443/post  ")
        compose.setContent {
            ThemeProvider {
                val link = LinkItemInfo(
                    userLinkuId = 42L,
                    parentFolderId = 2L,
                    title = "저장한 링크",
                    url = url.value,
                    linkuImageUrl = null,
                    createdAt = null,
                )
                Column {
                    LinkItemLayout(modifier = Modifier.width(181.dp), link = link)
                    LinkCategorizationLinkItem(link, selected = false, onSelectionChange = {})
                }
            }
        }

        fun assertBoth(text: String) {
            compose.onAllNodesWithText(text, useUnmergedTree = true).assertCountEquals(2)
        }

        assertBoth("www.tistory.com")
        compose.runOnIdle { url.value = "unknown.example/path" }
        assertBoth("unknown.example")
        compose.runOnIdle { url.value = "not a domain" }
        assertBoth("도메인")
    }

    @Test
    fun 수정_완료_시에만_이름으로_찾은_ID를_전달하고_미등록_카테고리는_null로_남긴다() {
        val submissions = mutableListOf<Pair<Long?, Long?>>()
        val styles = CategoryColorStyle.categoryStyleList
        // 첫 번째 옵션의 이름, 색상 인덱스, 고정 카테고리 ID가 서로 다른 경우입니다.
        val categories = linkedMapOf("IT·개발" to styles[1], "맞춤 분류" to styles[2])
        compose.setContent {
            ThemeProvider {
                SaveLinkResultScreen(
                    link = null,
                    categoryColorMap = categories,
                    onOpenLink = {},
                    onRequestAiSummary = {},
                    onSubmitEdit = { _, _, categoryId, emotionId -> submissions.add(categoryId to emotionId) },
                )
            }
        }

        fun click(text: String) {
            compose.onNodeWithText(text).performClick()
        }

        click("수정")
        click("카테고리")
        click("IT·개발")
        click("감정")
        click("평온")
        compose.runOnIdle { assertEquals(0, submissions.size) }
        click("완료")
        compose.runOnIdle { assertEquals(listOf(4L to 2L), submissions) }

        click("수정")
        click("IT·개발")
        click("맞춤 분류")
        click("완료")
        compose.runOnIdle { assertEquals(listOf(4L to 2L, null to 2L), submissions) }
    }
}
