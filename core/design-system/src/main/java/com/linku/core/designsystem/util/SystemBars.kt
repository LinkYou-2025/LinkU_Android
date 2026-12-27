package com.linku.core.designsystem.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/**
 * [Context]가 (테마가 적용된 [ContextWrapper] 등으로) 감싸져 있어도 그 안의 실제
 * [Activity]를 찾아냄. 바로 `as Activity`로 캐스팅하면 감싸진 Context일 때
 * [ClassCastException]으로 크래시할 수 있어 안전하게 언래핑함.
 */
internal fun Context.findActivityOrNull(): Activity? {
    var context = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return context as? Activity
}
