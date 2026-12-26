package com.linku.curation.data.mapper

import com.linku.curation.domain.model.CurationDetail
import com.linku.curation.domain.model.History
import com.linku.curation.domain.model.KeyWord
import com.linku.curation.domain.model.LinkByKeyWord
import com.linku.curation.domain.model.LinkType
import com.linku.curation.domain.model.MyLatestCuration
import com.linku.curation.domain.model.MyTopTag
import com.linku.curation.domain.model.RecommendLink
import com.linku.curation.domain.model.SectionItem
import com.linku.curation.domain.model.UnreadLink
import com.linku.curation.data.api.dto.CurationDetailDTO
import com.linku.curation.data.api.dto.HistoryDTO
import com.linku.curation.data.api.dto.KeywordDTO
import com.linku.curation.data.api.dto.LinkByKeyWordDTO
import com.linku.curation.data.api.dto.MyLatestCurationDTO
import com.linku.curation.data.api.dto.MyTopTagDTO
import com.linku.curation.data.api.dto.RecommendLinkDTO
import com.linku.curation.data.api.dto.SectionDTO
import com.linku.curation.data.api.dto.UnreadLinkDTO
import com.linku.core.data.mapper.toCurationTitle

object CurationMapper {

    fun CurationDetailDTO.toDomain(): CurationDetail = CurationDetail(
        curationId = curationId,
        title = month.toCurationTitle(),
        headerMent = headerMent,
        footerMent = footerMent,
    )

    fun SectionDTO.toDomain(): SectionItem = SectionItem(
        section = section,
        title = title,
        description = description,
        imageUrl = imageUrl
    )

    fun RecommendLinkDTO.toDomain(): RecommendLink = RecommendLink(
        userLinkuId = userLinkuId,
        title = title,
        url = url,
        imageUrl = imageUrl.orEmpty(),
        domain = domain.orEmpty(),
        domainImageUrl = domainImageUrl.orEmpty(),
        categories = categories.orEmpty(),
        type = if (type == "EXTERNAL") {
            LinkType.External(url)
        } else {
            LinkType.Internal(
                requireNotNull(userLinkuId) {
                    "내부 큐레이션 링크 응답에 userLinkuId가 없습니다."
                }
            )
        }
    )

    fun HistoryDTO.toDomain(): History = History(
        curationId = curationId,
        month = month,
        thumbnailUrl = thumbnailUrl
    )

    fun MyLatestCurationDTO.toDomain(): MyLatestCuration = MyLatestCuration(
        curationId = curationId,
        month = month,
        thumbnailUrl = thumbnailUrl
    )

    fun LinkByKeyWordDTO.toDomain(): LinkByKeyWord = LinkByKeyWord(
        userLinkuId = userLinkuId,
        title = title,
        url = url,
        imageUrl = imageUrl,
        domain = domain,
        domainImageUrl = domainImageUrl,
        categories = categories,
        aiArticleExists = aiArticleExists
    )

    fun UnreadLinkDTO.toDomain(): UnreadLink = UnreadLink(
        userLinkuId = userLinkuId,
        title = title,
        domain = domain,
        domainImageUrl = domainImageUrl,
        linkuImageUrl = linkuImageUrl,
        aiArticleExists = aiArticleExists
    )

    fun MyTopTagDTO.toDomain(): MyTopTag = MyTopTag(
        name = name,
        percent = percent
    )

    fun KeywordDTO.toDomain(): KeyWord = KeyWord(
        name = name,
        count = count
    )
}
