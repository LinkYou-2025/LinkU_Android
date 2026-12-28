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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.preset.SettingsCardShape
import com.linku.core.designsystem.preset.settingsCardShadow
import com.linku.core.designsystem.theme.LocalFontTheme
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.R as Res

@Composable
internal fun AccountSettingScreen(
    isSocialLogin: Boolean,
    onBackClick: () -> Unit,
    onEditProfileClick: () -> Unit,
    onChangePasswordClick: () -> Unit,
    onCustomInfoSettingClick: () -> Unit
) {
    val colors = MaterialTheme.linkuColors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.gray[100])
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 21.dp, start = 20.dp, end = 20.dp)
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
                text = "계정 설정",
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
                .padding(horizontal = 20.dp)
                .clip(SettingsCardShape)
                .background(colors.white)
                .settingsCardShadow()
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(27.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 5.dp)
                        .noRippleClickable {
                            onEditProfileClick()
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "내 정보 수정",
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

                // TODO: 비밀번호 변경 API 생성되면 isSocialLogin 조건으로 복구하기 (지금은 API 없어서 이메일 로그인도 소셜 로그인처럼 비밀번호 설정 없이 임시 처리)
                // 현재 항상 false로 유지함.(api 구현 불가로), 앱 업데이트시 수정 요함.
                // 항상 false 오류 아님. -> 현재 비밀번호 재설정 ui는 존재하되, 기능적으로 작동하지 않는 상태로 놓기 위함.(앱 업데이트 시, api 생성 후 추후 작업할 예정.)
                if (false) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "비밀번호 변경",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                            color = colors.black
                        )

                        Image(
                            painter = painterResource(Res.drawable.ic_detail),
                            contentDescription = null,
                            modifier = Modifier
                                .size(8.dp, 14.dp)
                                .noRippleClickable {
                                    onChangePasswordClick()
                                }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 5.dp)
                        .noRippleClickable {
                            onCustomInfoSettingClick()
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "맞춤정보 설정",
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
}

@Preview(showBackground = true)
@Composable
fun PreviewAccountSettingScreen() {
    ThemeProvider {
        AccountSettingScreen(
            isSocialLogin = false,
            onBackClick = {},
            onEditProfileClick = {},
            onChangePasswordClick = {},
            onCustomInfoSettingClick = {}
        )
    }
}