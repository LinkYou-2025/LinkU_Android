package com.linku.login.presentation.ui.terms


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.core.designsystem.R
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.linkuColors
import com.linku.login.presentation.ui.item.AgreeFooterButton
import com.linku.login.presentation.ui.terms.data.PrivacyTermsData
import com.linku.login.presentation.ui.terms.table.TermsTable
import com.linku.login.presentation.ui.terms.table.TermsTable4Col

private val FOOTER_HEIGHT = 50.dp
private val EXTRA_GAP = 20.dp

//링큐 개인정보 처리 방침.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyTermsScreen(
    alreadyAgreed: Boolean = false,
    onAgreeClicked: () -> Unit,
    onBackClicked: () -> Unit
) {

    val colorTheme = MaterialTheme.linkuColors
    val scrollState = rememberScrollState()
    val isAtBottom by remember(alreadyAgreed) {
        derivedStateOf {
            if (alreadyAgreed) return@derivedStateOf true
            if (scrollState.maxValue > 0) {
                scrollState.value >= (scrollState.maxValue - 2) // 2px 정도 여유
            } else {
                // 콘텐츠가 너무 짧아 스크롤이 필요 없는 경우 (상황에 따라 true/false 선택)
                true
            }
        }
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colorTheme.white)
                    .statusBarsPadding()
                    .heightIn(min = 62.dp) // 상단바 여백 확보를 위한 최소 높이 (폰트 확대 시 자연스럽게 늘어남)
            ) {

                IconButton(
                    onClick = onBackClicked,
                    modifier = Modifier
                        .padding(start = 20.dp, top = 21.dp)
                        .size(24.dp)
                ) {
                    Icon(
                        painter = painterResource(
                            id = R.drawable.ic_back_app_curation_design_file_link_login_mypage_navigation,
                        ),
                        contentDescription = "뒤로가기",
                        modifier = Modifier.size(16.dp)
                    )
                }


                Text(
                    text = "개인정보 처리방침",
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorTheme.black,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 24.dp)
                )
            }
        },
        bottomBar = {
            AgreeFooterButton(
                text = "약관에 동의합니다",
                enabled = isAtBottom,
                onClick = onAgreeClicked,
                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            )
        },
        containerColor = colorTheme.white,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(start = 20.dp, end = 20.dp, top = 20.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = colorTheme.gray[100],
                        shape = RoundedCornerShape(18.dp)
                    ) //배경 + 둥근
                    .padding(24.dp)
            ) {
                Column {
                    Text(
                        text = PrivacyTermsData.MAIN_TITLE,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorTheme.black
                    )

                    Spacer(Modifier.height(20.dp))

                    Text(
                        text = PrivacyTermsData.INTRODUCTION,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        color = colorTheme.black
                    )

                    PrivacyTermsData.sections.forEach { (title, body) ->
                        Spacer(Modifier.height(30.dp))

                        Text(
                            text = title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colorTheme.black
                        )

                        Spacer(Modifier.height(10.dp))

                        when {
                            title.contains("제 4 조") -> {
                                Text(
                                    text = body,
                                    fontSize = 14.sp,
                                    lineHeight = 22.sp,
                                    color = colorTheme.black
                                )
                                Spacer(Modifier.height(15.dp))
                                TermsTable(
                                    headers = PrivacyTermsData.TableData.retentionPeriod.first,
                                    rows = PrivacyTermsData.TableData.retentionPeriod.second
                                )
                            }

                            title.contains("제 6 조") -> {
                                val splitPoint = "위탁할 수 있습니다."
                                val parts = body.split(splitPoint)
                                Text(
                                    text = parts[0] + splitPoint,
                                    fontSize = 14.sp,
                                    lineHeight = 22.sp,
                                    color = colorTheme.black
                                )
                                Spacer(Modifier.height(15.dp))
                                TermsTable(
                                    headers = PrivacyTermsData.TableData.consignment.first,
                                    rows = PrivacyTermsData.TableData.consignment.second
                                )
                                if (parts.size > 1 && parts[1].trim().isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = parts[1].trim(),
                                        fontSize = 14.sp,
                                        lineHeight = 22.sp,
                                        color = colorTheme.black
                                    )
                                }
                            }

                            title.contains("제 7 조") -> {
                                Text(
                                    text = body,
                                    fontSize = 14.sp,
                                    lineHeight = 22.sp,
                                    color = colorTheme.black
                                )
                                Spacer(Modifier.height(15.dp))
                                TermsTable4Col(
                                    headers = PrivacyTermsData.TableData.overseasTransferHeaders,
                                    rows = PrivacyTermsData.TableData.overseasTransferRows
                                )
                            }

                            else -> Text(
                                text = body,
                                fontSize = 14.sp,
                                lineHeight = 22.sp,
                                color = colorTheme.black
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(EXTRA_GAP))

        }
    }
}

@Preview(showBackground = true)
@Composable
fun PrivacyTermsScreenPreview() {
    LinkuPreview {
        PrivacyTermsScreen(onAgreeClicked = {}, onBackClicked = {})
    }
}


@Composable
fun PrivacyTermsScreenFixed(
    alreadyAgreed: Boolean = false,
    onAgreeClicked: () -> Unit,
    onBackClicked: () -> Unit
) {
    PrivacyTermsScreen(
        alreadyAgreed = alreadyAgreed,
        onAgreeClicked = onAgreeClicked,
        onBackClicked = onBackClicked
    )
}
