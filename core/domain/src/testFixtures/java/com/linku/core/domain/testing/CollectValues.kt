package com.linku.core.domain.testing

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent

/** 테스트가 끝날 때까지 [flow]가 내보낸 값을 순서대로 모읍니다. */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> TestScope.collectValues(flow: Flow<T>): List<T> {
    val values = mutableListOf<T>()
    backgroundScope.launch { flow.collect { values += it } }
    runCurrent()
    return values
}
