package com.linku.link.presentation.viewmodel

import com.linku.core.domain.model.link.LinkResultInfo
import com.linku.core.domain.model.link.LinkSimpleInfo
import com.linku.core.domain.model.user.UserInfo
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import java.time.OffsetDateTime

/** 네트워크에 연결되지 않아 실패한 요청의 결과입니다. */
internal val offline = AppResult.Failure(DataError.Network.NO_INTERNET)

/** [userLinkuId]만 의미 있는 저장 결과를 만듭니다. */
internal fun savedLink(userLinkuId: Long, categoryId: Long? = null) = LinkSimpleInfo(
    userLinkuId = userLinkuId,
    categoryId = categoryId,
    memo = null,
    emotionId = null,
    domain = "example.com",
    domainImageUrl = null,
    linkuImageUrl = null,
    aiArticleExists = false,
)

/** 테스트에서 바꿔 볼 항목만 받아 링크 상세를 만듭니다. */
internal fun linkDetail(
    userLinkuId: Long,
    title: String = "제목",
    memo: String? = "메모",
    categoryId: Long? = 1L,
    emotionId: Long? = 1L,
    situationId: Long? = 9L,
) = LinkResultInfo(
    userId = 1L,
    userLinkuId = userLinkuId,
    linkuFolderId = null,
    categoryId = categoryId,
    linku = "https://example.com/a",
    memo = memo,
    emotionId = emotionId,
    situationId = situationId,
    isEmotionAi = null,
    isSituationAi = null,
    domain = "example.com",
    title = title,
    domainImageUrl = null,
    linkuImageUrl = null,
    createdAt = OffsetDateTime.MIN,
    updatedAt = OffsetDateTime.MIN,
)

/** 직업만 의미 있는 사용자 정보를 만듭니다. */
internal fun userInfo(jobId: Long) = UserInfo(
    nickname = "닉네임",
    email = "user@example.com",
    gender = "FEMALE",
    jobId = jobId,
    jobName = "직업",
    myLinku = 0L,
    myFolder = 0L,
    myAiLinku = 0L,
)
