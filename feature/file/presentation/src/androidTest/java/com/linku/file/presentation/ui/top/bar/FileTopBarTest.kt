package com.linku.file.presentation.ui.top.bar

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
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.file.domain.model.ParentFolderSort
import com.linku.file.presentation.viewmodel.folder.state.FileNavigationState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 파일 상단 바가 상태 바 높이만큼만 높아지는지 검증합니다. */
@RunWith(AndroidJUnit4::class)
class FileTopBarTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun 높이는_168dp에_상태_바_높이를_더한_값이다() {
        var inset by mutableStateOf(0.dp)
        compose.setContent {
            WithWindowInsets(statusBar = inset) {
                ThemeProvider {
                    Box(Modifier.testTag(BAR)) {
                        FileTopBar(
                            location = FileNavigationState.PersonalTop,
                            parentFolders = emptyList(),
                            subFolders = emptyList(),
                            categoryColorMap = emptyMap(),
                            topMenuExpanded = false,
                            bottomMenuExpanded = false,
                            parentFolderSort = ParentFolderSort.NAME,
                            personalScopeLabel = "나의 폴더",
                            sharedScopeLabel = "공유폴더",
                            sharedListScopeLabel = null,
                            onTopMenuExpandedChange = {},
                            onBottomMenuExpandedChange = {},
                            onParentFolderClick = {},
                            onSubFolderClick = {},
                            onParentFolderSortSelected = {},
                            onSearchClick = {},
                            onSelectPersonalScope = {},
                            onSelectSharedScope = {},
                        )
                    }
                }
            }
        }

        listOf(24.dp, 38.dp, 52.dp).forEach {
            inset = it
            val height = compose.onNodeWithTag(BAR).getUnclippedBoundsInRoot().height
            assertEquals((168.dp + it).value, height.value, 1f)
        }
    }

    private companion object {
        const val BAR = "bar"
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
