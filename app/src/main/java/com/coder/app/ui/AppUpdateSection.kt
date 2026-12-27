package com.coder.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.coder.app.BuildConfig

/** 版本入口只保留当前版本、检查结果和直达安装包的操作，避免把更新拆成多层弹窗。 @author long */
@Composable
internal fun AppUpdateSettingRow(
    state: AppUpdateUiState,
    onCheck: () -> Unit,
    onOpenDownload: () -> Unit,
) {
    val action = if (state.phase == AppUpdatePhase.AVAILABLE) onOpenDownload else onCheck
    val actionText = if (state.phase == AppUpdatePhase.AVAILABLE) "下载新版" else "检查更新"
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp).testTag("update-setting"),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ReaderIconBadge(Icons.Outlined.SystemUpdate, ReaderBadgeTone.SECONDARY)
                Column(modifier = Modifier.weight(1f)) {
                    Text("v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text(
                        updateStatusText(state),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.phase == AppUpdatePhase.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("update-status"),
                    )
                }
                if (state.phase == AppUpdatePhase.CHECKING) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    TextButton(
                        onClick = action,
                        enabled = state.phase != AppUpdatePhase.CHECKING,
                        modifier = Modifier.testTag(if (state.phase == AppUpdatePhase.AVAILABLE) "download-update-button" else "check-update-button"),
                    ) {
                        Text(actionText)
                    }
                }
            }
        }
    }
}

internal fun updateStatusText(state: AppUpdateUiState): String = when (state.phase) {
    AppUpdatePhase.IDLE -> "点击检查是否有新版"
    AppUpdatePhase.CHECKING -> "正在检查更新…"
    AppUpdatePhase.UP_TO_DATE -> "已是最新版本"
    AppUpdatePhase.AVAILABLE -> "发现新版本 v${state.release?.versionName.orEmpty()}"
    AppUpdatePhase.FAILED -> state.errorMessage ?: "检查更新失败"
}
