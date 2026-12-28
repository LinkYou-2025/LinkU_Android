package com.linku.home.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.linku.core.domain.model.alarm.AlarmSummary
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.designsystem.theme.LocalColorTheme
import com.linku.home.presentation.ui.alarm.component.AlarmTopBar
import com.linku.home.presentation.ui.alarm.component.AlarmFilterTabs
import com.linku.home.presentation.ui.alarm.component.AlarmItem
import com.linku.home.presentation.ui.alarm.component.AlarmNothingTab
import com.linku.home.presentation.ui.alarm.component.AlarmSettingTab
import com.linku.home.presentation.ui.alarm.component.AlarmAppendStateFooter
import com.linku.home.presentation.ui.alarm.component.AlarmErrorLayout
import com.linku.home.presentation.ui.alarm.component.AlarmLoadingContent
import com.linku.home.presentation.viewmodel.AlarmViewModel
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.presentation.mvi.ObserveAsEvents
import com.linku.home.presentation.model.AlarmAction
import com.linku.home.presentation.model.AlarmEvent
import kotlinx.coroutines.flow.flowOf

/**
 * 종류별 알림 목록을 보여 주는 알림함 화면입니다.
 *
 * @param onBack 이전 화면으로 돌아가는 콜백
 * @param onNavigateToSetting 푸시 알림이 꺼져 있을 때 알림 설정으로 이동하는 콜백
 * @param onNavigateToHome 홈으로 돌아가는 콜백
 * @param onNavigateToLinkDetail 링크 알림을 눌렀을 때의 콜백. 사용자 링크 ID를 전달함
 * @param onNavigateToCuration 큐레이션 알림을 눌렀을 때의 콜백. 큐레이션 ID를 전달함
 * @param onNavigateToNotice 공지 알림을 눌렀을 때의 콜백. 공지 ID를 전달함
 * @param viewModel 알림 목록과 읽음 표시를 관리하는 [AlarmViewModel]
 */
@Composable
internal fun AlarmScreen(
    onBack: () -> Unit,
    onNavigateToSetting: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToLinkDetail: (targetId: Long) -> Unit,
    onNavigateToCuration: (targetId: Long) -> Unit,
    onNavigateToNotice: (targetId: Long) -> Unit,
    viewModel: AlarmViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    //탭 선택 상태
    var selectedTab by rememberSaveable { mutableStateOf(AlarmType.ALL) }

    // 사용자가 직접 스와이프 새로고침을 트리거했을 때 활성화되는 state
    var isUserRefreshing by remember { mutableStateOf(false) }

    // 컨테이너와 표시기가 당겨진 거리를 추적하는 state. PullToRefreshBox를 쓰려면 필수
    val pullToRefreshState = rememberPullToRefreshState()

    // 화면에 표시될 페이징될 알람들 데이터
    // Paging3에서 LazyPagingItems는
    // PagingData와 LoadState(로딩/에러 상태)를 함께 관리한다
    val alarmPagingItems = viewModel.getAlarms(selectedTab)
        .collectAsLazyPagingItems()

    // 새로고침이 완료되면 인디케이터 해제
    LaunchedEffect(alarmPagingItems.loadState.refresh) {
        if (alarmPagingItems.loadState.refresh is LoadState.NotLoading ||
            alarmPagingItems.loadState.refresh is LoadState.Error) {
            isUserRefreshing = false
        }
    }

    // 다른 화면에 다녀와도 새 알림이 보이도록 들어올 때마다 목록 갱신
    LaunchedEffect(Unit) { viewModel.onAction(AlarmAction.OnEnter) }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is AlarmEvent.NavigateToLinkDetail -> onNavigateToLinkDetail(event.targetId)
            is AlarmEvent.NavigateToCuration -> onNavigateToCuration(event.targetId)
            is AlarmEvent.NavigateToNotice -> onNavigateToNotice(event.targetId)
        }
    }

    AlarmScreenContent(
        isAlarmAllowed = state.isPushAlarmEnabled,
        selectedTab = selectedTab,
        onSelectedChange = { selectedTab = it },
        alarmPagingItems = alarmPagingItems,
        readAlarmIds = state.readAlarmIds,
        isUserRefreshing = isUserRefreshing,
        onRefresh = {
            isUserRefreshing = true
            viewModel.onAction(AlarmAction.OnRefresh)
        },
        pullToRefreshState = pullToRefreshState,
        onBack = onBack,
        onNavigateToMyPage = onNavigateToSetting,
        onNavigateToHome = onNavigateToHome,
        onAction = viewModel::onAction,
    )
}

@Composable
private fun AlarmScreenContent(
    isAlarmAllowed: Boolean = true,
    selectedTab: AlarmType,
    onSelectedChange: (AlarmType) -> Unit,
    alarmPagingItems: LazyPagingItems<AlarmSummary>,
    readAlarmIds: Set<Long>,
    isUserRefreshing: Boolean,
    onRefresh: () -> Unit,
    pullToRefreshState: PullToRefreshState,
    onBack: () -> Unit,
    onNavigateToMyPage: () -> Unit,
    onNavigateToHome: () -> Unit,
    onAction: (AlarmAction) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalColorTheme.current.gray[100])
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AlarmTopBar(
            onBack = onBack,
            onHomeClick = onNavigateToHome,
            topText = "알림함"
        )

        Spacer(modifier = Modifier.height(30.dp))

        AlarmFilterTabs(
            selected = selectedTab,
            onSelectedChange = onSelectedChange
        )

        Spacer(modifier = Modifier.height(15.dp))

        AlarmSettingTab(
            isVisible = !isAlarmAllowed,
            onClick = onNavigateToMyPage
        )

        if (isAlarmAllowed) {
            PullToRefreshBox( //스와이프 새로고침 기능을 내장하는 컴포저블
                modifier = Modifier.weight(1f),
                isRefreshing = isUserRefreshing,
                onRefresh = onRefresh,
                state = pullToRefreshState,
                indicator = {
                    Indicator(
                        modifier = Modifier.align(Alignment.TopCenter),
                        isRefreshing = isUserRefreshing,
                        containerColor = LocalColorTheme.current.gray[200],
                        color = LocalColorTheme.current.black,
                        state = pullToRefreshState
                    )
                }
            ) {
                /**
                 * 허용이 되어있는 경우. Paging3의 loadState를 사용하여 분기처리
                 * 디벨로퍼 문서의 코드 스니펫을 참고해서 구현하였음
                 *
                 * - loadState.refresh: 목록 전체를 새로 불러올 때의 상태
                 * - loadState.append: 스크롤로 다음 페이지를 불러올 때의 상태. [AlarmAppendStateFooter]에서 사용
                 */
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    // 항목이 시스템 내비게이션 바 뒤로 지나가고, 끝까지 스크롤하면 그 위에 보이게 함
                    contentPadding = PaddingValues(
                        top = 12.dp,
                        bottom = 15.dp + WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding(),
                    ),
                    modifier = Modifier.fillMaxSize()
                ) {
                    when (val refreshState = alarmPagingItems.loadState.refresh) {

                        is LoadState.Loading -> {
                            item { AlarmLoadingContent() }
                        }

                        is LoadState.Error -> {
                            item {
                                AlarmErrorLayout(
                                    alarmPagingItems = alarmPagingItems,
                                    errorState = refreshState,
                                    modifier = Modifier.fillParentMaxSize()
                                )
                            }
                        }

                        else -> {
                            if (alarmPagingItems.itemCount == 0) {
                                item {
                                    AlarmNothingTab(isVisible = true)
                                }
                            } else {
                                items(
                                    count = alarmPagingItems.itemCount,
                                    key = alarmPagingItems.itemKey { it.id }
                                ) { index ->
                                    alarmPagingItems[index]?.let { alarm ->
                                        AlarmItem(
                                            alarm = alarm,
                                            isRead = alarm.isRead || alarm.id in readAlarmIds,
                                            onClick = { onAction(AlarmAction.OnAlarmClick(alarm)) }
                                        )
                                    }
                                }

                                item {
                                    AlarmAppendStateFooter(alarmPagingItems)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AlarmScreenContentPreview() {
    val sampleAlarms = listOf(
        AlarmSummary(
            id = 1L,
            alarmType = AlarmType.LINK,
            whenSubmitted = "1일 전",
            message = "새로운 링크가 추가되었습니다.",
            targetId = 101L,
            isRead = false
        ),
        AlarmSummary(
            id = 2L,
            alarmType = AlarmType.FOLDER,
            whenSubmitted = "3일 전",
            message = "폴더에 초대되었습니다.",
            targetId = 102L,
            isRead = true
        ),
        AlarmSummary(
            id = 3L,
            alarmType = AlarmType.CURATION,
            whenSubmitted = "29일 전",
            message = "큐레이션이 업데이트되었습니다.",
            targetId = 103L,
            isRead = false
        )
    )

    // PagingData.from()에 sourceLoadStates를 명시하지 않으면 프리뷰에서
    // loadState.refresh가 Loading으로 고정되어 아이템이 보이지 않음
    val notLoading = LoadState.NotLoading(endOfPaginationReached = false)
    val alarmPagingItems = flowOf(
        PagingData.from(
            data = sampleAlarms,
            sourceLoadStates = LoadStates(
                refresh = notLoading,
                prepend = notLoading,
                append = notLoading
            )
        )
    ).collectAsLazyPagingItems()

    LinkuPreview {
        AlarmScreenContent(
            isAlarmAllowed = true,
            selectedTab = AlarmType.ALL,
            onSelectedChange = {},
            alarmPagingItems = alarmPagingItems,
            readAlarmIds = emptySet(),
            isUserRefreshing = false,
            onRefresh = {},
            pullToRefreshState = rememberPullToRefreshState(),
            onBack = {},
            onNavigateToMyPage = {},
            onNavigateToHome = {},
            onAction = {},
        )
    }
}

/**
 * 알림이 없는 목록을 로드 상태별로 그리는 프리뷰의 틀입니다.
 *
 * @param refresh 첫 페이지의 로드 상태
 * @param isAlarmAllowed 푸시 알림을 허용했는지 여부. `false`면 설정 안내를 표시
 */
@Composable
private fun EmptyAlarmPreview(refresh: LoadState, isAlarmAllowed: Boolean = true) {
    val notLoading = LoadState.NotLoading(endOfPaginationReached = true)
    val alarms = remember {
        flowOf(PagingData.empty<AlarmSummary>(LoadStates(refresh, notLoading, notLoading)))
    }

    LinkuPreview {
        AlarmScreenContent(
            isAlarmAllowed = isAlarmAllowed,
            selectedTab = AlarmType.ALL,
            onSelectedChange = {},
            alarmPagingItems = alarms.collectAsLazyPagingItems(),
            readAlarmIds = emptySet(),
            isUserRefreshing = false,
            onRefresh = {},
            pullToRefreshState = rememberPullToRefreshState(),
            onBack = {},
            onNavigateToMyPage = {},
            onNavigateToHome = {},
            onAction = {},
        )
    }
}

@Preview(name = "로딩", showBackground = true)
@Composable
private fun AlarmScreenLoadingPreview() {
    EmptyAlarmPreview(refresh = LoadState.Loading)
}

@Preview(name = "알림 없음", showBackground = true)
@Composable
private fun AlarmScreenEmptyPreview() {
    EmptyAlarmPreview(refresh = LoadState.NotLoading(endOfPaginationReached = true))
}

@Preview(name = "오류", showBackground = true)
@Composable
private fun AlarmScreenErrorPreview() {
    EmptyAlarmPreview(refresh = LoadState.Error(IllegalStateException("알림을 불러오지 못했습니다.")))
}

@Preview(name = "푸시 알림 꺼짐", showBackground = true)
@Composable
private fun AlarmScreenDisabledPreview() {
    EmptyAlarmPreview(
        refresh = LoadState.NotLoading(endOfPaginationReached = true),
        isAlarmAllowed = false,
    )
}
