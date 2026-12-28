package com.linku.core.domain.model.auth

data class RecoverResult (
    val accessToken: String,
    val refreshToken: String,
)