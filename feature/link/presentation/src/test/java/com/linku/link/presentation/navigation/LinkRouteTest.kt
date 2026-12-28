package com.linku.link.presentation.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI
import java.net.URLDecoder

/** 링크 화면으로 이동하는 경로에 담은 값이 특수 문자와 관계없이 그대로 전달되는지 확인합니다. */
class LinkRouteTest {

    // ===== 저장 화면 =====

    @Test
    fun `저장할 URL의 특수 문자와 한글을 그대로 되돌릴 수 있다`() {
        val urls = listOf(
            "https://example.com/a?b=1&c=2#top",
            "https://example.com/100%25?q=a+b c",
            "https://example.com/제주,여행",
        )

        urls.forEach { url ->
            assertEquals(listOf("url" to url), queryOf(LinkRoute.saveLink(url)))
        }
    }

    @Test
    fun `URL 없이 저장 화면을 열면 인자를 담지 않는다`() {
        assertEquals("savelink", LinkRoute.saveLink())
    }

    // ===== 공유 링크 상세 =====

    @Test
    fun `공유 링크의 제목과 URL, 태그에 든 구분 문자를 그대로 되돌릴 수 있다`() {
        val route = LinkRoute.sharedLinkDetail(
            title = "제주 100% & 맛집, 카페",
            url = "https://example.com/a?b=1&c=2",
            imageUrl = "https://example.com/image.png?w=10&h=20",
            tags = listOf("맛집,카페", "a&b", "50%", "한글"),
            categoryId = 3L,
        )

        assertEquals(
            listOf(
                "title" to "제주 100% & 맛집, 카페",
                "url" to "https://example.com/a?b=1&c=2",
                "imageUrl" to "https://example.com/image.png?w=10&h=20",
                "tags" to "맛집,카페",
                "tags" to "a&b",
                "tags" to "50%",
                "tags" to "한글",
                "categoryId" to "3",
            ),
            queryOf(route),
        )
    }

    @Test
    fun `이미지와 태그, 카테고리가 없으면 인자를 생략한다`() {
        val route = LinkRoute.sharedLinkDetail(
            title = "제목",
            url = "https://example.com",
            imageUrl = null,
            tags = emptyList(),
            categoryId = null,
        )

        assertEquals(listOf("title", "url"), queryOf(route).map { it.first })
    }

    @Test
    fun `빈 태그도 다른 태그의 순서를 바꾸지 않고 전달한다`() {
        val route = LinkRoute.sharedLinkDetail(
            title = "제목",
            url = "https://example.com",
            imageUrl = null,
            tags = listOf("", "여행"),
            categoryId = null,
        )

        assertEquals(
            listOf("", "여행"),
            queryOf(route).filter { it.first == "tags" }.map { it.second },
        )
    }

    // ===== 인자의 기본값 =====

    @Test
    fun `생략한 인자는 화면을 여는 데 필요한 기본값을 갖는다`() {
        (saveLinkArguments() + sharedLinkDetailArguments()).forEach { argument ->
            assertTrue(argument.name, argument.argument.isDefaultValuePresent)
        }
    }

    /** 경로의 쿼리를 이름과 디코딩한 값의 목록으로 나눕니다. 같은 이름이 반복되면 순서를 유지합니다. */
    private fun queryOf(route: String): List<Pair<String, String>> =
        URI(route).rawQuery.split('&').map { pair ->
            pair.substringBefore('=') to URLDecoder.decode(pair.substringAfter('='), "UTF-8")
        }
}
