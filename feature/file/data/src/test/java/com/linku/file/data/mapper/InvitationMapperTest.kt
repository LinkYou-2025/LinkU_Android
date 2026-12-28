package com.linku.file.data.mapper

import com.linku.file.data.api.dto.InvitationInfoResponseDTO
import org.junit.Assert.assertEquals
import org.junit.Test

class InvitationMapperTest {

    @Test
    fun `invitation info response maps to domain`() {
        val dto = InvitationInfoResponseDTO(
            folderName = "project",
            ownerName = "owner"
        )

        val domain = dto.toDomain()

        assertEquals("project", domain.folderName)
        assertEquals("owner", domain.ownerName)
    }
}
