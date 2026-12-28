package com.linku.core.designsystem.theme.color

import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor

/**
 * 한 테마가 공급하는 색상과 브러시입니다. Compose 밖에서 현재 테마가 필요하면 호출부에서
 * 이 타입이나 필요한 색상만 전달받습니다.
 *
 * [inactiveColor]는 전달된 [gray]의 300 단계로 계산합니다. 그라데이션의 기본값은 브랜드
 * 원본을 사용하므로, 팔레트와 함께 바꿀 브러시는 테마를 정의할 때 각각 지정합니다.
 */
@Stable
sealed class ThemeColorScheme(
    val maincolor: Brush,
    val backgroundmaincolor: Brush,

    val verticalMainColor: Brush = Brush.verticalGradient(  // 웰컴 스크린 사용
        listOf(DefaultPalette.blue[200], DefaultPalette.accent)
    ),

    val linearMainColor: Brush = Brush.linearGradient(  // 로그인 스크린 사용
        colors = listOf(DefaultPalette.accent, DefaultPalette.blue[200]),
        start = Offset(0f, 0f),
        end = Offset.Infinite
    ),

    val blue: ColorMap = DefaultPalette.blue,
    val purple: ColorMap = DefaultPalette.purple,
    val gray: ColorMap = DefaultPalette.gray,

    // 스크롤바 색상
    val scrollColor: Color = Color(0xFFD9D9D9),

    // 비활성화용 단색 브러시 추가 -로그인, 회원가입용
    val inactiveColor: Brush = SolidColor(gray[300]),

    // 링큐 비활성화 그라데이션
    val linkuInactiveGradient: Brush = Brush.horizontalGradient(
        listOf(Color(0xFFD4E1FF), Color(0xFFF2CCFF))
    ),

    // 감정 선택 칩 배경 그라데이션 (선택 상태)
    val selectedChipGradient: Brush = Brush.horizontalGradient(
        listOf(
            DefaultPalette.blue[200].copy(alpha = 0.1f),
            DefaultPalette.accent.copy(alpha = 0.1f)
        )
    ),

    // 배경 그라데이션 (선형 · 6%)
    // 알림함 에러 레이아웃에서 사용
    val backgroundGradient6: Brush = Brush.horizontalGradient(
        listOf(
            DefaultPalette.blue[200].copy(alpha = 0.06f),
            DefaultPalette.accent.copy(alpha = 0.06f)
        )
    ),

    val black: Color = DefaultPalette.black,
    val white: Color = Color(0xFFFFFFFF),
    val positive: Color = DefaultPalette.positive,
    val negative: Color = DefaultPalette.negative,

    val positiveBg: Color = Color(0xFFE0FBEB),
    val negativeBg: Color = Color(0xFFFFDADA),

    val accentColor: Color = DefaultPalette.accent,
    // 회원가입 그림자용
    val shadowColor: Color = Color(0x1A7C7C7C),

    /** 링크 아이템 삭제 메뉴의 그림자에 사용하는 기본 색상입니다. */
    val deleteLinkItemModalShadowColor: Color = Color(0xFF7C7C7C),

    // 구글 로그인 버튼 컬러용
    val googleLoginColor: Color = Color(0xFF1F1F1F),
    // 구글 로그인 보더 컬러용
    val googleLoginBorderColor: Color = Color(0xFF747775),

    // 큐레이션 전용 그라데이션
    val curationGradient: Brush = Brush.horizontalGradient(
        listOf(DefaultPalette.blue[300], DefaultPalette.black)
    ),

    // 큐레이션 캘린더 박스 컬러
    val curationCalendarBoxColor: Color = Color(0xFFEFF4FF),

    //큐레이션 보러가기 버튼 배경 컬러
    val curationCheckOutButtonBackground: Color = Color(0x4DFFFFFF),

    //큐레이션 카드 배경 (이미지 로딩 전 fallback)
    val curationCardBackground: Color = Color(0xFFF2F2F2),

    // 큐레이션 카드 이미지 위 오버레이 그라데이션
    val curationCardOverlayGradient: Brush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to Color(0x00000000),
            1.0f to Color(0x66000000)
        )
    ),

    // 큐레이션 감정 분석 섹션 타이틀 그라데이션
    val emotionTitleGradient: Brush = Brush.horizontalGradient(
        listOf(DefaultPalette.blue[200], DefaultPalette.black)
    ),

    //큐레이션 1번 카드 상세 그라데이션
    val curationFirstCardBackground: Brush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to Color(0xFFFFFFFF).copy(alpha = 0.4f),
            0.6f to Color(0xFFFFFFFF).copy(alpha = 0.4f),
            // blue의 20과 50 중 어느 단계와 함께 바뀌는지 정해지지 않은 카드 전용 끝색입니다.
            1.0f to Color(0xFFE5EDFF)
        )
    ),

    // 큐레이션 키워드 칩 텍스트 컬러 (HIGH, MIDDLE)
    val curationKeywordChipTextColor: Color = Color(0xFF313C5C),
    // 큐레이션 키워드 칩 텍스트 컬러 (LOW)
    val curationKeywordChipTextColorLow: Color = Color(0xFF4E5877),
    // 큐레이션 키워드 칩 그림자 컬러 (HIGH)
    val curationKeywordChipShadowColor: Color = Color(0x14000000),

)
