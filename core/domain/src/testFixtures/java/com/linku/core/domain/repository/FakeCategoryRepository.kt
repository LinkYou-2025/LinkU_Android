package com.linku.core.domain.repository

import com.linku.core.domain.model.CategoryColorList

/** 호출을 기록하고 테스트가 정한 결과를 돌려주는 [CategoryRepository]입니다. */
class FakeCategoryRepository : CategoryRepository {
    /** `함수명:인자` 형태로 기록한 호출 목록입니다. */
    val calls = mutableListOf<String>()

    var onGetCategoryColor: suspend () -> List<CategoryColorList> = { emptyList() }
    var onUpdateCategoryColor: suspend (categoryId: Long, colorId: Long) -> Unit = { _, _ -> }

    override suspend fun getCategoryColor(): List<CategoryColorList> {
        calls += "getCategoryColor"
        return onGetCategoryColor()
    }

    override suspend fun updateCategoryColor(categoryId: Long, body: Long) {
        calls += "updateCategoryColor:$categoryId,$body"
        onUpdateCategoryColor(categoryId, body)
    }
}
