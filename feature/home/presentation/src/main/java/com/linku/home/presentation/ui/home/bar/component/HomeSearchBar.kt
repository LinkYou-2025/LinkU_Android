package com.linku.home.presentation.ui.home.bar.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.theme.linkuColors

@Composable
fun HomeSearchBar(
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.linkuColors

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .noRippleClickable { onClick() },
        color = Color.Transparent,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
                .background(brush = colors.maincolor),
            horizontalArrangement = Arrangement.spacedBy(13.dp, Alignment.Start),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                modifier = Modifier.padding(start = 18.51.dp),
                tint = colors.white,
                painter = painterResource(id = com.linku.core.designsystem.R.drawable.ic_logo_white),
                contentDescription = "링큐 로고"
            )

            Text(
                text = "빠른 링크 검색",
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight(500),
                color = colors.white,
            )
        }
    }
}

@Preview(showBackground = false)
@Composable
fun PreviewHomeSearchBar() {
    HomeSearchBar(onClick = {})
}
