package com.linku.component

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.R
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.navigation.LinkuNavigationItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 하단 바가 탭과 추가 버튼의 정보를 접근성에 전달하고, 인셋만큼만 높아지는지 검증합니다. */
@RunWith(AndroidJUnit4::class)
class LinkuNavigationBarTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun 현재_탭만_선택_상태로_알린다() {
        var currentTab by mutableStateOf<LinkuNavigationItem?>(null)
        compose.setContent {
            ThemeProvider {
                LinkuNavigationBar(
                    currentLinkuNavigationItem = currentTab,
                    onNavigate = {},
                    onFABClick = {},
                )
            }
        }

        (listOf(null) + LinkuNavigationItem.entries).forEach { selected ->
            currentTab = selected
            LinkuNavigationItem.entries.forEach { item ->
                val tab = compose.onNodeWithText(item.title).assert(hasRole(Role.Tab))
                if (item == selected) tab.assertIsSelected() else tab.assertIsNotSelected()
            }
        }
    }

    @Test
    fun 탭을_누르면_이미_선택된_탭이어도_누른_탭을_전달한다() {
        val clicked = mutableListOf<LinkuNavigationItem>()
        compose.setContent {
            ThemeProvider {
                LinkuNavigationBar(
                    currentLinkuNavigationItem = LinkuNavigationItem.HOME,
                    onNavigate = { clicked += it },
                    onFABClick = {},
                )
            }
        }

        LinkuNavigationItem.entries.forEach { compose.onNodeWithText(it.title).performClick() }

        compose.runOnIdle { assertEquals(LinkuNavigationItem.entries.toList(), clicked) }
    }

    @Test
    fun 추가_버튼은_이름이_있는_버튼이고_탭_이동과_따로_동작한다() {
        var addCount = 0
        var tabCount = 0
        compose.setContent {
            ThemeProvider {
                LinkuNavigationBar(
                    currentLinkuNavigationItem = LinkuNavigationItem.HOME,
                    onNavigate = { tabCount++ },
                    onFABClick = { addCount++ },
                )
            }
        }

        compose.onNodeWithContentDescription(compose.activity.getString(R.string.navigation_add_link))
            .assert(hasRole(Role.Button))
            .assertHasClickAction()
            .performClick()

        compose.runOnIdle {
            assertEquals(1, addCount)
            assertEquals(0, tabCount)
        }
    }

    @Test
    fun 높이는_70dp에_시스템_내비게이션_바_인셋을_더한_값이다() {
        var inset by mutableStateOf(0.dp)
        compose.setContent {
            WithWindowInsets(navigationBar = inset) {
                ThemeProvider {
                    Box(Modifier.testTag(BAR)) {
                        LinkuNavigationBar(
                            currentLinkuNavigationItem = LinkuNavigationItem.HOME,
                            onNavigate = {},
                            onFABClick = {},
                        )
                    }
                }
            }
        }

        listOf(0.dp, 24.dp, 48.dp).forEach {
            inset = it
            val height = compose.onNodeWithTag(BAR).getUnclippedBoundsInRoot().height
            assertEquals((70.dp + it).value, height.value, 1f)
        }
    }

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    private companion object {
        const val BAR = "bar"
    }
}

/**
 * 기기와 상관없이 정해 둔 인셋을 받는 창에 [content]를 그립니다.
 *
 * @param navigationBar 시스템 내비게이션 바의 높이
 * @param content 인셋을 받을 내용
 */
@Composable
private fun WithWindowInsets(
    navigationBar: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val insets = with(LocalDensity.current) {
        WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, navigationBar.roundToPx()))
            .build()
    }
    DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets), content)
}
