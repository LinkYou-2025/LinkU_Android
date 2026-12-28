package com.linku.core.navigation.key

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * 링크 저장 화면
 *
 * 공유받은 URL이 들어 있으므로 로그에 남기지 않습니다.
 *
 * @property url 저장 폼에 채울 URL. 빈 폼을 열면 빈 문자열
 */
@Serializable
data class SaveLinkKey(val url: String = "") : NavKey

/**
 * 내가 저장한 링크의 상세 화면
 *
 * @property userLinkuId 보여 줄 사용자 링크 ID
 */
@Serializable
data class LinkDetailKey(val userLinkuId: Long) : NavKey

/**
 * 공유폴더에 든 링크의 읽기 전용 상세 화면
 *
 * 다른 사용자가 저장한 링크는 상세를 조회할 수 없으므로 목록에서 받은 값을 그대로 담습니다. URL이 들어 있으므로
 * 로그에 남기지 않습니다.
 *
 * @property title 링크 제목
 * @property url 원본 링크 URL
 * @property imageUrl 대표 이미지 URL. 이미지가 없으면 `null`
 * @property tags 링크의 태그 목록. 태그가 없으면 빈 리스트
 * @property categoryId 카테고리 ID. 카테고리가 없으면 `null`
 */
@Serializable
data class SharedLinkDetailKey(
    val title: String,
    val url: String,
    val imageUrl: String?,
    val tags: List<String>,
    val categoryId: Long?,
) : NavKey
