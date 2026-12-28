package com.linku.file.data.mapper

import com.linku.file.domain.model.InvitationInfo
import com.linku.file.data.api.dto.InvitationInfoResponseDTO

fun InvitationInfoResponseDTO.toDomain(): InvitationInfo =
    InvitationInfo(
        folderName = folderName,
        ownerName = ownerName
    )
