package com.mitakeran.highperformancedemo.feature.main

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * MVI - Model: 单一不可变状态
 */
data class MainState(
    val fps: Int? = null,
    val frameTimeMs: Double? = null,
    val cpuFrequencyMhz: Int? = null,
    val gpuFrequencyMhz: Int? = null,
)

/**
 * MVI - Intent: 用户/系统意图
 */
sealed interface MainIntent {
    data object Refresh : MainIntent
}

class MainViewModel : ViewModel() {

    private val _state = MutableStateFlow(MainState())
    val state: StateFlow<MainState> = _state.asStateFlow()

    fun sendIntent(intent: MainIntent) {
        when (intent) {
            is MainIntent.Refresh -> refreshMetrics()
        }
    }

    private fun refreshMetrics() {
        // 预留：从 Choreographer / sysfs 等更新 FPS、每帧耗时、CPU/GPU 频率
        _state.update { it }
    }
}
