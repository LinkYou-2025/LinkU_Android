package com.linku.core.navigation

import java.net.URLEncoder

/**
 * 이동 경로에 넣을 인자 값을 인코딩합니다.
 *
 * `&`, `%`, 쉼표, 한글이 들어 있어도 경로가 깨지지 않게 합니다. URL이나 초대 토큰이 들어올 수 있으므로
 * 결과를 로그에 남기지 않습니다.
 *
 * @param value 인코딩하지 않은 원래 값
 * @return 경로에 바로 넣을 수 있는 값
 */
fun encodeRouteArgument(value: String): String =
    // URLEncoder는 공백을 +로 바꾸지만 경로를 해석하는 쪽은 +를 글자 그대로 읽음
    URLEncoder.encode(value, "UTF-8").replace("+", "%20")
