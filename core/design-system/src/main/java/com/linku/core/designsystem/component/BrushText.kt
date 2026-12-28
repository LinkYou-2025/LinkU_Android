package com.linku.core.designsystem.component

import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.withStyle
import com.linku.core.designsystem.theme.linkuFont

/**
 * [brush]가 있으면 전체 [text]에 브러시를 적용하고, 없으면 [color]를 사용합니다.
 * 기본값은 브러시 없음, 지정되지 않은 색상, [TextStyle.Default]입니다.
 * [style]에 병합할 글꼴은 [fontFamily]를 우선하고 생략하면 현재 테마에서 가져옵니다.
 */
@Composable
fun BrushText(
    text: String,
    brush: Brush? = null,
    color: Color = Color.Companion.Unspecified,
    style: TextStyle = TextStyle.Companion.Default,
    modifier: Modifier = Modifier.Companion,
    fontFamily: FontFamily? = null,
) {
    val family = fontFamily ?: MaterialTheme.linkuFont.font

    // 전체 텍스트에 적용될 스타일에 fontFamily 병합
    val styleWithFamily = style.merge(TextStyle(fontFamily = family))

    if (brush != null) {
        BasicText(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        brush = brush,
                        fontSize = style.fontSize,
                        fontWeight = style.fontWeight,
                        fontFamily = family
                    )
                ) {
                    append(text)
                }
            },
            style = styleWithFamily,
            modifier = modifier,
        )
    } else {
        BasicText(
            text = text,
            style = styleWithFamily.copy(color = color),
            modifier = modifier,
        )
    }
}
