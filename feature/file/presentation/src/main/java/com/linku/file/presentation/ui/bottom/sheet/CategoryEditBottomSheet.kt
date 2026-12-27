package com.linku.file.presentation.ui.bottom.sheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cheonjaeung.compose.grid.SimpleGridCells
import com.cheonjaeung.compose.grid.VerticalGrid
import com.linku.core.designsystem.R
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.color.CategoryColorStyle
import com.linku.core.designsystem.theme.linkuColors

/**
 * 선택한 카테고리의 대표 색상을 변경하는 바텀시트입니다.
 *
 * 카테고리 이름은 바꿀 수 없어 안내 문구만 표시합니다.
 *
 * @param visible 바텀시트 표시 여부
 * @param onConfirm 저장 버튼 콜백. 서버에 보낼 색상 ID와 화면에 표시할 색상을 전달함
 * @param onDismiss 바텀시트를 닫을 때의 콜백
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CategoryEditBottomSheet(
    visible: Boolean,
    onConfirm: (colorId: Long, colorStyle: CategoryColorStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    // 고른 색상의 순서. 고르지 않았으면 null
    var selectedColorIndex by remember { mutableStateOf<Int?>(null) }
    var expanded by remember { mutableStateOf(false) }

    FileBottomSheet(
        title = CATEGORY_EDIT_TITLE,
        body = CATEGORY_EDIT_BODY,
        buttonText = CATEGORY_EDIT_BUTTON,
        visible = visible,
        isReady = selectedColorIndex != null,
        sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true
        ),
        onOkay = {
            selectedColorIndex?.let { index ->
                // 서버의 색상 ID는 1부터 시작함
                onConfirm(index + 1L, CategoryColorStyle.categoryStyleList[index])
            }
        },
        onDismiss = {
            // 다시 열 때 이전 선택이 남지 않도록 초기화
            selectedColorIndex = null
            expanded = false
            onDismiss()
        },
    ) {
        CategoryEditFields(
            selectedColorIndex = selectedColorIndex,
            expanded = expanded,
            onExpandedChange = { expanded = it },
            onColorSelected = { selectedColorIndex = it },
        )
    }
}

private const val CATEGORY_EDIT_TITLE = "해당 카테고리를 수정하시겠습니까?"
private const val CATEGORY_EDIT_BODY = "새 카테고리명을 입력하고 대표 색상을 지정해주세요!"
private const val CATEGORY_EDIT_BUTTON = "저장"

/**
 * 카테고리 이름 안내와 색상 선택 영역입니다.
 *
 * @param selectedColorIndex 고른 색상의 순서. 고르지 않았으면 `null`
 * @param expanded 색상 목록의 펼침 여부
 * @param onExpandedChange 색상 목록의 펼침 여부가 바뀔 때의 콜백
 * @param onColorSelected 색상을 고를 때의 콜백. 색상의 순서를 전달함
 */
@Composable
private fun CategoryEditFields(
    selectedColorIndex: Int?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onColorSelected: (Int) -> Unit,
) {
    Column {
        FileBottomSheetTextField(
            value = "",
            onValueChange = {},
            placeholderText = "카테고리명은 현재 변경 불가능합니다.",
            enabled = false,
        )

        Spacer(modifier = Modifier.height(19.dp))

        CategoryColorSelector(
            selectedColor = selectedColorIndex
                ?.let { CategoryColorStyle.categoryStyleList[it].color4 }
                ?: MaterialTheme.linkuColors.gray[300],
            expanded = expanded,
            onExpandedChange = onExpandedChange,
            onColorSelected = onColorSelected,
        )
    }
}

/**
 * 고른 색상과 펼칠 수 있는 색상 목록입니다.
 *
 * @param selectedColor 고른 색상 자리에 표시할 색
 * @param expanded 색상 목록의 펼침 여부
 * @param onExpandedChange 화살표를 누를 때의 콜백. 바뀔 펼침 여부를 전달함
 * @param onColorSelected 색상을 고를 때의 콜백. 색상의 순서를 전달함
 */
@Composable
private fun CategoryColorSelector(
    selectedColor: Color,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onColorSelected: (Int) -> Unit,
) {
    val colors = MaterialTheme.linkuColors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "색상 변경",
            fontSize = 15.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Normal,
            color = colors.gray[800],
        )

        Spacer(modifier = Modifier.weight(1f))

        Box(
            modifier = Modifier
                .size(25.dp)
                .clip(CircleShape)
                .background(selectedColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                modifier = Modifier.fillMaxWidth(0.45f),
                painter = painterResource(R.drawable.ic_checked),
                tint = colors.white,
                contentDescription = null,
            )
        }

        val rotation by animateFloatAsState(
            targetValue = if (expanded) 180f else 0f,
            label = "화살표 회전 애니메이션",
        )

        Box(
            modifier = Modifier
                .padding(start = 10.dp)
                .size(width = 13.dp, height = 15.dp)
                .noRippleClickable { onExpandedChange(!expanded) },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    // Row의 기존 가로 배치는 유지하고 회전 합성 버퍼만 15×15dp로 확장합니다.
                    .requiredSize(15.dp)
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        if (expanded) {
                            drawRect(colors.maincolor, blendMode = BlendMode.SrcIn)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    modifier = Modifier
                        .size(width = 13.dp, height = 7.dp)
                        .rotate(rotation),
                    tint = colors.gray[600],
                    painter = painterResource(id = R.drawable.check_img),
                    contentDescription = "아래 화살표",
                )
            }
        }
    }

    AnimatedVisibility(
        modifier = Modifier.padding(horizontal = 26.5.dp),
        visible = expanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        VerticalGrid(
            modifier = Modifier.padding(top = 14.dp),
            columns = SimpleGridCells.Fixed(8),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(7.5.dp),
        ) {
            for ((index, colorStyle) in CategoryColorStyle.categoryStyleList.withIndex()) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .size(25.dp)
                            .clip(CircleShape)
                            .background(colorStyle.color4)
                            .align(Alignment.Center)
                            .noRippleClickable {
                                onColorSelected(index)
                            },
                        contentAlignment = Alignment.Center,
                    ) {}
                }
            }
        }
    }
}

/**
 * 색상 변경 시트의 내용을 상태만 바꿔 그리는 프리뷰 공통 내용입니다.
 *
 * @param selectedColorIndex 고른 색상의 순서
 * @param expanded 색상 목록의 펼침 여부
 */
@Composable
private fun CategoryEditPreviewContent(
    selectedColorIndex: Int?,
    expanded: Boolean,
) {
    LinkuPreview {
        FileBottomSheetContent(
            title = CATEGORY_EDIT_TITLE,
            body = CATEGORY_EDIT_BODY,
            buttonText = CATEGORY_EDIT_BUTTON,
            isReady = selectedColorIndex != null,
            onConfirm = {},
        ) {
            CategoryEditFields(
                selectedColorIndex = selectedColorIndex,
                expanded = expanded,
                onExpandedChange = {},
                onColorSelected = {},
            )
        }
    }
}

@Preview(name = "색상 선택 전", showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 412)
@Composable
private fun CategoryEditUnselectedPreview() {
    CategoryEditPreviewContent(selectedColorIndex = null, expanded = false)
}

@Preview(name = "색상 목록 펼침", showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 412)
@Composable
private fun CategoryEditExpandedPreview() {
    CategoryEditPreviewContent(selectedColorIndex = null, expanded = true)
}

@Preview(name = "색상 선택 후", showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 412)
@Composable
private fun CategoryEditSelectedPreview() {
    CategoryEditPreviewContent(selectedColorIndex = 2, expanded = false)
}
