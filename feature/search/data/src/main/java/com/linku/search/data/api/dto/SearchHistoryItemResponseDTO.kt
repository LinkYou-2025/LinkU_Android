package com.linku.search.data.api.dto

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SearchHistoryItemResponseDTO(
    val searchHistoryId: Long,
    val keyword: String
)
