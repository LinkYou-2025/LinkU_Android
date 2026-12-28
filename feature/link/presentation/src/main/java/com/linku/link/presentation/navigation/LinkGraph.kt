package com.linku.link.presentation.navigation

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.linku.core.domain.model.CategoryType
import com.linku.core.domain.model.EmotionType
import com.linku.core.navigation.LinkuRoute
import com.linku.core.presentation.mvi.ObserveAsEvents
import com.linku.core.presentation.util.toImageUrl
import com.linku.core.designsystem.category.fixedColorStyle
import com.linku.core.designsystem.category.toCategoryColorStyleMap
import com.linku.core.designsystem.theme.color.CategoryColorStyle
import com.linku.link.presentation.component.LinkCategoryOption
import com.linku.link.presentation.model.AIArticleAction
import com.linku.link.presentation.screen.LinkDetailLoadErrorScreen
import com.linku.link.presentation.screen.LinkDetailLoadingScreen
import com.linku.link.presentation.screen.LinkDetailScreen
import com.linku.link.presentation.screen.SaveLinkScreen
import com.linku.link.presentation.screen.SharedLinkDetailScreen
import com.linku.link.presentation.util.toTempFile
import com.linku.link.presentation.viewmodel.AIArticleViewModel
import com.linku.link.presentation.viewmodel.LinkDetailAction
import com.linku.link.presentation.viewmodel.LinkDetailViewModel
import com.linku.link.presentation.viewmodel.SaveLinkAction
import com.linku.link.presentation.viewmodel.SaveLinkEvent
import com.linku.link.presentation.viewmodel.SaveLinkViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

/**
 * 링크 저장, 링크 상세, 공유폴더 링크 상세 화면을 내비게이션 그래프에 등록합니다.
 *
 * 화면은 각자의 백스택 항목에서 ViewModel을 얻습니다. 링크를 수정하거나 삭제한 결과는 저장소가 다른 화면에
 * 알리므로 콜백으로 넘기지 않습니다.
 *
 * @param navigator 화면 전환에 사용할 내비게이션 컨트롤러
 */
fun NavGraphBuilder.linkGraph(navigator: NavHostController) {
    composable(
        route = LinkRoute.SAVE_LINK_PATTERN,
        arguments = saveLinkArguments(),
    ) { backStackEntry ->
        val context = LocalContext.current
        val viewModel: SaveLinkViewModel = hiltViewModel(backStackEntry)
        val state by viewModel.state.collectAsStateWithLifecycle()

        // 화면이 열린 채 새 URL을 받으면 같은 항목의 인자만 바뀌므로 ViewModel에 다시 전달
        val receivedUrl = backStackEntry.saveLinkUrl
        LaunchedEffect(receivedUrl) {
            viewModel.onAction(SaveLinkAction.OnUrlReceive(receivedUrl))
        }

        var toastMessage by remember { mutableStateOf<String?>(null) }
        ObserveAsEvents(viewModel.events) { event ->
            when (event) {
                is SaveLinkEvent.NavigateToLinkDetail -> {
                    navigator.navigate(LinkRoute.linkDetail(event.userLinkuId)) {
                        popUpTo(LinkuRoute.HOME)
                        launchSingleTop = true
                    }
                }

                is SaveLinkEvent.ShowToast -> toastMessage = event.message
            }
        }

        SaveLinkScreen(
            state = state,
            onAction = viewModel::onAction,
            toastMessage = toastMessage,
            onToastDismiss = { toastMessage = null },
            onImageLoadFailed = {
                Toast.makeText(
                    context,
                    "이미지 로드에 실패했습니다.",
                    Toast.LENGTH_SHORT,
                ).show()
            },
            onBack = { navigator.popBackStack() },
        )
    }

    composable(
        route = LinkRoute.LINK_DETAIL_PATTERN,
        arguments = listOf(
            navArgument(LinkRoute.ARG_USER_LINKU_ID) {
                type = NavType.LongType
            }
        )
    ) { backStackEntry ->
        val context = LocalContext.current
        val detailCoroutineScope = rememberCoroutineScope()

        val userLinkuId = backStackEntry.arguments
            ?.takeIf { it.containsKey(LinkRoute.ARG_USER_LINKU_ID) }
            ?.getLong(LinkRoute.ARG_USER_LINKU_ID)
            ?.takeIf { it > 0L }
            ?: return@composable

        val viewModel: LinkDetailViewModel = hiltViewModel(backStackEntry)
        val state by viewModel.state.collectAsStateWithLifecycle()
        val aiArticleViewModel: AIArticleViewModel = hiltViewModel(backStackEntry)
        val aiArticleState by aiArticleViewModel.state.collectAsStateWithLifecycle()

        var selectedDetailImageUri by rememberSaveable(userLinkuId) {
            mutableStateOf<Uri?>(null)
        }

        val detailImagePicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri: Uri? ->
            selectedDetailImageUri = uri
        }

        val linkEditCategories = state.categories
        val fallbackCategoryColorStyle = CategoryColorStyle.DEFAULT

        // 기존 공통 매핑을 읽기 전용으로 재사용해 서버의 네 가지 색상 단계를 보존합니다.
        val categoryColorMap = remember(linkEditCategories) {
            runCatching {
                linkEditCategories.toCategoryColorStyleMap()
            }.getOrDefault(emptyMap())
        }

        // 실제 ID와 표현을 함께 쓰는 LinkCategoryOption은 core로 옮기면 design과 순환합니다.
        // domain 분리 시 데이터와 표현의 경계를 다시 검토합니다. 원본 목록 순서와 ID는 유지합니다.
        val categoryOptions = remember(
            linkEditCategories,
            categoryColorMap,
            fallbackCategoryColorStyle,
        ) {
            linkEditCategories.map { category ->
                LinkCategoryOption(
                    id = category.categoryId,
                    name = category.categoryName,
                    colorStyle = categoryColorMap[category.categoryName]
                        ?: fallbackCategoryColorStyle,
                )
            }
        }

        val linkDetail = state.linkDetail

        LaunchedEffect(
            linkDetail?.keyword,
            linkDetail?.summary,
        ) {
            aiArticleViewModel.onAction(
                AIArticleAction.OnLinkContentChange(
                    keyword = linkDetail?.keyword,
                    summary = linkDetail?.summary,
                ),
            )
        }

        when {
            linkDetail != null -> {
                LinkDetailScreen(
                    userLinkuId = userLinkuId,
                    linkTitle = linkDetail.title,
                    categoryId = linkDetail.categoryId,
                    emotion = EmotionType.fromValue(linkDetail.emotionId)?.tagName ?: "감정",
                    situationId = linkDetail.situationId,
                    jobId = state.jobId,
                    linkUrl = linkDetail.linku,
                    imageUrl = linkDetail.linkuImageUrl.toImageUrl(),
                    selectedImageUri = selectedDetailImageUri,
                    memo = linkDetail.memo.orEmpty(),
                    tags = aiArticleState.displayTags,
                    aiSummary = aiArticleState.displaySummary,
                    isAiArticleLoading = aiArticleState.isLoading,
                    aiArticleErrorMessage = aiArticleState.errorMessage,
                    onRequestAiArticle = { requestedId ->
                        aiArticleViewModel.onAction(AIArticleAction.OnSummaryRequest(requestedId))
                    },
                    onClearAiArticleError = {
                        aiArticleViewModel.onAction(AIArticleAction.OnErrorShown)
                    },
                    categoryOptions = categoryOptions,
                    onBack = {
                        navigator.popBackStack()
                    },
                    onPickImage = {
                        detailImagePicker.launch("image/*")
                    },
                    onDiscardSelectedImage = {
                        selectedDetailImageUri = null
                    },
                    onSubmitEdit = { title, memo, categoryId, emotionId, situationIdToUpdate ->
                        detailCoroutineScope.launch {
                            val selectedTempImage = runCatching {
                                withContext(Dispatchers.IO) {
                                    selectedDetailImageUri?.toTempFile(context)
                                }
                            }.getOrElse { error ->
                                Timber.tag("LinkDetail").e(error, "selected image conversion failed")
                                viewModel.onAction(LinkDetailAction.OnImageReadFail)
                                return@launch
                            }

                            viewModel.onAction(
                                LinkDetailAction.OnEditSubmit(
                                    image = selectedTempImage,
                                    title = title,
                                    memo = memo,
                                    categoryId = categoryId,
                                    emotionId = emotionId,
                                    situationIdToUpdate = situationIdToUpdate,
                                ),
                            )
                        }
                    },
                    onDeleteLink = { viewModel.onAction(LinkDetailAction.OnDeleteConfirm) },
                    events = viewModel.events,
                )
            }

            state.isLoadFailed -> {
                LinkDetailLoadErrorScreen(
                    onBack = {
                        navigator.popBackStack()
                    },
                    onRetry = { viewModel.onAction(LinkDetailAction.OnRetryClick) },
                )
            }

            else -> {
                LinkDetailLoadingScreen(
                    onBack = {
                        navigator.popBackStack()
                    },
                )
            }
        }
    }

    composable(
        route = LinkRoute.SHARED_LINK_DETAIL_PATTERN,
        arguments = sharedLinkDetailArguments(),
    ) { backStackEntry ->
        val sharedLink = remember(backStackEntry) { backStackEntry.sharedLinkDetailArgs() }

        // 서버 카테고리 목록은 소유자별로 다를 수 있어, 고정된 16종 카테고리
        // 마스터(CategoryType)로 categoryId를 이름·색상에 매핑합니다.
        val categoryType = sharedLink.categoryId?.let(CategoryType::fromId)

        SharedLinkDetailScreen(
            linkTitle = sharedLink.title,
            linkUrl = sharedLink.url,
            imageUrl = sharedLink.imageUrl,
            tags = sharedLink.tags,
            categoryName = categoryType?.tagName ?: "카테고리",
            categoryColorStyle = categoryType?.fixedColorStyle ?: CategoryColorStyle.DEFAULT,
            onBack = { navigator.popBackStack() },
        )
    }
}
