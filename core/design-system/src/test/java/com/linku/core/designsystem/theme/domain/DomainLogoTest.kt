package com.linku.core.designsystem.theme.domain

import com.linku.core.designsystem.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DomainLogoTest {
    @Test
    fun `기본 로고는 스킴이 있을 때만 경로와 포트를 제외한다`() {
        val github = R.drawable.ic_domain_github_logo
        assertEquals(github, domainLogoResOrNull("HTTPS://GITHUB.COM:443/user"))
        assertEquals(github, domainLogoResOrNull("  GitHub.com  "))
        assertNull(domainLogoResOrNull("github.com/user"))
        assertNull(domainLogoResOrNull("//github.com"))
        assertNull(domainLogoResOrNull(" https://github.com "))
        assertNull(domainLogoResOrNull("not a domain"))
        assertNull(domainLogoResOrNull("https://unknown.example"))
    }

    @Test
    fun `기본 로고는 www가 붙은 키 전체와 그 하위 도메인만 매칭한다`() {
        val tistory = R.drawable.ic_domain_tistory_logo
        assertEquals(tistory, domainLogoResOrNull("www.tistory.com"))
        assertEquals(tistory, domainLogoResOrNull("test.www.tistory.com"))
        assertNull(domainLogoResOrNull("test.tistory.com"))
        assertNull(domainLogoResOrNull("tistory.com"))
        assertNull(domainLogoResOrNull("notgithub.com"))
    }

    @Test
    fun `블로그는 정확한 키를 먼저 쓰고 하위 도메인은 먼저 등록된 네이버가 우선이다`() {
        assertEquals(R.drawable.ic_domain_blog_naver_logo, domainLogoResOrNull("blog.naver.com"))
        assertEquals(R.drawable.ic_domain_naver_logo, domainLogoResOrNull("m.blog.naver.com"))
    }
}
