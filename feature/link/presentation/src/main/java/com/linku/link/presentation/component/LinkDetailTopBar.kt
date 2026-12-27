package com.linku.link.presentation.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.R
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.theme.color.CategoryColorStyle
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.theme.linkuFont

/** 링크 제목 입력에 허용되는 최대 글자 수입니다. */
private const val MAX_LINK_TITLE_LENGTH = 60

/**
 * 칩 내부 패딩과 분리된 레이아웃에서 칩의 전체 외곽 영역을 측정합니다.
 *
 * @param onBoundsChanged 칩 외곽의 윈도우 기준 영역이 변경될 때 호출됩니다.
 * @param content 외곽 영역을 측정할 칩 콘텐츠입니다.
 */
@Composable
private fun DropdownChipBoundsAnchor(
    onBoundsChanged: (Rect) -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier.onGloballyPositioned { coordinates ->
            onBoundsChanged(coordinates.boundsInWindow())
        }
    ) {
        content()
    }
}

/**
 * 링크 상세 정보와 링크 수정 입력 항목을 표시하는 상단 영역입니다.
 *
 * @param category 서버에서 내려온 현재 카테고리 이름입니다.
 * @param categoryColorStyle 현재 카테고리의 배경·텍스트 색상 단계입니다.
 * @param isSituationSelectionEnabled 현재 직업의 상황 후보가 준비되어 수정할 수 있는지 나타냅니다.
 * @param onCategoryChipBoundsChanged 카테고리 칩의 윈도우 기준 영역이 변경될 때 호출됩니다.
 * @param onEmotionChipBoundsChanged 감정 칩의 윈도우 기준 영역이 변경될 때 호출됩니다.
 * @param onSituationChipBoundsChanged 상황 칩의 윈도우 기준 영역이 변경될 때 호출됩니다.
 */
@Composable
fun LinkDetailTopBar(
    linkTitle: String,
    originalLinkTitle: String,
    category: String,
    categoryColorStyle: CategoryColorStyle,
    emotion: String,
    situation: String,
    isEditMode: Boolean,
    isCategoryDropdownOpen: Boolean,
    isEmotionDropdownOpen: Boolean,
    isSituationDropdownOpen: Boolean,
    isSituationSelectionEnabled: Boolean,
    onBack: () -> Unit,
    onMoreClick: () -> Unit,
    onLinkGoClick: () -> Unit,
    onCategoryClick: () -> Unit,
    onEmotionClick: () -> Unit,
    onSituationClick: () -> Unit,
    onCategoryChipBoundsChanged: (Rect) -> Unit,
    onEmotionChipBoundsChanged: (Rect) -> Unit,
    onSituationChipBoundsChanged: (Rect) -> Unit,
    onTitleChange: (String) -> Unit,
    onTitleClearClick: () -> Unit,
) {
    val colors = MaterialTheme.linkuColors

    val isTitleEmpty = linkTitle.isBlank()
    val isTitleChanged = linkTitle != originalLinkTitle
    val titleAlpha = if (isEditMode && !isTitleChanged && !isTitleEmpty) 0.3f else 1f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
            .background(colors.blue[200])
    ) {
        Image(
            painter = painterResource(R.drawable.linku_logo_transparent),
            contentDescription = null,
            modifier = Modifier
                .height(110.dp)
                .align(Alignment.TopEnd)
        )

        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 21.dp, start = 20.dp, end = 24.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_back_white),
                    contentDescription = "뒤로가기",
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(11.dp)
                        .noRippleClickable { onBack() }
                )

                Text(
                    text = if (isEditMode) "링크 수정하기" else "저장된 링크",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.white,
                    modifier = Modifier.align(Alignment.Center)
                )

                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .align(Alignment.CenterEnd)
                        .noRippleClickable(enabled = !isEditMode) {
                            onMoreClick()
                        }
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_more_app_home_link_common_menu),
                        contentDescription = "더보기",
                        modifier = Modifier
                            .height(18.dp)
                            .align(AbsoluteAlignment.TopRight)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 29.dp, start = 24.dp, end = 24.dp, bottom = 23.dp)  // 편집 모드에서는 top = 20.dp
            ) {
                Row(
                    modifier = Modifier
                        .then(
                            if (isEditMode) {
                                Modifier.padding(bottom = 11.dp)
                            } else {
                                Modifier.padding(bottom = 12.dp)
                            }
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isEditMode) {
                        BoxWithConstraints {
                            val density = LocalDensity.current
                            val textMeasurer = rememberTextMeasurer()

                            val titleTextStyle = TextStyle(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = MaterialTheme.linkuFont.font,
                                color = colors.white.copy(alpha = titleAlpha)
                            )

                            val displayText = if (isTitleEmpty) {
                                "링크 제목을 입력하세요."
                            } else {
                                linkTitle
                            }

                            val measuredTextWidth = with(density) {
                                textMeasurer.measure(
                                    text = displayText,
                                    style = titleTextStyle,
                                    maxLines = 1
                                ).size.width.toDp()
                            }

                            val contentWidth = if (isTitleEmpty) {
                                // 안내 문구 + warning 아이콘 + 간격
                                measuredTextWidth + 18.dp + 10.dp
                            } else {
                                // 제목 + X 버튼 + 간격
                                measuredTextWidth + 18.dp + 10.dp
                            }

                            val fieldWidth = (contentWidth + 30.dp)
                                .coerceAtMost(maxWidth)

                            Row(
                                modifier = Modifier
                                    .width(fieldWidth)
                                    .clip(RoundedCornerShape(13.dp))
                                    .border(1.dp, colors.white, RoundedCornerShape(13.dp))
                                    .padding(horizontal = 15.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                BasicTextField(
                                    value = linkTitle,
                                    onValueChange = { newTitle ->
                                        if (newTitle.length <= MAX_LINK_TITLE_LENGTH) {
                                            onTitleChange(newTitle)
                                        }
                                    },
                                    textStyle = TextStyle(
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = MaterialTheme.linkuFont.font,
                                        color = colors.white.copy(alpha = titleAlpha)
                                    ),
                                    modifier = Modifier.weight(1f),
                                    decorationBox = { innerTextField ->
                                        Box {
                                            if (isTitleEmpty) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Image(
                                                        painter = painterResource(R.drawable.ic_warning),
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )

                                                    Text(
                                                        text = "링크 제목을 입력하세요",
                                                        fontSize = 22.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = colors.white,
                                                        maxLines = 1
                                                    )
                                                }
                                            }

                                            innerTextField()
                                        }
                                    }
                                )

                                if (!isTitleEmpty) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .noRippleClickable { onTitleClearClick() }
                                    ) {
                                        Image(
                                            painter = painterResource(R.drawable.ic_delete_blue),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = linkTitle,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.white,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DropdownChipBoundsAnchor(
                            onBoundsChanged = onCategoryChipBoundsChanged,
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isEditMode && isCategoryDropdownOpen -> colors.white
                                        isEditMode -> colors.blue[200]
                                        // 일반 모드에서는 서버 팔레트의 가장 연한 단계를 사용합니다.
                                        else -> categoryColorStyle.color1
                                    }
                                )
                                .then(
                                    if(isEditMode) {
                                        Modifier.border(
                                            width = 1.dp,
                                            color = if (isCategoryDropdownOpen) {
                                                colors.white
                                            } else {
                                                colors.blue[100]
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .noRippleClickable(enabled = isEditMode) {
                                    onCategoryClick()
                                }
                                    .padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = category,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = when {
                                        isEditMode && isCategoryDropdownOpen -> colors.blue[300]
                                        isEditMode -> colors.white
                                        // 일반 모드에서는 서버 팔레트의 가장 진한 단계를 사용합니다.
                                        else -> categoryColorStyle.color4
                                    }
                                )

                                if(isEditMode) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_toggle),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .width(12.dp)
                                            .rotate(if (isCategoryDropdownOpen) 180f else 0f)
                                    )
                                }
                            }
                        }

                        DropdownChipBoundsAnchor(
                            onBoundsChanged = onEmotionChipBoundsChanged,
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isEditMode && isEmotionDropdownOpen -> colors.white
                                        isEditMode -> colors.blue[200]
                                        else -> colors.blue[50]
                                    }
                                )
                                .then(
                                    if(isEditMode) {
                                        Modifier.border(
                                            width = 1.dp,
                                            color = if (isEmotionDropdownOpen) {
                                                colors.white
                                            } else {
                                                colors.blue[100]
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .noRippleClickable(enabled = isEditMode) {
                                    onEmotionClick()
                                }
                                    .padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = emotion,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = when {
                                        isEditMode && isEmotionDropdownOpen -> colors.blue[300]
                                        isEditMode -> colors.white
                                        else -> colors.blue[300]
                                    }
                                )

                                if(isEditMode) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_toggle),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .width(12.dp)
                                            .rotate(if (isEmotionDropdownOpen) 180f else 0f)
                                    )
                                }
                            }
                        }

                        DropdownChipBoundsAnchor(
                            onBoundsChanged = onSituationChipBoundsChanged,
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isEditMode && !isSituationSelectionEnabled -> colors.blue[100]
                                        isEditMode && isSituationDropdownOpen -> colors.white
                                        isEditMode -> colors.blue[200]
                                        else -> colors.purple[50]
                                    }
                                )
                                .then(
                                    if(isEditMode) {
                                        Modifier.border(
                                            width = 1.dp,
                                            color = when {
                                                !isSituationSelectionEnabled -> colors.blue[100]
                                                isSituationDropdownOpen -> colors.white
                                                else -> colors.blue[100]
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .noRippleClickable(
                                    enabled = isEditMode && isSituationSelectionEnabled,
                                ) {
                                    onSituationClick()
                                }
                                    .padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = situation,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = when {
                                        isEditMode && !isSituationSelectionEnabled ->
                                            colors.white.copy(alpha = 0.5f)
                                        isEditMode && isSituationDropdownOpen -> colors.blue[300]
                                        isEditMode -> colors.white
                                        else -> colors.purple[300]
                                    }
                                )

                                if(isEditMode && isSituationSelectionEnabled) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_toggle),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .width(12.dp)
                                            .rotate(if (isSituationDropdownOpen) 180f else 0f)
                                    )
                                }
                            }
                        }
                    }

                    if(!isEditMode) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .noRippleClickable {
                                    onLinkGoClick()
                                },
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_link_go_app_home_link_open_link),
                                contentDescription = null,
                                modifier = Modifier.height(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = false)
@Composable
fun PreviewLinkDetailTopBar() {
    ThemeProvider {
        LinkDetailTopBar(
            linkTitle = "3일만에 오픽 AL 꿀팁",
            originalLinkTitle = "3일만에 오픽 AL 꿀팁",
            category = "어학",
            categoryColorStyle = CategoryColorStyle.categoryStyleList[0],
            emotion = "평온",
            situation = "통학 중",
            isEditMode = true,
            isCategoryDropdownOpen = false,
            isEmotionDropdownOpen = false,
            isSituationDropdownOpen = false,
            isSituationSelectionEnabled = true,
            onBack = { },
            onMoreClick = { },
            onLinkGoClick = { },
            onEmotionClick = { },
            onCategoryClick = { },
            onSituationClick = { },
            onCategoryChipBoundsChanged = { },
            onEmotionChipBoundsChanged = { },
            onSituationChipBoundsChanged = { },
            onTitleChange = { },
            onTitleClearClick = { }
        )
    }
}
