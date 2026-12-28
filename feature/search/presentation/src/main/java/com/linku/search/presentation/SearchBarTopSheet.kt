package com.linku.search.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import coil.compose.AsyncImage
import com.linku.core.domain.result.DataError
import com.linku.core.presentation.text.toUiText
import com.linku.search.presentation.model.RecentSearchItem
import com.linku.search.presentation.model.SearchResultItem
import com.linku.search.presentation.model.SearchState
import com.linku.core.designsystem.R as DesignR
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.theme.linkuFont
import com.linku.core.designsystem.util.LocalStatusBarDarkIcons
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.time.Duration.Companion.milliseconds

/** 입력창에는 공백을 포함한 원문을 이 길이까지 유지합니다. */
private const val MAX_SEARCH_QUERY_LENGTH = 20

/**
 * 상단에서 내려오는 형태의 빠른 링크 검색 탑 시트 컴포넌트입니다.
 * 입력 원문과 편집 상태는 시트에서 관리하며 [visible]과 관계없이 페이징 결과를 수집합니다.
 * 호스트가 공급한 [LocalStatusBarDarkIcons]는 시트가 열려 있는 동안만 어두운 아이콘으로 바꿉니다.
 *
 * @param visible 탑 시트의 표시 여부. true일 때 상단에서 아래로 애니메이션과 함께 나타납니다.
 * @param onDismiss 닫기 요청과 [visible]이 false인 초기 진입 및 전환 시 호출하므로 반복 호출을 허용해야 합니다.
 * @param onQueryChange 양끝 공백을 제거한 검색어를 800ms 디바운스 후 전달합니다.
 * IME 완료 시에는 두 글자 이상이면 디바운스와 별개로 즉시 전달합니다.
 * @param onQuerySave IME 완료 시 두 글자 이상인 검색어를 [onQueryChange] 다음에 전달합니다.
 * 기본값은 아무 동작도 하지 않습니다.
 * @param onQueryDelete 최근 검색 기록에서 특정 검색어 ID를 삭제할 때 호출되는 콜백.
 * @param onQueryClear 최근 검색 기록의 모든 항목을 삭제할 때 호출되는 콜백.
 * @param onLinkClick 검색 결과 중 특정 링크 아이템을 클릭했을 때 호출되는 콜백. 선택된 아이템의 고유 ID를 전달합니다.
 * @param searchResults 검색어에 따라 페이징되어 화면에 표시될 빠른 링크 검색 결과 Flow.
 * @param state 최근 검색 기록과 기록 조회 상태. 표시 여부는 [visible]을 따릅니다.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@Composable
fun SearchBarTopSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    onQueryChange: (String) -> Unit,
    onQuerySave: (String) -> Unit = {},
    onQueryDelete: (Long) -> Unit,
    onQueryClear: () -> Unit,
    onLinkClick: (Long) -> Unit,
    searchResults: Flow<PagingData<SearchResultItem>>,
    state: SearchState = SearchState(),
) {
    // 테마 및 리소스
    val colors = MaterialTheme.linkuColors
    val font = MaterialTheme.linkuFont.font
    val keyboardController = LocalSoftwareKeyboardController.current
    val lazySearchResults = searchResults.collectAsLazyPagingItems()
    val recentQueries = state.recentQueries

    // 상태 관리
    var text by remember { mutableStateOf("") }
    // 기본적으로 수정 모드는 꺼져있음
    var isEditMode by remember { mutableStateOf(false) }

    // 흰 배경 탑 시트가 상태바까지 덮으므로, 열려있는 동안은 상태바 아이콘을 검정으로 고정.
    // 닫히면 이 화면 밑에 깔린 화면(File 탭 등)이 원래 쓰던 값으로 복귀시킴.
    val statusBarDarkIcons = LocalStatusBarDarkIcons.current
    DisposableEffect(visible) {
        val previousDarkIcons = statusBarDarkIcons.value
        if (visible) {
            statusBarDarkIcons.value = true
        }
        onDispose {
            statusBarDarkIcons.value = previousDarkIcons
        }
    }

    /** 시트의 뒤로가기 처리와 외부에서 닫힌 경우에 입력 상태를 비우고 키보드를 숨깁니다. */
    fun resetAndDismiss() {
        text = ""
        isEditMode = false
        keyboardController?.hide()
        onDismiss()
    }

    // 닫힐 때 상태 초기화 로직 (visible이 false가 될 때)
    LaunchedEffect(visible) {
        if (!visible) {
            resetAndDismiss()
        }
    }

    // 검색창이 열려있을 때 안드로이드 뒤로가기 버튼을 가로채 검색창을 닫음
    BackHandler(enabled = visible) {
        resetAndDismiss()
    }

    /**
     * 검색어 변경 디바운스 처리
     *
     * - trim 적용
     * - 800ms 디바운스
     * - 동일 값 중복 호출 방지
     */
    LaunchedEffect(Unit) {
        snapshotFlow { text }
            .map { it.trim() }
            .debounce(800.milliseconds)
            .distinctUntilChanged()
            .collectLatest(onQueryChange)
    }

    /**
     * 최근 검색어 목록의 개별 아이템을 표시하는 컴포저블입니다.
     *
     * 검색어를 칩(Chip) 형태로 표시하며, [isEditMode] 상태에 따라 두 가지 동작을 수행합니다:
     * 1. 일반 모드: 텍스트 클릭 시 해당 검색어를 입력창에 반영합니다.
     * 2. 수정 모드: 검색어 옆에 삭제 버튼을 표시하여 개별 기록을 삭제할 수 있게 합니다.
     *
     * @param item 표시할 최근 검색 기록입니다.
     */
    @Composable
    fun RecentQueryChip(item: RecentSearchItem){

        // 가로 캡슐 모양의 아이템
        Row (
            modifier = Modifier

                // 검색어 길이에 따라 크기가 가변적
                .wrapContentSize()

                .background(
                    // 양옆을 둥글게
                    shape = RoundedCornerShape(size = 10.dp),

                    // Gray 100 배경색
                    color = colors.gray[100]
                )
                .padding(horizontal = 15.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 태그 텍스트
            Text(
                modifier = Modifier
                    .noRippleClickable {
                        if (!isEditMode) {
                            text = item.keyword.take(MAX_SEARCH_QUERY_LENGTH)
                            keyboardController?.hide()
                        }
                    },
                text = item.keyword,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontFamily = font,
                fontWeight = FontWeight.Normal,
                color = colors.gray[800],
                textAlign = TextAlign.Center,
            )

            // 수정 상태에서만 보이는 삭제 버튼
            if(isEditMode){
                Icon(
                    modifier = Modifier
                        .noRippleClickable(enabled = !state.isHistoryLoading) {
                            onQueryDelete(item.searchHistoryId)
                        },
                    painter = painterResource(id = DesignR.drawable.ic_recent_search_x),
                    tint = colors.gray[500],
                    contentDescription = "수정 상태에서만 보이는 삭제 버튼",
                )
            }
        }
    }

    /**
     * 검색어와 일치하는 텍스트 부분을 굵게(Bold) 강조하여 표시하는 컴포저블 함수입니다.
     *
     * 전체 문자열([fullText]) 내에서 사용자가 입력한 검색어([searchTerm])를 찾아
     * 해당 부분에만 [FontWeight.Bold] 스타일을 적용한 문자열을 생성하여 출력합니다.
     * 정규식을 사용하여 대소문자 구분 없이 일치하는 모든 구간을 처리하며,
     * 텍스트가 길어질 경우 끝부분을 생략(...) 처리합니다.
     *
     * @param fullText 표시할 전체 원본 문자열입니다.
     * @param searchTerm 강조 스타일을 적용할 검색어 문자열입니다.
     */
    @Composable
    fun HighlightedText(
        fullText: String,
        searchTerm: String
    ) {

        // 검색어가 검색 결과에 강조된 문자열
        val highlightedResult = buildAnnotatedString {

            // 검색어가 없다면, 강조 없이 반환
            if (searchTerm.isEmpty()) {
                append(fullText)
                return@buildAnnotatedString
            }

            // 검색어를 모두 찾아내는 정규식
            val regex = Regex("(?i)${Regex.escape(searchTerm)}")
            var lastIndex = 0

            // 찾아낸 검색어들에 하이라이트 처리
            regex.findAll(fullText).forEach { matchResult ->
                val matchStart = matchResult.range.first
                val matchEnd = matchResult.range.last + 1

                // 검색어 앞부분 그대로 추가
                append(fullText.substring(lastIndex, matchStart))

                // 검색어 부분 Bold 처리
                withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(fullText.substring(matchStart, matchEnd))
                }

                lastIndex = matchEnd
            }

            // 마지막 남은 부분 추가
            if (lastIndex < fullText.length) {
                append(fullText.substring(lastIndex))
            }
        }

        // 강조된 텍스트
        Text(
            text = highlightedResult,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            fontFamily = font,
            fontWeight = FontWeight.Normal,
            color = colors.black,
            maxLines = 1, // 최대 1줄
            overflow = TextOverflow.Ellipsis // 잘리면 ... 표시
        )
    }

    /**
     * 빠른 링크 검색 결과를 표시하는 개별 아이템 컴포저블입니다.
     *
     * 해당 아이템은 링크의 도메인 로고 이미지와 함께 제목을 표시하며,
     * 현재 검색어와 일치하는 제목의 텍스트 부분을 강조(Bold)하여 보여줍니다.
     *
     * @param searchResultItem 표시할 검색 결과 아이템 데이터 ([SearchResultItem])
     */
    @Composable
    fun SearchResultItemRow(searchResultItem: SearchResultItem){
        val fallbackPainter = painterResource(DesignR.drawable.logo_whiteback)

        // 링크 내용
        Row(
            modifier = Modifier
                .noRippleClickable{
                    runCatching { onLinkClick(searchResultItem.id) }
                        .onFailure { /* 링크 클릭 에러 시 처리 */ }
                },
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ){
            // 도메인 이미지
            AsyncImage(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .border(
                        width = 5.dp,
                        color = colors.gray[100],
                        shape = CircleShape
                    )
                    .background(colors.white),
                model = searchResultItem.domainImageUrl,
                contentDescription = null,
                placeholder = fallbackPainter,
                error = fallbackPainter,
                fallback = fallbackPainter,
            )

            // 링크 제목
            HighlightedText(
                fullText = searchResultItem.title,
                searchTerm = text
            )
        }
    }

    /* ===================== UI ===================== */

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        // 활성화 시, 뒷 배경 딤 효과
        if (visible) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    // 딤은 테마의 본문 검정과 색상 값이 다른 순수 검정을 사용합니다.
                    .background(Color.Black.copy(alpha = 0.3f))

                    // 뒷 배경 클릭 시 닫힘 및 검색어, 수정 모드 초기화
                    .noRippleClickable {
                        text = ""
                        isEditMode = false
                        onDismiss()
                    }
            )
        }

        // 위에서 내려오는 Top Sheet 애니메이션
        AnimatedVisibility(
            // 활성화 상태로 애니메이션 입장, 퇴장
            visible = visible,
            enter = slideInVertically(
                initialOffsetY = { -it } // 위에서 시작
            ),
            exit = slideOutVertically(
                targetOffsetY = { -it } // 위로 사라짐
            )
        ) {
            val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

            // 검색창 배경
            Surface(
                // 밑 부분만 둥글게
                shape = RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp),

                // 낮은 톤 보정으로 입체적인 시각 효과
                tonalElevation = 8.dp,

                // 흰색 배경색
                color = colors.white,

                modifier = Modifier
                    // 가로 너비 화면 최대
                    .fillMaxWidth()

                    // 세로 길이는 상태 바를 뺀 영역이 최대 322, 최소 272
                    .heightIn(max = statusBarHeight + 322.dp, min = statusBarHeight + 272.dp)
            ) {
                // 검색창 바탕 Box
                Box(
                    // 상태 바 아래에서 시작하고 양 옆 여백 20dp
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp)
                ) {
                    // 검색창 입력, 뒤로 가기
                    Row(
                        modifier = Modifier
                            // 위에서 8dp 떨어지게 위치
                            .padding(top = 8.dp),

                        // 20dp 간격 가로 배치
                        horizontalArrangement = Arrangement.spacedBy(20.dp),

                        // 세로 중앙 정렬
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 뒤로 가기
                        Icon(
                            modifier = Modifier
                                // 아이콘 크기
                                .height(40.dp)

                                // 뒤로 가기 클릭 시 닫힘 및 검색어, 수정 모드 초기화
                                .noRippleClickable {
                                    text = ""
                                    isEditMode = false
                                    onDismiss()
                                },

                            // 아이콘 색상 Gray600
                            tint = colors.gray[600],

                            // compose 제공 왼쪽 화살표 이미지
                            painter = painterResource(
                                id = DesignR.drawable.ic_back_app_curation_design_file_link_login_mypage_navigation,
                            ),

                            contentDescription = null
                        )
                        // 검색창 전체 바탕(틀)
                        Surface(
                            modifier = Modifier
                                .size(width = 341.dp, height = 42.dp),

                            // 배경색 (Gray100)
                            color = colors.gray[100],

                            // 모서리 둥글게 (18dp)
                            shape = RoundedCornerShape(18.dp),
                        ) {

                            // 검색창 요소 가로 정렬
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(13.dp)
                            ) {

                                // 왼쪽 링크 흑백 로고 아이콘
                                Icon(
                                    modifier = Modifier.padding(start = 18.51.dp),
                                    tint = colors.gray[500],
                                    painter = painterResource(id = DesignR.drawable.ic_logo_white),
                                    contentDescription = "링큐 로고"
                                )

                                // 검색어 입력 부분
                                BasicTextField(
                                    value = text,
                                    onValueChange = {
                                        text = it.take(MAX_SEARCH_QUERY_LENGTH)
                                    },
                                    modifier = Modifier
                                        .weight(1F),
                                    textStyle = TextStyle(
                                        fontSize = 15.sp,
                                        lineHeight = 22.sp,
                                        fontFamily = font,
                                        fontWeight = FontWeight.Normal,
                                        color = colors.black,
                                    ),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = {
                                        val q = text.trim()
                                        if (q.length >= 2) {
                                            onQueryChange(q)
                                            onQuerySave(q)
                                        }
                                        keyboardController?.hide()
                                    }),
                                    singleLine = true,
                                    decorationBox = { innerTextField ->
                                        Box(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentAlignment = Alignment.CenterStart,
                                        ) {
                                            // 입력값이 없을 때만 placeholder 보임
                                            if (text.isEmpty()) {
                                                Text(
                                                    text = "빠른 링크 검색",
                                                    fontSize = 15.sp,
                                                    lineHeight = 22.sp,
                                                    fontFamily = font,
                                                    fontWeight = FontWeight.Normal,
                                                    color = colors.black.copy(alpha = 0.4f) // placeholder는 살짝 연하게
                                                )
                                            }
                                            innerTextField() // 실제 입력창
                                        }
                                    }
                                )

                                // 검색어 삭제 버튼
                                if(text.isNotEmpty()){
                                    Image(
                                        modifier = Modifier
                                            .padding(end = 18.dp)
                                            .size(18.dp)
                                            .noRippleClickable { text = "" },
                                        painter = painterResource(DesignR.drawable.ic_text_clear),
                                        contentDescription = null
                                    )
                                }
                            }
                        }
                    }

                    // 최근 검색, 검색 결과, 모두 지우기, 수정, 완료 텍스트들
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 65.dp)
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        // 최근 검색 or 검색 결과
                        Text(
                            text = if (text.isEmpty()) "최근 검색" else "검색 결과",
                            fontSize = 14.sp,
                            lineHeight = 16.sp,
                            fontFamily = font,
                            fontWeight = FontWeight.Medium,
                            color = colors.gray[700]
                        )

                        // 입력된 검색어가 없을 때,
                        if(text.isEmpty()){

                            // 수정 상태이면,
                            if (isEditMode) {

                                // 모두 지우기 버튼, 완료 버튼
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(15.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {

                                    // 모두 지우기 버튼
                                    Text(
                                        modifier = Modifier.noRippleClickable(
                                            enabled = !state.isHistoryLoading,
                                            onClick = onQueryClear,
                                        ),
                                        text = "모두 지우기",
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                        fontFamily = font,
                                        fontWeight = FontWeight.Normal,
                                        color = colors.gray[400]
                                    )

                                    // 완료 버튼
                                    Text(

                                        // 클릭 시, 일반 상태로 변경
                                        modifier = Modifier.noRippleClickable {
                                            isEditMode = false
                                        },
                                        text = "완료",
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                        fontFamily = font,
                                        fontWeight = FontWeight.Normal,
                                        color = colors.black
                                    )
                                }
                            } else {    // 일반 상태일 때,

                                // 수정 버튼
                                Text(

                                    // 클릭 시, 수정 상태로 변경
                                    modifier = Modifier.noRippleClickable {
                                        isEditMode = true
                                    },
                                    text = "수정",
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    fontFamily = font,
                                    fontWeight = FontWeight.Normal,
                                    color = colors.gray[400]
                                )
                            }
                        }
                    }

                    // 입력 여부에 따라 최근 검색 기록 or 검색 결과 표시
                    if (text.isBlank()) {

                        if (state.isHistoryLoading && recentQueries.isEmpty()) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 22.dp)
                                    .size(20.dp),
                                color = colors.gray[500],
                                strokeWidth = 2.dp,
                            )
                        } else {
                            // 최근 검색 기록
                            LazyRow(
                                modifier = Modifier.padding(top = 91.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(
                                    items = recentQueries,
                                    key = { it.searchHistoryId }
                                ) {
                                    RecentQueryChip(it)
                                }
                            }

                            state.errorMessage?.let { errorMessage ->
                                Text(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 22.dp),
                                    text = errorMessage.asString(),
                                    fontSize = 13.sp,
                                    color = colors.negative,
                                )
                            }
                        }
                    } else {
                        when (lazySearchResults.loadState.refresh) {
                            is LoadState.Loading -> {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 22.dp)
                                        .size(20.dp),
                                    color = colors.gray[500],
                                    strokeWidth = 2.dp,
                                )
                            }

                            is LoadState.Error -> {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 22.dp)
                                        .noRippleClickable { lazySearchResults.retry() },
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        modifier = Modifier.size(20.dp),
                                        painter = painterResource(DesignR.drawable.ic_search_bar_caution),
                                        contentDescription = stringResource(
                                            R.string.search_results_load_error_icon_description
                                        ),
                                        tint = colors.negative,
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.search_results_load_error_retry
                                        ),
                                        fontSize = 13.sp,
                                        color = colors.negative,
                                    )
                                }
                            }

                            is LoadState.NotLoading -> {
                                if (lazySearchResults.itemCount == 0) {
                                    // "찾으시는 검색어 결과가 없어요!" 공간
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 22.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ){
                                        // "찾으시는 검색어 결과가 없어요!" 아이콘
                                        Icon(
                                            modifier = Modifier.size(20.dp),
                                            painter = painterResource(DesignR.drawable.ic_search_bar_caution),
                                            contentDescription = stringResource(
                                                R.string.search_results_empty_icon_description
                                            ),
                                            tint = colors.negative
                                        )

                                        // "찾으시는 검색어 결과가 없어요!" 텍스트
                                        Text(
                                            text = stringResource(R.string.search_results_empty),
                                            fontSize = 13.sp,
                                            color = colors.negative
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 91.dp)
                                            .padding(horizontal = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(15.dp)
                                    ) {
                                        items(
                                            count = lazySearchResults.itemCount,
                                            key = lazySearchResults.itemKey { it.id },
                                        ) { index ->
                                            lazySearchResults[index]?.let {
                                                SearchResultItemRow(it)
                                            }
                                        }

                                        when (lazySearchResults.loadState.append) {
                                            is LoadState.Loading -> {
                                                item(key = "search_append_loading") {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 8.dp),
                                                        horizontalArrangement = Arrangement.Center,
                                                    ) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(20.dp),
                                                            color = colors.gray[500],
                                                            strokeWidth = 2.dp,
                                                        )
                                                    }
                                                }
                                            }

                                            is LoadState.Error -> {
                                                item(key = "search_append_error") {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 8.dp)
                                                            .noRippleClickable {
                                                                lazySearchResults.retry()
                                                        },
                                                        horizontalArrangement = Arrangement.Center,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Text(
                                                            text = stringResource(
                                                                R.string.search_results_append_error_retry
                                                            ),
                                                            fontSize = 13.sp,
                                                            color = colors.negative,
                                                        )
                                                    }
                                                }
                                            }

                                            is LoadState.NotLoading -> Unit
                                        }
                                    }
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
private fun SearchBarTopSheetPreview() {
    val previewSearchResults = remember {
        // 미리보기에서 최근 검색어를 눌렀을 때도 예시 결과가 표시되도록 로딩 완료 상태를 공급합니다.
        val notLoading = LoadState.NotLoading(endOfPaginationReached = false)
        flowOf(
            PagingData.from(
                data = listOf(
                    SearchResultItem(
                        id = 1L,
                        title = "검색 결과 링크",
                        domainImageUrl = null,
                    )
                ),
                sourceLoadStates = LoadStates(
                    refresh = notLoading,
                    prepend = notLoading,
                    append = notLoading,
                ),
            )
        )
    }

    val darkIcons = remember { mutableStateOf(false) }
    LinkuPreview {
        CompositionLocalProvider(LocalStatusBarDarkIcons provides darkIcons) {
            SearchBarTopSheet(
                visible = true,
                onDismiss = {},
                onQueryChange = {},
                onQueryDelete = {},
                onQueryClear = {},
                onLinkClick = {},
                searchResults = previewSearchResults,
                state = SearchState(
                    recentQueries = listOf(
                        RecentSearchItem(searchHistoryId = 1L, keyword = "최근 검색 1"),
                        RecentSearchItem(searchHistoryId = 2L, keyword = "최근 검색 2"),
                        RecentSearchItem(searchHistoryId = 3L, keyword = "최근 검색 3"),
                    )
                ),
            )
        }
    }
}

/**
 * 최근 검색어가 없는 시트를 상태별로 그리는 프리뷰의 틀입니다.
 *
 * @param state 그릴 최근 검색 기록 상태
 */
@Composable
private fun EmptyHistoryPreview(state: SearchState) {
    val darkIcons = remember { mutableStateOf(false) }

    LinkuPreview {
        CompositionLocalProvider(LocalStatusBarDarkIcons provides darkIcons) {
            SearchBarTopSheet(
                visible = true,
                onDismiss = {},
                onQueryChange = {},
                onQueryDelete = {},
                onQueryClear = {},
                onLinkClick = {},
                searchResults = remember { flowOf(PagingData.empty()) },
                state = state,
            )
        }
    }
}

@Preview(name = "최근 검색어 로딩", showBackground = true)
@Composable
private fun SearchBarTopSheetHistoryLoadingPreview() {
    EmptyHistoryPreview(SearchState(isHistoryLoading = true))
}

@Preview(name = "최근 검색어 없음", showBackground = true)
@Composable
private fun SearchBarTopSheetHistoryEmptyPreview() {
    EmptyHistoryPreview(SearchState())
}

@Preview(name = "최근 검색어 오류", showBackground = true)
@Composable
private fun SearchBarTopSheetHistoryErrorPreview() {
    EmptyHistoryPreview(SearchState(errorMessage = DataError.Network.NO_INTERNET.toUiText()))
}
