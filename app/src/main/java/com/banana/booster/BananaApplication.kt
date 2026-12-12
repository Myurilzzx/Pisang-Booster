package com.banana.booster

import android.app.Application
import com.banana.booster.core.CrashGuard

class BananaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashGuard.install(this)
    }
}
