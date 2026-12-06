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

package com.github.zly2006.zhihu.ui.subscreens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.navigation.LocalNavigator
import com.github.zly2006.zhihu.platform.rememberSettingsStore
import com.github.zly2006.zhihu.platform.rememberUserMessageSink
import com.github.zly2006.zhihu.ui.components.AppAlertDialog
import com.github.zly2006.zhihu.ui.components.AppIconButton
import com.github.zly2006.zhihu.ui.components.AppIconButtonStyle
import com.github.zly2006.zhihu.ui.components.AppLargeTopAppBar
import com.github.zly2006.zhihu.ui.components.AppOutlinedTextField
import com.github.zly2006.zhihu.ui.components.AppScaffold
import com.github.zly2006.zhihu.ui.components.AppSlider
import com.github.zly2006.zhihu.ui.components.AppTextButton
import com.github.zly2006.zhihu.ui.components.SettingItem
import com.github.zly2006.zhihu.ui.components.SettingItemGroup
import com.github.zly2006.zhihu.ui.icons.Add
import com.github.zly2006.zhihu.ui.icons.AppIcons
import com.github.zly2006.zhihu.ui.icons.ArrowBack
import com.github.zly2006.zhihu.ui.icons.ArrowDownward
import com.github.zly2006.zhihu.ui.icons.ArrowUpward
import com.github.zly2006.zhihu.ui.icons.Delete
import com.github.zly2006.zhihu.viewmodel.filter.ContentTypeWeights
import com.github.zly2006.zhihu.viewmodel.filter.RecommendationPreference
import com.github.zly2006.zhihu.viewmodel.filter.bumpWeight
import com.github.zly2006.zhihu.viewmodel.filter.getContentFilterDatabase
import com.github.zly2006.zhihu.viewmodel.filter.putContentTypeWeights
import com.github.zly2006.zhihu.viewmodel.filter.setPreference
import com.github.zly2006.zhihu.viewmodel.filter.toContentTypeWeights
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

object RecommendationPreferencesTestTags {
    const val ROOT = "recommendPreferences:root"
    const val SCROLL = "recommendPreferences:scroll"
    const val ADD_TOPIC = "recommendPreferences:addTopic"
    const val ADD_AUTHOR = "recommendPreferences:addAuthor"
    const val RESET_TYPE_WEIGHTS = "recommendPreferences:resetTypeWeights"
    const val CLEAR_ALL = "recommendPreferences:clearAll"

    fun typeWeight(contentType: String): String = "recommendPreferences:typeWeight:$contentType"

    fun topicRow(topicId: String): String = "recommendPreferences:topic:$topicId"

    fun authorRow(authorId: String): String = "recommendPreferences:author:$authorId"
}

/**
 * 推荐偏好设置页。
 *
 * 三块内容按「作用范围从粗到细」排列：内容类型权重影响整类内容，话题白名单只做正向加权，
 * 作者权重允许「更多 / 少看」双向微调。所有项都只改排序，不改可见性——
 * 想彻底不看的入口仍是卡片菜单里的「不感兴趣」和屏蔽列表。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecommendationPreferencesScreen() {
    val navigator = LocalNavigator.current
    val settings = rememberSettingsStore()
    val userMessages = rememberUserMessageSink()
    val scrollState = rememberScrollState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val scope = rememberCoroutineScope()
    val dao = remember { getContentFilterDatabase().recommendationPreferenceDao() }

    var records by remember { mutableStateOf(emptyList<RecommendationPreference>()) }
    var typeWeights by remember { mutableStateOf(settings.toContentTypeWeights()) }
    var showTopicDialog by remember { mutableStateOf(false) }
    var showAuthorDialog by remember { mutableStateOf(false) }
    var topicDraft by remember { mutableStateOf("") }
    var authorIdDraft by remember { mutableStateOf("") }
    var authorNameDraft by remember { mutableStateOf("") }

    fun reload() {
        scope.launch {
            records = runCatching { dao.getAll() }.getOrDefault(records)
        }
    }

    LaunchedEffect(dao) {
        reload()
    }

    val topics = records.filter { it.targetType == RecommendationPreference.TARGET_TOPIC }
    val authors = records.filter { it.targetType == RecommendationPreference.TARGET_AUTHOR }

    fun bump(preference: RecommendationPreference, delta: Double) {
        scope.launch {
            runCatching {
                dao.bumpWeight(
                    targetType = preference.targetType,
                    targetId = preference.targetId,
                    label = preference.label,
                    delta = delta,
                )
            }.onFailure { userMessages.showShortMessage("操作失败: ${it.message}") }
            reload()
        }
    }

    fun remove(preference: RecommendationPreference) {
        scope.launch {
            runCatching {
                dao.deleteByTarget(preference.targetType, preference.targetId)
            }.onFailure { userMessages.showShortMessage("删除失败: ${it.message}") }
            reload()
        }
    }

    AppScaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag(RecommendationPreferencesTestTags.ROOT),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        topBar = {
            AppLargeTopAppBar(
                title = { Text("推荐偏好") },
                navigationIcon = {
                    AppIconButton(
                        onClick = navigator.onNavigateBack,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    ) {
                        Icon(AppIcons.ArrowBack, contentDescription = "返回")
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors().copy(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .testTag(RecommendationPreferencesTestTags.SCROLL)
                .padding(innerPadding)
                .padding(vertical = 16.dp),
        ) {
            SettingItemGroup(
                title = "内容类型权重",
                footer = {
                    GroupFooter(
                        "权重越高，这类内容越靠前；只影响排序，不隐藏任何内容。" +
                            "默认回答 / 文章 / 问题 1.0，视频 / 想法 0.8，保持默认时不重排。",
                    )
                },
            ) {
                TypeWeightRow(
                    tag = RecommendationPreferencesTestTags.typeWeight("answer"),
                    label = "回答",
                    value = typeWeights.answer,
                    onChange = { updated ->
                        typeWeights = typeWeights.copy(answer = updated)
                        settings.putContentTypeWeights(typeWeights)
                    },
                )
                TypeWeightRow(
                    tag = RecommendationPreferencesTestTags.typeWeight("article"),
                    label = "文章",
                    value = typeWeights.article,
                    onChange = { updated ->
                        typeWeights = typeWeights.copy(article = updated)
                        settings.putContentTypeWeights(typeWeights)
                    },
                )
                TypeWeightRow(
                    tag = RecommendationPreferencesTestTags.typeWeight("question"),
                    label = "问题",
                    value = typeWeights.question,
                    onChange = { updated ->
                        typeWeights = typeWeights.copy(question = updated)
                        settings.putContentTypeWeights(typeWeights)
                    },
                )
                TypeWeightRow(
                    tag = RecommendationPreferencesTestTags.typeWeight("video"),
                    label = "视频",
                    value = typeWeights.video,
                    onChange = { updated ->
                        typeWeights = typeWeights.copy(video = updated)
                        settings.putContentTypeWeights(typeWeights)
                    },
                )
                TypeWeightRow(
                    tag = RecommendationPreferencesTestTags.typeWeight("pin"),
                    label = "想法",
                    value = typeWeights.pin,
                    onChange = { updated ->
                        typeWeights = typeWeights.copy(pin = updated)
                        settings.putContentTypeWeights(typeWeights)
                    },
                )
                SettingItem(
                    modifier = Modifier.testTag(RecommendationPreferencesTestTags.RESET_TYPE_WEIGHTS),
                    title = { Text("恢复默认权重") },
                    description = { Text("回到回答 / 文章 / 问题 1.0，视频 / 想法 0.8") },
                    enabled = !typeWeights.isDefault,
                    onClick = {
                        typeWeights = ContentTypeWeights.DEFAULT
                        settings.putContentTypeWeights(typeWeights)
                    },
                )
            }

            SettingItemGroup(
                title = "兴趣话题",
                footer = {
                    GroupFooter(
                        "话题只做正向加权，最多 +3；不会因此隐藏任何话题。" +
                            "想屏蔽话题请用「管理屏蔽列表」里的主题屏蔽。",
                    )
                },
            ) {
                SettingItem(
                    modifier = Modifier.testTag(RecommendationPreferencesTestTags.ADD_TOPIC),
                    title = { Text("添加兴趣话题") },
                    description = { Text("输入话题 ID，按话题给相关内容加权") },
                    onClick = {
                        topicDraft = ""
                        showTopicDialog = true
                    },
                    endAction = { Icon(AppIcons.Add, contentDescription = null) },
                )
                if (topics.isEmpty()) {
                    SettingItem(
                        title = { Text("还没有兴趣话题") },
                        description = { Text("在卡片菜单点「更多类似」会自动记录命中的话题") },
                    )
                } else {
                    topics.forEach { topic ->
                        PreferenceRow(
                            tag = RecommendationPreferencesTestTags.topicRow(topic.targetId),
                            title = topic.label.ifBlank { "话题 #${topic.targetId}" },
                            weight = topic.weight,
                            weightText = "话题权重 ${formatWeight(topic.weight)}（0–${formatWeight(RecommendationPreference.MAX_TOPIC_WEIGHT)}）",
                            onMore = { bump(topic, 1.0) },
                            onLess = { bump(topic, -1.0) },
                            canMore = topic.weight < RecommendationPreference.MAX_TOPIC_WEIGHT,
                            canLess = topic.weight > RecommendationPreference.MIN_TOPIC_WEIGHT,
                            onDelete = { remove(topic) },
                        )
                    }
                }
            }

            SettingItemGroup(
                title = "作者偏好",
                footer = {
                    GroupFooter(
                        "「更多」把该作者内容往前排，「少看」往后排，范围 ±2–3。" +
                            "两者都只是排序偏好；要完全屏蔽某位作者请用卡片菜单里的屏蔽。",
                    )
                },
            ) {
                SettingItem(
                    modifier = Modifier.testTag(RecommendationPreferencesTestTags.ADD_AUTHOR),
                    title = { Text("添加作者偏好") },
                    description = { Text("输入作者 ID，可附一个备注名方便识别") },
                    onClick = {
                        authorIdDraft = ""
                        authorNameDraft = ""
                        showAuthorDialog = true
                    },
                    endAction = { Icon(AppIcons.Add, contentDescription = null) },
                )
                if (authors.isEmpty()) {
                    SettingItem(
                        title = { Text("还没有作者偏好") },
                        description = { Text("在卡片菜单点「更多类似」，或在文章页菜单里按作者调整") },
                    )
                } else {
                    authors.forEach { author ->
                        PreferenceRow(
                            tag = RecommendationPreferencesTestTags.authorRow(author.targetId),
                            title = author.label.ifBlank { "作者 ${author.targetId}" },
                            weight = author.weight,
                            weightText = "作者权重 ${formatWeight(author.weight)}（" +
                                "${formatWeight(RecommendationPreference.MIN_AUTHOR_WEIGHT)}–" +
                                "${formatWeight(RecommendationPreference.MAX_AUTHOR_WEIGHT)}）",
                            onMore = { bump(author, 1.0) },
                            onLess = { bump(author, -1.0) },
                            canMore = author.weight < RecommendationPreference.MAX_AUTHOR_WEIGHT,
                            canLess = author.weight > RecommendationPreference.MIN_AUTHOR_WEIGHT,
                            onDelete = { remove(author) },
                        )
                    }
                }
            }

            SettingItemGroup {
                SettingItem(
                    modifier = Modifier.testTag(RecommendationPreferencesTestTags.CLEAR_ALL),
                    title = { Text("清空全部推荐偏好") },
                    description = { Text("同时清空兴趣话题和作者偏好；内容类型权重不受影响") },
                    enabled = records.isNotEmpty(),
                    onClick = {
                        scope.launch {
                            runCatching { dao.clearAll() }
                                .onSuccess { userMessages.showShortMessage("已清空推荐偏好") }
                                .onFailure { userMessages.showShortMessage("清空失败: ${it.message}") }
                            reload()
                        }
                    },
                )
            }
        }
    }

    if (showTopicDialog) {
        AddTopicDialog(
            value = topicDraft,
            onValueChange = { topicDraft = it },
            onDismiss = { showTopicDialog = false },
            onConfirm = {
                val topicId = topicDraft.trim()
                showTopicDialog = false
                scope.launch {
                    runCatching {
                        dao.setPreference(
                            targetType = RecommendationPreference.TARGET_TOPIC,
                            targetId = topicId,
                            label = "话题 #$topicId",
                            weight = 1.0,
                        )
                    }.onFailure { userMessages.showShortMessage("添加失败: ${it.message}") }
                    reload()
                }
            },
        )
    }

    if (showAuthorDialog) {
        AddAuthorDialog(
            idValue = authorIdDraft,
            nameValue = authorNameDraft,
            onIdChange = { authorIdDraft = it },
            onNameChange = { authorNameDraft = it },
            onDismiss = { showAuthorDialog = false },
            onConfirm = {
                val authorId = authorIdDraft.trim()
                val authorName = authorNameDraft.trim()
                showAuthorDialog = false
                scope.launch {
                    runCatching {
                        dao.setPreference(
                            targetType = RecommendationPreference.TARGET_AUTHOR,
                            targetId = authorId,
                            label = authorName.ifBlank { "作者 $authorId" },
                            weight = 1.0,
                        )
                    }.onFailure { userMessages.showShortMessage("添加失败: ${it.message}") }
                    reload()
                }
            },
        )
    }
}

@Composable
private fun TypeWeightRow(
    tag: String,
    label: String,
    value: Double,
    onChange: (Double) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = "$label：${formatWeight(value)}×",
            style = MaterialTheme.typography.bodyLarge,
        )
        AppSlider(
            value = value.toFloat(),
            onValueChange = { raw ->
                onChange(
                    raw.toDouble().coerceIn(
                        ContentTypeWeights.MIN_WEIGHT,
                        ContentTypeWeights.MAX_WEIGHT,
                    ),
                )
            },
            modifier = Modifier.padding(top = 2.dp),
            valueRange = ContentTypeWeights.MIN_WEIGHT.toFloat()..ContentTypeWeights.MAX_WEIGHT.toFloat(),
        )
    }
}

@Composable
private fun PreferenceRow(
    tag: String,
    title: String,
    weight: Double,
    weightText: String,
    onMore: () -> Unit,
    onLess: () -> Unit,
    canMore: Boolean,
    canLess: Boolean,
    onDelete: () -> Unit,
) {
    SettingItem(
        modifier = Modifier.testTag(tag),
        title = { Text(title) },
        description = { Text(weightText) },
        endAction = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                AppIconButton(
                    onClick = onLess,
                    enabled = canLess,
                    style = AppIconButtonStyle.Inline,
                ) {
                    Icon(AppIcons.ArrowDownward, contentDescription = "少看")
                }
                AppIconButton(
                    onClick = onMore,
                    enabled = canMore,
                    style = AppIconButtonStyle.Inline,
                ) {
                    Icon(AppIcons.ArrowUpward, contentDescription = "更多")
                }
                AppIconButton(
                    onClick = onDelete,
                    style = AppIconButtonStyle.Inline,
                ) {
                    Icon(AppIcons.Delete, contentDescription = "删除")
                }
            }
        },
    )
}

@Composable
private fun GroupFooter(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun AddTopicDialog(
    value: String,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val isValid = value.trim().isNotEmpty() && value.trim().all { it.isDigit() }
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加兴趣话题") },
        text = {
            Column {
                Text(
                    text = "话题 ID 是知乎话题页网址里的数字，例如 zhihu.com/topic/19550517 中的 19550517。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AppOutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    label = { Text("话题 ID") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        },
        confirmButton = {
            AppTextButton(
                onClick = onConfirm,
                enabled = isValid,
            ) {
                Text("添加")
            }
        },
        dismissButton = {
            AppTextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
    )
}

@Composable
private fun AddAuthorDialog(
    idValue: String,
    nameValue: String,
    onIdChange: (String) -> Unit,
    onNameChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val isValid = idValue.trim().isNotEmpty()
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加作者偏好") },
        text = {
            Column {
                Text(
                    text = "作者 ID 是知乎用户主页网址里的标识，例如 zhihu.com/people/xxx 中的 xxx。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AppOutlinedTextField(
                    value = idValue,
                    onValueChange = onIdChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    label = { Text("作者 ID") },
                    singleLine = true,
                )
                AppOutlinedTextField(
                    value = nameValue,
                    onValueChange = onNameChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    label = { Text("备注名（可选）") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            AppTextButton(
                onClick = onConfirm,
                enabled = isValid,
            ) {
                Text("添加")
            }
        },
        dismissButton = {
            AppTextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
    )
}

private fun formatWeight(weight: Double): String {
    val tenths = (weight * 10).roundToInt()
    return if (tenths % 10 == 0) {
        (tenths / 10).toString()
    } else {
        "${tenths / 10}.${kotlin.math.abs(tenths % 10)}"
    }
}
