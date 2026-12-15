package app.lunarium.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.UpdateUiState
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.LunariumUpdateCopy
import app.lunarium.ui.theme.LunariumColors
import app.lunarium.update.UpdateActions
import app.lunarium.update.UpdateDownloadState

@Composable
fun UpdateSection(
    strings: LunariumStrings,
    updateCopy: LunariumUpdateCopy,
    updateState: UpdateUiState,
    downloadState: UpdateDownloadState,
    actions: UpdateActions,
) {
    val isBusy = downloadState is UpdateDownloadState.Downloading ||
        downloadState is UpdateDownloadState.Verifying
    val statusText = when {
        updateState.available ->
            "${strings.updateAvailable}${if (updateState.latestVersion.isNotEmpty()) " v${updateState.latestVersion}" else ""}"
        updateState.status == "checking" -> strings.checking
        updateState.status == "up_to_date" -> strings.upToDate
        updateState.status == "offline" -> strings.updateOffline
        else -> ""
    }

    Text(
        strings.updatesTitle.uppercase(),
        color = LunariumColors.Muted,
        fontSize = 11.sp,
        letterSpacing = 0.8.sp,
    )
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(strings.autoUpdate, color = LunariumColors.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = updateState.autoCheck,
            onCheckedChange = actions.onToggleAutoUpdate,
            colors = SwitchDefaults.colors(
                checkedThumbColor = LunariumColors.AccentGold,
                checkedTrackColor = LunariumColors.AccentGold.copy(alpha = 0.35f),
            ),
        )
    }
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("v${updateState.version}", color = LunariumColors.Muted, fontSize = 13.sp)
        OutlinedButton(
            onClick = actions.onCheckUpdatesNow,
            enabled = !isBusy,
            border = BorderStroke(1.dp, LunariumColors.Border),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Text(strings.checkNow, color = LunariumColors.Text, fontSize = 13.sp)
        }
    }
    if (statusText.isNotEmpty() && downloadState is UpdateDownloadState.Idle) {
        Text(
            statusText,
            color = if (updateState.available) LunariumColors.ScrubGold else LunariumColors.Muted,
            fontSize = 12.sp,
        )
    }

    when (downloadState) {
        UpdateDownloadState.Idle -> {
            if (updateState.available) {
                PrimaryGoldButton(
                    label = if (updateState.latestVersion.isNotBlank()) {
                        updateCopy.updateToLabel(updateState.latestVersion)
                    } else {
                        strings.downloadUpdate
                    },
                    onClick = actions.onDownloadUpdate,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        is UpdateDownloadState.Downloading -> {
            val targetProgress = if (downloadState.totalBytes > 0L) {
                (downloadState.downloadedBytes.toFloat() / downloadState.totalBytes.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            val animatedProgress by animateFloatAsState(targetValue = targetProgress, label = "apkDownloadProgress")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (downloadState.totalBytes > 0L) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = LunariumColors.AccentGold,
                        trackColor = LunariumColors.Border,
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = LunariumColors.AccentGold,
                        trackColor = LunariumColors.Border,
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        updateCopy.downloadingProgress(downloadState.downloadedBytes, downloadState.totalBytes),
                        color = LunariumColors.Text,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f),
                    )
                    CancelOutlinedButton(updateCopy.cancel, actions.onCancelDownload)
                }
            }
        }
        is UpdateDownloadState.Verifying -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = LunariumColors.AccentGold,
                    trackColor = LunariumColors.Border,
                )
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(updateCopy.verifying, color = LunariumColors.Text, fontSize = 12.sp)
                    CancelOutlinedButton(updateCopy.cancel, actions.onCancelDownload)
                }
            }
        }
        is UpdateDownloadState.ReadyToInstall -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(updateCopy.readyLabel(downloadState.version), color = LunariumColors.ScrubGold, fontSize = 12.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryGoldButton(updateCopy.install, actions.onInstallDownloaded, Modifier.weight(1f))
                    CancelOutlinedButton(updateCopy.cancel, actions.onCancelDownload)
                }
            }
        }
        is UpdateDownloadState.PermissionRequired -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(updateCopy.permissionHint, color = LunariumColors.ScrubGold, fontSize = 12.sp, lineHeight = 16.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryGoldButton(updateCopy.openSettings, actions.onOpenInstallSettings, Modifier.weight(1f))
                    CancelOutlinedButton(updateCopy.cancel, actions.onCancelDownload)
                }
            }
        }
        is UpdateDownloadState.Error -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(updateCopy.errorMessage(downloadState.reason), color = LunariumColors.ScrubGold, fontSize = 12.sp, lineHeight = 16.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryGoldButton(updateCopy.retry, actions.onDownloadUpdate, Modifier.weight(1f))
                    CancelOutlinedButton(updateCopy.cancel, actions.onCancelDownload)
                }
            }
        }
    }
}

@Composable
private fun PrimaryGoldButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = LunariumColors.AccentGold, contentColor = LunariumColors.Bg),
        modifier = modifier,
    ) {
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

@Composable
private fun CancelOutlinedButton(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, LunariumColors.Border),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(label, color = LunariumColors.Muted, fontSize = 12.sp)
    }
}
