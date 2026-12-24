package com.linku.file

import android.util.TypedValue
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.linku.design.R as DesignR
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** 파일 독립 앱의 실제 리소스 테이블에서 공통 UI의 요청이 기존 그림으로 연결되는지 검사합니다. */
@RunWith(AndroidJUnit4::class)
class FileDrawableTest {

    @Test
    fun fileHostResolvesMenuLinkAndLogoToOriginalDrawables() {
        val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources

        // 별칭과 대상의 ID는 다를 수 있으므로 참조를 모두 해석한 파일을 비교합니다.
        fun resolvedFile(id: Int): String {
            val value = TypedValue()
            resources.getValue(id, value, true)
            return requireNotNull(value.string).toString()
        }

        assertEquals(
            resolvedFile(DesignR.drawable.ic_more_design_mypage_common_menu),
            resolvedFile(DesignR.drawable.ic_more_app_home_link_common_menu),
        )
        assertEquals(
            resolvedFile(DesignR.drawable.ic_link_go_design_save_link_result),
            resolvedFile(DesignR.drawable.ic_link_go_app_home_link_open_link),
        )
        assertEquals(
            resolvedFile(DesignR.drawable.ic_logo_color_design_shared_folder),
            resolvedFile(DesignR.drawable.ic_logo_color_login_email),
        )
    }
}
