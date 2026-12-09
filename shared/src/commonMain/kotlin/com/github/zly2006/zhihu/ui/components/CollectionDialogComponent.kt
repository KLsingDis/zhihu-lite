/*
 * Zhihu++ - Free & Ad-Free Zhihu client for all platforms.
 * Copyright (C) 2024-2026, zly2006 <i@zly2006.me>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation (version 3 only).
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.github.zly2006.zhihu.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.data.Collection
import com.github.zly2006.zhihu.theme.AppTheme
import com.github.zly2006.zhihu.theme.AppTokens
import com.github.zly2006.zhihu.ui.icons.Add
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.Bookmark
import com.github.zly2006.zhihu.ui.icons.BookmarkFill
import com.github.zly2006.zhihu.ui.primitives.Icon
import com.github.zly2006.zhihu.ui.primitives.Surface
import com.github.zly2006.zhihu.ui.primitives.Text

@Composable
fun CollectionDialogComponent(
    showDialog: Boolean,
    onDismiss: () -> Unit,
    collections: List<Collection>,
    onLoadCollections: () -> Unit,
    onToggleFavorite: (Collection) -> Unit,
    onCreateCollection: (title: String, description: String, isPublic: Boolean) -> Unit,
) {
    // 新建收藏夹对话框状态
    var showCreateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(showDialog) {
        if (showDialog && collections.isEmpty()) {
            onLoadCollections()
        }
    }

    // 对话框内容
    if (showDialog) {
        MyModalBottomSheet(
            onDismissRequest = onDismiss,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
            ) {
                // 标题
                Text(
                    text = "选择收藏夹",
                    style = AppTheme.type.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp),
                )

                // 收藏夹列表
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // 新建收藏夹按钮
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showCreateDialog = true
                                },
                            shape = RoundedCornerShape(AppTokens.radius.md),
                            color = AppTheme.colors.primaryContainer,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = AppIcons.Add,
                                    contentDescription = "新建收藏夹",
                                    tint = AppTheme.colors.onPrimaryContainer,
                                    modifier = Modifier.size(24.dp),
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    text = "新建收藏夹",
                                    style = AppTheme.type.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = AppTheme.colors.onPrimaryContainer,
                                )
                            }
                        }
                    }

                    items(collections) { collection ->
                        CollectionItem(
                            collection = collection,
                            onToggle = {
                                onToggleFavorite(collection)
                                onLoadCollections()
                            },
                        )
                    }
                }
            }
        }
    }

    // 新建收藏夹对话框
    CreateCollectionDialog(
        showDialog = showCreateDialog,
        onDismiss = { showCreateDialog = false },
        onConfirm = { title, description, isPublic ->
            onCreateCollection(title, description, isPublic)
            showCreateDialog = false
        },
    )
}

@Composable
private fun CollectionItem(
    collection: Collection,
    onToggle: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() },
        shape = RoundedCornerShape(AppTokens.radius.md),
        color = AppTheme.colors.surfaceVariant,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = collection.title,
                    style = AppTheme.type.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                if (collection.description.isNotEmpty()) {
                    Text(
                        text = collection.description,
                        style = AppTheme.type.bodySmall,
                        color = AppTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Text(
                    text = "${collection.itemCount} 篇内容",
                    style = AppTheme.type.bodySmall,
                    color = AppTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 2.dp),
                )
            }

            Icon(
                imageVector = if (collection.isFavorited) AppIcons.BookmarkFill else AppIcons.Bookmark,
                contentDescription = if (collection.isFavorited) "已收藏" else "未收藏",
                tint = if (collection.isFavorited) AppTokens.semantic.bookmark else AppTheme.colors.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
