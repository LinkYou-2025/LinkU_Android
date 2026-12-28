package com.linku.file.presentation.ui.item.items

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.linku.core.designsystem.preset.FolderCardStyle
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.linkuColors
import com.linku.file.presentation.ui.item.FolderMask

/**
 * 폴더 목록을 불러오는 동안 실제 폴더 카드 대신 표시하는 스켈레톤 placeholder입니다.
 *
 * 이 컴포저블은 실제 폴더 카드의 전체 카드 영역, 하단 폴더 마스크, 폴더명 첫 글자 배지용 원형
 * placeholder, 폴더명용 pill placeholder를 단순한 회색 도형으로 구성합니다. 로딩 중에도 최종 카드와
 * 비슷한 크기와 시각적 밀도를 유지해서, 데이터가 도착한 뒤 실제 카드로 교체될 때 레이아웃이 크게
 * 흔들리지 않도록 합니다.
 *
 * 최상위 영역은 [FolderCardStyle.skeletonSize]의 가로세로 비율을 유지합니다. 내부에서는 [BoxWithConstraints]로
 * 현재 셀의 최대 너비와 높이를 읽은 뒤, 기준 너비와 높이 대비 scale 값을 계산합니다. 이 scale은
 * 하단 마스크 높이, 원형 배지, 텍스트 placeholder, 간격과 padding에 적용되어 작은 화면이나 다른 그리드
 * 폭에서도 내부 요소가 카드 비율에 맞춰 함께 줄어들거나 커지도록 합니다. 카드 바탕의 25dp 모서리 반경은
 * 내부 placeholder와 달리 고정값을 유지합니다.
 *
 * 배경과 내부 placeholder는 [Surface]와 [FolderMask]가 직접 그리는 고정 회색 도형입니다. 이
 * 컴포저블 자체에는 `Modifier.skeleton`을 적용하지 않으므로 shimmer 애니메이션 없이 정적
 * placeholder로 표시됩니다.
 *
 * @param modifier 그리드 셀이나 부모 레이아웃에서 전달하는 외부 [Modifier]입니다. 보통 셀 전체를 채우도록
 * [Modifier.fillMaxSize]를 전달하고, 이 컴포저블 내부에서 카드 비율을 다시 맞춥니다.
 */
@Composable
internal fun SkeletonFolderItem(
    modifier: Modifier
) {
    val colors = MaterialTheme.linkuColors
    val base = FolderCardStyle.skeletonSize

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(base.width / base.height, matchHeightConstraintsFirst = false)
    ) {
        val scale = FolderCardStyle.scale(maxWidth, maxHeight, base)

        fun s(dp: Dp) = dp * scale

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize(),
                shape = FolderCardStyle.skeletonShape,
                color = colors.gray[200]
            ) {}

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
            ) {
                FolderMask(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(s(FolderCardStyle.maskHeight))
                        .align(Alignment.BottomCenter)
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = s(18.dp), bottom = s(18.dp)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(s(8.dp))
                ) {
                    Surface(
                        modifier = Modifier
                            .size(s(29.dp)),
                        shape = CircleShape,
                        color = colors.gray[400]
                    ) {}

                    Surface(
                        modifier = Modifier
                            .width(s(58.dp))
                            .height(s(22.dp)),
                        shape = RoundedCornerShape(s(8.dp)),
                        color = colors.gray[300]
                    ) {}
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SkeletonFolderItemPreview() {
    LinkuPreview {
        SkeletonFolderItem(Modifier.fillMaxSize())
    }
}
