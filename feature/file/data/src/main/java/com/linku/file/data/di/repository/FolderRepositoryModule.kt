package com.linku.file.data.di.repository

import com.linku.file.domain.repository.FolderRepository
import com.linku.file.data.implementation.repository.FolderRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class FolderRepositoryModule {

    @Binds
    @Singleton
    @Suppress("unused")
    abstract fun bindFolderRepository(
        impl: FolderRepositoryImpl
    ): FolderRepository
}