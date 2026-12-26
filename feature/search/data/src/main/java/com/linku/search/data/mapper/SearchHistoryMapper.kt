package com.linku.search.data.mapper

import com.linku.search.domain.model.RecentQuery
import com.linku.search.data.api.dto.SearchHistoryItemResponseDTO

fun SearchHistoryItemResponseDTO.toDomain(): RecentQuery =
    RecentQuery(
        searchHistoryId = searchHistoryId,
        keyword = keyword
    )
