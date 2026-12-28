package com.linku.login.presentation

import com.linku.core.domain.analytics.AnalyticsLogger
import com.linku.core.domain.analytics.RecordingAnalyticsLogger
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.repository.AuthRepository
import com.linku.core.domain.repository.UserRepository
import com.linku.core.domain.usecase.FakeAuthPreference
import com.linku.core.domain.usecase.FakeAuthRepository
import com.linku.core.domain.usecase.FakeUserRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** 로그인 화면이 쓰는 저장소를 서버와 저장소 없이 동작하는 가짜로 제공합니다. */
@Module
@InstallIn(SingletonComponent::class)
object FakeLoginModule {
    /** 테스트가 결과를 정하고 호출을 확인할 수 있도록 화면과 같은 객체를 씀 */
    @Provides
    @Singleton
    fun provideFakeAuthRepository(): FakeAuthRepository = FakeAuthRepository()

    @Provides
    fun provideAuthRepository(repository: FakeAuthRepository): AuthRepository = repository

    @Provides
    @Singleton
    fun provideAuthPreference(): AuthPreference = FakeAuthPreference()

    @Provides
    @Singleton
    fun provideUserRepository(): UserRepository = FakeUserRepository()

    @Provides
    @Singleton
    fun provideAnalyticsLogger(): AnalyticsLogger = RecordingAnalyticsLogger()
}
