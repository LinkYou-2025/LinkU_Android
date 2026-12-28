package com.linku.home.presentation.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linku.core.domain.model.alarm.AlarmDetail
import com.linku.core.designsystem.theme.LocalColorTheme
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.home.presentation.component.NoticeTitleSection
import com.linku.home.presentation.component.markdown.LinkUMarkdownText
import com.linku.home.presentation.model.NoticeState
import com.linku.home.presentation.ui.alarm.component.AlarmTopBar
import com.linku.home.presentation.viewmodel.NoticeViewModel

@Composable
internal fun NoticeScreen(
    onBack: () -> Unit,
    viewModel: NoticeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    BackHandler {
        onBack()
    }

    NoticeScreenContent(
        onBack = onBack,
        state = state
    )
}

@Composable
fun NoticeScreenContent(
    modifier: Modifier = Modifier,
    state: NoticeState,
    onBack: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LocalColorTheme.current.white)
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 15.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AlarmTopBar(
            onBack = onBack,
            topText = "시스템/공지"
        )

        Spacer(Modifier.height(40.dp))

        NoticeTitleSection(
            title = state.detail.title,
            noticeDate = state.detail.noticeDate
        )

        Spacer(Modifier.height(12.dp))

        HorizontalDivider(color = LocalColorTheme.current.gray[300])

        Spacer(Modifier.height(23.dp))

        LinkUMarkdownText(
            text = state.detail.content,
            modifier = Modifier.fillMaxSize(),
            color = LocalColorTheme.current.gray[800],
            fontSize = 15.sp
        )
    }

}

@Preview(showBackground = true)
@Composable
private fun NoticeScreenPreview() {
    LinkuPreview {
        NoticeScreenContent(
            state = NoticeState(
                detail = AlarmDetail(
                    title = "링큐 서비스 점검 안내",
                    noticeDate = "2024.03.15"
                )
            ),
            onBack = {}
        )
    }
}
