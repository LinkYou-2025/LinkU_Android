package com.linku.link.presentation.navigation

import android.os.Bundle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.linku.core.navigation.encodeRouteArgument

/**
 * 링크 모듈이 소유하는 내비게이션 라우트와 경로 인자 정의입니다.
 *
 * 만든 경로에는 사용자의 URL, 제목, 태그가 들어 있으므로 로그로 남기지 않습니다.
 */
object LinkRoute {
    internal const val ARG_URL = "url"

    /** 새 링크 정보를 입력하는 화면의 경로 패턴입니다. 이동에는 [saveLink]를 사용합니다. */
    const val SAVE_LINK_PATTERN = "savelink?$ARG_URL={$ARG_URL}"

    internal const val ARG_TITLE = "title"
    internal const val ARG_IMAGE_URL = "imageUrl"
    internal const val ARG_TAGS = "tags"
    internal const val ARG_CATEGORY_ID = "categoryId"

    /**
     * 공유폴더 링크의 읽기 전용 상세 화면의 경로 패턴입니다. 이동에는 [sharedLinkDetail]을 사용합니다.
     *
     * 공유폴더 링크는 소유자 상세 API를 호출할 수 없어(다른 사용자 소유라 404), 목록 조회 시점의
     * 값을 경로 인자로 받습니다.
     */
    const val SHARED_LINK_DETAIL_PATTERN = "sharedlinkdetail" +
        "?$ARG_TITLE={$ARG_TITLE}" +
        "&$ARG_URL={$ARG_URL}" +
        "&$ARG_IMAGE_URL={$ARG_IMAGE_URL}" +
        "&$ARG_TAGS={$ARG_TAGS}" +
        "&$ARG_CATEGORY_ID={$ARG_CATEGORY_ID}"

    const val ARG_USER_LINKU_ID = "userLinkuId"

    /** 링크 상세 화면의 경로 패턴입니다. 이동에는 [linkDetail]을 사용합니다. */
    const val LINK_DETAIL_PATTERN = "savelinkresult/{$ARG_USER_LINKU_ID}"

    /**
     * 링크 저장 화면으로 이동하는 경로를 만듭니다.
     *
     * @param url 저장 화면에 채울 URL. 빈 저장 화면을 열면 `null`
     * @return `navigate`에 전달할 경로
     */
    fun saveLink(url: String? = null): String =
        if (url == null) "savelink" else "savelink?$ARG_URL=${encodeRouteArgument(url)}"

    /**
     * 공유폴더 링크의 상세 화면으로 이동하는 경로를 만듭니다. 없는 값은 인자를 생략합니다.
     *
     * @param title 링크 제목
     * @param url 원본 링크 URL
     * @param imageUrl 대표 이미지 URL. 이미지가 없으면 `null`
     * @param tags 링크의 태그 목록. 태그가 없으면 빈 리스트
     * @param categoryId 카테고리 ID. 카테고리가 없으면 `null`
     * @return `navigate`에 전달할 경로
     */
    fun sharedLinkDetail(
        title: String,
        url: String,
        imageUrl: String?,
        tags: List<String>,
        categoryId: Long?,
    ): String = buildString {
        append("sharedlinkdetail?$ARG_TITLE=${encodeRouteArgument(title)}")
        append("&$ARG_URL=${encodeRouteArgument(url)}")
        if (imageUrl != null) append("&$ARG_IMAGE_URL=${encodeRouteArgument(imageUrl)}")

        // 태그에 든 쉼표를 구분자로 읽지 않도록 하나로 잇지 않고 인자를 반복
        tags.forEach { tag -> append("&$ARG_TAGS=${encodeRouteArgument(tag)}") }
        if (categoryId != null) append("&$ARG_CATEGORY_ID=$categoryId")
    }

    /**
     * 링크 상세 화면으로 이동하는 경로를 만듭니다.
     *
     * @param userLinkuId 이동할 사용자 링크 ID
     * @return `navigate`에 전달할 경로
     */
    fun linkDetail(userLinkuId: Long): String = "savelinkresult/$userLinkuId"
}

/** 링크 저장 화면의 인자 정의입니다. URL 없이 열면 빈 문자열을 받습니다. */
fun saveLinkArguments() = listOf(
    navArgument(LinkRoute.ARG_URL) {
        type = NavType.StringType
        defaultValue = ""
    },
)

/** 공유폴더 링크 상세 화면의 인자 정의입니다. 생략한 값은 기본값으로 받습니다. */
fun sharedLinkDetailArguments() = listOf(
    navArgument(LinkRoute.ARG_TITLE) {
        type = NavType.StringType
        defaultValue = ""
    },
    navArgument(LinkRoute.ARG_URL) {
        type = NavType.StringType
        defaultValue = ""
    },
    navArgument(LinkRoute.ARG_IMAGE_URL) {
        type = NavType.StringType
        nullable = true
        defaultValue = null
    },
    navArgument(LinkRoute.ARG_TAGS) {
        type = NavType.StringListType
        defaultValue = emptyList<String>()
    },
    navArgument(LinkRoute.ARG_CATEGORY_ID) {
        type = NavType.LongType
        defaultValue = NO_CATEGORY_ID
    },
)

/** 카테고리가 없는 링크의 인자 값. 카테고리 ID는 1부터 시작함 */
private const val NO_CATEGORY_ID = 0L

/** 저장 화면이 이동 인자로 받은 URL입니다. 받은 URL이 없으면 빈 문자열입니다. */
internal val NavBackStackEntry.saveLinkUrl: String
    get() = arguments?.getString(LinkRoute.ARG_URL).orEmpty()

/**
 * 공유폴더 링크 상세 화면이 이동 인자로 받은 링크 정보입니다.
 *
 * @property title 링크 제목
 * @property url 원본 링크 URL
 * @property imageUrl 대표 이미지 URL. 이미지가 없으면 `null`
 * @property tags 링크의 태그 목록. 태그가 없으면 빈 리스트
 * @property categoryId 카테고리 ID. 카테고리가 없으면 `null`
 */
internal data class SharedLinkDetailArgs(
    val title: String,
    val url: String,
    val imageUrl: String?,
    val tags: List<String>,
    val categoryId: Long?,
)

/** 이동 인자를 [SharedLinkDetailArgs]로 읽습니다. */
internal fun NavBackStackEntry.sharedLinkDetailArgs(): SharedLinkDetailArgs {
    val args = arguments ?: Bundle.EMPTY
    return SharedLinkDetailArgs(
        title = args.getString(LinkRoute.ARG_TITLE).orEmpty(),
        url = args.getString(LinkRoute.ARG_URL).orEmpty(),
        imageUrl = args.getString(LinkRoute.ARG_IMAGE_URL),
        tags = NavType.StringListType[args, LinkRoute.ARG_TAGS].orEmpty(),
        categoryId = args.getLong(LinkRoute.ARG_CATEGORY_ID).takeIf { it != NO_CATEGORY_ID },
    )
}
