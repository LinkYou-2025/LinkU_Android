package com.linku.navigation

import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavKeySerializer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/** 앱이 종료되었다가 되살아나도 화면 기록을 복원할 수 있도록 모든 키를 저장하고 읽을 수 있는지 검증합니다. */
class SavedKeyTest {

    @Test
    fun `모든 화면의 키는 저장했다가 읽어도 같다`() {
        // 화면 기록을 저장할 때 쓰는 직렬화기
        val serializer = NavKeySerializer<NavKey>()

        ScreenKeys.ALL.forEach { key ->
            assertEquals(key, Json.decodeFromString(serializer, Json.encodeToString(serializer, key)))
        }
    }
}
