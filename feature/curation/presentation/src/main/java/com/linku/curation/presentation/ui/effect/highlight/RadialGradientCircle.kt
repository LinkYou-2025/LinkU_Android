package com.linku.curation.presentation.ui.effect.highlight

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.linku.core.designsystem.preset.CurationHighlight
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.util.LocalFigmaDimens
import com.linku.core.designsystem.util.rememberFigmaDimens
import com.linku.core.designsystem.util.scaler

/** 지정한 지름의 하이라이트를 화면에서 결정한 위치에 그립니다. */
@Composable
internal fun RadialGradientCircle(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.linkuColors.accentColor,
    alpha: Float = CurationHighlight.alpha,
    size: Dp = CurationHighlight.size
) {
    Box(
        modifier = modifier
            .requiredSize(size)
            .clip(CircleShape)
            .background(CurationHighlight.brush(color, alpha, size))
    )
}
@Preview(showBackground = true)
@Composable
private fun RadialGradientCirclePreview() {
    CompositionLocalProvider(
        LocalFigmaDimens provides rememberFigmaDimens()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFEDEDED)), // 하이라이트 대비를 확인하는 시안 전용 바탕
            contentAlignment = Alignment.Center
        ) {
            RadialGradientCircle(
                color = MaterialTheme.linkuColors.blue[200],
                modifier = Modifier.offset(
                    x = (-88).scaler,
                    y = (-12).scaler
                )
            )

        }
    }
}