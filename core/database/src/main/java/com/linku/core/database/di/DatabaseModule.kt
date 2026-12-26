package com.linku.core.database.di

import android.content.Context
import androidx.room.Room
import com.linku.core.database.ApiCacheDao
import com.linku.core.database.CurationHistoryDao
import com.linku.core.database.LinkuDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LinkuDatabase =
        Room.databaseBuilder(context, LinkuDatabase::class.java, "linku.db")
            // 캐시 전용 DB라 스키마 변경 시 재생성해도 데이터 손실이 없다
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideCurationHistoryDao(database: LinkuDatabase): CurationHistoryDao =
        database.curationHistoryDao()

    @Provides
    fun provideApiCacheDao(database: LinkuDatabase): ApiCacheDao = database.apiCacheDao()
}
