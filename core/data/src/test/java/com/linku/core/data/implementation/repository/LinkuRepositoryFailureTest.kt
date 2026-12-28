package com.linku.core.data.implementation.repository

import com.linku.core.data.api.AIArticleApi
import com.linku.core.data.api.LinkuApi
import com.linku.core.data.di.repository.MoshiModule
import com.linku.core.domain.model.aiarticle.AiArticleError
import com.linku.core.domain.model.link.TempImageFile
import com.linku.core.domain.model.link.SaveLinkError
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File

/** 링크 응답에 필요한 값이 없거나 서버가 거절했을 때 저장소가 예외 대신 실패를 돌려주는지 검증합니다. */
class LinkuRepositoryFailureTest {

    @Test
    fun `링크 ID가 빠진 응답이면 앱을 멈추지 않고 실패를 돌려준다`() = runTest {
        val unknown = AppResult.Failure(DataError.Network.UNKNOWN)
        val unknownSave = AppResult.Failure(SaveLinkError.Data(DataError.Network.UNKNOWN))

        assertEquals(unknown, linkRepository(success("{}")).getLinkDetail(1L))
        assertEquals(unknown, linkRepository(success("{}")).updateTitle())
        assertEquals(unknown, linkRepository(success("[{}]")).getRecentLinks(limit = 10))
        assertEquals(
            unknown,
            linkRepository(success("""{"items":[{}],"nextCursor":null,"hasNext":false}"""))
                .recommendLinks(situationId = 1L, emotionId = 1L, cursor = null, size = 10),
        )
        assertEquals(unknownSave, linkRepository(success("{}")).save())
        assertEquals(unknownSave, linkRepository(success("{}")).checkLink(URL))
    }

    @Test
    fun `성공 응답에 결과가 없으면 서버 오류로 돌려준다`() = runTest {
        assertEquals(
            AppResult.Failure(DataError.Network.SERVER_ERROR),
            linkRepository(success("null")).getLinkDetail(1L),
        )
    }

    @Test
    fun `2xx 본문에서 결과 없이 실패를 알려도 서버 코드로 나눈다`() = runTest {
        assertEquals(
            AppResult.Failure(SaveLinkError.VideoNotAllowed),
            linkRepository(failure("LINKU4001")).checkLink(URL),
        )
        assertEquals(
            AppResult.Failure(DataError.Network.UNAUTHORIZED),
            linkRepository(failure("AUTH4002")).deleteLink(1L),
        )
    }

    @Test
    fun `저장할 수 없는 링크이면 이유를 나누어 돌려준다`() = runTest {
        assertEquals(
            AppResult.Failure(SaveLinkError.VideoNotAllowed),
            linkRepository(failure("LINKU4001"), status = 400).checkLink(URL),
        )
        assertEquals(
            AppResult.Failure(SaveLinkError.InvalidUrl),
            linkRepository(failure("LINKU4002"), status = 400).save(),
        )
    }

    @Test
    fun `이미지를 요청에 담지 못해도 예외 대신 실패를 돌려준다`() = runTest {
        val image = TempImageFile(file = File("없는-이미지.png"), mimeType = "잘못된 형식")

        assertEquals(
            AppResult.Failure(SaveLinkError.Data(DataError.Network.UNKNOWN)),
            linkRepository(success("{}")).save(image),
        )
    }

    @Test
    fun `AI 요약의 실패는 원인을 나누고 링크 ID가 빠지면 공통 오류로 돌려준다`() = runTest {
        assertEquals(
            AppResult.Failure(AiArticleError.CrawlingProhibited),
            articleRepository(failure("CRAWLER5002"), status = 500).getAiArticle(1L),
        )
        assertEquals(
            AppResult.Failure(AiArticleError.Data(DataError.Network.UNKNOWN)),
            articleRepository(success("{}")).getAiArticle(1L),
        )
    }

    private suspend fun LinkuRepositoryImpl.save(image: TempImageFile? = null) = saveNewLink(
        image = image,
        url = URL,
        title = null,
        memo = null,
        emotionId = null,
        situationId = null,
    )

    private suspend fun LinkuRepositoryImpl.updateTitle() = updateLink(
        userLinkuId = 1L,
        image = null,
        memo = null,
        emotionId = null,
        situationId = null,
        categoryId = null,
        title = "새 제목",
    )

    private fun linkRepository(json: String, status: Int = 200) =
        LinkuRepositoryImpl(retrofitReturning(json, status).create(LinkuApi::class.java))

    private fun articleRepository(json: String, status: Int = 200) =
        AIArticleRepositoryImpl(retrofitReturning(json, status).create(AIArticleApi::class.java))

    /** 모든 요청에 HTTP [status]와 [json]을 돌려주는 [Retrofit]을 만듭니다. */
    private fun retrofitReturning(json: String, status: Int): Retrofit {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(status)
                    .message("OK")
                    .body(json.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        return Retrofit.Builder()
            .baseUrl("https://example.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(MoshiModule.provideMoshi()))
            .build()
    }

    private companion object {
        const val URL = "https://example.com/article"

        fun success(result: String) =
            """{"isSuccess":true,"code":"COMMON200","message":"OK","result":$result}"""

        fun failure(code: String) =
            """{"isSuccess":false,"code":"$code","message":"실패","result":null}"""
    }
}
