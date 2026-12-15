package com.itoseo.biliglow.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.data.CommentEmote
import com.itoseo.biliglow.data.EmotePackage

@Composable
internal fun CommentEmojiPicker(
    packages: List<EmotePackage>,
    selectedPackage: Int,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onSelectPackage: (Int) -> Unit,
    onEmojiClick: (CommentEmote) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CouiTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        when {
            loading -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp),
                contentAlignment = Alignment.Center,
            ) {
                CouiText(
                    text = "正在加载表情…",
                    kind = CouiTextKind.GroupFooter,
                    color = colors.onSurfaceVariant,
                )
            }

            error != null -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CouiText(
                        text = error,
                        kind = CouiTextKind.GroupFooter,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier
                            .clip(CouiCapsuleShape)
                            .background(colors.container)
                            .clickable(onClick = onRetry)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        CouiText(
                            text = "重试",
                            kind = CouiTextKind.GroupFooter,
                            color = colors.accent,
                        )
                    }
                }
            }

            packages.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp),
                contentAlignment = Alignment.Center,
            ) {
                CouiText(
                    text = "暂无可用表情",
                    kind = CouiTextKind.GroupFooter,
                    color = colors.onSurfaceVariant,
                )
            }

            else -> {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(packages, key = { _, item -> item.id }) { index, item ->
                        val selected = index == selectedPackage
                        Box(
                            modifier = Modifier
                                .clip(CouiCapsuleShape)
                                .background(if (selected) colors.accent else colors.container)
                                .clickable { onSelectPackage(index) }
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                        ) {
                            CouiText(
                                text = item.name,
                                kind = CouiTextKind.GroupFooter,
                                color = if (selected) colors.onAccent else colors.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
                val packageEmotes = packages.getOrElse(selectedPackage) { packages.first() }.emotes
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(42.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    itemsIndexed(packageEmotes, key = { index, item -> "${index}_${item.text}" }) { _, item ->
                        val isImage = item.url.startsWith("http://") || item.url.startsWith("https://")
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(CouiShape(14.dp, 2f))
                                .clickable { onEmojiClick(item) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isImage) {
                                AsyncImage(
                                    model = item.url,
                                    contentDescription = item.text,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(34.dp),
                                )
                            } else {
                                CouiText(
                                    text = item.url,
                                    kind = CouiTextKind.GroupFooter,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
