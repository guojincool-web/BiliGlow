package com.itoseo.biliglow.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.icon.Icon
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiTextStyle
import com.itos.coui.topappbar.TopAppBar
import com.itos.coui.topappbar.TopAppBarButton

@Composable
fun BrandMark(size: Dp = 26.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .background(
                brush = Brush.linearGradient(
                    listOf(Color(0xFFFF9DBB), Color(0xFFE1467A), Color(0xFFC4265A)),
                ),
                shape = RoundedCornerShape(size * 0.32f),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            modifier = Modifier.size(size * 0.56f),
            imageVector = AppIcons.Play,
            contentDescription = null,
            tint = Color.White,
        )
    }
}

@Composable
fun AppTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val reduceEffects = LocalReduceVisualEffects.current
    val titleContent: @Composable () -> Unit = {
        BasicText(
            text = title,
            style = LocalCouiTextStyle.current.copy(color = CouiTheme.colorScheme.onSurface),
            maxLines = 1,
        )
    }
    val navigationContent: @Composable () -> Unit = {
        if (onBack != null) {
            TopBarIconButton(
                icon = AppIcons.Back,
                contentDescription = "返回",
                onClick = onBack,
            )
        }
    }
    if (reduceEffects) {
        SolidTopBar(title = titleContent, navigationIcon = navigationContent, actions = actions)
    } else {
        TopAppBar(
            useCouiBlur = true,
            title = titleContent,
            navigationIcon = navigationContent,
            actions = actions,
        )
    }
}

@Composable
fun TopBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    if (!LocalReduceVisualEffects.current && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        TopAppBarButton(onClick = onClick, enabled = enabled) {
            Icon(imageVector = icon, contentDescription = contentDescription)
        }
    } else {
        IconBubble(
            icon = icon,
            contentDescription = contentDescription,
            onClick = onClick,
            size = 40.dp,
            iconSize = 22.dp,
            background = Color.Transparent,
            enabled = enabled,
        )
    }
}

@Composable
fun BrandTopBar(
    title: String = "哔哩流光",
    actions: @Composable RowScope.() -> Unit = {},
) {
    val reduceEffects = LocalReduceVisualEffects.current
    val titleContent: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BrandMark()
            BasicText(
                text = title,
                style = LocalCouiTextStyle.current.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = CouiTheme.colorScheme.onSurface,
                ),
                maxLines = 1,
            )
            BasicText(
                text = "COUI",
                style = LocalCouiTextStyle.current.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp),
                    color = CouiTheme.colorScheme.accent,
                ),
                maxLines = 1,
            )
        }
    }
    if (reduceEffects) {
        SolidTopBar(title = titleContent, actions = actions)
    } else {
        TopAppBar(
            useCouiBlur = true,
            title = titleContent,
            actions = actions,
        )
    }
}

@Composable
private fun SolidTopBar(
    title: @Composable () -> Unit,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(CouiTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            navigationIcon()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                title()
            }
            actions()
        }
    }
}
