package com.linku.curation.presentation.ui.monthly

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.linku.core.designsystem.mapping.resolveMonthNumberIcon
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.util.scaler

/**
 * 월별 큐레이션 모아보기(#41-1) 그리드의 월별 카드.
 *
 * [imageUrl]이 있으면 coil로 배경 이미지를 깔고 그 위에 [month](1~12)에 해당하는 숫자 이미지
 * (ic_monthly_number_*)를 얹는다. [imageUrl]이 없으면("") 해당 달은 아직 큐레이션이 없다는
 * 뜻이라 이미지도 숫자도 그리지 않고 회색 빈 박스만 남긴다.
 *
 * 너비는 카드 자체가 정하지 않고 [modifier]로 받는다(그리드에서 weight(1f)로 fillMax 처리).
 *
 * @param month 1~12 사이의 월. 숫자 이미지 선택에 사용됨
 * @param imageUrl 카드 배경 이미지 URL. API 응답이 null일 수 있어 nullable로 받고, null이면
 * 빈 문자열("")로 취급한다 - 이 경우 숫자도 표시하지 않음
 */
@Composable
internal fun MonthlyCurationItem(
    modifier: Modifier = Modifier,
    month: Int,
    imageUrl: String? = "", // null일 수 있습니다. 월간 큐레이션이 일부 누락 되면 null이에요
) {
    val colorTheme = MaterialTheme.linkuColors

    val resolvedImageUrl = imageUrl ?: ""
    val hasContent = resolvedImageUrl.isNotEmpty()

    Box(
        modifier = modifier
            .height(147.32948f.scaler)
            .clip(RoundedCornerShape(size = 18.scaler))
            .background(color = colorTheme.gray[200]),
        contentAlignment = Alignment.Center
    ) {
        if (hasContent) {
            AsyncImage(
                model = resolvedImageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )

            // Figma의 Group 2085670159와 동일하게
            // #000208 오버레이와 월 숫자를 하나의 그룹으로 묶고 그룹 전체에 50% 투명도를 적용
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = 0.5f
                    }
            ) {
                // Figma Rectangle의 Fill: #000208
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(colorTheme.black)
                )

                // Figma Group 내부의 월 숫자
                // 이미지가 있는 월
                Image(
                    painter = resolveMonthNumberIcon(month),
                    contentDescription = "${month}월",
                    modifier = Modifier
                        .align(Alignment.Center)
                        .height(31.11111f.scaler)
                )
            }
        } else {
            // 이미지가 없는 월은 Figma의 그룹 투명도 영향을 받지 않도록
            // 숫자를 별도로 표시하여 선명하게 유지
            Image(
                painter = resolveMonthNumberIcon(month),
                contentDescription = "${month}월",
                modifier = Modifier
                    .align(Alignment.Center)
                    .height(31.11111f.scaler)
            )
        }
    }
}

@Preview(name = "데이터 있음", showBackground = true)
@Composable
private fun MonthlyCurationItemPreview() {
    LinkuPreview {
        MonthlyCurationItem(
            modifier = Modifier.width(118.00001f.scaler),
            month = 1,
            imageUrl = "https://example.com/preview.jpg"
        )
    }
}

@Preview(name = "데이터 없음(빈 칸)", showBackground = true)
@Composable
private fun MonthlyCurationItemEmptyPreview() {
    LinkuPreview {
        MonthlyCurationItem(
            modifier = Modifier.width(118.00001f.scaler),
            month = 8
        )
    }
}