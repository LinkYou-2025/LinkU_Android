package com.linku.login.presentation

import android.app.Application
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.test.runner.AndroidJUnitRunner
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.testing.HiltTestApplication

/** 앱 대신 Hilt의 테스트용 Application으로 테스트를 실행하는 러너입니다. */
class HiltTestRunner : AndroidJUnitRunner() {
    override fun newApplication(
        classLoader: ClassLoader?,
        className: String?,
        context: Context?,
    ): Application = super.newApplication(classLoader, HiltTestApplication::class.java.name, context)
}

/** 화면이 `hiltViewModel()`로 ViewModel을 얻을 수 있는 빈 Activity입니다. */
@AndroidEntryPoint
class HiltTestActivity : ComponentActivity()
