package com.linku.core.data.di.repository

import com.linku.core.domain.repository.LinkuRepository
import com.linku.core.data.implementation.repository.LinkuRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton


@Module
@InstallIn(SingletonComponent::class)
abstract class LinkuRepositoryModule {

    @Binds
    @Singleton
    @Suppress("unused")
    abstract fun bindFolderRepository(
        impl: LinkuRepositoryImpl
    ): LinkuRepository
}
