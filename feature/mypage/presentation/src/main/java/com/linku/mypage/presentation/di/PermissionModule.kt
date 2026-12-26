package com.linku.mypage.presentation.di

import android.content.Context
import com.linku.mypage.presentation.system.PermissionChecker
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** 알림 설정 화면에서 쓰는 권한 확인 도구를 Hilt 싱글턴으로 제공합니다. */
@Module
@InstallIn(SingletonComponent::class)
object PermissionModule {

    /**
     * 시스템 알림 권한 확인 도구를 제공합니다.
     *
     * @param context 권한 상태를 조회할 애플리케이션 Context
     * @return 알림 허용 여부를 확인하는 [PermissionChecker]
     */
    @Provides
    @Singleton
    fun providePermissionChecker(
        @ApplicationContext context: Context
    ): PermissionChecker {
        return PermissionChecker(context)
    }
}
