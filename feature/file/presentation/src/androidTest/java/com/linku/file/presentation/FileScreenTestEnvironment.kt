package com.linku.file.presentation

import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.domain.analytics.AnalyticsEvent
import com.linku.core.domain.analytics.AnalyticsLogger
import com.linku.core.domain.repository.FakeCategoryRepository
import com.linku.core.domain.usecase.FakeAuthPreference
import com.linku.core.domain.usecase.FakeUserRepository
import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.file.domain.repository.FakeFolderRepository
import com.linku.file.domain.usecase.GetFolderLinksUseCase
import com.linku.file.presentation.viewmodel.state.FileState

/**
 * 가짜 저장소로 만든 실제 [FileViewModel]에 파일 화면을 연결해 띄우고 조작합니다.
 *
 * @param compose 화면을 띄울 테스트 규칙
 */
internal class FileScreenTestEnvironment(
    private val compose: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity>,
) {
    val folderRepository = FakeFolderRepository()

    /** 기록된 분석 이벤트 */
    val analyticsEvents = mutableListOf<AnalyticsEvent>()

    private val viewModel by lazy {
        FileViewModel(
            categoryRepository = FakeCategoryRepository(),
            folderRepository = folderRepository,
            userRepository = FakeUserRepository(
                recoverResponse = Result.failure(IllegalStateException()),
                onGetUserInfo = { Result.failure(IllegalStateException()) },
            ),
            authPreference = FakeAuthPreference(onGetUserId = { 1L }),
            getFolderLinksUseCase = GetFolderLinksUseCase(folderRepository),
            analyticsLogger = object : AnalyticsLogger {
                override fun log(event: AnalyticsEvent) {
                    analyticsEvents += event
                }
            },
        )
    }

    val state: FileState get() = viewModel.state.value

    /** 파일 화면을 띄웁니다. 저장소의 결과는 이 함수를 부르기 전에 정합니다. */
    fun launch() {
        compose.setContent {
            ThemeProvider {
                FileScreen(
                    fileViewModel = viewModel,
                    onLinkClick = {},
                    onSharedLinkClick = {},
                    onSearchOpen = {},
                )
            }
        }
        compose.waitForIdle()
    }

    fun string(@StringRes id: Int, vararg args: Any): String = compose.activity.getString(id, *args)

    /** 화면에 [text]가 하나만 보일 때 그 노드를 찾습니다. */
    fun text(text: String): SemanticsNodeInteraction = compose.onNodeWithText(text)

    /** [text]가 하나만 보일 때 누르고, 화면에 반영될 때까지 기다립니다. */
    fun click(text: String) {
        text(text).performClick()
        compose.waitForIdle()
    }

    /** 플로팅 메뉴를 펼칩니다. */
    fun openFloatingMenu() {
        compose.onNodeWithContentDescription(string(R.string.file_floating_menu_open_description))
            .performClick()
        compose.waitForIdle()
    }

    /** 공유폴더 상세의 메뉴를 펼칩니다. */
    fun openDetailMenu() {
        val label = string(R.string.shared_folder_detail_more_description)

        // 메뉴 버튼은 보이는 문구 없이 클릭 동작의 이름만 접근성 서비스에 알림
        val hasMenuLabel = SemanticsMatcher("클릭 동작의 이름이 '$label'") { node ->
            node.config.getOrNull(SemanticsActions.OnClick)?.label == label
        }
        compose.onNode(hasMenuLabel).performClick()
        compose.waitForIdle()
    }

    /** 지금까지 기록한 폴더 저장소 호출 가운데 [name]으로 시작하는 것만 반환합니다. */
    fun callsOf(name: String): List<String> =
        folderRepository.calls.filter { it.substringBefore(':') == name }
}

/** 테스트에 사용할 폴더를 만듭니다. */
internal fun testFolder(
    id: Long,
    name: String,
    parentId: Long = 0L,
    children: List<FolderSimpleInfo> = emptyList(),
) = FolderSimpleInfo(
    folderId = id,
    folderName = name,
    parentFolderId = parentId,
    isBookmarked = false,
    children = children,
)
