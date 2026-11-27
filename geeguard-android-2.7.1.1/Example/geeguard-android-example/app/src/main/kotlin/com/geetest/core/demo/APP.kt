package com.geetest.core.demo

import android.app.Application
import com.geetest.core.GeeGuard

const val APP_ID = "oso79yoc2iiei5lzgoimfr3xn154jtee"

class APP : Application() {
    override fun onCreate() {
        super.onCreate()

        GeeGuard.register(this, APP_ID)
    }
}
