package com.linku.mypage.presentation.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.mypage.presentation.util.LinkuUrls
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.theme.LocalFontTheme
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.R as Res

@Composable
internal fun ServiceAgreeScreen(
    onBackClick: () -> Unit,
    onMarketingAgreeClick: () -> Unit
) {
    val colors = MaterialTheme.linkuColors

    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.gray[100])
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            .padding(horizontal = 20.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 21.dp)
                .height(24.dp)
        ) {
            Image(
                painter = painterResource(Res.drawable.ic_back_app_curation_design_file_link_login_mypage_navigation),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(11.dp)
                    .noRippleClickable { onBackClick() }
            )

            Text(
                text = "서비스 약관",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = LocalFontTheme.current.font,
                color = colors.black,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Spacer(modifier = Modifier.height(40.75.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(colors.white)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(19.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 5.dp)
                    .noRippleClickable() {
                        uriHandler.openUri(LinkuUrls.TERMS_OF_SERVICE)
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "서비스 이용약관",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    color = colors.black
                )

                Image(
                    painter = painterResource(Res.drawable.ic_detail),
                    contentDescription = null,
                    modifier = Modifier.size(8.dp, 14.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 5.dp)
                    .noRippleClickable() {
                        uriHandler.openUri(LinkuUrls.PRIVACY_POLICY)
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "개인정보 처리 방침",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    color = colors.black
                )

                Image(
                    painter = painterResource(Res.drawable.ic_detail),
                    contentDescription = null,
                    modifier = Modifier.size(8.dp, 14.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 5.dp)
                    .noRippleClickable() {
                        onMarketingAgreeClick()
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "마케팅 수신 동의",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    color = colors.black
                )

                Image(
                    painter = painterResource(Res.drawable.ic_detail),
                    contentDescription = null,
                    modifier = Modifier.size(8.dp, 14.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewServiceAgreeScreen() {
    ThemeProvider {
        ServiceAgreeScreen(
            onBackClick = {},
            onMarketingAgreeClick = {}
        )
    }
}