package com.linku.mypage.presentation.screen

import android.content.Intent
import android.net.Uri

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linku.mypage.presentation.util.LinkuUrls
import com.linku.core.designsystem.R
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.preset.feedbackBackground
import com.linku.core.designsystem.theme.LocalFontTheme
import com.linku.core.designsystem.theme.ThemeProvider
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.designsystem.theme.linkuFont
import com.linku.mypage.presentation.component.FaqItem
import com.linku.mypage.presentation.model.faqList

@Composable
internal fun FaqScreen(
    onBackClick: () -> Unit
) {
    val colors = MaterialTheme.linkuColors
    val context = LocalContext.current

    var keyword by remember { mutableStateOf("") }
    var isFocused by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf("전체") }
    var expandedFaqId by remember { mutableStateOf<Int?>(null) }

    var feedbackRowHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val feedbackRowHeightDp = with(density) { feedbackRowHeightPx.toDp() }

    val filteredFaqList = faqList.filter { faq ->
        val matchesFilter =
            selectedFilter == "전체" || faq.category == selectedFilter

        val matchesKeyword =
            keyword.isBlank() ||
                    faq.question.contains(keyword, ignoreCase = true) ||
                    faq.answer.contains(keyword, ignoreCase = true)

        matchesFilter && matchesKeyword
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.gray[100])
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 21.dp, start = 20.dp, end = 20.dp)
                .height(24.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_back_app_curation_design_file_link_login_mypage_navigation),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(11.dp)
                    .noRippleClickable {
                        onBackClick()
                    }
            )

            Text(
                text = "FAQ",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = LocalFontTheme.current.font,
                color = colors.black,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(colors.white)
                .then(
                    if (isFocused) {
                        Modifier.border(
                            width = 1.dp,
                            brush = colors.maincolor,
                            shape = RoundedCornerShape(18.dp)
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.ic_logo_gray),
                contentDescription = null,
                modifier = Modifier.size(
                    width = 24.dp,
                    height = 17.dp
                )
            )

            Spacer(modifier = Modifier.width(13.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterStart
            ) {
                if (keyword.isBlank()) {
                    Text(
                        text = "궁금한 내용을 검색해보세요.",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.gray[400],
                    )
                }

                BasicTextField(
                    value = keyword,
                    onValueChange = {
                        keyword = it
                    },
                    textStyle = TextStyle(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = MaterialTheme.linkuFont.font,
                        color = colors.black,
                    ),
                    maxLines = 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged {
                            isFocused = it.isFocused
                        }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.75.dp))

        // 필터가 화면 너비를 넘으면 마지막 칩까지 가로로 스크롤할 수 있도록 배치합니다.
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = listOf(
                    "전체",
                    "카테고리",
                    "폴더",
                    "링크",
                    "기타"
                ),
                key = { filter -> filter }
            ) { filter ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .then(
                            if (selectedFilter == filter) {
                                Modifier.background(colors.gray[800])
                            } else {
                                Modifier
                                    .background(colors.white)
                                    .border(
                                        1.dp,
                                        MaterialTheme.linkuColors.gray[200],
                                        RoundedCornerShape(10.dp)
                                    )
                            }
                        )
                        .noRippleClickable {
                            selectedFilter = filter
                        }
                        .padding(
                            horizontal = 15.dp,
                            vertical = 6.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = filter,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (selectedFilter == filter) {
                            colors.white
                        } else {
                            colors.gray[800]
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(15.dp))

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.BottomCenter
        ) {
            // FAQ 리스트
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = 24.dp + feedbackRowHeightDp
                )
            ) {
                items(
                    items = filteredFaqList,
                    key = { it.id }
                ) { faq ->
                    FaqItem(
                        question = faq.question,
                        answer = faq.answer,
                        expanded = expandedFaqId == faq.id,
                        onToggle = {
                            expandedFaqId =
                                if (expandedFaqId == faq.id) {
                                    null
                                } else {
                                    faq.id
                                }
                        }
                    )
                }
            }

            // 하단 피드백 보내기
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(brush = feedbackBackground(colors))
                    .padding(
                        top = 20.dp,
                        start = 20.dp,
                        end = 20.dp
                    )
                    .onGloballyPositioned { coordinates ->
                        feedbackRowHeightPx = coordinates.size.height
                    }
                    // 목록의 하단 여백에도 인셋이 더해지도록 높이를 재는 영역 안쪽에 적용
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "찾으시는 질문이 없으신가요?",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    color = colors.gray[700]
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.maincolor)
                        .noRippleClickable {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(LinkuUrls.FEEDBACK_FORM)
                            )

                            context.startActivity(intent)
                        }
                        .padding(
                            top = 13.dp,
                            start = 23.5.dp,
                            end = 28.5.dp,
                            bottom = 13.dp
                        )
                ) {
                    Text(
                        text = "피드백 보내기",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.white
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewFaqScreen() {
    ThemeProvider {
        FaqScreen(onBackClick = {})
    }
}
