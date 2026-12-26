package com.linku.curation.presentation.ui.main_card

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.util.scaler
import kotlin.math.absoluteValue

/**
 * 큐레이션 메인 카드 페이저
 *
 * 3장의 카드를 좌우로 스와이프할 수 있는 HorizontalPager.
 * 중앙 카드는 원본 크기(1.0)로, 양옆 카드는 83% 스케일로 표시되며
 * 스케일 전환 시 텍스트·이미지가 함께 축소된다 (graphicsLayer 사용). -> 다인 언니 수정했어 히히
 *
 * @param modifier 외부에서 전달하는 Modifier
 * @param pagerState HorizontalPager 스크롤 상태. 외부에서 rememberPagerState로 생성해서 전달
 * @param imageUrls 각 카드에 표시할 이미지 URL 리스트. blank / "null" 문자열이면 fallback 이미지 표시
 * @param titles 각 카드에 표시할 제목 리스트
 * @param descriptions 각 카드에 표시할 설명 리스트
 * @param month 0번(월간) 카드의 고정 이미지를 고르는 데 쓰이는 월(1~12). 서버가 내려주는 최신 큐레이션 월 기준.
 * @param isLoading 큐레이션 메인 API 응답 대기 중이면 true. 모든 카드를 스켈레톤 + 쉬머로 대체 표시.
 * @param onCardClick 카드 하단 체크아웃 버튼 클릭 시 호출. (페이지 인덱스, 이미지 URL) 전달
 */
@Composable
internal fun CurationMainCardPager(
    modifier: Modifier = Modifier,
    pagerState: PagerState,
    imageUrls: List<String>,
    titles: List<String>,
    descriptions: List<String>,
    month: Int = 0,
    isLoading: Boolean = false,
    onCardClick: (index: Int, imageUrl: String) -> Unit = { _, _ -> },
) {
    val totalPages = imageUrls.size

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 33.scaler),
            pageSpacing = 11.67f.scaler, // 피그마 카드 사이 간격 실측값
            modifier = Modifier
                .fillMaxWidth()
                .height(432.scaler)
        ) { page ->
            // pagerState는 1번<->3번이 이어지는 양방향 스와이프를 위해 가상 페이지 수(Int.MAX_VALUE)로 만들어져 있어서,
            // 실제 카드 인덱스는 나머지 연산으로 구한다
            val actualPage = page.mod(totalPages)

            // 현재 페이지 기준으로 이 카드가 얼마나 떨어져 있는지 (0 = 중앙, 1 = 한 칸 옆)
            val pageOffset = (
                    (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    ).absoluteValue

            // offset 0.5 미만이면 중앙 카드로 판별
            val isSelected = pageOffset < 0.5f

            // 중앙: 1.0, 양옆: 0.832 — graphicsLayer로 레이아웃 크기는 고정하고 시각적으로만 축소
            val scale by animateFloatAsState(
                targetValue = if (isSelected) 1f else 0.832f,
                animationSpec = spring( // 스프링이 쫀득한 대신, 시간 조절이 안됩니다. 디자이너, pm이 원해도 애니메이션 시간 지정 불가함....
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "cardScale"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(432.scaler),
                contentAlignment = Alignment.Center
            ) {
                CurationCardItem(
                    imageUrl = imageUrls[actualPage],
                    title = titles.getOrElse(actualPage) { "" },
                    description = descriptions.getOrElse(actualPage) { "" },
                    month = month,
                    page = actualPage,
                    totalPage = totalPages,
                    isLoading = isLoading,
                    onCheckOutClick = { onCardClick(actualPage, imageUrls[actualPage]) },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            // 축소축을 화면 중앙에 가까운 모서리로 둬서, 옆 카드가 작아져도
                            // 피킹 영역(contentPadding) 밖으로 밀려나 안 보이지 않게 함
                            transformOrigin = when {
                                page < pagerState.currentPage -> TransformOrigin(1f, 0.5f)
                                page > pagerState.currentPage -> TransformOrigin(0f, 0.5f)
                                else -> TransformOrigin.Center
                            }
                        }
                )
            }
        }

        Spacer(modifier = Modifier.height(18.scaler))

        CurationPagerIndicator(
            pageCount = totalPages,
            currentPage = pagerState.currentPage.mod(totalPages)
        )
    }
}

/**
 * 페이저 하단 인디케이터 도트
 *
 * 선택된 페이지는 가로로 길게 늘어난 pill 형태, 나머지는 원형 도트로 표시.
 */
@Composable
internal fun CurationPagerIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier
) {
    val colorTheme = MaterialTheme.linkuColors

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val isSelected = index == currentPage
            Box(
                modifier = Modifier
                    .width(if (isSelected) 28.dp else 7.dp)
                    .height(7.dp)
                    .background(
                        color = if (isSelected) colorTheme.gray[600] else colorTheme.gray[300],
                        shape = RoundedCornerShape(if (isSelected) 3.5.dp else 7.dp)
                    )
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewCurationMainCardPager() {
    val pagerState = rememberPagerState(pageCount = { 3 })

    LinkuPreview {
        CurationMainCardPager(
            pagerState = pagerState,
            imageUrls = listOf("", "", ""),
            titles = listOf(
                "2026\n월간 큐레이션 8월호",
                "나와 비슷한 사람들은\n이런 링크를 봤어요",
                "잊고 있던 '나중에 보기',\n오늘이 그날이에요!"
            ),
            descriptions = listOf(
                "이번 달을 위한 링크, 링큐가 준비했어요",
                "이번 달, 같은 일상을 사는 모두의 관심 키워드",
                "저장만 해두기엔 아까운 링크들이 기다려요"
            ),
            month = 8
        )
    }
}
