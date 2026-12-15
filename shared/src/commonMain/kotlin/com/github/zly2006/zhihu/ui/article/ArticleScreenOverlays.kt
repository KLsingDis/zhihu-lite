/*
 * Zhihu++ - Free & Ad-Free Zhihu client for all platforms.
 * Copyright (C) 2024-2026, zly2006 <i@zly2006.me>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation (version 3 only).
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package com.github.zly2006.zhihu.ui.article

import androidx.compose.runtime.Composable
import androidx.compose.ui.hapticfeedback.HapticFeedback
import com.github.zly2006.zhihu.navigation.Article
import com.github.zly2006.zhihu.navigation.Navigator
import com.github.zly2006.zhihu.platform.isArticleHtmlExportSupported
import com.github.zly2006.zhihu.platform.isArticleImageExportSupported
import com.github.zly2006.zhihu.ui.components.AppAlertDialog
import com.github.zly2006.zhihu.ui.components.AppTextButton
import com.github.zly2006.zhihu.ui.components.CollectionDialogComponent
import com.github.zly2006.zhihu.ui.components.CommentScreenComponent
import com.github.zly2006.zhihu.ui.components.ContentBlocker
import com.github.zly2006.zhihu.ui.components.ExportDialogComponent
import com.github.zly2006.zhihu.ui.components.VotersSheet
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.Block
import com.github.zly2006.zhihu.ui.primitives.Icon
import com.github.zly2006.zhihu.ui.primitives.Text
import com.github.zly2006.zhihu.util.formatCompactCount
import com.github.zly2006.zhihu.viewmodel.ArticleViewModel
import com.github.zly2006.zhihu.viewmodel.PaginationEnvironment

@Composable
internal fun ArticleScreenOverlays(
    article: Article,
    viewModel: ArticleViewModel,
    environment: PaginationEnvironment,
    haptic: HapticFeedback,
    navigator: Navigator,
    contentBlocker: ContentBlocker,
    commentsUseSupportingPane: Boolean,
    showSummaryDialog: Boolean,
    onDismissSummary: () -> Unit,
    showAigcFlagSheet: Boolean,
    onDismissAigcFlag: () -> Unit,
    showBlockAuthorDialog: Boolean,
    onDismissBlockAuthor: () -> Unit,
    showCollectionDialog: Boolean,
    onDismissCollection: () -> Unit,
    showComments: Boolean,
    onDismissComments: () -> Unit,
    showVoters: Boolean,
    onDismissVoters: () -> Unit,
    showExportDialog: Boolean,
    onDismissExport: () -> Unit,
) {
    ArticleSummarySheet(
        showDialog = showSummaryDialog,
        summaryText = viewModel.aiSummaryText,
        loading = viewModel.aiSummaryLoading,
        errorMessage = viewModel.aiSummaryError,
        onDismissRequest = onDismissSummary,
        onStopRequest = {
            viewModel.stopAiSummary()
        },
        onRetryRequest = {
            viewModel.requestAiSummary(environment, force = true)
        },
    )

    AigcFlagSheet(
        showDialog = showAigcFlagSheet,
        viewModel = viewModel,
        onDismissRequest = onDismissAigcFlag,
        onSubmitRequest = { viewModel.submitAigcFlag(environment) },
    )

    if (showBlockAuthorDialog) {
        AppAlertDialog(
            onDismissRequest = onDismissBlockAuthor,
            icon = { Icon(AppIcons.Block, contentDescription = null) },
            title = { Text("屏蔽该作者") },
            text = { Text("将屏蔽「${viewModel.authorName}」发布的内容，可在设置中取消屏蔽。") },
            confirmButton = {
                AppTextButton(
                    onClick = {
                        onDismissBlockAuthor()
                        contentBlocker.blockAuthor(
                            userId = viewModel.authorId,
                            userName = viewModel.authorName,
                            urlToken = viewModel.authorUrlToken,
                            avatarUrl = viewModel.authorAvatarSrc,
                        )
                    },
                ) {
                    Text("屏蔽")
                }
            },
            dismissButton = {
                AppTextButton(onClick = onDismissBlockAuthor) {
                    Text("取消")
                }
            },
        )
    }

    // 使用新的收藏夹对话框组件
    CollectionDialogComponent(
        showDialog = showCollectionDialog,
        onDismiss = onDismissCollection,
        collections = viewModel.collections,
        onLoadCollections = { viewModel.loadCollections(environment) },
        onToggleFavorite = { collection ->
            viewModel.toggleFavorite(collection.id, collection.isFavorited, environment, haptic)
        },
        onCreateCollection = { title, description, isPublic ->
            viewModel.createNewCollection(environment, title, description, isPublic)
        },
    )

    if (!commentsUseSupportingPane) {
        CommentScreenComponent(
            showComments = showComments,
            onDismiss = onDismissComments,
            content = article,
        )
    }
    VotersSheet(
        show = showVoters,
        title = viewModel.votersTotal?.let { "${formatCompactCount(it)} 人赞同了该回答" }
            ?: "赞同的人",
        voters = viewModel.voters,
        isLoading = viewModel.votersLoading,
        errorMessage = viewModel.votersError,
        canLoadMore = viewModel.votersNextUrl != null,
        onDismissRequest = onDismissVoters,
        onLoadMore = { viewModel.loadMoreVoters(environment) },
        onRetry = { viewModel.loadMoreVoters(environment, reset = viewModel.voters.isEmpty()) },
        onNavigate = { person ->
            onDismissVoters()
            navigator.onNavigate(person)
        },
    )
    // 导出对话框
    ExportDialogComponent(
        showDialog = showExportDialog,
        isHtmlExportSupported = isArticleHtmlExportSupported,
        isImageExportSupported = isArticleImageExportSupported,
        onDismiss = onDismissExport,
        onExportHtml = { includeAppAttribution, onComplete ->
            viewModel.exportToHtml(environment, includeAppAttribution, onComplete)
        },
        onExportImage = { includeAppAttribution, onComplete ->
            viewModel.exportToImage(environment, includeAppAttribution, onComplete)
        },
        onExportMarkdown = {
            viewModel.exportToClipboard(environment)
        },
        onExportImageWithComments = { commentCount, includeAppAttribution, onComplete ->
            viewModel.exportToImageWithComments(environment, commentCount, includeAppAttribution, onComplete)
        },
    )
}
