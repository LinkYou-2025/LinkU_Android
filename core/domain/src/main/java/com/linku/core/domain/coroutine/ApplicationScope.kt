package com.linku.core.domain.coroutine

import javax.inject.Qualifier

/**
 * 화면이나 서비스가 끝나도 유지되는 앱 전역 코루틴 스코프를 구분하는 한정자입니다.
 *
 * 로그아웃처럼 시작한 화면이 사라져도 끝까지 처리해야 하는 작업에 사용합니다.
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope
