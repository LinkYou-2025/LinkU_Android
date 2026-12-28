package com.linku.curation.data.di.repository

import com.linku.curation.domain.repository.CurationRepository
import com.linku.curation.data.api.CurationApi
import com.linku.curation.data.implementation.repository.CurationRepositoryImpl
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.database.CurationHistoryDao
import com.linku.core.database.ApiCacheDao
import com.squareup.moshi.Moshi
import java.time.Clock
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton


@Module
@InstallIn(SingletonComponent::class)
object CurationRepositoryModule {

@Provides
@Singleton
fun provideCurationRepository(
    curationApi: CurationApi,
    historyDao: CurationHistoryDao,
    authPreference: AuthPreference,
    clock: Clock,
    apiCacheDao: ApiCacheDao,
    moshi: Moshi,
): CurationRepository {
    return CurationRepositoryImpl(
        curationApi = curationApi,
        historyDao = historyDao,
        authPreference = authPreference,
        clock = clock,
        apiCacheDao = apiCacheDao,
        moshi = moshi,
    )
}

    /** 올해 판단을 테스트에서 고정할 수 있도록 시계를 주입합니다. */
    @Provides
    @Singleton
    fun provideClock(): Clock = Clock.systemDefaultZone()
}
