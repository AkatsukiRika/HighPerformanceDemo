package com.mitakeran.highperformancedemo.widget

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.os.PerformanceHintManager
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import com.mitakeran.highperformancedemo.R
import com.mitakeran.highperformancedemo.utils.LogUtil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class StressView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    companion object {
        private const val TAG = "StressView"
    }

    // --- 配置参数 ---
    // 目标模拟负载 (毫秒)，由外部滑块控制
    var artificialLoadMs: Long = 0
        set(value) {
            field = value
            // 改变颜色提示负载变化 (绿色=低负载, 红色=高负载)
            loadIndicatorPaint.color = if (value > 12) Color.RED else Color.GREEN
        }

    // --- 内部变量 ---
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 60f
        style = Paint.Style.FILL
    }
    private val loadIndicatorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.GREEN
        style = Paint.Style.FILL
    }

    private var angle = 0f // 旋转角度，用于生成动画

    // FPS 计算相关
    private var frameCount = 0
    private var lastFpsTime = 0L
    private var currentFps = 0.0
    private var lastFrameDurationMs = 0L

    // ADPF 回调
    private var adpfSession: PerformanceHintManager.Session? = null
    private val targetDurationNs = 8_330_000L   // 目标 120Hz 帧时间 (8.33ms)

    // 帧信息更新回调：当 FPS 或 FrameTime 更新时调用
    var onFrameInfoUpdate: ((Int, Double) -> Unit)? = null

    // 防止编译器优化的 Volatile 变量
    @Volatile private var cpuSink: Double = 0.0

    init {
        // 开启点击事件，点击切换背景色测试
        isClickable = true
    }

    /**
     * 外部开关：开启或关闭 CPU ADPF
     */
    @SuppressLint("WrongConstant")
    fun setAdpfEnabled(enabled: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return

        if (enabled) {
            // 1. 如果已存在，先不处理(或重建)
            if (adpfSession != null) return

            val manager = context.getSystemService(Context.PERFORMANCE_HINT_SERVICE) as? PerformanceHintManager
            // 2. 关键：传入当前线程 ID (这里是主线程)
            val tids = intArrayOf(android.os.Process.myTid())

            // 3. 创建 Session
            adpfSession = manager?.createHintSession(tids, targetDurationNs)

            if (adpfSession != null) {
                LogUtil.i(TAG, "createHintSession success")
            } else {
                LogUtil.e(TAG, "createHintSession failed")
            }
        } else {
            // 4. 关闭 Session
            adpfSession?.close()
            adpfSession = null
            LogUtil.i(TAG, "closeHintSession success")
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // 1. 记录帧开始时间 (纳秒)
        val startTimeNs = System.nanoTime()

        // --- A. 执行模拟 CPU 负载 (关键点) ---
        // 这段代码会阻塞 UI 线程，模拟繁重的业务逻辑
        if (artificialLoadMs > 0) {
            spinCpu(artificialLoadMs * 1_000_000) // 转换为纳秒
        }

        // --- B. 绘制视觉内容 (让眼睛能看出卡顿) ---
        val width = width.toFloat()
        val height = height.toFloat()
        val cx = width / 2
        val cy = height / 2
        val radius = width / 4

        // 绘制一个绕中心旋转的小球
        // 如果卡顿，这个小球的运动会变得不连贯
        angle = (angle + 5) % 360
        val rad = Math.toRadians(angle.toDouble())
        val ballX = cx + (radius * cos(rad)).toFloat()
        val ballY = cy + (radius * sin(rad)).toFloat()

        canvas.drawCircle(cx, cy, 20f, paint) // 中心点
        canvas.drawCircle(ballX, ballY, 50f, loadIndicatorPaint) // 旋转球

        // --- C. 绘制仪表盘数据 ---
        updateFps()
        val infoText = "Load: ${artificialLoadMs}ms"

        var textY = resources.getDimension(R.dimen.stress_view_label_margin_top)
        infoText.lines().forEach {
            canvas.drawText(it, 50f, textY, textPaint)
            textY += 70f
        }

        // 2. 记录帧结束时间并计算耗时
        val endTimeNs = System.nanoTime()
        val durationNs = endTimeNs - startTimeNs
        lastFrameDurationMs = durationNs / 1_000_000

        // 3. ADPF 埋点：将实际耗时回调给 Activity/Manager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            adpfSession?.reportActualWorkDuration(durationNs)
            if (adpfSession != null) {
                LogUtil.d(TAG, "reportActualWorkDuration: ${durationNs / 1_000_000f}ms")
            }
        }

        // 4. 请求下一帧 (实现无限循环动画)
        invalidate()
    }

    /**
     * 烧 CPU 的核心方法
     * @param targetDurationNs 目标阻塞时长 (纳秒)
     */
    private fun spinCpu(targetDurationNs: Long) {
        val start = System.nanoTime()
        var tempResult = 1.0

        // 忙等待 (Busy Loop)
        while (System.nanoTime() - start < targetDurationNs) {
            // 做一些无意义的数学运算
            tempResult = sin(tempResult) + sqrt(tempResult)
            // 偶尔写入 volatile 防止被完全优化
            if (tempResult > 1000) cpuSink = tempResult
        }
        cpuSink = tempResult
    }

    private fun updateFps() {
        frameCount++
        val now = SystemClock.elapsedRealtime()
        if (now - lastFpsTime >= 500) { // 每500ms更新一次 FPS 显示
            currentFps = frameCount * 1000.0 / (now - lastFpsTime)
            frameCount = 0
            lastFpsTime = now
            
            // 通知外部 FPS 和 FrameTime 更新
            onFrameInfoUpdate?.invoke(
                currentFps.toInt(),
                lastFrameDurationMs.toDouble()
            )
        }
    }
}