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
    val uiFps: Int? = null,
    val glFps: Int? = null,
    val frameTimeMs: Double? = null,
    val averageCpuFrequencyMhz: Int? = null,
    val maxCpuFrequencyMhz: Int? = null,
    val cpuLoadIntensity: Float = 0f,
    val gpuLoadLevel: Float = 0f,
    val isAdpfOn: Boolean = false
)

/**
 * MVI - Intent: 用户/系统意图
 */
sealed interface MainIntent {
    data object RefreshMetrics : MainIntent
    data class UpdateFrameInfo(val fps: Int, val frameTimeMs: Double) : MainIntent
    data class UpdateGLFrameInfo(val glFps: Int) : MainIntent
    data class UpdateCpuLoad(val intensity: Float) : MainIntent
    data class UpdateGpuLoad(val level: Float) : MainIntent
    data class UpdateAdpfOn(val isOn: Boolean) : MainIntent
}

/**
 * MVI - Event: ViewModel 向 View 发送的一次性事件
 */
sealed interface MainEvent {
    data class UpdateArtificialLoadMs(val loadMs: Long) : MainEvent
    data class UpdateGpuLoadLevel(val level: Float) : MainEvent
    data class UpdateAdpfOn(val isOn: Boolean) : MainEvent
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
            is MainIntent.UpdateGLFrameInfo -> updateGLFrameInfo(intent.glFps)
            is MainIntent.UpdateCpuLoad -> updateCpuLoad(intent.intensity)
            is MainIntent.UpdateGpuLoad -> updateGpuLoad(intent.level)
            is MainIntent.UpdateAdpfOn -> updateAdpfOn(intent.isOn)
        }
    }

    private fun updateFrameInfo(fps: Int, frameTimeMs: Double) {
        LogUtil.i(TAG, "fps=$fps, frameTimeMs=$frameTimeMs")

        _state.update { currentState ->
            currentState.copy(uiFps = fps, frameTimeMs = frameTimeMs)
        }
    }

    private fun updateGLFrameInfo(glFps: Int) {
        LogUtil.i(TAG, "glFps=$glFps")

        _state.update { currentState ->
            currentState.copy(glFps = glFps)
        }
    }

    private fun updateCpuLoad(intensity: Float) {
        _state.update { currentState ->
            currentState.copy(cpuLoadIntensity = intensity)
        }
        // 计算 artificialLoadMs：intensity 为 1.0 时，对应 60fps 下的 2 帧时长
        val artificialLoadMs = (intensity * FRAME_TIME_60FPS_MS * 2).toLong()
        _events.tryEmit(MainEvent.UpdateArtificialLoadMs(artificialLoadMs))
    }

    private fun updateGpuLoad(level: Float) {
        _state.update { currentState ->
            currentState.copy(gpuLoadLevel = level)
        }
        // 计算 gpuLoadLevel：level 为 1.0 时，对应 gpuLoadLevel 为 2000
        val gpuLoadLevel = (level * 2000).roundToInt()
        _events.tryEmit(MainEvent.UpdateGpuLoadLevel(gpuLoadLevel.toFloat()))
    }

    private fun updateAdpfOn(isOn: Boolean) {
        _state.update { currentState ->
            currentState.copy(isAdpfOn = isOn)
        }
        _events.tryEmit(MainEvent.UpdateAdpfOn(isOn))
    }

    private fun refreshMetrics() {
        val cpuFrequencies = CpuUtil.getCpuFrequencies()
        val averageCpuFrequency = cpuFrequencies.average().roundToInt()
        val maxCpuFrequency = cpuFrequencies.maxOrNull()
        LogUtil.i(TAG, "averageCpuFrequency=$averageCpuFrequency, maxCpuFrequency=$maxCpuFrequency")

        _state.update { currentState ->
            currentState.copy(
                averageCpuFrequencyMhz = averageCpuFrequency,
                maxCpuFrequencyMhz = maxCpuFrequency
            )
        }
    }
}
