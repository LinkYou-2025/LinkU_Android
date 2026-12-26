package com.linku.core.data.di.api

import com.linku.core.data.BuildConfig
import com.linku.core.data.api.AIArticleApi
import com.linku.core.data.api.AuthApi
import com.linku.core.data.api.AuthClient
import com.linku.core.data.api.CategoryApi
import com.linku.core.data.api.LinkuApi
import com.linku.core.data.api.PublicClient
import com.linku.core.data.api.TokenAuthenticator
import com.linku.core.data.api.UserApi
import com.linku.core.data.api.withNetworkTiming
import com.linku.core.domain.preference.AuthPreference
import com.squareup.moshi.Moshi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import javax.inject.Singleton
import timber.log.Timber

/**
 * 서버 통신에 사용하는 Retrofit, OkHttp 및 API 구현체를 Hilt 싱글턴으로 제공합니다.
 *
 * 인증이 필요 없는 공개 클라이언트와 액세스 토큰을 사용하는 인증 클라이언트를 분리하여
 * 각 API가 알맞은 네트워크 구성을 주입받도록 합니다.
 */
@Module
@InstallIn(SingletonComponent::class)
object ServerApiModule {

    /**
     * 디버그 빌드에서만 요청/응답 전문을 Logcat 태그 `OkHttp`로 출력하는 로깅 인터셉터.
     * release 빌드에서는 [HttpLoggingInterceptor.Level.NONE]으로 아무것도 기록하지 않음
     * (토큰/개인정보가 로그에 남지 않도록).
     */
    private fun httpLoggingInterceptor() = HttpLoggingInterceptor { message ->
        Timber.tag("OkHttp").d(message)
    }.apply {
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BODY
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    /**
     * 로그인, 회원가입 및 토큰 재발급처럼 인증 헤더가 필요하지 않은 Retrofit을 제공합니다.
     *
     * 디버그 빌드에서만 [httpLoggingInterceptor]로 요청/응답 전문을 Logcat에 남깁니다.
     *
     * @param moshi 서버 응답과 요청 본문을 변환하는 Moshi 인스턴스
     * @return [PublicClient]로 구분되는 인증 불필요 Retrofit
     */
    @Provides
    @Singleton
    @PublicClient
    fun providePublicRetrofit(
        moshi: Moshi
    ): Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.SERVER_BASE_URL)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .client(
            OkHttpClient.Builder()
                .withNetworkTiming()
                .addInterceptor(httpLoggingInterceptor())
                .build()
        )
        .build()

    /**
     * 액세스 토큰 인증이 필요한 서버 API용 Retrofit을 제공합니다.
     *
     * 요청에 인증 헤더가 없을 때 저장된 액세스 토큰을 추가하고, 인증 실패 시
     * [TokenAuthenticator]가 토큰 갱신 흐름을 처리하도록 구성합니다.
     * 디버그 빌드에서만 [httpLoggingInterceptor]로 요청/응답 전문(Authorization 헤더 포함)을 Logcat에 남깁니다.
     *
     * @param authPreference 저장된 액세스 토큰을 제공하는 인증 환경설정
     * @param tokenAuthenticator 인증 실패 시 토큰 갱신과 요청 재시도를 처리하는 인증자
     * @param moshi 서버 응답과 요청 본문을 변환하는 Moshi 인스턴스
     * @return [AuthClient]로 구분되는 인증 필요 Retrofit
     */
    @Provides
    @Singleton
    @AuthClient
    fun provideAuthRetrofit(
        authPreference: AuthPreference,
        tokenAuthenticator: TokenAuthenticator,
        moshi: Moshi
    ): Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.SERVER_BASE_URL)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .client(
            OkHttpClient.Builder()
                .withNetworkTiming()
                .authenticator(tokenAuthenticator)
                .addInterceptor { chain ->
                    // 호출자가 이미 지정한 인증 헤더는 변경하지 않고 그대로 사용합니다.
                    if (chain.request().header("Authorization") != null) {
                        return@addInterceptor chain.proceed(chain.request())
                    }

                    // OkHttp 인터셉터는 동기 계약이므로 저장소의 suspend 조회를 현재 스레드에서 연결합니다.
                    val token = runBlocking { authPreference.getAccessToken() }
                    val request = if (!token.isNullOrBlank()) {
                        chain.request().newBuilder()
                            .header("Authorization", "Bearer $token")
                            .build()
                    } else chain.request()
                    chain.proceed(request)
                }
                .addInterceptor(httpLoggingInterceptor())
                .build()
        )
        .build()

    /**
     * 인증 헤더가 필요하지 않은 인증 API 구현체를 제공합니다.
     *
     * @param retrofit [PublicClient]로 구분된 공개 Retrofit
     * @return 로그인, 회원가입 및 토큰 재발급 요청에 사용하는 [AuthApi]
     */
    @Provides
    @Singleton
    fun provideAuthApi(@PublicClient retrofit: Retrofit): AuthApi =
        retrofit.create(AuthApi::class.java)

    /**
     * 회원 정보 API 구현체를 제공합니다.
     *
     * @param retrofit [AuthClient]로 구분된 인증 Retrofit
     * @return 회원 정보 요청에 사용하는 [UserApi]
     */
    @Provides
    @Singleton
    fun provideUserApi(@AuthClient retrofit: Retrofit): UserApi =
        retrofit.create(UserApi::class.java)

    /**
     * 링크 API 구현체를 제공합니다.
     *
     * @param retrofit [AuthClient]로 구분된 인증 Retrofit
     * @return 링크 요청에 사용하는 [LinkuApi]
     */
    @Provides
    @Singleton
    fun provideLinkuApi(@AuthClient retrofit: Retrofit): LinkuApi =
        retrofit.create(LinkuApi::class.java)

    /**
     * 카테고리 API 구현체를 제공합니다.
     *
     * @param retrofit [AuthClient]로 구분된 인증 Retrofit
     * @return 카테고리 요청에 사용하는 [CategoryApi]
     */
    @Provides
    @Singleton
    fun provideCategoryApi(@AuthClient retrofit: Retrofit): CategoryApi =
        retrofit.create(CategoryApi::class.java)

    /**
     * AI 요약 API 구현체를 제공합니다.
     *
     * @param retrofit [AuthClient]로 구분된 인증 Retrofit
     * @return AI 요약 요청에 사용하는 [AIArticleApi]
     */
    @Provides
    @Singleton
    fun provideAIArticleApi(@AuthClient retrofit: Retrofit): AIArticleApi =
        retrofit.create(AIArticleApi::class.java)
}
