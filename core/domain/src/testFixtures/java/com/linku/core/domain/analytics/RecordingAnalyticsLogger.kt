package com.linku.core.domain.analytics

/** 기록한 이벤트를 순서대로 모으는 테스트용 [AnalyticsLogger]입니다. */
class RecordingAnalyticsLogger : AnalyticsLogger {
    val events = mutableListOf<AnalyticsEvent>()

    override fun log(event: AnalyticsEvent) {
        events += event
    }
}
