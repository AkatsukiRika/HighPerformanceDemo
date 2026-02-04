package com.mitakeran.highperformancedemo.utils

import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import java.io.IOException

object CpuUtil {
    /**
     * 尝试获取所有 CPU 核心的当前频率
     * 返回值: 一个列表，包含每个核心的频率 (单位: MHz)。如果无法读取，则列表中对应值为 0。
     */
    fun getCpuFrequencies(): List<Int> {
        val frequencies = mutableListOf<Int>()
        // 通常 Android 设备最多 16 核，这里循环读取
        val cores = Runtime.getRuntime().availableProcessors()

        for (i in 0 until cores) {
            val path = "/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq"
            val freqKHz = readSystemFileAsInt(path)

            // 系统文件里的单位通常是 KHz，除以 1000 转换为 MHz
            if (freqKHz > 0) {
                frequencies.add(freqKHz / 1000)
            } else {
                // 如果读取失败，尝试读取 cpuinfo_cur_freq (某些设备用这个)
                val fallbackPath = "/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_cur_freq"
                val fallbackFreq = readSystemFileAsInt(fallbackPath)
                frequencies.add(fallbackFreq / 1000)
            }
        }
        return frequencies
    }

    /**
     * 辅助方法：读取包含单个整数的系统文件
     */
    private fun readSystemFileAsInt(path: String): Int {
        var reader: BufferedReader? = null
        return try {
            val file = File(path)
            if (!file.exists() || !file.canRead()) return 0

            reader = BufferedReader(FileReader(file))
            val line = reader.readLine()
            line?.trim()?.toIntOrNull() ?: 0
        } catch (e: Exception) {
            // 在 Android 8.0+ 非 Root 机器上通常会在这里捕获 FileNotFound 或 AccessDenied
            0
        } finally {
            try {
                reader?.close()
            } catch (e: IOException) {
                // Ignore
            }
        }
    }
}