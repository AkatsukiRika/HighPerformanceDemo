package com.mitakeran.highperformancedemo.feature.main

import androidx.activity.compose.setContent
import com.mitakeran.highperformancedemo.base.BaseComposeActivity

class MainActivity : BaseComposeActivity() {
    override fun initView() {
        setContent {
            MainScreen()
        }
    }
}