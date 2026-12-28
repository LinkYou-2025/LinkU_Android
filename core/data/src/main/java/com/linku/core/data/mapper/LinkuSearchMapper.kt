package com.linku.core.data.mapper

import com.linku.core.domain.model.search.LinkuSearchInfo
import com.linku.core.data.api.dto.search.LinkuSearchItemResponseDTO

internal fun LinkuSearchItemResponseDTO.toDomain(): LinkuSearchInfo? =
    userLinkuId?.let { savedLinkId ->
        LinkuSearchInfo(
            userLinkuId = savedLinkId,
            title = title,
            linkuImageUrl = linkuImageUrl,
            tags = tags.orEmpty(),
            domainImageUrl = domainImageUrl,
            domainName = domainName,
        )
    }
