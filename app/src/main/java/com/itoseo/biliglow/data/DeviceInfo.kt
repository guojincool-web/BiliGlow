package com.itoseo.biliglow.data

import android.os.Build

/**
 * 软件渲染的模拟器上，COUI 的实时模糊与浮动栏会明显拖慢首帧。
 * 默认在这些设备上开启“简化视觉效果”，用户仍可在设置中手动关闭。
 */
fun isSoftwareRenderingEmulator(): Boolean {
    val fingerprint = Build.FINGERPRINT.lowercase()
    val hardware = Build.HARDWARE.lowercase()
    val product = Build.PRODUCT.lowercase()
    val model = Build.MODEL.lowercase()
    return hardware.contains("goldfish") ||
        hardware.contains("ranchu") ||
        fingerprint.contains("generic") ||
        fingerprint.contains("emulator") ||
        product.contains("sdk_gphone") ||
        product.contains("emulator") ||
        model.contains("emulator") ||
        model.contains("sdk_gphone")
}
