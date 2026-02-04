package com.mitakeran.highperformancedemo.feature.main

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mitakeran.highperformancedemo.R
import com.mitakeran.highperformancedemo.ui.theme.ColorBottomBarBg
import com.mitakeran.highperformancedemo.ui.theme.ColorDashboard1
import com.mitakeran.highperformancedemo.ui.theme.ColorDashboard2
import com.mitakeran.highperformancedemo.ui.theme.ColorDashboard3
import com.mitakeran.highperformancedemo.ui.theme.ColorDashboard4
import com.mitakeran.highperformancedemo.ui.theme.HighPerformanceDemoTheme
import com.mitakeran.highperformancedemo.widget.StressView
import kotlinx.coroutines.delay

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            viewModel.sendIntent(MainIntent.RefreshMetrics)
        }
    }

    HighPerformanceDemoTheme {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            MainScreenInner(
                modifier = Modifier.padding(innerPadding),
                state = state,
                viewModel = viewModel
            )
        }
    }
}

@Composable
private fun MainScreenInner(
    modifier: Modifier = Modifier,
    state: MainState,
    viewModel: MainViewModel
) {
    Column(modifier = modifier.fillMaxSize()) {
        TopDashboard(
            modifier = Modifier.padding(horizontal = 24.dp),
            state = state
        )

        val stressViewRef = remember { mutableStateOf<StressView?>(null) }
        
        // 收集 ViewModel 发送的一次性事件
        LaunchedEffect(viewModel) {
            viewModel.events.collect { event ->
                when (event) {
                    is MainEvent.UpdateArtificialLoadMs -> {
                        stressViewRef.value?.artificialLoadMs = event.loadMs
                    }
                }
            }
        }
        
        // 清理引用
        DisposableEffect(Unit) {
            onDispose {
                stressViewRef.value = null
            }
        }
        
        AndroidView(
            factory = { context ->
                StressView(context).apply {
                    stressViewRef.value = this
                    onFrameInfoUpdate = { fps, frameTimeMs ->
                        viewModel.sendIntent(MainIntent.UpdateFrameInfo(fps, frameTimeMs))
                    }
                }
            },
            modifier = Modifier.weight(1f),
            update = { view ->
                // 确保回调始终是最新的
                view.onFrameInfoUpdate = { fps, frameTimeMs ->
                    viewModel.sendIntent(MainIntent.UpdateFrameInfo(fps, frameTimeMs))
                }
            }
        )

        BottomBar(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .height(128.dp),
            state = state,
            viewModel = viewModel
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BottomBar(
    modifier: Modifier = Modifier,
    state: MainState,
    viewModel: MainViewModel
) {
    Column(modifier = modifier
        .fillMaxWidth()
        .background(ColorBottomBarBg)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.bottom_bar_cpu_load_intensity),
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.width(8.dp))

            Slider(
                value = state.cpuLoadIntensity,
                onValueChange = {
                    viewModel.sendIntent(MainIntent.UpdateCpuLoad(it))
                },
                modifier = Modifier.weight(1f),
                thumb = {
                    SliderDefaults.Thumb(
                        interactionSource = remember { MutableInteractionSource() },
                        thumbSize = DpSize(4.dp, 24.dp)
                    )
                }
            )
        }
    }
}