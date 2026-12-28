package com.linku.core.designsystem.category

import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt
import com.linku.core.domain.model.category.CategoryColorList
import com.linku.core.designsystem.theme.color.CategoryColorStyle

/**
 * 서버 색상 4, 3, 2, 1을 [CategoryColorStyle]의 색상 1, 2, 3, 4에 차례로 대응시킵니다.
 *
 * [CategoryColorList.categoryName]을 그대로 키로 사용합니다. 이름이 중복되면 처음 등장한
 * 위치에 마지막 스타일이 남습니다. 키 순서를 사용하는 화면이 있어 입력을 정렬하지 않습니다.
 * [toColorInt]의 변환 오류는 호출부에 전파하며, 기본 스타일 적용 여부는 각 화면에서 정합니다.
 *
 * 파일과 홈은 화면이 관찰하는 순서와 갱신 시점을 유지하기 위해 각 ViewModel에서 이 결과를
 * 보관합니다. core가 표현 타입에 의존하지 않도록 하며, 도메인 분리 시 원본을 보관하고
 * 표시 단계에서 변환할지 다시 검토합니다.
 */
fun List<CategoryColorList>.toCategoryColorStyleMap(): Map<String, CategoryColorStyle> {
    return this.associate { categoryColorList ->
        categoryColorList.categoryName to CategoryColorStyle(
            color1 = Color(categoryColorList.colorCode4.toColorInt()),
            color2 = Color(categoryColorList.colorCode3.toColorInt()),
            color3 = Color(categoryColorList.colorCode2.toColorInt()),
            color4 = Color(categoryColorList.colorCode1.toColorInt())
        )
    }
}
