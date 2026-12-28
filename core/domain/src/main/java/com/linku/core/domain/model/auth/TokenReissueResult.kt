package com.linku.core.domain.model

data class TokenReissueResult(
    val accessToken: String,
    val refreshToken: String
)