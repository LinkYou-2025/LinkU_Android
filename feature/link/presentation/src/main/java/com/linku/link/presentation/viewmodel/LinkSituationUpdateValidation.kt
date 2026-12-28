package com.linku.link.presentation.viewmodel

import com.linku.core.domain.model.link.JobType

/**
 * 새로 고른 상황이 사용자의 지금 직업에 속하는지 검증합니다.
 *
 * 직업을 바꾸기 전에 저장한 링크에는 예전 직업의 상황이 남아 있을 수 있으므로, 상황을 바꾸지 않았으면
 * 직업과 관계없이 허용합니다.
 *
 * @param situationIdToUpdate 사용자가 새로 고른 상황 ID. 바꾸지 않았으면 `null`
 * @param jobId 사용자의 직업 ID. 확인하지 못했으면 `null`
 * @return 상황을 서버에 보내도 되면 `true`
 */
internal fun isLinkSituationUpdateAllowed(
    situationIdToUpdate: Long?,
    jobId: Long?,
): Boolean {
    if (situationIdToUpdate == null) return true

    val currentJob = JobType.entries.firstOrNull { jobType -> jobType.id == jobId }
        ?: return false

    return currentJob.situations.any { situation ->
        situation.id.value == situationIdToUpdate
    }
}
