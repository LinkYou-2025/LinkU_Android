package com.linku.feature.top.bar



import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.linku.design.modifier.noRippleClickable
import com.linku.design.theme.LocalColorTheme
import com.linku.design.theme.font.Paperlogy
import com.linku.design.theme.font.Taebaek
import com.linku.design.util.scaler
import com.linku.design.R as Res

private const val TOPBAR_SIMPLE_HEIGHT = 96f
private const val TOPBAR_SEARCH_HEIGHT = 139f
private val DEFAULT_BACKGROUND = Color.White

/**
 * 예전 공통 상단 바 시안을 보존합니다. 새 화면은 각 기능의 전용 상단 바를 사용합니다.
 * 로고는 Taebaek, 검색 문구는 Paperlogy로 그리던 시안이며 색상은 현재 테마를 따릅니다.
 *
 * [showSearchBar]는 기본적으로 켜져 있습니다. [logoBrush]와 [searchBarBrush]가 null이면
 * 테마의 기본 그라데이션을 사용합니다. [searchBarBorderColor]가 없으면 테두리를 그리지 않고,
 * [backgroundColor]는 기본 흰색이며 null을 전달하면 배경을 그리지 않습니다.
 * 검색 영역은 기본 동작이 없는 [onClickSearch]를 호출합니다. [onClickAlarm]은 과거 인자로
 * 남아 있으며 현재 시안에는 알림 버튼이 없어 호출되지 않습니다.
 */
@Deprecated("더 이상 사용되지 않습니다. 각 화면(홈/마이페이지/큐레이션 등)은 전용 TopBar 컴포넌트를 사용하세요.")
@Composable
fun TopBar(
    modifier: Modifier = Modifier,
    showSearchBar: Boolean = true,
    logoBrush: Brush? = null,
    searchBarBrush: Brush? = null,
    searchBarBorderColor: Color? = null,
    backgroundColor: Color? = DEFAULT_BACKGROUND,  // 기본값: 흰색, null이면 투명
    onClickSearch: () -> Unit = {},
    onClickAlarm: () -> Unit = {}
) {
    //디자인 모듈 불러오기
    val colorTheme = LocalColorTheme.current

    // 기본값 설정 - 파일 제외 모두 기본값은 동일합니다.
    val actualLogoBrush = logoBrush ?: colorTheme.maincolor
    val actualSearchBarBrush = searchBarBrush ?: colorTheme.maincolor

    val topBarHeight =
        if (showSearchBar) TOPBAR_SEARCH_HEIGHT.scaler
        else TOPBAR_SIMPLE_HEIGHT.scaler

    // null이면 배경 없음, 아니면 해당 색상 적용
    val backgroundModifier = if (backgroundColor != null) {
        Modifier.background(backgroundColor)
    } else {
        Modifier  // 배경 없음 (투명)
    }

    // 파일 탭과 동일한 규격이나 반응형으로 수정함.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(topBarHeight)
            .then(backgroundModifier)
    ) {

        //링큐 로고 텍스트
        Text(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 35.scaler, top = 52.scaler),
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        fontSize = 24.sp,
                        fontFamily = Taebaek.font,
                        fontWeight = FontWeight(400),
                        brush = actualLogoBrush
                    )
                ) {
                    append("링큐")
                }
            }
        )

        // 알림
        // 다인누나의 요구사항에 따라 제거함.
//        Icon(
//            painter = painterResource(id = Res.drawable.ic_alarm),
//            contentDescription = "알림",
//            tint = colorTheme.gray[300],
//            modifier = Modifier
//                .align(Alignment.TopEnd)
//                .padding(end = 29.8f.scaler, top = 50.38f.scaler)
//                .size(width = 22.26f.scaler, height = 27.18f.scaler)
//                .noRippleClickable { onClickAlarm() }
//        )

        // 빠른 링크 검색바. (showSearchBar가 true일 때만 표시가 됩니다. 마이페이지 탑바 생성시 참고 부탁드립니다.)
        if (showSearchBar) {
            // 테두리 Modifier 조건부 적용
            val borderModifier = if (searchBarBorderColor != null) {
                Modifier.border(
                    width = 1.scaler,
                    color = searchBarBorderColor,
                    shape = RoundedCornerShape(18.scaler)
                )
            } else {
                Modifier //테두리 없음.
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 91.scaler, start = 16.scaler, end = 16.scaler)
                    .fillMaxWidth()
                    .height(48.scaler)
                    .clip(RoundedCornerShape(18.scaler))
                    .background(brush = actualSearchBarBrush)
                    .then(borderModifier) //테두리 적용 추가.
                    .noRippleClickable { onClickSearch() },
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(13.scaler)
                ) {
                    Icon(
                        painter = painterResource(id = Res.drawable.ic_logo_white),
                        contentDescription = null,
                        tint = colorTheme.white,
                        modifier = Modifier
                            .padding(start = 18.5f.scaler, top = 15.scaler, bottom = 16.scaler)
                            .width(23.97571f.scaler)
                            .height(17f.scaler)
                    )

                    Text(
                        text = "빠른 링크 검색",
                        color = colorTheme.white,
                        fontFamily = Paperlogy.font,
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

/** 이전 상단 바의 기본 검색 영역을 확인합니다. */
@Suppress("DEPRECATION")
@Preview(showBackground = true, name = "기본 (검색바 포함)")
@Composable
fun PreviewCurationTopBar() {
    TopBar()
}

/** 검색 영역을 생략한 이전 상단 바의 높이를 확인합니다. */
@Suppress("DEPRECATION")
@Preview(showBackground = true, name = "로고 + 알림만")
@Composable
fun PreviewCurationTopBarSimple() {
    TopBar(showSearchBar = false)
}

/** 투명 배경과 사용자 지정 브러시를 조합한 기존 시안입니다. */
@Suppress("DEPRECATION")
@Preview(showBackground = true, name = "커스텀 컬러 (FileTopBar 스타일 프리뷰)")
@Composable
fun PreviewCurationTopBarCustom() {
    val colorTheme = LocalColorTheme.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(139.scaler)
            .background(brush = colorTheme.maincolor)
    ) {
        TopBar(
            backgroundColor = null,  // 투명

            logoBrush = Brush.linearGradient(
                listOf(Color.White, Color.White)
            ),

            searchBarBrush = Brush.linearGradient(
                listOf(Color(0x26FFFFFF), Color(0x26FFFFFF))
            ),

            searchBarBorderColor = Color.White
        )
    }
}
