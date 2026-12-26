package com.linku.file.data.di.api

import com.linku.core.data.api.AuthClient
import com.linku.file.data.api.InvitationApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

/** 공유 폴더 초대 API 구현체를 Hilt 싱글턴으로 제공합니다. */
@Module
@InstallIn(SingletonComponent::class)
object InvitationApiModule {

    /**
     * 공유 폴더 초대 API 구현체를 제공합니다.
     *
     * @param retrofit [AuthClient]로 구분된 인증 Retrofit
     * @return 공유 폴더 초대 요청에 사용하는 [InvitationApi]
     */
    @Provides
    @Singleton
    fun provideInvitationApi(@AuthClient retrofit: Retrofit): InvitationApi =
        retrofit.create(InvitationApi::class.java)
}
