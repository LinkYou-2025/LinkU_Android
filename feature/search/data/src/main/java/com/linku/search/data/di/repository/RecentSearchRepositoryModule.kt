package com.linku.search.data.di.repository

import com.linku.search.domain.repository.RecentSearchRepository
import com.linku.search.data.implementation.repository.RecentSearchRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RecentSearchRepositoryModule {

    @Binds
    @Singleton
    abstract fun bindRecentSearchRepository(
        impl: RecentSearchRepositoryImpl
    ): RecentSearchRepository
}
