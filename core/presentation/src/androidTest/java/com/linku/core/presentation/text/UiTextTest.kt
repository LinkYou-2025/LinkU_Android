package com.linku.core.presentation.text

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.linku.core.domain.model.auth.NicknameError
import com.linku.core.domain.result.DataError
import com.linku.core.presentation.test.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** [UiText]가 컴포저블 안과 밖에서 같은 문구로 바뀌고, 공통 오류마다 정한 문구를 쓰는지 검증합니다. */
@RunWith(AndroidJUnit4::class)
class UiTextTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun 값이_들어가는_문구와_받은_문자열을_화면에_보여_준다() {
        val messageWithArgs = UiText.StringResource(R.string.test_text_with_args, listOf("여행", 3))
        // 자리 표시자처럼 생긴 문자가 있어도 그대로 보여야 함
        val received = UiText.DynamicString("할인 50% %1\$s")
        compose.setContent {
            Text(messageWithArgs.asString())
            Text(received.asString())
        }

        compose.onNodeWithText("여행 폴더의 링크 3개").assertIsDisplayed()
        compose.onNodeWithText("할인 50% %1\$s").assertExists()
        assertEquals("여행 폴더의 링크 3개", messageWithArgs.asString(context))
        assertEquals("할인 50% %1\$s", received.asString(context))
    }

    @Test
    fun 공통_오류마다_정한_문구를_보여_준다() {
        val expected = mapOf(
            DataError.Network.NO_INTERNET to "네트워크 연결을 확인해주세요.",
            DataError.Network.TIMEOUT to "연결 시간이 초과되었습니다.",
            DataError.Network.UNAUTHORIZED to "로그인 세션이 만료되었습니다. 다시 로그인해주세요.",
            DataError.Network.TOO_MANY_REQUESTS to "요청이 많아 처리하지 못했습니다. 잠시 후 다시 시도해주세요.",
            DataError.Network.SERVER_ERROR to "서버 오류가 발생했습니다. 잠시 후 다시 시도해주세요.",
            DataError.Network.REJECTED to "알 수 없는 오류가 발생했습니다. 잠시 후 다시 시도해주세요.",
            DataError.Network.UNKNOWN to "알 수 없는 오류가 발생했습니다. 잠시 후 다시 시도해주세요.",
            DataError.Local.UNKNOWN to "알 수 없는 오류가 발생했습니다. 잠시 후 다시 시도해주세요.",
        )
        assertEquals((DataError.Network.entries + DataError.Local.entries).toSet(), expected.keys)

        val shown = mutableMapOf<DataError, String>()
        compose.setContent { expected.keys.forEach { shown[it] = it.toUiText().asString() } }

        compose.runOnIdle { assertEquals(expected, shown) }
    }

    @Test
    fun 닉네임_중복은_전용_문구로_그_밖에는_공통_문구로_알린다() {
        assertEquals(
            "이미 사용 중인 닉네임입니다.",
            NicknameError.Duplicated.toUiText().asString(context),
        )
        assertEquals(
            DataError.Network.TIMEOUT.toUiText(),
            NicknameError.Data(DataError.Network.TIMEOUT).toUiText(),
        )
    }
}
