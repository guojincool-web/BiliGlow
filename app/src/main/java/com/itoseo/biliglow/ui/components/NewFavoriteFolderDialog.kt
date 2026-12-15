package com.itoseo.biliglow.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.shape.CouiShape
import com.itos.coui.switch.Switch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.delay

@Composable
fun NewFavoriteFolderDialog(
    visible: Boolean,
    title: String,
    privacy: Boolean,
    creating: Boolean,
    onTitleChange: (String) -> Unit,
    onPrivacyChange: (Boolean) -> Unit,
    onCreate: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (!visible) return
    val colors = CouiTheme.colorScheme
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(180)
        runCatching { focusRequester.requestFocus() }
    }
    Dialog(
        onDismissRequest = { if (!creating) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .clip(CouiShape(26.dp, 2f))
                    .background(CouiPageDefaults.themeColors().card)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                CouiText(
                    text = "新建收藏夹",
                    kind = CouiTextKind.ItemTitle,
                    color = colors.onSurface,
                    maxLines = 1,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.container, CouiShape(16.dp, 2f))
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (title.isEmpty()) {
                        BasicText(
                            text = "收藏夹标题",
                            style = TextStyle(
                                color = colors.onSurfaceVariant,
                                fontSize = 14.sp,
                            ),
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = title,
                        onValueChange = { if (it.length <= 40) onTitleChange(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.onSurface,
                            fontSize = 14.sp,
                        ),
                        cursorBrush = SolidColor(colors.accent),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        CouiText(
                            text = "仅自己可见",
                            kind = CouiTextKind.ItemSummary,
                            color = colors.onSurface,
                            maxLines = 1,
                        )
                        CouiText(
                            text = "关闭后新收藏夹对所有人可见",
                            kind = CouiTextKind.GroupFooter,
                            color = colors.onSurfaceVariant,
                            maxLines = 2,
                        )
                    }
                    Switch(
                        checked = privacy,
                        onCheckedChange = onPrivacyChange,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CouiButton(
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss,
                        enabled = !creating,
                        style = CouiButtonStyle.Secondary,
                    ) {
                        CouiText(
                            text = "取消",
                            kind = CouiTextKind.Button,
                            maxLines = 1,
                        )
                    }
                    CouiButton(
                        modifier = Modifier.weight(1f),
                        onClick = onCreate,
                        enabled = title.isNotBlank() && !creating,
                        style = CouiButtonStyle.Primary,
                    ) {
                        CouiText(
                            text = if (creating) "创建中…" else "创建",
                            kind = CouiTextKind.Button,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
