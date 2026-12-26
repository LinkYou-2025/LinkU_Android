package com.linku.core.data.mapper

import com.linku.core.domain.model.auth.Gender
import com.linku.core.domain.model.auth.Interest
import com.linku.core.domain.model.auth.Job
import com.linku.core.domain.model.auth.Purpose
import com.linku.core.data.api.dto.auth.signup.social.SocialProfileRequestDTO

object SocialProfileMapper {

    fun toRequest(
        nickName: String,
        gender: Gender,
        job: Job,
        purposes: List<Purpose>,
        interests: List<Interest>,
        termsMap: Map<String, Boolean>,
        deviceId: String,
        deviceType: String
    ) = SocialProfileRequestDTO(
            nickName = nickName,
            gender = gender.name,
            jobId = job.id,
            purposeList = purposes.map { it.serverKey },
        interestList = interests.map { it.serverKey },
        termsMap = termsMap,
        deviceId = deviceId,
        deviceType = deviceType
        )

}