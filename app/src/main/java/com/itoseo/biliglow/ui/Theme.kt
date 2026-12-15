package com.itoseo.biliglow.ui

import androidx.compose.ui.graphics.Color
import com.itos.coui.theme.CouiColorScheme
import com.itos.coui.theme.CouiPresets

/** 在 COUI 原生预设上换成哔哩哔哩的玫红色强调色，保持组件材质算法不变。 */
object BiliColors {
    val Light: CouiColorScheme = CouiPresets.Light.copy(
        accent = Color(0xFFD93A6C),
        onAccent = Color.White,
        accentOnSurface = Color(0xFFC42C5E),
        background = Color(0xFFF7F4F5),
        card = Color.White,
        menuSurface = Color.White,
    )
    val Dark: CouiColorScheme = CouiPresets.Dark.copy(
        accent = Color(0xFFFF7FA6),
        onAccent = Color(0xFF2A0A16),
        accentOnSurface = Color(0xFFFFA3C0),
        background = Color.Black,
        card = Color(0x1AFFFFFF),
    )
}
