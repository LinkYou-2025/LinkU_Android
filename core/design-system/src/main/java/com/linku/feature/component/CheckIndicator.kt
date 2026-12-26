package com.linku.feature.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.linku.core.designsystem.R
import com.linku.design.component.CheckIndicatorStyle
import com.linku.design.theme.LinkuPreview
import com.linku.design.theme.linkuColors

/**
 * 선택 여부를 체크 아이콘과 컨테이너 색상으로 표현하는 공통 인디케이터입니다.
 *
 * 이 컴포넌트는 시각적 상태만 담당합니다. 클릭 처리와 체크박스 역할을 나타내는
 * 접근성 semantics는 인디케이터를 사용하는 상위 컴포넌트에서 제공합니다.
 *
 * @param checked 현재 선택 여부입니다.
 * @param modifier 외부 레이아웃과 상호작용을 조정하는 [Modifier]입니다.
 * @param style 인디케이터의 크기와 비선택 상태 표현을 결정하는 스타일입니다. 기본값은 [CheckIndicatorStyle.Filled]입니다.
 */
@Composable
fun CheckIndicator(
    checked: Boolean,
    modifier: Modifier = Modifier,
    style: CheckIndicatorStyle = CheckIndicatorStyle.Filled,
) {
    val colors = MaterialTheme.linkuColors
    val border = style.border(checked, colors)

    Box(
        modifier = modifier
            .size(style.containerSize)
            .clip(style.shape)
            .background(style.containerColor(checked, colors))
            .then(if (border != null) Modifier.border(border, style.shape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (style.showsMark(checked)) {
            Image(
                modifier = Modifier.size(style.markSize),
                painter = painterResource(R.drawable.ic_check_indicator_mark),
                contentDescription = null,
            )
        }
    }
}

/** 공통 체크 인디케이터의 스타일별 선택 상태를 확인하는 프리뷰입니다. */
@Preview(
    name = "CheckIndicator - States",
    showBackground = true,
)
@Composable
private fun CheckIndicatorPreview() {
    LinkuPreview {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CheckIndicator(checked = true)
            CheckIndicator(checked = false)
            CheckIndicator(
                checked = true,
                style = CheckIndicatorStyle.Outlined,
            )
            CheckIndicator(
                checked = false,
                style = CheckIndicatorStyle.Outlined,
            )
        }
    }
}
