// 폴더 목록을 보이는 탭의 레이아웃

package com.linku.file.presentation.ui.top.bar.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.R
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.color.CategoryColorStyle
import com.linku.core.designsystem.theme.linkuColors

/**
 * 현재 보고 있는 나의 폴더 경로를 표시하는 버튼 모양의 레이아웃입니다.
 *
 * @param parentFolderName 상위 폴더 이름
 * @param folderName 하위 폴더 이름. `null`이면 상위 폴더 이름만 표시함
 * @param colorStyle 상위 폴더의 색상
 * @param modifier 레이아웃에 적용할 Modifier
 */
@Composable
internal fun MyListLayout(
    parentFolderName: String,
    folderName: String?,
    colorStyle: CategoryColorStyle,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.linkuColors

    // 레이아웃의 배경틀
    Box(
        modifier = modifier
            .height(35.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.white)
            .background(brush = colorStyle.horizontalGradient())
            // 가로 111.28947dp, 세로 35dp로 전체 크기 지정
            .padding(horizontal = 15.dp),
        contentAlignment = Alignment.Center
    ) {
        // 오른쪽 화살표의 폭과 앞 간격을 먼저 예약해 긴 폴더명이 화살표를 밀어내지 못하게 합니다.
        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(end = MyListArrowWidth + MyListArrowSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = parentFolderName,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight(500),
                color = colorStyle.color4,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (folderName != null) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = colorStyle.color3,
                    modifier = Modifier
                        .padding(horizontal = MyListPathSpacing)
                        .size(width = 7.dp, height = 13.dp),
                )

                Text(
                    text = folderName,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight(500),
                    color = colorStyle.color4,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Icon(
            tint = colorStyle.color3,
            painter = painterResource(id = R.drawable.check_img),
            contentDescription = "아래 화살표",
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(width = MyListArrowWidth, height = 7.dp),
        )
    }
}

private val MyListArrowWidth = 13.dp
private val MyListArrowSpacing = 10.dp
private val MyListPathSpacing = 4.dp

@Preview(name = "상위 폴더", showBackground = true)
@Composable
private fun MyListLayoutParentFolderPreview() {
    LinkuPreview {
        MyListLayout(
            parentFolderName = "어학",
            folderName = null,
            colorStyle = CategoryColorStyle.categoryStyleList.first(),
        )
    }
}

@Preview(name = "하위 폴더", showBackground = true)
@Composable
private fun MyListLayoutFolderPreview() {
    LinkuPreview {
        MyListLayout(
            parentFolderName = "어학",
            folderName = "단어장",
            colorStyle = CategoryColorStyle.categoryStyleList.first(),
        )
    }
}

@Preview(name = "긴 폴더 이름", showBackground = true, widthDp = 200)
@Composable
private fun MyListLayoutLongNamePreview() {
    LinkuPreview {
        MyListLayout(
            parentFolderName = "자기계발",
            folderName = "일본어 듣기 연습 유튜브",
            colorStyle = CategoryColorStyle.categoryStyleList.first(),
        )
    }
}
