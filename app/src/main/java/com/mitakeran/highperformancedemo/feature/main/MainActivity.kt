package com.mitakeran.highperformancedemo.feature.main

import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.mitakeran.highperformancedemo.base.BaseComposeActivity

class MainActivity : BaseComposeActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun initView() {
        setContent {
            MainScreen(viewModel = viewModel)
        }
    }
}
