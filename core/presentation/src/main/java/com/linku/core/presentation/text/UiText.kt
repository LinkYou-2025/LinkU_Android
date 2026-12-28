package com.linku.core.presentation.text

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.stringResource

/** ViewModel이 정하고 화면이 문자열로 바꾸는 문구입니다. */
@Immutable
sealed interface UiText {

    /**
     * 서버가 화면에 보여 주려고 내려준 콘텐츠입니다.
     *
     * 서버의 오류 문구, 예외 메시지, 코드에 직접 적은 문구는 넣지 않습니다.
     *
     * @property value 그대로 보여 줄 문자열
     */
    data class DynamicString(val value: String) : UiText

    /**
     * 앱이 정한 문구입니다.
     *
     * @property id 문자열 리소스 ID
     * @property args 문구의 자리 표시자에 차례로 넣을 값. 자리 표시자가 없으면 빈 리스트
     */
    data class StringResource(
        @param:StringRes @get:StringRes val id: Int,
        val args: List<Any> = emptyList(),
    ) : UiText

    /**
     * 컴포저블 밖에서 문자열로 바꿉니다.
     *
     * @param context 문자열 리소스를 읽을 Context
     * @return 화면에 보일 문자열
     */
    fun asString(context: Context): String = when (this) {
        is DynamicString -> value
        // 값이 없는 문구의 %를 자리 표시자로 읽지 않도록 구분
        is StringResource ->
            if (args.isEmpty()) context.getString(id)
            else context.getString(id, *args.toTypedArray())
    }

    /**
     * 컴포저블 안에서 문자열로 바꿉니다.
     *
     * @return 화면에 보일 문자열
     */
    @Composable
    fun asString(): String = when (this) {
        is DynamicString -> value
        is StringResource ->
            if (args.isEmpty()) stringResource(id) else stringResource(id, *args.toTypedArray())
    }
}
