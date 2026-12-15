package com.itoseo.biliglow.ui.components

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 为 true 时，顶栏/底栏退化为纯色版本，避免软件渲染设备上的实时模糊拖慢首帧。
 * 默认值由设置项“简化视觉效果”决定（模拟器默认开启）。
 */
val LocalReduceVisualEffects = staticCompositionLocalOf { false }
