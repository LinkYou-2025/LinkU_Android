package com.linku.curation.data.api.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MyTopTagDTO(
    @field:Json(name = "name")
    val name: String,
    @field:Json(name = "percent")
    val percent: Int,
)