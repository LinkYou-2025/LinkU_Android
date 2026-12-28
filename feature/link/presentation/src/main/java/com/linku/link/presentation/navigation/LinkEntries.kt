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
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.linku.core.domain.model.category.CategoryType
import com.linku.core.domain.model.link.EmotionType
import com.linku.core.navigation.AppNavigator
import com.linku.core.navigation.key.LinkDetailKey
import com.linku.core.navigation.key.SaveLinkKey
import com.linku.core.navigation.key.SharedLinkDetailKey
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

/** 링크 저장 화면의 구분자 */
private const val SAVE_LINK_CONTENT_KEY = "SaveLink"

/**
 * 링크 저장, 링크 상세, 공유폴더 링크 상세 화면을 등록합니다.
 *
 * 화면마다 자기 ViewModel을 얻습니다. 링크를 수정하거나 삭제한 결과는 저장소가 다른 화면에
 * 알리므로 콜백으로 넘기지 않습니다.
 *
 * @param navigator 화면을 열고 닫을 때 사용하는 [AppNavigator]
 */
fun EntryProviderScope<NavKey>.linkEntries(navigator: AppNavigator) {
    // 새 URL을 받아도 작성하던 화면과 ViewModel이 남도록 URL과 무관한 구분자를 사용
    entry<SaveLinkKey>(clazzContentKey = { SAVE_LINK_CONTENT_KEY }) { key ->
        val context = LocalContext.current
        val viewModel: SaveLinkViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()

        // 화면이 열린 채 새 URL을 받으면 키의 URL만 바뀌므로 ViewModel에 다시 전달
        LaunchedEffect(key.url) {
            viewModel.onAction(SaveLinkAction.OnUrlReceive(key.url))
        }

        var toastMessage by remember { mutableStateOf<String?>(null) }
        ObserveAsEvents(viewModel.events) { event ->
            when (event) {
                is SaveLinkEvent.NavigateToLinkDetail -> navigator.finishSaveLink(event.userLinkuId)

                is SaveLinkEvent.ShowToast -> toastMessage = event.message.asString(context)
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
            onBack = { navigator.goBack() },
        )
    }

    entry<LinkDetailKey> { key ->
        val context = LocalContext.current
        val detailCoroutineScope = rememberCoroutineScope()

        val userLinkuId = key.userLinkuId
        val viewModel = hiltViewModel<LinkDetailViewModel, LinkDetailViewModel.Factory> { factory ->
            factory.create(userLinkuId)
        }
        val state by viewModel.state.collectAsStateWithLifecycle()
        val aiArticleViewModel: AIArticleViewModel = hiltViewModel()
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
                    aiArticleErrorMessage = aiArticleState.errorMessage?.asString(),
                    onRequestAiArticle = { requestedId ->
                        aiArticleViewModel.onAction(AIArticleAction.OnSummaryRequest(requestedId))
                    },
                    onClearAiArticleError = {
                        aiArticleViewModel.onAction(AIArticleAction.OnErrorShown)
                    },
                    categoryOptions = categoryOptions,
                    onBack = {
                        navigator.goBack()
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
                        navigator.goBack()
                    },
                    onRetry = { viewModel.onAction(LinkDetailAction.OnRetryClick) },
                )
            }

            else -> {
                LinkDetailLoadingScreen(
                    onBack = {
                        navigator.goBack()
                    },
                )
            }
        }
    }

    entry<SharedLinkDetailKey> { key ->
        // 서버 카테고리 목록은 소유자별로 다를 수 있어, 고정된 16종 카테고리
        // 마스터(CategoryType)로 categoryId를 이름·색상에 매핑합니다.
        val categoryType = key.categoryId?.let(CategoryType::fromId)

        SharedLinkDetailScreen(
            linkTitle = key.title,
            linkUrl = key.url,
            imageUrl = key.imageUrl,
            tags = key.tags,
            categoryName = categoryType?.tagName ?: "카테고리",
            categoryColorStyle = categoryType?.fixedColorStyle ?: CategoryColorStyle.DEFAULT,
            onBack = { navigator.goBack() },
        )
    }
}
