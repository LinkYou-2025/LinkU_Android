package com.linku.core.designsystem.theme.domain

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.linku.core.designsystem.R
import java.net.URI

/**
 * 기본 로고의 등록 순서가 하위 도메인의 우선순위입니다. 정확히 일치하는 키가 없을 때만
 * 앞에서부터 찾으므로 하위 도메인의 길이순으로 정렬하지 않습니다.
 */
val domainLogoMap: Map<String, Int> = mapOf(
    // Naver 계열
    "www.naver.com"      to R.drawable.ic_domain_naver_logo,
    "naver.com"          to R.drawable.ic_domain_naver_logo,
    "blog.naver.com"     to R.drawable.ic_domain_blog_naver_logo,
    "cafe.naver.com"     to R.drawable.ic_domain_cafe_naver_logo,
    "kin.naver.com"      to R.drawable.ic_domain_kin_naver_logo,
    "shopping.naver.com" to R.drawable.ic_domain_shopping_naver_logo,

    // 일반
    "github.com"         to R.drawable.ic_domain_github_logo,
    "www.linkedin.com"   to R.drawable.ic_domain_linkedin_logo,
    "www.tistory.com"    to R.drawable.ic_domain_tistory_logo,
    "www.google.com"     to R.drawable.ic_domain_google_logo,
    "www.nytimes.com"    to R.drawable.ic_domain_nytimes_logo,
    "brunch.co.kr"       to R.drawable.ic_domain_brunch_logo,
    "velog.io"           to R.drawable.ic_domain_velog_logo,
    "www.daum.net"       to R.drawable.ic_domain_daum_logo,
    "www.jobkorea.co.kr" to R.drawable.ic_domain_jobkorea_logo,
    "www.wanted.co.kr"   to R.drawable.ic_domain_wanted_logo,
    "www.musinsa.com"    to R.drawable.ic_domain_musinsa_logo,
    "www.11st.co.kr"     to R.drawable.ic_domain_11st_logo,
    "www.instagram.com"  to R.drawable.ic_domain_instagram_logo,
    "www.facebook.com"   to R.drawable.ic_domain_facebook_logo,

    // 트위터/X
    "twitter.com"        to R.drawable.ic_domain_x_logo,
    "x.com"              to R.drawable.ic_domain_x_logo,
)

// 기본 로고는 스킴이 없는 입력을 경로까지 포함한 문자열 그대로 비교합니다.
private fun extractHost(urlOrHost: String): String? {
    if (!urlOrHost.contains("://")) {
        val cleaned = urlOrHost.trim().lowercase()
        return if (cleaned.contains('.')) cleaned else null
    }
    return try {
        URI(urlOrHost).host?.lowercase()
    } catch (_: Exception) {
        null
    }
}

/** 기본 로고는 등록된 www 접두사까지 비교합니다. 파싱 실패와 미등록 호스트는 표시하지 않습니다. */
@Composable
fun domainLogoPainterOrNull(urlOrHost: String): Painter? =
    domainLogoResOrNull(urlOrHost)?.let { painterResource(it) }

@DrawableRes
internal fun domainLogoResOrNull(urlOrHost: String): Int? {
    val host = extractHost(urlOrHost) ?: return null
    val key = findLogoKey(host, ignoreWww = false) ?: return null
    return domainLogoMap[key]
}

/**
 * 파일 카드와 분류 시트의 표시 정보입니다. [host]는 www를 포함한 소문자 호스트이며,
 * [logoResId]가 없어도 호스트 텍스트는 표시합니다.
 */
data class FileDomainDisplay(val host: String, @get:DrawableRes val logoResId: Int?)

/**
 * 파일 화면에서는 공백을 걷어내고 스킴과 경로를 분리합니다. 파싱할 수 없으면 화면별
 * 자리표시자를 위해 null을 반환합니다. 링크의 유효성 검사나 이동에는 사용하지 않습니다.
 */
fun fileDomainDisplayOrNull(urlOrHost: String): FileDomainDisplay? {
    val trimmed = urlOrHost.trim()
    if (trimmed.isEmpty()) return null

    val normalized = when {
        trimmed.startsWith("//") -> "https:$trimmed"
        trimmed.contains("://") -> trimmed
        else -> "https://$trimmed"
    }

    val host = runCatching { URI(normalized).host?.lowercase() }
        .getOrNull()
        ?.takeIf { it.isNotBlank() } ?: return null

    val logoResId = when (val key = findLogoKey(host, ignoreWww = true)) {
        // 기본 66×66 RGBA 로고와 구분되는 파일 화면의 434×434 RGB 원본입니다.
        "blog.naver.com" -> R.drawable.domain_blog_naver_logo
        null -> null
        else -> domainLogoMap[key]
    }
    return FileDomainDisplay(host, logoResId)
}

private fun findLogoKey(host: String, ignoreWww: Boolean): String? {
    if (host in domainLogoMap) return host

    return domainLogoMap.keys.firstOrNull { key ->
        // 파일 화면에서만 www.tistory.com 같은 키로 개인 블로그까지 찾습니다.
        val base = if (ignoreWww) key.removePrefix("www.") else key
        host == base || host.endsWith(".$base")
    }
}