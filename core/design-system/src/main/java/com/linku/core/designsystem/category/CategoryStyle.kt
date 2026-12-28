package com.linku.core.designsystem.category

import com.linku.core.domain.model.category.CategoryType
import com.linku.core.designsystem.theme.color.CategoryColorStyle

/**
 * 고정 카테고리의 선언 순서에 해당하는 스타일입니다. 서버의 사용자별 색상이나 ID로 조회하지 않습니다.
 * 매칭에 실패하면 공유 링크는 기본 스타일을, AI 링크 메뉴는 회색 표시 점을 사용합니다.
 */
val CategoryType.fixedColorStyle: CategoryColorStyle?
    get() = CategoryColorStyle.categoryStyleList.getOrNull(ordinal)
