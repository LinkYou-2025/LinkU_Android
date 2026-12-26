package com.linku.core.data.di.repository

import com.linku.core.domain.repository.UserRepository
import com.linku.core.data.implementation.repository.UserRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/* UserRepository 달라고 하면 UserRepositoryImpl 주는 모둘*/
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    @Suppress("unused")
    abstract fun bindUserRepository(
        impl: UserRepositoryImpl
    ): UserRepository

}

