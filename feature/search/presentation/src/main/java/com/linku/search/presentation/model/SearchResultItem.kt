package com.linku.search.presentation.model

/**
 * 검색 결과 목록에 표시할 사용자 저장 링크입니다.
 *
 * @property id 목록 키와 상세 이동에 쓰는 양수인 사용자 링크 ID입니다.
 * @property title 검색어를 강조하기 전의 원본 제목입니다.
 * @property domainImageUrl 도메인 로고 주소입니다. 주소가 없거나 로드에 실패하면 기본 이미지를 표시합니다.
 */
data class SearchResultItem(
    val id: Long,
    val title: String,
    val domainImageUrl: String?,
)
