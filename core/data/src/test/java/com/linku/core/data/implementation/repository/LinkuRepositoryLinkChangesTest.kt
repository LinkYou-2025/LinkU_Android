package com.linku.core.data.implementation.repository

import com.linku.core.data.api.LinkuApi
import com.linku.core.data.di.repository.MoshiModule
import com.linku.core.domain.model.link.LinkChange
import com.linku.core.domain.result.AppResult
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

/** [LinkuRepositoryImpl]이 삭제와 수정이 성공한 뒤에만 변경을 알리는지 검증합니다. */
class LinkuRepositoryLinkChangesTest {

    @Test
    fun `삭제에 성공하면 삭제를 알린다`() = runTest {
        val repository = repositoryReturning(DELETE_SUCCESS)
        val changes = collectChanges(repository)

        repository.deleteLink(LINK_ID)
        runCurrent()

        assertEquals(listOf(LinkChange.Deleted(LINK_ID)), changes)
    }

    @Test
    fun `삭제에 실패하면 알리지 않는다`() = runTest {
        val repository = repositoryReturning(FAILURE)
        val changes = collectChanges(repository)

        assertTrue(repository.deleteLink(LINK_ID) is AppResult.Failure)
        runCurrent()

        assertTrue(changes.isEmpty())
    }

    @Test
    fun `수정에 성공하면 수정을 알린다`() = runTest {
        val repository = repositoryReturning(UPDATE_SUCCESS)
        val changes = collectChanges(repository)

        repository.updateTitle()
        runCurrent()

        assertEquals(listOf(LinkChange.Updated(LINK_ID)), changes)
    }

    @Test
    fun `수정에 실패하면 알리지 않는다`() = runTest {
        val repository = repositoryReturning(FAILURE)
        val changes = collectChanges(repository)

        assertTrue(repository.updateTitle() is AppResult.Failure)
        runCurrent()

        assertTrue(changes.isEmpty())
    }

    @Test
    fun `나중에 수집하면 이전 변경을 받지 않는다`() = runTest {
        val repository = repositoryReturning(DELETE_SUCCESS)
        repository.deleteLink(LINK_ID)

        val changes = collectChanges(repository)

        assertTrue(changes.isEmpty())
    }

    /** 테스트가 끝날 때까지 받은 변경을 순서대로 모읍니다. */
    private fun TestScope.collectChanges(repository: LinkuRepositoryImpl): List<LinkChange> {
        val changes = mutableListOf<LinkChange>()
        backgroundScope.launch { repository.linkChanges.collect { changes += it } }
        runCurrent()
        return changes
    }

    private suspend fun LinkuRepositoryImpl.updateTitle() = updateLink(
        userLinkuId = LINK_ID,
        image = null,
        memo = null,
        emotionId = null,
        situationId = null,
        categoryId = null,
        title = "새 제목",
    )

    /** 모든 요청에 [json]을 돌려주는 저장소를 만듭니다. */
    private fun repositoryReturning(json: String): LinkuRepositoryImpl {
        val mediaType = "application/json".toMediaType()
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(json.toResponseBody(mediaType))
                    .build()
            }
            .build()

        return LinkuRepositoryImpl(
            Retrofit.Builder()
                .baseUrl("https://example.com/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(MoshiModule.provideMoshi()))
                .build()
                .create(LinkuApi::class.java)
        )
    }

    private companion object {
        const val LINK_ID = 7L
        const val DELETE_SUCCESS =
            """{"isSuccess":true,"code":"LINKU2006","message":"OK","result":{}}"""
        const val FAILURE =
            """{"isSuccess":false,"code":"LINKU4041","message":"링크 없음","result":{}}"""
        const val UPDATE_SUCCESS =
            """{"isSuccess":true,"code":"LINKU200","message":"OK","result":{
                "userId":1,"userLinkuId":7,"linku":"https://example.com/a","title":"새 제목",
                "createdAt":"2026-01-01T00:00:00","updatedAt":"2026-01-01T00:00:00"}}"""
    }
}
