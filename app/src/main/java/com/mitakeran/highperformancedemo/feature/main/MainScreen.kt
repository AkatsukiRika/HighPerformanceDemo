package com.mitakeran.highperformancedemo.feature.main

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mitakeran.highperformancedemo.ui.theme.HighPerformanceDemoTheme

@Composable
fun MainScreen() {
    HighPerformanceDemoTheme {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            MainScreenInner(modifier = Modifier.padding(innerPadding))
        }
    }
}

@Composable
private fun MainScreenInner(modifier: Modifier = Modifier) {}