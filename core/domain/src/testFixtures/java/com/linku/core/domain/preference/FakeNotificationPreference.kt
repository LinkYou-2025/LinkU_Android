package com.linku.core.domain.preference

import kotlinx.coroutines.flow.MutableStateFlow

/** 값을 메모리에 보관하는 테스트용 [NotificationPreference]입니다. */
class FakeNotificationPreference : NotificationPreference {
    override val masterNotificationEnabled = MutableStateFlow(true)
    var fcmTokenRegistered = false
    var systemPermissionRequested = false
    var pushPermissionRequested = false

    override suspend fun isMasterNotificationEnabled(): Boolean = masterNotificationEnabled.value
    override suspend fun setMasterNotificationEnabled(enabled: Boolean) {
        masterNotificationEnabled.value = enabled
    }

    override suspend fun isFcmTokenRegistered(): Boolean = fcmTokenRegistered
    override suspend fun setFcmTokenRegistered(registered: Boolean) {
        fcmTokenRegistered = registered
    }

    override suspend fun isSystemPermissionRequested(): Boolean = systemPermissionRequested
    override suspend fun setSystemPermissionRequested(requested: Boolean) {
        systemPermissionRequested = requested
    }

    override suspend fun isPushPermissionRequested(): Boolean = pushPermissionRequested
    override suspend fun setPushPermissionRequested(requested: Boolean) {
        pushPermissionRequested = requested
    }
}
