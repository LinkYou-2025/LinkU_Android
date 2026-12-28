package com.linku.core.domain.testing

import java.lang.reflect.Proxy

/**
 * 재정의하지 않은 함수가 불리면 바로 실패하는 인터페이스 구현을 만듭니다.
 *
 * 테스트 대역이 필요한 함수만 재정의하도록 `by unsupported()`로 위임할 때 씁니다.
 */
inline fun <reified T : Any> unsupported(): T = Proxy.newProxyInstance(
    T::class.java.classLoader,
    arrayOf(T::class.java),
) { _, method, _ ->
    throw UnsupportedOperationException("Unexpected call: ${method.name}")
} as T
