package com.linku.home.presentation.screen

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.linku.core.domain.model.LinkSimpleInfo
import com.linku.core.domain.model.SituationOptions
import com.linku.core.presentation.util.toImageUrl
import com.linku.core.designsystem.R as DesignR
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.card.LinkCardItem
import com.linku.core.designsystem.card.LinkCardItemSkeleton
import com.linku.core.designsystem.component.CustomToastMessage
import com.linku.core.designsystem.component.SkeletonBox
import com.linku.core.designsystem.component.TimedCustomToastMessage
import com.linku.home.presentation.HomeViewModel
import com.linku.home.presentation.R
import com.linku.home.presentation.component.ClipboardLinkPasteBanner
import com.linku.home.presentation.model.RecentLinksUiState
import com.linku.home.presentation.ui.home.bar.HomeTopBar
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** 최초 목록 로딩 중 화면에 배치할 링크 카드 스켈레톤 개수입니다. */
private const val HOME_LINK_SKELETON_COUNT = 3

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    homeViewModel: HomeViewModel,
    userName: String,
    isNicknameLoading: Boolean = false,
    recommendedLinks: LazyPagingItems<LinkSimpleInfo>,
    recentLinksUiState: RecentLinksUiState,
    isRecommendMode: Boolean,
    onRecommendRequest: (
        emotionId: Long,
        situationId: Long,
    ) -> Unit,
    onExitRecommendMode: () -> Unit,
    needMoreForRecommendation: Boolean,
    jobId: Long,
    onLinkClick: (userLinkuId: Long) -> Unit,
    onDeleteLink: (
        userLinkuId: Long,
        onSuccess: () -> Unit,
        onFailed: (Throwable) -> Unit,
    ) -> Unit,
    onNavigateToSaveLink: (url: String) -> Unit,
    onAlarmClick: () -> Unit,
    onSearchOpen: () -> Unit,
) {
    val colors = MaterialTheme.linkuColors
    val recentLinks = recentLinksUiState.links

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        homeViewModel.refreshHomeData()
    }

    // 시스템 바 숨김/복원은 MainScreen의 EdgeToEdgeSystemBars(hideSystemBars) 한 곳에서만 처리함
    // (MainApp.kt가 로그인 성공 시 edgeToEdgeSystemBars=false로 되돌림).

    var openedDeleteMenuId by remember { mutableStateOf<Long?>(null) }

    // 알림 읽지 않음 여부 갱신
    LaunchedEffect(Unit) {
        homeViewModel.refreshUnreadAlarm()
    }
    val listState = rememberLazyListState()

    val recommendationRefreshState = recommendedLinks.loadState.refresh

    val recommendationAppendState = recommendedLinks.loadState.append

    val isInitialRecommendationLoading =
        isRecommendMode &&
                recommendationRefreshState is LoadState.Loading &&
                recommendedLinks.itemCount == 0

    val isAppendRecommendationLoading =
        isRecommendMode &&
                recommendationAppendState is LoadState.Loading

    val initialRecommendationError = recommendationRefreshState as? LoadState.Error

    val appendRecommendationError = recommendationAppendState as? LoadState.Error

    var hasObservedRecommendationRefreshLoading by remember { mutableStateOf(false) }
    var isEmptyRecommendationToastVisible by remember { mutableStateOf(false) }
    var deletingLinkId by remember { mutableStateOf<Long?>(null) }
    var deleteToastMessage by remember { mutableStateOf("") }
    var isDeleteToastVisible by remember { mutableStateOf(false) }

    val deleteSuccessMessage = stringResource(R.string.link_delete_success)
    val deleteFailureMessage = stringResource(R.string.link_delete_failure)

    /**
     * 하나의 삭제 요청만 전달하고, 결과에 맞춰 홈 목록과 사용자 피드백을 갱신합니다.
     */
    val requestLinkDeletion: (Long, Boolean) -> Unit =
        { userLinkuId, shouldRefreshRecommendedLinks ->
            openedDeleteMenuId = null

            if (deletingLinkId == null) {
                deletingLinkId = userLinkuId

                onDeleteLink(
                    userLinkuId,
                    {
                        homeViewModel.onLinkDeleted(userLinkuId)

                        if (shouldRefreshRecommendedLinks) {
                            recommendedLinks.refresh()
                        }

                        deletingLinkId = null
                        isEmptyRecommendationToastVisible = false
                        deleteToastMessage = deleteSuccessMessage
                        isDeleteToastVisible = true
                    },
                    { _ ->
                        deletingLinkId = null
                        isEmptyRecommendationToastVisible = false
                        deleteToastMessage = deleteFailureMessage
                        isDeleteToastVisible = true
                    },
                )
            }
        }

    /*
     * 새 추천 요청의 Loading을 실제로 관찰한 뒤 NotLoading으로 바뀐 경우만 완료로 판단합니다.
     * PagingData가 교체되기 전 잠깐 나타나는 기존 NotLoading + 0건 상태를 빈 결과로 오인하지 않습니다.
     */
    LaunchedEffect(
        isRecommendMode,
        needMoreForRecommendation,
        recommendationRefreshState,
        recommendedLinks.itemCount,
    ) {
        when {
            !isRecommendMode || needMoreForRecommendation -> {
                hasObservedRecommendationRefreshLoading = false
                isEmptyRecommendationToastVisible = false
            }

            recommendationRefreshState is LoadState.Loading -> {
                hasObservedRecommendationRefreshLoading = true
                isEmptyRecommendationToastVisible = false
            }

            recommendationRefreshState is LoadState.Error -> {
                hasObservedRecommendationRefreshLoading = false
                isEmptyRecommendationToastVisible = false
            }

            recommendationRefreshState is LoadState.NotLoading &&
                hasObservedRecommendationRefreshLoading -> {
                isEmptyRecommendationToastVisible = recommendedLinks.itemCount == 0
                hasObservedRecommendationRefreshLoading = false

                // 결과가 비어 있으면 목록이 표시되지 않으므로 노출로 집계하지 않습니다.
                if (recommendedLinks.itemCount > 0) {
                    homeViewModel.onRecommendationShown()
                }
            }
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { isScrolling ->
                if (isScrolling) {
                    openedDeleteMenuId = null
                }
            }
    }

    val coroutineScope = rememberCoroutineScope()

    var selectedEmotion by remember { mutableStateOf<Long?>(null) }
    var selectedTask by remember { mutableStateOf<Long?>(null) }

    // 홈 백스택 복귀 첫 composition부터 이전 접힘 상태를 복원해 재접힘 애니메이션을 방지합니다.
    var isTopBarLockedCollapsed by rememberSaveable { mutableStateOf(false) }

    // 직업별 상황 리스트
    val jobSituations = remember(jobId) { SituationOptions.situationsFor(jobId) }

    val density = LocalDensity.current
    val collapseThresholdDp = remember { 20.dp }

    var hasRequestedRecommend by remember { mutableStateOf(false) }

    LaunchedEffect(isRecommendMode) {
        if (isRecommendMode) {
            isTopBarLockedCollapsed = true
            hasRequestedRecommend = true

            // sticky header인 0번 탑바를 기준으로 맞춰 제목이 탑바 아래에 배치되도록 합니다.
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(
        listState.firstVisibleItemIndex,
        listState.firstVisibleItemScrollOffset,
        density
    ) {
        val scrollOffsetDp = with(density) {
            listState.firstVisibleItemScrollOffset.toDp()
        }

        val shouldCollapse =
            listState.firstVisibleItemIndex > 0 ||
                    scrollOffsetDp > collapseThresholdDp

        if (shouldCollapse) {
            isTopBarLockedCollapsed = true
        }
    }

    val topBarCollapsed = isTopBarLockedCollapsed

    val onRecommendClick: () -> Unit = {
        hasRequestedRecommend = true
        hasObservedRecommendationRefreshLoading = false
        isEmptyRecommendationToastVisible = false

        val emotionId = selectedEmotion
        val situationId = selectedTask

        if (
            emotionId != null &&
            situationId != null &&
            !isInitialRecommendationLoading
        ) {
            onRecommendRequest(
                emotionId,
                situationId,
            )

            isTopBarLockedCollapsed = true
        }
    }

    val titleText =
        if (isRecommendMode) "${userName}님에게 딱 맞는 링크"
        else "${userName}님이 최근에 열람한 링크"

    fun slackFractionFor(count: Int, collapsed: Boolean): Float = when (count) {
        0 -> 0f
        1 -> if (!collapsed) 0.55f else 0.48f
        2 -> if (!collapsed) 0.40f else 0.33f
        3 -> if (!collapsed) 0.28f else 0.22f
        else -> 0f
    }

    val screenHeight = LocalConfiguration.current.screenHeightDp.dp

    val footerHeight =
        remember(
            recentLinks.size,
            topBarCollapsed,
            screenHeight,
        ) {
            val fraction = slackFractionFor(
                count = recentLinks.size,
                collapsed = topBarCollapsed,
            )

            if (recentLinks.size <= 3) {
                screenHeight * fraction
            } else {
                0.dp
            }
        }

    val isUnreadAlarmExists by homeViewModel.isUnreadAlarmExists.collectAsStateWithLifecycle()
    val clipboardCandidate by
        homeViewModel.clipboardBannerCandidate.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.gray[100])
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.gray[100])
                .then(
                    if (openedDeleteMenuId != null) {
                        Modifier.pointerInput(openedDeleteMenuId) {
                            detectTapGestures {
                                openedDeleteMenuId = null
                            }
                        }
                    } else {
                        Modifier
                    }
                ),
            state = listState
        ) {
            stickyHeader {
                HomeTopBar(
                    isNoticeExist = isUnreadAlarmExists,
                    userName = userName,
                    isNicknameLoading = isNicknameLoading,
                    selectedEmotionId = selectedEmotion,
                    onEmotionChange = { id ->
                        selectedEmotion = id
                        id?.let(homeViewModel::onEmotionSelected)
                    },
                    selectedTaskId = selectedTask,
                    onTaskChange = { id ->
                        selectedTask = id
                        id?.let(homeViewModel::onSituationSelected)
                    },
                    situations = jobSituations,
                    recommendEnabled =
                        selectedEmotion != null &&
                                selectedTask != null &&
                                !isInitialRecommendationLoading,
                    onRecommendClick = onRecommendClick,
                    isCollapsed = topBarCollapsed,
                    expandEnabled =
                        !isInitialRecommendationLoading &&
                                !isAppendRecommendationLoading,
                    onExpandClick = {
                        if (
                            !isInitialRecommendationLoading &&
                            !isAppendRecommendationLoading
                        ) {
                            openedDeleteMenuId = null
                            hasRequestedRecommend = false

                            onExitRecommendMode()

                            selectedEmotion = null
                            selectedTask = null

                            coroutineScope.launch {
                                // 먼저 최상단으로 이동해야 스크롤 감지가 탑바를 다시 잠그지 않습니다.
                                listState.scrollToItem(0)
                                isTopBarLockedCollapsed = false
                            }
                        }
                    },
                    hasRequestedRecommend = hasRequestedRecommend,
                    onAlarmClick = onAlarmClick,
                    onSearchClick = onSearchOpen,
                )
            }

            item(key = "home-title") {
                if (isNicknameLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(
                            start = 24.dp,
                            end = 20.dp,
                            top = 20.dp,
                            bottom = 20.dp,
                        ),
                    ) {
                        SkeletonBox(
                            modifier = Modifier.size(width = 64.dp, height = 22.dp),
                            shape = RoundedCornerShape(6.dp),
                            color = colors.gray[200]
                        )

                        Text(
                            text = if (isRecommendMode) "님에게 딱 맞는 링크" else "님이 최근에 열람한 링크",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.black,
                        )
                    }
                } else {
                    Text(
                        text = titleText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.black,
                        modifier = Modifier.padding(
                            start = 24.dp,
                            end = 20.dp,
                            top = 20.dp,
                            bottom = 20.dp,
                        ),
                    )
                }
            }

            when {
                // 표시할 기존 데이터가 없는 최초 최근 링크 요청에서만 스켈레톤을 노출합니다.
                !isRecommendMode && recentLinksUiState.isInitialLoading -> {
                    items(
                        count = HOME_LINK_SKELETON_COUNT,
                        key = { index -> "recent-skeleton-$index" },
                        contentType = { "home-link-skeleton" },
                    ) {
                        LinkCardItemSkeleton(
                            modifier = Modifier.padding(
                                start = 20.dp,
                                end = 20.dp,
                                bottom = 10.dp,
                            ),
                        )
                    }
                }

                // 최초 요청 실패를 실제 빈 목록과 구분해 사용자가 다시 시도할 수 있게 합니다.
                !isRecommendMode && recentLinksUiState.isInitialError -> {
                    item(key = "recent-links-load-error") {
                        LinkListLoadError(
                            message = stringResource(R.string.recent_links_load_error),
                            onRetry = homeViewModel::loadRecentLinks,
                        )
                    }
                }

                // 최근 열람 링크가 없는 경우
                !isRecommendMode && recentLinks.isEmpty() -> {
                    item(key = "empty-recent") {
                        Box(
                            modifier = Modifier.padding(horizontal = 20.dp),
                        ) {
                            EmptyRecentBox()
                        }
                    }
                }

                // 추천에 필요한 저장 링크가 부족한 경우
                isRecommendMode && needMoreForRecommendation -> {
                    item(key = "need-more-links") {
                        Box(
                            modifier = Modifier.padding(horizontal = 20.dp),
                        ) {
                            NeedMoreLinks()
                        }
                    }
                }

                // 최초 추천 데이터를 불러오는 경우
                isInitialRecommendationLoading -> {
                    items(
                        count = HOME_LINK_SKELETON_COUNT,
                        key = { index -> "recommendation-skeleton-$index" },
                        contentType = { "home-link-skeleton" },
                    ) {
                        LinkCardItemSkeleton(
                            modifier = Modifier.padding(
                                start = 20.dp,
                                end = 20.dp,
                                bottom = 10.dp,
                            ),
                        )
                    }
                }

                isRecommendMode && initialRecommendationError != null -> {
                    item(key = "recommendation-refresh-error") {
                        LinkListLoadError(
                            message = stringResource(R.string.recommendation_load_error),
                            onRetry = recommendedLinks::retry,
                        )
                    }
                }

                isRecommendMode -> {
                    items(
                        count = recommendedLinks.itemCount,
                        key = recommendedLinks.itemKey { link ->
                            "recommend-${link.userLinkuId}"
                        },
                        contentType = recommendedLinks.itemContentType { "recommendation-link" },
                    ) { index ->
                        val link = recommendedLinks[index] ?: return@items
                        val menuId = link.userLinkuId

                        LinkCard(
                            link = link,
                            isDeleteMenuVisible = openedDeleteMenuId == menuId,
                            onMoreClick = {
                                openedDeleteMenuId = if (openedDeleteMenuId == menuId) null else menuId
                            },
                            onDeleteClick = { userLinkuId ->
                                requestLinkDeletion(
                                    userLinkuId,
                                    true,
                                )
                            },
                            onCardClick = { userLinkuId ->
                                openedDeleteMenuId = null
                                homeViewModel.onRecommendedLinkClicked()
                                onLinkClick(userLinkuId)
                            },
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
                        )
                    }

                    when {
                        isAppendRecommendationLoading -> {
                            item(key = "recommendation-append-loading") {
                                RecommendationAppendLoading()
                            }
                        }

                        appendRecommendationError != null -> {
                            item(key = "recommendation-append-error") {
                                RecommendationAppendError(onRetry = recommendedLinks::retry)
                            }
                        }
                    }
                }

                else -> {
                    items(
                        items = recentLinks,
                        key = { link -> "recent-${link.userLinkuId}" },
                    ) { link ->
                        val menuId = link.userLinkuId

                        LinkCard(
                            link = link,
                            isDeleteMenuVisible = openedDeleteMenuId == menuId,
                            onMoreClick = {
                                openedDeleteMenuId =
                                    if (openedDeleteMenuId == menuId) {
                                        null
                                    } else {
                                        menuId
                                    }
                            },
                            onDeleteClick = { userLinkuId ->
                                requestLinkDeletion(
                                    userLinkuId,
                                    false,
                                )
                            },
                            onCardClick = { userLinkuId ->
                                openedDeleteMenuId = null
                                onLinkClick(userLinkuId)
                            },
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
                        )
                    }

                }
            }

            if (!isRecommendMode && footerHeight > 0.dp) {
                item(key = "footer-slack") {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(footerHeight),
                    )
                }
            }
        }

        if (isInitialRecommendationLoading) {
            CustomToastMessage(
                toastMessage = stringResource(R.string.recommendation_classifying_message),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 22.dp)
                    .zIndex(20f),
            )
        }

        TimedCustomToastMessage(
            visible = isEmptyRecommendationToastVisible,
            toastMessage = stringResource(R.string.recommendation_empty_message),
            onDismiss = { isEmptyRecommendationToastVisible = false },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 22.dp)
                .zIndex(20f),
        )

        TimedCustomToastMessage(
            visible = isDeleteToastVisible,
            toastMessage = deleteToastMessage,
            onDismiss = { isDeleteToastVisible = false },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 22.dp)
                .zIndex(21f),
        )

        clipboardCandidate?.let { candidate ->
            ClipboardLinkPasteBanner(
                link = candidate.url,
                onDismiss = {
                    homeViewModel.dismissClipboardBannerCandidate(candidate)
                },
                onPasteClick = {
                    homeViewModel.dismissClipboardBannerCandidate(candidate)
                    onNavigateToSaveLink(candidate.url)
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 15.dp)
                    .zIndex(10f),
            )
        }

    }
}

@Composable
private fun EmptyRecentBox() {
    val colors = MaterialTheme.linkuColors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.gray[100])
            .padding(top = 65.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(DesignR.drawable.ic_no_recents),
            contentDescription = null,
            modifier = Modifier.size(width = 80.dp, height = 60.55.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "최근에 열람한 링크가 없어요!",
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = colors.gray[800]
        )

        Spacer(modifier = Modifier.height(1.dp))

        Text(
            text = "지금 링크를 둘러보세요",
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal,
            color = colors.gray[600]
        )
    }
}

@Composable
private fun NeedMoreLinks() {
    val colors = MaterialTheme.linkuColors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.gray[100])
            .padding(top = 65.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(DesignR.drawable.ic_no_recents),
            contentDescription = null,
            modifier = Modifier.size(width = 80.dp, height = 60.55.dp)
        )

        Spacer(modifier = Modifier.height(25.45.dp))

        Text(
            text = "지금 마음과 딱 맞는 콘텐츠는 아직 없지만,\n저장된 링크가 늘어날수록 더 나은 추천이 가능해져요.",
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp,
            color = colors.gray[600]
        )
    }
}

// 추가 로딩 UI
@Composable
private fun RecommendationAppendLoading() {  // TODO: 다인언니에게 물어본 후 확정 예정, 지금은 임시
    val colors = MaterialTheme.linkuColors

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "추천 링크를 더 불러오는 중...",
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal,
            color = colors.gray[600],
        )
    }
}

// 추가 로딩 실패 UI
@Composable
private fun RecommendationAppendError(  // TODO: 다인언니에게 물어본 후 확정 예정, 지금은 임시
    onRetry: () -> Unit,
) {
    val colors = MaterialTheme.linkuColors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "추천 링크를 더 불러오지 못했어요.",
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal,
            color = colors.gray[600],
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "다시 시도",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = colors.black,
            modifier = Modifier
                .clickable(
                    role = Role.Button,
                    onClick = onRetry,
                )
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .wrapContentSize()
                .padding(horizontal = 12.dp),
        )
    }
}

/**
 * 링크 목록의 최초 요청이 실패했을 때 안내 문구와 재시도 동작을 제공합니다.
 *
 * @param message 실패 원인을 설명하는 사용자 안내 문구
 * @param onRetry 목록 요청을 다시 실행하는 콜백
 */
@Composable
private fun LinkListLoadError(
    message: String,
    onRetry: () -> Unit,
) {
    val colors = MaterialTheme.linkuColors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 65.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = colors.gray[800],
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.retry),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = colors.black,
            modifier = Modifier
                .clickable(
                    role = Role.Button,
                    onClick = onRetry,
                )
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .wrapContentSize()
                .padding(horizontal = 12.dp),
        )
    }
}

@Composable
private fun LinkCard(
    link: LinkSimpleInfo,
    isDeleteMenuVisible: Boolean,
    onMoreClick: () -> Unit,
    onCardClick: (Long) -> Unit,
    onDeleteClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        LinkCardItem(
            hasAiSummary = link.aiArticleExists,
            linkTitle = link.title,
            tags = buildList {
                link.categoryType?.tagName?.let(::add)
                link.emotionType?.tagName?.let(::add)
            },
            domainName = link.domain,
            isExternalLink = false,
            // 이미지 URL을 보정하고 빈 값·HTTP 주소는 카드의 기본 이미지로 표시합니다.
            linkImageUrl = link.linkuImageUrl.toImageUrl().orEmpty(),
            domainImageUrl = link.domainImageUrl.toImageUrl().orEmpty(),
            isDeleteMenuVisible = isDeleteMenuVisible,
            onMoreClick = onMoreClick,
            onCardClick = {
                onCardClick(link.userLinkuId)
            },
            onDeleteClick = {
                onDeleteClick(link.userLinkuId)
            },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewEmptyRecentBox() {
    ThemeProvider {
        EmptyRecentBox()
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewLinkCard() {
    ThemeProvider {
        LinkCard(
            link = LinkSimpleInfo(
                userLinkuId = 1L,
                categoryId = 1L,
                memo = null,
                emotionId = 1L,
                title = "Jetpack Compose 완벽 가이드",
                domain = "developer.android.com",
                domainImageUrl = null,
                linkuImageUrl = null,
                aiArticleExists = true,
            ),
            isDeleteMenuVisible = false,
            onMoreClick = {},
            onCardClick = {},
            onDeleteClick = {},
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewLinkCardDeleteMenuVisible() {
    ThemeProvider {
        LinkCard(
            link = LinkSimpleInfo(
                userLinkuId = 2L,
                categoryId = null,
                memo = null,
                emotionId = null,
                title = "카테고리·감정 없는 링크",
                domain = "example.com",
                domainImageUrl = null,
                linkuImageUrl = null,
                aiArticleExists = false,
            ),
            isDeleteMenuVisible = true,
            onMoreClick = {},
            onCardClick = {},
            onDeleteClick = {},
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    }
}
