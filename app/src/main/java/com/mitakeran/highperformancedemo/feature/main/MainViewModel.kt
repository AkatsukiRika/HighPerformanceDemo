package com.mitakeran.highperformancedemo.feature.main

import androidx.lifecycle.ViewModel
import com.mitakeran.highperformancedemo.utils.CpuUtil
import com.mitakeran.highperformancedemo.utils.LogUtil
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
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
    val cpuLoadIntensity: Float = 0f
)

/**
 * MVI - Intent: 用户/系统意图
 */
sealed interface MainIntent {
    data object RefreshMetrics : MainIntent
    data class UpdateFrameInfo(val fps: Int, val frameTimeMs: Double) : MainIntent
    data class UpdateCpuLoad(val intensity: Float) : MainIntent
}

/**
 * MVI - Event: ViewModel 向 View 发送的一次性事件
 */
sealed interface MainEvent {
    data class UpdateArtificialLoadMs(val loadMs: Long) : MainEvent
}

class MainViewModel : ViewModel() {
    companion object {
        private const val TAG = "MainViewModel"
        private const val FRAME_TIME_60FPS_MS = 1000.0 / 60.0
    }

    private val _state = MutableStateFlow(MainState())
    val state: StateFlow<MainState> = _state.asStateFlow()

    // 一次性事件流：用于 ViewModel 向 View 发送事件
    private val _events = MutableSharedFlow<MainEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<MainEvent> = _events.asSharedFlow()

    fun sendIntent(intent: MainIntent) {
        when (intent) {
            is MainIntent.RefreshMetrics -> refreshMetrics()
            is MainIntent.UpdateFrameInfo -> updateFrameInfo(intent.fps, intent.frameTimeMs)
            is MainIntent.UpdateCpuLoad -> updateCpuLoad(intent.intensity)
        }
    }

    private fun updateFrameInfo(fps: Int, frameTimeMs: Double) {
        _state.update { currentState ->
            currentState.copy(fps = fps, frameTimeMs = frameTimeMs)
        }
    }

    private fun updateCpuLoad(intensity: Float) {
        _state.update { currentState ->
            currentState.copy(cpuLoadIntensity = intensity)
        }
        // 计算 artificialLoadMs：intensity 为 1.0 时，对应 60fps 下的一帧时长
        val artificialLoadMs = (intensity * FRAME_TIME_60FPS_MS).toLong()
        _events.tryEmit(MainEvent.UpdateArtificialLoadMs(artificialLoadMs))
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
