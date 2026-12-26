package com.linku.core.designsystem.mapping

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.domain.model.auth.LoginType
import com.linku.core.designsystem.R
import com.linku.core.designsystem.icon.iconPainter
import com.linku.core.designsystem.theme.color.Basic
import com.linku.core.designsystem.util.LocalFigmaDimens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MappingCompositionTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun 알림_기본값은_흰색이고_범위_밖의_월_숫자는_투명하다() {
        compose.setContent {
            val alarm = AlarmType.from("UNKNOWN").iconPainter
            val month = resolveMonthNumberIcon(0)
            SideEffect {
                assertEquals(Basic.white, (alarm as ColorPainter).color)
                assertEquals(Color.Transparent, (month as ColorPainter).color)
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun 로그인_방식별_색과_로고를_유지하고_배율과_상위_텍스트_스타일을_다시_읽는다() {
        val scale = mutableStateOf(1f)
        lateinit var kakao: SocialLoginButtonStyle
        lateinit var google: SocialLoginButtonStyle
        lateinit var label: TextStyle
        compose.setContent {
            val factor = scale.value
            CompositionLocalProvider(
                LocalFigmaDimens provides { value -> (value * factor).dp },
                LocalTextStyle provides TextStyle(fontFamily = FontFamily.Serif, letterSpacing = factor.sp),
            ) {
                val kakaoStyle = requireNotNull(LoginType.KAKAO.buttonStyleOrNull(Basic))
                val googleStyle = requireNotNull(LoginType.GOOGLE.buttonStyleOrNull(Basic))
                val email = requireNotNull(LoginType.EMAIL.buttonStyleOrNull(Basic))
                val none = LoginType.NONE.buttonStyleOrNull(Basic)
                val text = SocialLoginButtonStyle.labelStyle
                SideEffect {
                    kakao = kakaoStyle
                    google = googleStyle
                    label = text
                    assertEquals(Color.Transparent, email.backgroundColor)
                    assertEquals(Basic.white, email.textColor)
                    assertEquals(1.dp, email.border?.width)
                    assertNull(email.iconRes)
                    assertNull(none)
                }
            }
        }
        compose.runOnIdle {
            assertEquals(R.drawable.icon_login_kakao, kakao.iconRes)
            assertEquals(Color(0xFFFEE500), kakao.backgroundColor)
            assertNull(kakao.border)
            assertEquals(DpSize(22.dp, 20.dp), kakao.iconSize)
            assertEquals(R.drawable.icon_login_google, google.iconRes)
            assertEquals(Basic.googleLoginColor, google.textColor)
            assertEquals(DpSize(20.dp, 20.dp), google.iconSize)
            assertEquals(FontFamily.Default, label.fontFamily)
            assertEquals(FontWeight.Medium, label.fontWeight)
            assertEquals(1.sp, label.letterSpacing)
            scale.value = 1.5f
        }
        compose.runOnIdle {
            assertEquals(DpSize(33.dp, 30.dp), kakao.iconSize)
            assertEquals(DpSize(30.dp, 30.dp), google.iconSize)
            assertEquals(16.sp, label.fontSize)
            assertEquals(20.sp, label.lineHeight)
            assertEquals(1.5f.sp, label.letterSpacing)
        }
    }
}
