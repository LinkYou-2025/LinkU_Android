package com.linku.login.presentation.ui.item

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.util.scaler
import com.linku.core.designsystem.component.CheckIndicator


//회원가입 로직에서 사용하는 체크박스(그 네모 박스에 체크 아이콘 있는거)
@Composable
internal fun PasswordRuleItem(
    text: String,
    satisfied: Boolean,
    modifier: Modifier = Modifier
) {
    val colorTheme = MaterialTheme.linkuColors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CheckIndicator(checked = satisfied) //체크박스(활성화/비활성화)

        Spacer(modifier = Modifier.width((8.scaler)))

        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight(400),
            color = colorTheme.gray[600]
        )
    }
}

//프리뷰
@Preview(
    name = "PasswordRuleItem - States",
    showBackground = true
)
@Composable
private fun PasswordRuleItemPreview() {


    Column(
        modifier = Modifier.padding((16.scaler)),
        verticalArrangement = Arrangement.spacedBy((8.scaler))
    ) {
        PasswordRuleItem(
            text = "영문자를 포함해야 해요",
            satisfied = true
        )

        PasswordRuleItem(
            text = "숫자를 포함해야 해요",
            satisfied = false
        )
    }
}
