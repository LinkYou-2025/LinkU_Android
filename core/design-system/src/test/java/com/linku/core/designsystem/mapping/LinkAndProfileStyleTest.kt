package com.linku.core.designsystem.mapping

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import com.linku.core.designsystem.R
import com.linku.core.designsystem.theme.color.Basic
import com.linku.core.designsystem.theme.link.LinkEditStyle
import com.linku.core.designsystem.theme.selection.CustomInfoSelectionStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LinkAndProfileStyleTest {

    @Test
    fun `프로필에는 로그인 버튼과 구분되는 로고를 쓰고 대소문자만 무시한다`() {
        assertEquals(R.drawable.ic_kakao_logo, profileLoginLogoResOrNull("KaKaO"))
        assertEquals(R.drawable.ic_google_logo, profileLoginLogoResOrNull("GOOGLE"))
        assertNull(profileLoginLogoResOrNull(" google "))
        assertNull(profileLoginLogoResOrNull("email"))
        assertNull(profileLoginLogoResOrNull(""))
    }

    @Test
    fun `맞춤정보의 선택 배경과 해제 체크 이미지를 구분한다`() {
        assertEquals(Color(0xFFF5F8FF), CustomInfoSelectionStyle.backgroundColor(Basic, true))
        assertEquals(Basic.white, CustomInfoSelectionStyle.backgroundColor(Basic, false))
        assertEquals(R.drawable.ic_checkbox_checked, CustomInfoSelectionStyle.checkIcon(true))
        assertEquals(R.drawable.ic_checkbox_empty_white, CustomInfoSelectionStyle.checkIcon(false))
    }

    @Test
    fun `편집 중 AI 테두리와 아이콘은 함께 흐려지고 저장 결과의 배경은 내용 유무를 따른다`() {
        assertEquals(R.drawable.ic_sparkle_gray, LinkEditStyle.aiIcon(dimmed = true))
        assertEquals(SolidColor(Basic.gray[200]), LinkEditStyle.aiBorder(Basic, dimmed = true))
        assertEquals(R.drawable.ic_sparkles_colored, LinkEditStyle.aiIcon(dimmed = false))
        assertEquals(Basic.linkuInactiveGradient, LinkEditStyle.aiBorder(Basic, dimmed = false))
        assertEquals(SolidColor(Basic.gray[100]), LinkEditStyle.summaryBackground(Basic, empty = true))
        assertEquals(Basic.backgroundmaincolor, LinkEditStyle.summaryBackground(Basic, empty = false))
        assertEquals(Color.Black.copy(alpha = 0.4f), LinkEditStyle.modalScrim)
    }
}
