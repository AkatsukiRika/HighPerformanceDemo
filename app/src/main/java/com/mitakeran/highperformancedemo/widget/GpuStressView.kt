package com.mitakeran.highperformancedemo.widget

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.os.SystemClock
import android.util.AttributeSet
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class GpuStressView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : GLSurfaceView(context, attrs) {

    private val renderer = GpuLoadRenderer()

    // --- 配置参数 ---
    // 负载等级：0.0 (无负载) 到 2000.0 (极高负载)
    // 建议滑块范围设置在 0 ~ 1000 左右
    var gpuLoadLevel: Float = 0f
        set(value) {
            field = value
            renderer.currentLoad = value
        }

    // ADPF 回调 (单位纳秒)
    var onFrameComplete: ((Long) -> Unit)? = null
    
    // GPU FPS 更新回调：当 FPS 更新时调用
    var onGpuFpsUpdate: ((Int) -> Unit)? = null

    init {
        // 使用 OpenGL ES 2.0
        setEGLContextClientVersion(2)
        setRenderer(renderer)
        // 设置为持续渲染模式 (相当于无限循环)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    // 内部 Renderer 类
    inner class GpuLoadRenderer : Renderer {

        @Volatile var currentLoad: Float = 0f

        // 用于画满全屏的顶点数据 (两个三角形组成一个矩形)
        private val squareCoords = floatArrayOf(
            -1.0f,  1.0f, 0.0f,   // top left
            -1.0f, -1.0f, 0.0f,   // bottom left
            1.0f, -1.0f, 0.0f,   // bottom right
            1.0f,  1.0f, 0.0f    // top right
        )
        private val drawOrder = shortArrayOf(0, 1, 2, 0, 2, 3) // 绘制顺序

        private lateinit var vertexBuffer: FloatBuffer
        private lateinit var drawListBuffer: java.nio.ShortBuffer
        private var mProgram: Int = 0

        // FPS 计算
        private var frameCount = 0L
        private var lastFpsTime = 0L
        @Volatile private var gpuFps: Double = 0.0

        // --- GLSL 着色器代码 ---

        // 顶点着色器：仅仅是把坐标传递过去，不做复杂计算
        private val vertexShaderCode = """
            attribute vec4 vPosition;
            void main() {
                gl_Position = vPosition;
            }
        """.trimIndent()

        // 片元着色器：核心负载区！
        // 这里的逻辑会对屏幕上 200多万个像素(1080p) 分别执行
        private val fragmentShaderCode = """
            precision mediump float;
            uniform float u_Load;     // 负载等级
            uniform float u_Time;     // 时间因子，让画面动起来
            uniform vec2 u_Resolution; // 屏幕分辨率

            void main() {
                // 归一化坐标
                vec2 uv = gl_FragCoord.xy / u_Resolution.xy;
                
                float val = 0.0;
                
                // --- 暴力计算循环 ---
                // 注意：为了兼容性，通常循环次数要是常数，我们在循环体内用 if break 来控制
                // 这里的 1000.0 是硬上限，你可以根据需要调大
                for(float i = 0.0; i < 1000.0; i++) {
                    if (i > u_Load) break; // 根据 Kotlin 传进来的 u_Load 决定何时停止
                    
                    // 执行复杂的三角函数运算
                    val += sin(uv.x * i + u_Time) * cos(uv.y * i + val);
                }
                // -------------------

                // 将计算结果转化为颜色输出
                // 这行代码保证了上面的循环不会被编译器优化掉（Dead Code Elimination）
                vec3 color = vec3(0.5 + 0.5*sin(val), 0.5 + 0.5*cos(val + 1.0), 0.5 + 0.5*sin(val + 2.0));
                gl_FragColor = vec4(color, 1.0);
            }
        """.trimIndent()

        override fun onSurfaceCreated(unused: GL10, config: EGLConfig) {
            // 初始化 Buffer
            vertexBuffer = ByteBuffer.allocateDirect(squareCoords.size * 4).run {
                order(ByteOrder.nativeOrder())
                asFloatBuffer().apply {
                    put(squareCoords)
                    position(0)
                }
            }
            drawListBuffer = ByteBuffer.allocateDirect(drawOrder.size * 2).run {
                order(ByteOrder.nativeOrder())
                asShortBuffer().apply {
                    put(drawOrder)
                    position(0)
                }
            }

            // 编译 Shader 并链接 Program
            val vertexShader = loadShader(GLES20.GL_VERTEX_SHADER, vertexShaderCode)
            val fragmentShader = loadShader(GLES20.GL_FRAGMENT_SHADER, fragmentShaderCode)

            mProgram = GLES20.glCreateProgram().also {
                GLES20.glAttachShader(it, vertexShader)
                GLES20.glAttachShader(it, fragmentShader)
                GLES20.glLinkProgram(it)
            }
        }

        override fun onSurfaceChanged(unused: GL10, width: Int, height: Int) {
            GLES20.glViewport(0, 0, width, height)

            // 将分辨率传给 Shader
            GLES20.glUseProgram(mProgram)
            val resHandle = GLES20.glGetUniformLocation(mProgram, "u_Resolution")
            GLES20.glUniform2f(resHandle, width.toFloat(), height.toFloat())
        }

        override fun onDrawFrame(unused: GL10) {
            val startTimeNs = System.nanoTime()

            // 清屏
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
            GLES20.glUseProgram(mProgram)

            // 1. 传递顶点数据
            val positionHandle = GLES20.glGetAttribLocation(mProgram, "vPosition")
            GLES20.glEnableVertexAttribArray(positionHandle)
            GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 3 * 4, vertexBuffer)

            // 2. 传递 Uniform 负载参数
            val loadHandle = GLES20.glGetUniformLocation(mProgram, "u_Load")
            GLES20.glUniform1f(loadHandle, currentLoad)

            // 3. 传递时间参数 (让画面动起来，确信 GPU 在工作)
            val timeHandle = GLES20.glGetUniformLocation(mProgram, "u_Time")
            val time = SystemClock.uptimeMillis() % 10000L / 1000.0f
            GLES20.glUniform1f(timeHandle, time)

            // 4. 绘制矩形 (触发 Shader 执行)
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, drawOrder.size, GLES20.GL_UNSIGNED_SHORT, drawListBuffer)
            GLES20.glDisableVertexAttribArray(positionHandle)

            // 5. 统计耗时
            val endTimeNs = System.nanoTime()
            val durationNs = endTimeNs - startTimeNs

            // 6. 计算 FPS
            frameCount++
            val now = System.currentTimeMillis()
            if (now - lastFpsTime >= 500) {
                gpuFps = frameCount * 1000.0 / (now - lastFpsTime)
                frameCount = 0
                lastFpsTime = now
                
                // 通知外部 GPU FPS 更新
                onGpuFpsUpdate?.invoke(gpuFps.toInt())
            }

            // 回调给主线程或 ADPF
            onFrameComplete?.invoke(durationNs)
        }

        private fun loadShader(type: Int, shaderCode: String): Int {
            return GLES20.glCreateShader(type).also { shader ->
                GLES20.glShaderSource(shader, shaderCode)
                GLES20.glCompileShader(shader)

                // 简单的错误检查 (可选)
                val compiled = IntArray(1)
                GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
                if (compiled[0] == 0) {
                    GLES20.glDeleteShader(shader)
                    throw RuntimeException("Shader compilation failed: " + GLES20.glGetShaderInfoLog(shader))
                }
            }
        }
    }
}