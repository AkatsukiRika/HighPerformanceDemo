package com.mitakeran.highperformancedemo.feature.main

import androidx.lifecycle.ViewModel
import com.mitakeran.highperformancedemo.utils.CpuUtil
import com.mitakeran.highperformancedemo.utils.LogUtil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

/**
 * MVI - Model: 单一不可变状态
 */
data class MainState(
    val fps: Int? = null,
    val frameTimeMs: Double? = null,
    val averageCpuFrequencyMhz: Int? = null,
    val maxCpuFrequencyMhz: Int? = null,
)

/**
 * MVI - Intent: 用户/系统意图
 */
sealed interface MainIntent {
    data object Refresh : MainIntent
}

class MainViewModel : ViewModel() {
    companion object {
        private const val TAG = "MainViewModel"
    }

    private val _state = MutableStateFlow(MainState())
    val state: StateFlow<MainState> = _state.asStateFlow()

    fun sendIntent(intent: MainIntent) {
        when (intent) {
            is MainIntent.Refresh -> refreshMetrics()
        }
    }

    private fun refreshMetrics() {
        val cpuFrequencies = CpuUtil.getCpuFrequencies()
        LogUtil.d(TAG, "cpuFrequencies: $cpuFrequencies")

        _state.update { currentState ->
            currentState.copy(
                averageCpuFrequencyMhz = cpuFrequencies.average().roundToInt(),
                maxCpuFrequencyMhz = cpuFrequencies.maxOrNull()
            )
        }
    }
}
