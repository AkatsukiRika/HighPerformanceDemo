package com.mitakeran.highperformancedemo.feature.main

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.scale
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
import com.mitakeran.highperformancedemo.widget.GpuStressView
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
    val stressViewRef = remember { mutableStateOf<StressView?>(null) }
    val gpuStressViewRef = remember { mutableStateOf<GpuStressView?>(null) }

    // 收集 ViewModel 发送的一次性事件
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is MainEvent.UpdateArtificialLoadMs -> {
                    stressViewRef.value?.artificialLoadMs = event.loadMs
                }

                is MainEvent.UpdateGpuLoadLevel -> {
                    gpuStressViewRef.value?.gpuLoadLevel = event.level
                }

                is MainEvent.UpdateAdpfOn -> {
                    stressViewRef.value?.setAdpfEnabled(event.isOn)
                    gpuStressViewRef.value?.setAdpfEnabled(event.isOn)
                }
            }
        }
    }

    // 清理引用
    DisposableEffect(Unit) {
        onDispose {
            stressViewRef.value = null
            gpuStressViewRef.value = null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        GpuStressView(modifier = Modifier.fillMaxSize(), viewModel) {
            gpuStressViewRef.value = it
        }

        StressView(modifier = Modifier.fillMaxSize(), viewModel) {
            stressViewRef.value = it
        }

        TopDashboard(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 24.dp),
            state = state
        )

        BottomBar(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp)
                .height(128.dp),
            state = state,
            viewModel = viewModel
        )
    }
}

@Composable
private fun StressView(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel,
    getStressViewRef: (StressView) -> Unit
) {
    AndroidView(
        factory = { context ->
            StressView(context).apply {
                getStressViewRef(this)
                onFrameInfoUpdate = { fps, frameTimeMs ->
                    viewModel.sendIntent(MainIntent.UpdateFrameInfo(fps, frameTimeMs))
                }
            }
        },
        modifier = modifier,
        update = { view ->
            // 确保回调始终是最新的
            view.onFrameInfoUpdate = { fps, frameTimeMs ->
                viewModel.sendIntent(MainIntent.UpdateFrameInfo(fps, frameTimeMs))
            }
        }
    )
}

@Composable
private fun GpuStressView(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel,
    getGpuStressViewRef: (GpuStressView) -> Unit
) {
    AndroidView(
        factory = { context ->
            GpuStressView(context).apply {
                getGpuStressViewRef(this)
                onGpuFpsUpdate = { glFps ->
                    viewModel.sendIntent(MainIntent.UpdateGLFrameInfo(glFps))
                }
            }
        },
        modifier = modifier,
        update = { view ->
            // 确保回调始终是最新的
            view.onGpuFpsUpdate = { glFps ->
                viewModel.sendIntent(MainIntent.UpdateGLFrameInfo(glFps))
            }
        }
    )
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
            titleRes = R.string.dashboard_ui_fps,
            value = state.uiFps?.toString() ?: "—"
        )

        DashboardItem(
            modifier = Modifier
                .weight(1f)
                .background(ColorDashboard2),
            titleRes = R.string.dashboard_gl_fps,
            value = state.glFps?.toString() ?: "—"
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ColorBottomBarBg),
        verticalArrangement = Arrangement.Center
    ) {
        LabeledSlider(
            labelRes = R.string.bottom_bar_cpu_load_intensity,
            value = state.cpuLoadIntensity,
            onValueChange = {
                viewModel.sendIntent(MainIntent.UpdateCpuLoad(it))
            }
        )

        LabeledSlider(
            labelRes = R.string.bottom_bar_gpu_load_level,
            value = state.gpuLoadLevel,
            onValueChange = {
                viewModel.sendIntent(MainIntent.UpdateGpuLoad(it))
            }
        )

        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = stringResource(R.string.bottom_bar_adpf), fontSize = 12.sp)

            Switch(
                checked = state.isAdpfOn,
                onCheckedChange = {
                    viewModel.sendIntent(MainIntent.UpdateAdpfOn(it))
                },
                modifier = Modifier.scale(0.7f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LabeledSlider(
    modifier: Modifier = Modifier,
    @StringRes labelRes: Int,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = modifier
            .padding(horizontal = 8.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(labelRes),
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.width(8.dp))

        Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .height(32.dp)
                .weight(1f),
            thumb = {
                SliderDefaults.Thumb(
                    interactionSource = remember { MutableInteractionSource() },
                    thumbSize = DpSize(4.dp, 24.dp)
                )
            }
        )
    }
}