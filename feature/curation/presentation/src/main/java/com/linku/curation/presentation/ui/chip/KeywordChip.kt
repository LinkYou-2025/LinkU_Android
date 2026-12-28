package com.linku.curation.presentation.ui.chip

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.remember
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.linku.core.designsystem.modifier.shadow
import com.linku.core.designsystem.preset.KeywordChipLevel
import com.linku.core.designsystem.preset.toKeywordChipStyle
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.util.scaler

/**
 * 큐레이션 키워드 칩
 *
 * @param level 칩의 우선순위 레벨. [KeywordChipLevel]에 따라 크기/색상/그림자가 달라진다.
 * @param text 표시할 키워드. "#"과 나머지 텍스트를 Row로 분리해 배치하며, 텍스트 부분은 줄바꿈을 지원한다.
 */
@Composable
internal fun KeywordChip(
    modifier: Modifier = Modifier,
    level: KeywordChipLevel,
    text: String = "",
) {
    val colorTheme = MaterialTheme.linkuColors
    val style = level.toKeywordChipStyle()
    // 효과는 배경과 내부 여백을 모두 감싸야 합니다.
    val extraModifier = style.shadow?.let { Modifier.shadow(it) } ?: Modifier.alpha(style.alpha)

    // 해시태그 기호와 키워드를 분리
    val (hashTag, keyword) = remember(text) {
        if (text.startsWith("#"))
            "#" to text.drop(1)
        else "" to text
    }

    Box(
        modifier = modifier
            .then(extraModifier)
            .background(
                color = colorTheme.white,
                shape = RoundedCornerShape(style.cornerRadius)
            )
            .heightIn(min = style.minHeight)
            .padding(horizontal = style.horizontalPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.widthIn(max = 138.scaler)
        ) {
            if (hashTag.isNotEmpty()) {
                // 해시태그 배치
                Text(
                    text = hashTag,
                    softWrap = false,
                    style = style.textStyle,
                )
            }
            // 그외 텍스트 배치
            Text(
                text = keyword,
                style = style.textStyle,
            )
        }
    }
}


@Preview(showBackground = true, backgroundColor = 0xFFCCCCCC, name = "All Levels", widthDp = 500)
@Composable
private fun KeywordChipAllPreview() {
    LinkuPreview {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .wrapContentWidth()
                .padding(16.dp)
        ) {
            KeywordChip(text = "#안드로이드 스튜디오", level = KeywordChipLevel.HIGH)
            KeywordChip(text = "#엑셀꿀팁", level = KeywordChipLevel.MIDDLE)
            KeywordChip(text = "#이직", level = KeywordChipLevel.LOW)
        }
    }
}
