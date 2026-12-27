package com.linku.file.presentation.ui.top.bar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.file.domain.model.ParentFolderSort
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.preset.FolderMenuStyle
import com.linku.core.designsystem.preset.LinkuLogoStyle
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.color.CategoryColorStyle
import com.linku.core.designsystem.theme.linkuColors
import com.linku.file.presentation.ui.top.bar.component.FileSearchBar
import com.linku.file.presentation.ui.top.bar.component.FolderScopeListLayout
import com.linku.file.presentation.ui.top.bar.component.FolderScopeListMenu
import com.linku.file.presentation.ui.top.bar.component.MyListLayout
import com.linku.file.presentation.ui.top.bar.component.MyListMenu
import com.linku.file.presentation.ui.top.bar.component.ParentFolderSortMenu
import com.linku.file.presentation.viewmodel.folder.state.FileNavigationState
import com.linku.file.presentation.viewmodel.folder.state.SharedFolderScope

/**
 * 파일 화면의 로고, 검색, 폴더 범위 선택과 상위 폴더 정렬 액션을 표시합니다.
 *
 * @param location 현재 보고 있는 파일 화면의 위치
 * @param parentFolders 나의 폴더 경로 메뉴에 표시할 상위 폴더 목록
 * @param subFolders 나의 폴더 경로 메뉴에 표시할 하위 폴더 목록
 * @param categoryColorMap 상위 폴더 이름별 색상
 * @param topMenuExpanded 폴더 범위 메뉴의 펼침 여부
 * @param bottomMenuExpanded 나의 폴더 경로 메뉴의 펼침 여부
 * @param parentFolderSort 현재 기기에 적용된 상위 폴더 정렬 기준
 * @param personalScopeLabel 나의 폴더 범위의 문구
 * @param sharedScopeLabel 공유폴더 범위의 문구
 * @param sharedListScopeLabel 공유폴더 목록의 현재 범위 문구. 목록이 아니면 `null`
 * @param onTopMenuExpandedChange 폴더 범위 메뉴의 펼침 여부가 바뀔 때의 콜백
 * @param onBottomMenuExpandedChange 나의 폴더 경로 메뉴의 펼침 여부가 바뀔 때의 콜백
 * @param onParentFolderClick 경로 메뉴에서 다른 상위 폴더를 고를 때의 콜백
 * @param onSubFolderClick 경로 메뉴에서 다른 하위 폴더를 고를 때의 콜백
 * @param onParentFolderSortSelected 정렬 기준을 고를 때의 콜백
 * @param onSearchClick 빠른 링크 검색 영역을 누를 때의 콜백
 * @param onSelectPersonalScope 나의 폴더 범위를 고를 때의 콜백
 * @param onSelectSharedScope 공유폴더 범위를 고를 때의 콜백
 */
@Composable
internal fun FileTopBar(
    location: FileNavigationState,
    parentFolders: List<FolderSimpleInfo>,
    subFolders: List<FolderSimpleInfo>,
    categoryColorMap: Map<String, CategoryColorStyle>,
    topMenuExpanded: Boolean,
    bottomMenuExpanded: Boolean,
    parentFolderSort: ParentFolderSort,
    personalScopeLabel: String,
    sharedScopeLabel: String,
    sharedListScopeLabel: String?,
    onTopMenuExpandedChange: (Boolean) -> Unit,
    onBottomMenuExpandedChange: (Boolean) -> Unit,
    onParentFolderClick: (FolderSimpleInfo) -> Unit,
    onSubFolderClick: (FolderSimpleInfo) -> Unit,
    onParentFolderSortSelected: (ParentFolderSort) -> Unit,
    onSearchClick: () -> Unit,
    onSelectPersonalScope: () -> Unit,
    onSelectSharedScope: () -> Unit,
) {
    val colors = MaterialTheme.linkuColors
    val density = LocalDensity.current
    var sortMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var myListAnchorWidth by remember { mutableStateOf(0.dp) }
    val showParentFolderSort = location == FileNavigationState.PersonalTop
    val isSharedFolders = location !is FileNavigationState.Personal

    LaunchedEffect(
        showParentFolderSort,
        topMenuExpanded,
        bottomMenuExpanded,
    ) {
        if (
            !showParentFolderSort ||
            topMenuExpanded ||
            bottomMenuExpanded
        ) {
            sortMenuExpanded = false
        }
    }

    // 내부 요소들을 겹쳐서 배치하는 Box
    Box(
        // 전체 영역을 가득 채우도록
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
            // Box 배경에 메인 그라데이션 적용
            .background(brush = colors.maincolor)
            // 배경은 상태 바 뒤까지 칠하고 내용은 그 아래 168dp에 배치
            .statusBarsPadding()
            .height(168.dp)
    ) {

        // 1. 흐린 로고 (배경 맨 뒤)
        Icon(
            // 투명도 낮게 (alpha=0.2f)
            modifier = Modifier
                .alpha(0.2f)
                // 오른쪽 위에 정렬
                .align(Alignment.TopEnd)
                // 위쪽 여백 (42dp), 오른쪽으로 22.5dp 밀기
                .padding(top = 42.dp)
                .offset(x = 22.5.dp)
                // 아이콘 크기 지정 (149.49 x 106 dp)
                .size(width = 149.49561.dp, height = 106.dp),
            // 아이콘 색상 (흰색)
            tint = colors.white,
            // 사용할 아이콘 이미지 리소스
            painter = painterResource(id = com.linku.core.designsystem.R.drawable.ic_logo_white),
            // 이미지 설명 ("링큐 투명 로고")
            contentDescription = "링큐 투명 로고"
        )

        // 2. 타이틀(링큐)
        Text(
            // 왼쪽 위에 정렬
            modifier = Modifier
                .align(Alignment.TopStart)
                // 왼쪽 35dp, 위 14dp 여백
                .padding(start = 35.dp, top = 14.dp),
            // 텍스트 내용 ("링큐")
            text = "링큐",
            // 폰트 크기 (24sp)
            fontSize = LinkuLogoStyle.fontSize,
            // 사용할 폰트
            fontFamily = LinkuLogoStyle.fontFamily,
            // 폰트 굵기 (Normal)
            fontWeight = LinkuLogoStyle.fontWeight,
            // 글자색 (흰색)
            color = colors.white,
        )

        // 3. 검색창 (FileSearchBar)
        Box(
            // 상단 중앙에 정렬
            modifier = Modifier
                .align(Alignment.TopCenter)
                // 위쪽 여백 (53dp)
                .padding(top = 53.dp, start = 16.dp, end = 16.dp)
                .noRippleClickable(onClick = onSearchClick),
        ) {
            // 커스텀 검색창
            FileSearchBar()
        }

        // 4. 폴더 리스트 레이아웃
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                // 좌우 20dp, 위쪽 115dp 여백
                .padding(start = 20.dp, top = 115.dp, end = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ){
            Box(
                // 왼쪽 위에 정렬
                modifier = Modifier
                    .noRippleClickable {
                        onTopMenuExpandedChange(true)
                    },
            ) {
                // 폴더 리스트 컴포저블
                FolderScopeListLayout(
                    folderName = if (isSharedFolders) {
                        sharedScopeLabel
                    } else {
                        personalScopeLabel
                    },
                )

                FolderScopeListMenu(
                    isSharedFolders = isSharedFolders,
                    personalLabel = personalScopeLabel,
                    sharedLabel = sharedScopeLabel,
                    expanded = topMenuExpanded,
                    onDismissRequest = { onTopMenuExpandedChange(false) },
                    onSelectMyFolders = onSelectPersonalScope,
                    onSelectSharedFolders = onSelectSharedScope,
                )

            }

            // 상위 폴더나 하위 폴더를 보고 있을 때만 경로 표시
            val parentFolder = when (location) {
                is FileNavigationState.PersonalBottom -> location.parentFolder
                is FileNavigationState.PersonalLinks -> location.parentFolder
                else -> null
            }
            val folder = (location as? FileNavigationState.PersonalLinks)?.folder

            if (parentFolder != null) {
                Box(
                    // 왼쪽 위에 정렬
                    modifier = Modifier
                        .onSizeChanged { size ->
                            myListAnchorWidth = with(density) { size.width.toDp() }
                        }
                        .noRippleClickable {
                            onBottomMenuExpandedChange(true)
                        },
                ) {
                    // 폴더 리스트 컴포저블
                    MyListLayout(
                        parentFolderName = parentFolder.folderName,
                        folderName = folder?.folderName,
                        colorStyle = categoryColorMap[parentFolder.folderName]
                            ?: CategoryColorStyle.DEFAULT,
                    )

                    MyListMenu(
                        expanded = bottomMenuExpanded,
                        parentFolders = parentFolders,
                        subFolders = subFolders,
                        selectedParentFolder = parentFolder,
                        selectedFolder = folder,
                        categoryColorMap = categoryColorMap,
                        parentFolderAnchorWidth = myListAnchorWidth,
                        onDismissRequest = { onBottomMenuExpandedChange(false) },
                        onParentFolderClick = onParentFolderClick,
                        onSubFolderClick = onSubFolderClick,
                    )
                }
            } else if (sharedListScopeLabel != null) {
                SharedScopeListLayout(label = sharedListScopeLabel)
            }
        }

        // 5. 알람 아이콘 (오른쪽 위)
        // 다인누나의 요구사항에 맞춰 제거함.
//        Icon(
//            // 오른쪽 위에 정렬
//            modifier = Modifier
//                .align(Alignment.TopEnd)
//                // 오른쪽 29.8dp, 위 50.38dp 여백
//                .padding(end = 29.8.dp, top = 50.38.dp)
//                // 아이콘 크기 (22.26 x 27.18 dp)
//                .size(width = 22.25668.dp, height = 27.17871.dp),
//            // 아이콘 색상 (흰색)
//            tint = colors.white,
//            // 사용할 아이콘 이미지 리소스
//            painter = painterResource(id = com.linku.core.designsystem.R.drawable.ic_alarm),
//            // 이미지 설명 ("알람")
//            contentDescription = "알람",
//        )

        // 6. 상위 폴더 정렬 메뉴 (오른쪽 아래)
        if (showParentFolderSort) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 20.dp, top = 115.dp),
            ) {
                ParentFolderSortMenu(
                    selectedSort = parentFolderSort,
                    expanded = sortMenuExpanded,
                    onExpandedChange = { expanded ->
                        if (expanded) {
                            onTopMenuExpandedChange(false)
                            onBottomMenuExpandedChange(false)
                        }
                        sortMenuExpanded = expanded
                    },
                    onSortSelected = onParentFolderSortSelected,
                )
            }
        }
    }

}

/** Figma 공유 목록의 현재 범위를 표시하는 비대화형 분홍색 칩입니다. */
@Composable
private fun SharedScopeListLayout(
    label: String,
) {
    Box(
        modifier = Modifier
            .height(FolderMenuStyle.sharedBadgeHeight)
            .clip(FolderMenuStyle.sharedBadgeShape)
            .background(FolderMenuStyle.sharedBadgeBackground)
            .padding(horizontal = FolderMenuStyle.sharedBadgePadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = FolderMenuStyle.sharedBadgeText,
            fontSize = 16.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}


// 프리뷰의 경로와 색상에 함께 쓰는 폴더
private val previewParentFolder = FolderSimpleInfo(
    folderId = 1L,
    folderName = "어학",
    parentFolderId = 0L,
    isBookmarked = false,
)

/**
 * 메뉴를 접은 상단 바를 위치만 바꿔 그리는 프리뷰 공통 내용입니다.
 *
 * @param location 표시할 위치
 * @param sharedListScopeLabel 공유폴더 목록의 범위 문구
 */
@Composable
private fun FileTopBarPreviewContent(
    location: FileNavigationState,
    sharedListScopeLabel: String?,
) {
    LinkuPreview {
        FileTopBar(
            location = location,
            parentFolders = listOf(previewParentFolder),
            subFolders = emptyList(),
            categoryColorMap = mapOf(
                previewParentFolder.folderName to CategoryColorStyle.categoryStyleList.first(),
            ),
            topMenuExpanded = false,
            bottomMenuExpanded = false,
            parentFolderSort = ParentFolderSort.NAME,
            personalScopeLabel = "나의 폴더",
            sharedScopeLabel = "공유폴더",
            sharedListScopeLabel = sharedListScopeLabel,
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

@Preview(name = "상위 폴더 목록", widthDp = 412)
@Composable
private fun FileTopBarPersonalTopPreview() {
    FileTopBarPreviewContent(
        location = FileNavigationState.PersonalTop,
        sharedListScopeLabel = null,
    )
}

@Preview(name = "하위 폴더 목록", widthDp = 412)
@Composable
private fun FileTopBarPersonalBottomPreview() {
    FileTopBarPreviewContent(
        location = FileNavigationState.PersonalBottom(previewParentFolder),
        sharedListScopeLabel = null,
    )
}

@Preview(name = "하위 폴더의 링크 목록", widthDp = 412)
@Composable
private fun FileTopBarPersonalLinksPreview() {
    FileTopBarPreviewContent(
        location = FileNavigationState.PersonalLinks(
            parentFolder = previewParentFolder,
            folder = FolderSimpleInfo(
                folderId = 2L,
                folderName = "단어장",
                parentFolderId = 1L,
                isBookmarked = false,
            ),
        ),
        sharedListScopeLabel = null,
    )
}

@Preview(name = "공유폴더 목록", widthDp = 412)
@Composable
private fun FileTopBarSharedListPreview() {
    FileTopBarPreviewContent(
        location = FileNavigationState.SharedFolderList(SharedFolderScope.SharedByMe),
        sharedListScopeLabel = "공유한 폴더",
    )
}
