package com.linku.file.presentation.ui.top.bar.component

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.core.designsystem.R
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.preset.FolderMenuStyle
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.color.CategoryColorStyle
import com.linku.core.designsystem.theme.file.MyListMenuStyle
import com.linku.core.designsystem.theme.linkuColors
import timber.log.Timber

private const val SUB_FOLDER_MENU_ROW_HEIGHT = 34

private const val PARENT_FOLDER_MENU_CONTENT_VERTICAL_PADDING = 20
private const val PARENT_FOLDER_MENU_ROW_START_PADDING = 18
private const val PARENT_FOLDER_MENU_ROW_END_PADDING = 12
private const val PARENT_FOLDER_MENU_ROW_SPACING = 14.8f
private const val PARENT_FOLDER_MENU_LEADING_TEXT_SPACING = 12

/**
 * 나의 폴더 경로를 눌렀을 때 폴더 목록을 펼치는 드롭다운 메뉴입니다.
 *
 * 상위 폴더를 보고 있으면 상위 폴더 목록을, 링크 목록을 보고 있으면 같은 상위 폴더의 하위 폴더 목록을 보여 줍니다.
 *
 * @param expanded 메뉴의 펼침 여부
 * @param parentFolders 표시할 상위 폴더 목록
 * @param subFolders 표시할 하위 폴더 목록
 * @param selectedParentFolder 현재 보고 있는 상위 폴더. 없으면 `null`
 * @param selectedFolder 현재 보고 있는 하위 폴더. 상위 폴더를 보고 있으면 `null`
 * @param categoryColorMap 상위 폴더 이름별 색상. 없는 이름은 기본 색상을 씀
 * @param parentFolderAnchorWidth 메뉴를 가운데에 맞출 경로 버튼의 너비. `0.dp`면 왼쪽에 맞춤
 * @param onDismissRequest 메뉴 바깥을 누르거나 메뉴를 닫으려 할 때의 콜백
 * @param onParentFolderClick 상위 폴더 선택 콜백. 이미 보고 있는 폴더에는 불리지 않음
 * @param onSubFolderClick 하위 폴더 선택 콜백. 이미 보고 있는 폴더에는 불리지 않음
 * @param modifier 메뉴에 적용할 Modifier
 */
@Composable
internal fun MyListMenu(
    expanded: Boolean,
    parentFolders: List<FolderSimpleInfo>,
    subFolders: List<FolderSimpleInfo>,
    selectedParentFolder: FolderSimpleInfo?,
    selectedFolder: FolderSimpleInfo?,
    categoryColorMap: Map<String, CategoryColorStyle>,
    parentFolderAnchorWidth: Dp,
    onDismissRequest: () -> Unit,
    onParentFolderClick: (FolderSimpleInfo) -> Unit,
    onSubFolderClick: (FolderSimpleInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.linkuColors
    val isLinks = selectedFolder != null

    // ----------------------------스크롤 바 추후 수정----------------------------
    val menuHeight = MyListMenuStyle.parentHeight.value
    val menuWidth = MyListMenuStyle.parentWidth.value

    // 스크롤 바 너비비 = 스크롤 바 너비 / 메뉴 너비
    val scrollBarWidthWeight = 4f / menuWidth

    // 스크롤 바 길이비 = 메뉴 길이 / 전체 아이템 총 길이
    val scrollBarHeightWeight = menuHeight / (subFolders.size * MENU_ITEM_HEIGHT)

    // 트랙(스크롤바가 움직이는 레일) 높이
    var trackHeight by remember { mutableIntStateOf(0) }


    val menuScrollState = rememberScrollState()

    LaunchedEffect(expanded) {
        if(expanded)
            menuScrollState.scrollTo(0)
    }

    val scrollable by remember {
        derivedStateOf { menuScrollState.maxValue > 0 }
    }

    val currentScrollValue = menuScrollState.value
    val maxScrollValue = menuScrollState.maxValue

    // thumb(움직이는 막대) 높이/오프셋을 계산
    val thumbHeight by remember(trackHeight, maxScrollValue) {
        derivedStateOf {
            if (trackHeight <= 0) 0f
            else if (maxScrollValue <= 0) 0f // 스크롤 불가면 전체(사실상 숨겨도 됨)
            else {
                val contentHeightPx = trackHeight + maxScrollValue
                val ratio = trackHeight.toFloat() / contentHeightPx.toFloat()
                // UX용 최소 높이(너무 작아지면 안 보임 방지) - 필요 없으면 삭제 가능
                /*val minThumbPx = (18.dp.value * (trackHeight / 264f)).roundToInt()
                max((trackHeight * ratio).roundToInt(), minThumbPx)*/
                //(trackHeight * ratio).roundToInt()
                //ratio
                menuHeight * ratio
            }
        }
    }

    val thumbTopPadding by remember(trackHeight, maxScrollValue, currentScrollValue, thumbHeight) {
        derivedStateOf {
            if (trackHeight <= 0) 0f
            else if (maxScrollValue <= 0) 0f
            else {
                val movableRange = (trackHeight - thumbHeight).coerceAtLeast(0F)
                val ratio = currentScrollValue.toFloat() / maxScrollValue.toFloat()
                val contentHeightPx = trackHeight + maxScrollValue
                val thumbRatio = trackHeight.toFloat() / contentHeightPx.toFloat()
                val r = (1 - thumbRatio) * ratio
                //(movableRange * ratio).roundToInt()
                //(trackHeight * ratio).roundToInt()
                r
            }
        }
    }

    @Composable
    fun ScrollBar(modifier: Modifier) {
        Timber.tag("SB").d("value=${menuScrollState.value}, max=${menuScrollState.maxValue}, track=$trackHeight, thumb=$thumbHeight, off=$thumbTopPadding")
        Timber.tag("SB").d("thumbTopPadding=$thumbTopPadding, thumbHeight=$thumbHeight")
        Timber.tag("SB").d("scrollable=$scrollable")

        // 스크롤이 가능한 경우에만 표시(원하면 항상 표시로 바꿀 수 있음)
        if (/*maxScrollValue > 0 && trackHeight > 0 && */thumbHeight > 0f) {
            Column(
                modifier = modifier
                    .onSizeChanged {
                        Timber.tag("SB").d("onSizeChanged")

                        trackHeight = it.height
                   }
            ) {
                Spacer(modifier = Modifier
                    .fillMaxHeight(thumbTopPadding)

                    .fillMaxWidth()
                    /*.background(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.blue[200].copy(alpha = 0.5f)
                    )*/
                )

                // thumb
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(thumbHeight.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.gray[500])
                )
            }
        } else {
            // 트랙 높이 측정은 해야 하니까(첫 프레임), 투명 트랙만 깔아둠
            Box(
                modifier = modifier
                    .onSizeChanged { trackHeight = it.height }
            )
        }
    }
    // ----------------------------스크롤 바 추후 수정----------------------------

    val parentFolderMenuOffsetX = if (parentFolderAnchorWidth > 0.dp) {
        (parentFolderAnchorWidth - MyListMenuStyle.parentPopupWidth) / 2f
    } else {
        -MyListMenuStyle.shadowHorizontalPadding
    }

    DropdownMenu(
        modifier = if (isLinks) {
            modifier.width(MyListMenuStyle.subPopupWidth)
        } else {
            modifier.width(MyListMenuStyle.parentPopupWidth)
        },
        shape = RectangleShape,
        offset = if (isLinks) {
            DpOffset(
                x = -MyListMenuStyle.shadowHorizontalPadding,
                // DropdownMenu의 기본 상단 패딩 8dp와 그림자 상단 영역 11dp를 보정합니다.
                y = (-9).dp,
            )
        } else {
            DpOffset(
                x = parentFolderMenuOffsetX,
                // 기본 상단 패딩 8dp와 그림자 상단 영역 11dp 뒤에 메뉴가 10dp 아래 오도록 맞춥니다.
                y = (-9).dp,
            )
        },
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {

        // 링크 목록 위 스크롤 바를 띄우는 박스
        Box{
            MyListMenuContent(
                parentFolders = parentFolders,
                subFolders = subFolders,
                selectedParentFolder = selectedParentFolder,
                selectedFolder = selectedFolder,
                categoryColorMap = categoryColorMap,
                scrollState = menuScrollState,
                onDismissRequest = onDismissRequest,
                onParentFolderClick = onParentFolderClick,
                onSubFolderClick = onSubFolderClick,
            )

            /*if(scrollable){
                ScrollBar(
                    modifier = Modifier
                        //.fillMaxWidth(SCROLL_BAR_WIDTH_WEIGHT)
                        //.fillMaxHeight()
                        .align(Alignment.TopEnd)
                        .height(264.dp)
                        .width(4.dp)
                )
            }*/
        }
    }
}

/**
 * 폴더 메뉴 안의 목록과 그림자 여백입니다.
 *
 * @param parentFolders 표시할 상위 폴더 목록
 * @param subFolders 표시할 하위 폴더 목록
 * @param selectedParentFolder 현재 보고 있는 상위 폴더. 없으면 `null`
 * @param selectedFolder 현재 보고 있는 하위 폴더. `null`이면 상위 폴더 목록을 표시함
 * @param categoryColorMap 상위 폴더 이름별 색상
 * @param scrollState 목록의 스크롤 상태
 * @param onDismissRequest 그림자 여백을 누를 때의 콜백
 * @param onParentFolderClick 상위 폴더 선택 콜백
 * @param onSubFolderClick 하위 폴더 선택 콜백
 */
@Composable
private fun MyListMenuContent(
    parentFolders: List<FolderSimpleInfo>,
    subFolders: List<FolderSimpleInfo>,
    selectedParentFolder: FolderSimpleInfo?,
    selectedFolder: FolderSimpleInfo?,
    categoryColorMap: Map<String, CategoryColorStyle>,
    scrollState: ScrollState,
    onDismissRequest: () -> Unit,
    onParentFolderClick: (FolderSimpleInfo) -> Unit,
    onSubFolderClick: (FolderSimpleInfo) -> Unit,
) {
    val colors = MaterialTheme.linkuColors

    if (selectedFolder == null) {
        val dismissAreaModifier = Modifier.pointerInput(onDismissRequest) {
            detectTapGestures { onDismissRequest() }
        }

        Box {
            Surface(
                modifier = Modifier
                    .padding(
                        start = MyListMenuStyle.shadowHorizontalPadding,
                        top = MyListMenuStyle.shadowTopPadding,
                        end = MyListMenuStyle.shadowHorizontalPadding,
                        bottom = MyListMenuStyle.shadowBottomPadding,
                    )
                    .width(MyListMenuStyle.parentWidth)
                    .height(MyListMenuStyle.parentHeight)
                    .dropShadow(
                        shape = FolderMenuStyle.shape,
                        shadow = FolderMenuStyle.popupShadow,
                    ),
                shape = FolderMenuStyle.shape,
                color = colors.white,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(
                            vertical = PARENT_FOLDER_MENU_CONTENT_VERTICAL_PADDING.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(
                        PARENT_FOLDER_MENU_ROW_SPACING.dp
                    ),
                ) {
                    parentFolders.forEach { folder ->
                        val selected = folder.folderId == selectedParentFolder?.folderId
                        val colorStyle = categoryColorMap[folder.folderName]
                                ?: CategoryColorStyle.DEFAULT

                        MyListMenuRow(
                            leadingColor = colorStyle.color4,
                            text = folder.folderName,
                            enabled = !selected,
                            onClick = { onParentFolderClick(folder) },
                        )
                    }
                }
            }

            // 그림자 여백은 시각적으로 메뉴 바깥이므로 탭하면 메뉴를 닫습니다.
            Box(modifier = Modifier.matchParentSize()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(MyListMenuStyle.shadowTopPadding)
                        .then(dismissAreaModifier)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(MyListMenuStyle.shadowBottomPadding)
                        .then(dismissAreaModifier)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .width(MyListMenuStyle.shadowHorizontalPadding)
                        .then(dismissAreaModifier)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(MyListMenuStyle.shadowHorizontalPadding)
                        .then(dismissAreaModifier)
                )
            }
        }
    } else {
        val dismissAreaModifier = Modifier.pointerInput(onDismissRequest) {
            detectTapGestures { onDismissRequest() }
        }

        Box {
            Surface(
                modifier = Modifier
                    .padding(
                        start = MyListMenuStyle.shadowHorizontalPadding,
                        top = MyListMenuStyle.shadowTopPadding,
                        end = MyListMenuStyle.shadowHorizontalPadding,
                        bottom = MyListMenuStyle.shadowBottomPadding,
                    )
                    .width(MyListMenuStyle.subWidth)
                    .heightIn(max = MyListMenuStyle.subMaxHeight)
                    .dropShadow(
                        shape = FolderMenuStyle.shape,
                        shadow = FolderMenuStyle.popupShadow,
                    ),
                shape = FolderMenuStyle.shape,
                color = colors.white,
            ) {
                Column(
                    modifier = Modifier
                        .heightIn(max = MyListMenuStyle.subMaxHeight)
                        .verticalScroll(scrollState)
                        .padding(vertical = 15.dp),
                ) {
                    subFolders.forEach { folder ->
                        val selected = folder.folderId == selectedFolder.folderId

                        SubFolderMenuRow(
                            colorStyle = categoryColorMap[selectedParentFolder?.folderName]
                                    ?: CategoryColorStyle.DEFAULT,
                            text = folder.folderName,
                            selected = selected,
                            onClick = { onSubFolderClick(folder) },
                        )
                    }
                }
            }

            // 그림자 여백은 시각적으로 메뉴 바깥이므로 탭하면 기존처럼 메뉴를 닫습니다.
            Box(modifier = Modifier.matchParentSize()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(MyListMenuStyle.shadowTopPadding)
                        .then(dismissAreaModifier)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(MyListMenuStyle.shadowBottomPadding)
                        .then(dismissAreaModifier)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .width(MyListMenuStyle.shadowHorizontalPadding)
                        .then(dismissAreaModifier)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(MyListMenuStyle.shadowHorizontalPadding)
                        .then(dismissAreaModifier)
                )
            }
        }
    }
}

private const val MENU_ITEM_HEIGHT = 25

@Composable
private fun MyListMenuRow(
    modifier: Modifier = Modifier,
    leadingColor: Color?,
    text: String,
    enabled: Boolean,
    onClick: () -> Unit
){
    val colors = MaterialTheme.linkuColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(MENU_ITEM_HEIGHT.dp)
            .noRippleClickable(enabled = enabled, onClick = onClick)
            .padding(
                start = PARENT_FOLDER_MENU_ROW_START_PADDING.dp,
                end = PARENT_FOLDER_MENU_ROW_END_PADDING.dp,
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingColor != null) {
            Box(
                modifier = Modifier
                    .size(MENU_ITEM_HEIGHT.dp)
                    .clip(CircleShape)
                    .background(color = leadingColor)
            )
            Spacer(modifier = Modifier.width(PARENT_FOLDER_MENU_LEADING_TEXT_SPACING.dp))
        }

        Text(
            text = text,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight(400),
            letterSpacing = 0.sp,
            color = colors.gray[800],
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SubFolderMenuRow(
    colorStyle: CategoryColorStyle,
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.linkuColors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(SUB_FOLDER_MENU_ROW_HEIGHT.dp)
            .noRippleClickable(enabled = !selected, onClick = onClick)
            .padding(start = 21.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.ic_checked),
                contentDescription = null,
                tint = colorStyle.color4,
                modifier = Modifier.size(width = 15.dp, height = 12.dp),
            )
        } else {
            Spacer(modifier = Modifier.size(width = 15.dp, height = 12.dp))
        }

        Spacer(modifier = Modifier.width(14.dp))

        Text(
            text = text,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight(400),
            color = if (selected) colorStyle.color4 else colors.gray[800],
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// 상위 폴더 메뉴가 스크롤되는 길이까지 채운 프리뷰용 목록
private val previewParentFolders = listOf(
    "어학", "자기계발", "커리어", "재테크", "여행", "요리", "운동", "디자인", "개발", "독서", "음악", "영화",
).mapIndexed { index, name ->
    FolderSimpleInfo(folderId = index + 1L, folderName = name, parentFolderId = 0L, isBookmarked = false)
}

private val previewSubFolders = listOf("단어장", "일본어 듣기 연습 유튜브", "토익").mapIndexed { index, name ->
    FolderSimpleInfo(folderId = index + 101L, folderName = name, parentFolderId = 1L, isBookmarked = false)
}

private val previewCategoryColorMap = previewParentFolders
    .zip(CategoryColorStyle.categoryStyleList)
    .associate { (folder, style) -> folder.folderName to style }

@Preview(name = "상위 폴더 메뉴 펼침", showBackground = true)
@Composable
private fun MyListMenuParentFoldersPreview() {
    LinkuPreview {
        MyListMenuContent(
            parentFolders = previewParentFolders,
            subFolders = previewSubFolders,
            selectedParentFolder = previewParentFolders.first(),
            selectedFolder = null,
            categoryColorMap = previewCategoryColorMap,
            scrollState = rememberScrollState(),
            onDismissRequest = {},
            onParentFolderClick = {},
            onSubFolderClick = {},
        )
    }
}

@Preview(name = "하위 폴더 메뉴 펼침", showBackground = true)
@Composable
private fun MyListMenuSubFoldersPreview() {
    LinkuPreview {
        MyListMenuContent(
            parentFolders = previewParentFolders,
            subFolders = previewSubFolders,
            selectedParentFolder = previewParentFolders.first(),
            selectedFolder = previewSubFolders.first(),
            categoryColorMap = previewCategoryColorMap,
            scrollState = rememberScrollState(),
            onDismissRequest = {},
            onParentFolderClick = {},
            onSubFolderClick = {},
        )
    }
}
