package com.mitakeran.highperformancedemo

import android.app.Application
import com.mitakeran.highperformancedemo.utils.appContext

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        appContext = applicationContext
    }
}