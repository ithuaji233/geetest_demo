package com.geetest.core.demo

import android.app.Application
import com.geetest.core.GeeGuard

// 替换成您申请的 AppId
const val APP_ID = "YOUR_GEEGUARD_ANDROID_ID"

class APP : Application() {
    override fun onCreate() {
        super.onCreate()

        GeeGuard.register(this, APP_ID)
    }
}
