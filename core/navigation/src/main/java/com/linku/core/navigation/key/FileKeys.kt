package com.linku.core.navigation.key

import kotlinx.serialization.Serializable

/** 파일 탭의 첫 화면. 폴더 이동은 화면 안에서 처리하므로 하위 화면의 키가 없음 */
@Serializable
data object FileKey : TabKey
