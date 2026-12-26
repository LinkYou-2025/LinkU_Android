package com.linku.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier
import javax.inject.Singleton

/** 화면이나 서비스가 끝나도 유지되는 앱 전역 [CoroutineScope]를 구분하는 한정자입니다. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

/** 앱 전역 코루틴 스코프를 Hilt 싱글턴으로 제공합니다. */
@Module
@InstallIn(SingletonComponent::class)
object ApplicationScopeModule {

    /**
     * 한 작업의 실패가 다른 작업을 취소하지 않는 앱 전역 스코프를 제공합니다.
     *
     * @return [ApplicationScope]로 구분되는 [CoroutineScope]
     */
    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope {
        return CoroutineScope(SupervisorJob() + Dispatchers.Main)
    }
}
