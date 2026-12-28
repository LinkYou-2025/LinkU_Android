package com.linku.core.designsystem.card

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.linku.core.designsystem.component.LinkCardStyle
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.component.SkeletonBox

/**
 * [LinkCardItem]의 썸네일과 도메인 위치를 유지하는 로딩 UI입니다.
 * 클릭 동작이 없으며 로딩이 끝나면 호출 화면이 실제 카드로 교체합니다.
 *
 * @param modifier 카드의 외부 배치와 간격을 지정하는 modifier입니다.
 */
@Composable
fun LinkCardItemSkeleton(
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.linkuColors

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(LinkCardStyle.shape)
            .background(colors.white)
            .padding(LinkCardStyle.contentPadding)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 썸네일
            SkeletonBox(
                modifier = Modifier.size(LinkCardStyle.thumbnailSize),
                shape = LinkCardStyle.thumbnailShape,
            )

            Spacer(modifier = Modifier.width(LinkCardStyle.thumbnailSpacing))

            Column(modifier = Modifier.weight(1f)) {
                // 제목 1줄
                SkeletonBox(
                    modifier = Modifier
                        .height(15.dp)
                        .fillMaxWidth(0.78f),
                    shape = RoundedCornerShape(4.dp),
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 태그 칩 2개
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SkeletonBox(
                        modifier = Modifier.size(width = 30.dp, height = 18.dp),
                        shape = LinkCardStyle.tagShape,
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    SkeletonBox(
                        modifier = Modifier.size(width = 30.dp, height = 18.dp),
                        shape = LinkCardStyle.tagShape,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 도메인 행
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SkeletonBox(
                        modifier = Modifier.size(LinkCardStyle.domainIconSize),
                        shape = CircleShape,
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    SkeletonBox(
                        modifier = Modifier.size(width = 40.dp, height = 11.dp),
                        shape = RoundedCornerShape(4.dp),
                    )
                }
            }
        }
    }
}
