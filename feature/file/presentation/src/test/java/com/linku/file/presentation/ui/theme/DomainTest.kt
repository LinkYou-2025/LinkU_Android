package com.linku.file.presentation.ui.theme

import com.linku.core.designsystem.R
import com.linku.core.designsystem.theme.domain.FileDomainDisplay
import com.linku.core.designsystem.theme.domain.domainLogoMap
import com.linku.core.designsystem.theme.domain.fileDomainDisplayOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DomainTest {

    @Test
    fun `네이버 블로그만 파일 전용 로고를 유지하고 나머지 호스트는 같은 원본을 쓴다`() {
        val blog = "blog.naver.com"
        assertEquals(R.drawable.ic_domain_blog_naver_logo, domainLogoMap.getValue(blog))
        assertEquals(R.drawable.domain_blog_naver_logo, fileDomainDisplayOrNull(blog)?.logoResId)
        for ((host, logo) in domainLogoMap - blog) {
            assertEquals(host, FileDomainDisplay(host, logo), fileDomainDisplayOrNull(host))
        }
    }

    @Test
    fun `스킴이 있는 URL에서 소문자 호스트를 추출한다`() {
        assertEquals(
            FileDomainDisplay("www.github.com", R.drawable.ic_domain_github_logo),
            fileDomainDisplayOrNull("HTTPS://WWW.GITHUB.COM/openai/codex?tab=readme"),
        )
    }

    @Test
    fun `스킴이 없는 URL에서도 경로와 포트를 제외한다`() {
        assertEquals(
            FileDomainDisplay("blog.naver.com", R.drawable.domain_blog_naver_logo),
            fileDomainDisplayOrNull("blog.naver.com:443/example/path?query=value"),
        )
    }

    @Test
    fun `스킴 상대 URL과 앞뒤 공백을 처리한다`() {
        assertEquals(
            FileDomainDisplay("namu.wiki", null),
            fileDomainDisplayOrNull("  //namu.wiki/w/LinkU  "),
        )
    }

    @Test
    fun `비어 있거나 올바르지 않은 URL은 null을 반환한다`() {
        assertNull(fileDomainDisplayOrNull("   "))
        assertNull(fileDomainDisplayOrNull("not a domain"))
        assertNull(fileDomainDisplayOrNull("https:///path"))
    }

    @Test
    fun `파일 로고는 www를 뺀 키로도 찾고 표시용 호스트는 그대로 둔다`() {
        for (host in listOf("www.tistory.com", "tistory.com", "user.tistory.com")) {
            assertEquals(
                FileDomainDisplay(host, R.drawable.ic_domain_tistory_logo),
                fileDomainDisplayOrNull("  https://$host/post  "),
            )
        }
        assertEquals(
            FileDomainDisplay("nottistory.com", null),
            fileDomainDisplayOrNull("nottistory.com"),
        )
    }

    @Test
    fun `정확한 호스트가 우선이고 그 외에는 등록 순서대로 찾는다`() {
        assertEquals(
            FileDomainDisplay("cafe.naver.com", R.drawable.ic_domain_cafe_naver_logo),
            fileDomainDisplayOrNull("//CAFE.NAVER.COM/club"),
        )
        assertEquals(
            FileDomainDisplay("m.blog.naver.com", R.drawable.ic_domain_naver_logo),
            fileDomainDisplayOrNull("m.blog.naver.com"),
        )
    }
}
