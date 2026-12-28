package com.linku.core.designsystem.icon

import com.linku.core.domain.model.link.EmotionType
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.designsystem.R
import org.junit.Assert.assertEquals
import org.junit.Test

class EmotionAndAlarmIconTest {

    @Test
    fun `감정 옵션의 표시 순서와 선택 ID에 맞춰 기본과 테두리 없는 아이콘 및 회색 원본을 제공한다`() {
        val emotions = EmotionType.entries
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L, 6L), emotions.map { it.value })
        assertEquals(
            listOf("즐거움", "평온", "설렘", "슬픔", "짜증", "분노"),
            emotions.map { it.tagName },
        )
        assertEquals(
            listOf(
                R.drawable.ic_joy, R.drawable.ic_calm, R.drawable.ic_excite,
                R.drawable.ic_sad, R.drawable.ic_irritation, R.drawable.ic_anger,
            ),
            emotions.map { it.iconResId },
        )
        assertEquals(
            listOf(
                R.drawable.ic_joy_noborder, R.drawable.ic_calm_noborder, R.drawable.ic_excite_noborder,
                R.drawable.ic_sad_noborder, R.drawable.ic_irritation_noborder, R.drawable.ic_anger_noborder,
            ),
            emotions.map { it.borderlessIconResId },
        )
        assertEquals(
            listOf(
                R.drawable.ic_joy_gray, R.drawable.ic_calm_gray, R.drawable.ic_excite_gray,
                R.drawable.ic_sad_gray, R.drawable.ic_irritation_gray, R.drawable.ic_anger_gray,
            ),
            emotions.map { it.grayIconResId },
        )
    }

    @Test
    fun `알림 네 종류에만 전용 이미지가 있다`() {
        val expected = mapOf(
            AlarmType.CURATION to R.drawable.ic_curation_alarm,
            AlarmType.FOLDER to R.drawable.ic_folder,
            AlarmType.NOTICE to R.drawable.ic_notice_home_alarm,
            AlarmType.LINK to R.drawable.ic_link,
            AlarmType.ALL to null,
        )
        assertEquals(expected, AlarmType.entries.associateWith { it.iconResId })
    }
}
