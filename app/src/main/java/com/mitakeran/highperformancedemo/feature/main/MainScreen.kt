package com.mitakeran.highperformancedemo.feature.main

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mitakeran.highperformancedemo.R
import com.mitakeran.highperformancedemo.ui.theme.ColorDashboard1
import com.mitakeran.highperformancedemo.ui.theme.ColorDashboard2
import com.mitakeran.highperformancedemo.ui.theme.ColorDashboard3
import com.mitakeran.highperformancedemo.ui.theme.ColorDashboard4
import com.mitakeran.highperformancedemo.ui.theme.HighPerformanceDemoTheme
import kotlinx.coroutines.delay

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            viewModel.sendIntent(MainIntent.Refresh)
        }
    }

    HighPerformanceDemoTheme {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            MainScreenInner(
                modifier = Modifier.padding(innerPadding),
                state = state
            )
        }
    }
}

@Composable
private fun MainScreenInner(
    modifier: Modifier = Modifier,
    state: MainState
) {
    Column(modifier = modifier.fillMaxSize()) {
        TopDashboard(
            modifier = Modifier.padding(horizontal = 24.dp),
            state = state
        )
    }
}

@Composable
private fun TopDashboard(
    modifier: Modifier = Modifier,
    state: MainState
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
    ) {
        DashboardItem(
            modifier = Modifier
                .weight(1f)
                .background(ColorDashboard1),
            titleRes = R.string.dashboard_fps,
            value = state.fps?.toString() ?: "—"
        )

        DashboardItem(
            modifier = Modifier
                .weight(1f)
                .background(ColorDashboard2),
            titleRes = R.string.dashboard_time_per_frame,
            value = state.frameTimeMs?.let { "%.2f".format(it) } ?: "—"
        )

        DashboardItem(
            modifier = Modifier
                .weight(1f)
                .background(ColorDashboard3),
            titleRes = R.string.dashboard_average_cpu_frequency,
            value = state.averageCpuFrequencyMhz?.toString() ?: "—"
        )

        DashboardItem(
            modifier = Modifier
                .weight(1f)
                .background(ColorDashboard4),
            titleRes = R.string.dashboard_max_cpu_frequency,
            value = state.maxCpuFrequencyMhz?.toString() ?: "—"
        )
    }
}

@Composable
private fun DashboardItem(
    modifier: Modifier = Modifier,
    @StringRes titleRes: Int,
    value: String
) {
    Column(
        modifier = modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(titleRes),
            fontSize = 9.sp
        )

        Text(
            text = value,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}
