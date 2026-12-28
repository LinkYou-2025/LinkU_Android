package com.linku.file.data.implementation.repository

import android.content.Context
import android.content.ContextWrapper
import com.linku.core.data.api.dto.BaseResponse
import com.linku.core.domain.model.link.LinkItemInfo
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.testing.unsupported
import com.linku.file.data.api.FolderApi
import com.linku.file.data.api.InvitationApi
import com.linku.file.data.api.dto.FolderCreateRequestDTO
import com.linku.file.data.api.dto.FolderDTO
import com.linku.file.data.api.dto.FolderResponseDTO
import com.linku.file.data.api.dto.LinkDTO
import com.linku.file.data.api.dto.LinksFoldersResponseDTO
import com.linku.file.data.preference.FolderSortPreference
import com.linku.file.domain.model.FolderNameError
import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.file.domain.model.InvitationError
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/** 폴더와 초대 저장소가 이상한 응답과 서버의 거절을 예외 대신 실패로 돌려주는지 검증합니다. */
class FolderRepositoryImplTest {

    private val folderApi = FakeFolderApi()
    private val repository = FolderRepositoryImpl(
        folderApi = folderApi,
        linkuApi = unsupported(),
        folderSortPreference = FolderSortPreference(FakeContext),
    )

    /** [FolderRepositoryImpl.getLinksFolders]가 전달한 폴더와 링크 */
    private val deliveredFolders = mutableListOf<FolderSimpleInfo>()
    private val deliveredLinks = mutableListOf<LinkItemInfo>()

    @Test
    fun `폴더를 열면 폴더와 링크를 전달하고 다음 커서를 돌려준다`() = runTest {
        folderApi.onGetLinksFolders = {
            success(LinksFoldersResponseDTO(listOf(FOLDER), listOf(link(userLinkuId = 1L)), nextCursor = "다음"))
        }

        assertEquals(AppResult.Success("다음"), getLinksFolders())
        assertEquals(listOf("하위 폴더"), deliveredFolders.map { it.folderName })
        assertEquals(listOf(1L), deliveredLinks.map { it.userLinkuId })
    }

    @Test
    fun `링크 ID가 빠진 응답이면 폴더도 전달하지 않고 실패를 돌려준다`() = runTest {
        folderApi.onGetLinksFolders = {
            success(LinksFoldersResponseDTO(listOf(FOLDER), listOf(link(userLinkuId = null))))
        }

        assertEquals(AppResult.Failure(DataError.Network.UNKNOWN), getLinksFolders())
        assertTrue(deliveredFolders.isEmpty())
        assertTrue(deliveredLinks.isEmpty())
    }

    @Test
    fun `이미 있는 폴더 이름이면 중복으로 알린다`() = runTest {
        folderApi.onCreateSubfolder = { rejected("FOLDER_NAME409") }
        assertEquals(
            AppResult.Failure(FolderNameError.Duplicated),
            repository.createSubfolder(parentFolderId = 1L, folderName = "중복"),
        )

        folderApi.onCreateSubfolder = { rejected("COMMON400") }
        assertEquals(
            AppResult.Failure(FolderNameError.Data(DataError.Network.REJECTED)),
            repository.createSubfolder(parentFolderId = 1L, folderName = "이름"),
        )
    }

    @Test
    fun `더는 쓸 수 없는 초대를 다른 실패와 나눈다`() = runTest {
        val expectedErrors = mapOf(
            "FOLDER_TOKEN404" to InvitationError.Invalid,
            "FOLDER_TOKEN_INVALID404" to InvitationError.Invalid,
            "FOLDER_LINK_INVALID404" to InvitationError.Invalid,
            "FOLDER_CREATOR403" to InvitationError.Invalid,
            "AUTH4002" to InvitationError.Data(DataError.Network.UNAUTHORIZED),
        )

        expectedErrors.forEach { (code, error) ->
            val invitationRepository = InvitationRepositoryImpl(
                object : InvitationApi by unsupported() {
                    override suspend fun acceptInvitation(token: String): BaseResponse<Long> = rejected(code)
                },
            )

            assertEquals(code, AppResult.Failure(error), invitationRepository.acceptInvitation("token"))
        }
    }

    private suspend fun getLinksFolders() = repository.getLinksFolders(
        folderId = 1L,
        limit = 20,
        cursor = null,
        sort = "name",
        onGetFolders = { deliveredFolders += it },
        onGetLinks = { deliveredLinks += it },
    )

    private class FakeFolderApi : FolderApi by unsupported() {
        var onGetLinksFolders: () -> BaseResponse<LinksFoldersResponseDTO> = { error("지정되지 않은 호출") }
        var onCreateSubfolder: () -> BaseResponse<FolderResponseDTO> = { error("지정되지 않은 호출") }

        override suspend fun getLinksFolders(
            folderId: Long,
            limit: Int?,
            cursor: String?,
            sort: String?,
            includeLinks: Boolean,
        ) = onGetLinksFolders()

        override suspend fun createSubfolder(
            parentFolderId: Long,
            body: FolderCreateRequestDTO,
        ) = onCreateSubfolder()
    }

    /** 정렬 저장소를 만드는 데만 쓰는 Context입니다. 정렬은 읽거나 저장하지 않습니다. */
    private object FakeContext : ContextWrapper(null) {
        override fun getApplicationContext(): Context = this
    }

    private companion object {
        val FOLDER = FolderDTO(folderId = 11L, folderName = "하위 폴더")

        fun link(userLinkuId: Long?) = LinkDTO(
            linkuId = 1L,
            title = "링크",
            url = "https://example.com",
            keyword = null,
            userLinkuId = userLinkuId,
            linkuImageUrl = null,
            createdAt = null,
        )

        fun <T> success(result: T) =
            BaseResponse(isSuccess = true, code = "COMMON200", message = "OK", result = result)

        /** 서버가 [code]로 요청을 거절한 실패를 던집니다. */
        fun rejected(code: String): Nothing = throw HttpException(
            Response.error<Any>(400, """{"code":"$code"}""".toResponseBody())
        )
    }
}
