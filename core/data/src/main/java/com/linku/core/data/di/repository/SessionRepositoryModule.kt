package com.linku.core.data.di.repository

import com.linku.core.data.implementation.repository.SessionRepositoryImpl
import com.linku.core.domain.repository.SessionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** [SessionRepository]의 구현을 Hilt에 연결합니다. */
@Module
@InstallIn(SingletonComponent::class)
abstract class SessionRepositoryModule {

    // 종료 이유와 잠금을 앱 전체가 함께 써야 하므로 싱글턴
    @Binds
    @Singleton
    abstract fun bindSessionRepository(
        impl: SessionRepositoryImpl,
    ): SessionRepository
}
