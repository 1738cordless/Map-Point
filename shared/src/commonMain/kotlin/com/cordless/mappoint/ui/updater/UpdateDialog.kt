package com.cordless.mappoint.ui.updater

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cordless.mappoint.data.updater.AppReleaseInfo
import com.cordless.mappoint.data.updater.UpdateUiState
import com.cordless.mappoint.ui.controller.GamepadButton
import com.cordless.mappoint.ui.controller.GamepadInputBus
import com.cordless.mappoint.ui.theme.MapPointColors
import java.io.File
import java.util.Locale

@Composable
fun UpdaterDialog(
    state: UpdateUiState,
    currentVersion: String,
    canInstallPackages: Boolean,
    onDismiss: () -> Unit,
    onCheckAgain: () -> Unit,
    onDownload: (AppReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallApk: (File) -> Unit,
    onOpenInstallPermission: () -> Unit,
    onOpenReleasePage: (String) -> Unit
) {
    val latestState by rememberUpdatedState(state)
    val latestCanInstall by rememberUpdatedState(canInstallPackages)

    // Stable collector (never restarts during 10Hz download ticks!)
    LaunchedEffect(Unit) {
        GamepadInputBus.buttons.collect { btn ->
            val st = latestState
            when (btn) {
                GamepadButton.B -> {
                    if (st is UpdateUiState.Downloading) onCancelDownload() else onDismiss()
                }
                GamepadButton.A -> {
                    when (st) {
                        is UpdateUiState.UpdateAvailable -> {
                            if (st.release.apkDownloadUrl != null) onDownload(st.release)
                        }
                        is UpdateUiState.ReadyToInstall -> {
                            if (latestCanInstall) onInstallApk(st.apkFile) else onOpenInstallPermission()
                        }
                        is UpdateUiState.UpToDate -> onDismiss()
                        is UpdateUiState.Error -> onCheckAgain()
                        else -> {}
                    }
                }
                else -> {}
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
                .padding(vertical = 14.dp),
            shape = RoundedCornerShape(16.dp),
            color = MapPointColors.SurfaceDark,
            border = BorderStroke(1.dp, MapPointColors.BorderStrong),
            shadowElevation = 16.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Clean Matte Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(MapPointColors.SurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = MapPointColors.AmberAccent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Software Update",
                                style = MaterialTheme.typography.titleLarge,
                                color = MapPointColors.InkPrimary
                            )
                            Text(
                                text = "Map Point v$currentVersion",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MapPointColors.InkSecondary
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = MapPointColors.InkSecondary
                        )
                    }
                }

                HorizontalDivider(color = MapPointColors.BorderSubtle)

                // Scrollable Body so buttons never clip off-screen on 4:3 640x480 handhelds!
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (state) {
                        UpdateUiState.Idle, UpdateUiState.Checking -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MapPointColors.Obsidian)
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MapPointColors.AmberAccent
                                )
                                Column {
                                    Text(
                                        text = "Checking for updates…",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MapPointColors.InkPrimary
                                    )
                                    Text(
                                        text = "github.com/1738cordless/Map-Point",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MapPointColors.InkMuted
                                    )
                                }
                            }
                        }

                        is UpdateUiState.UpToDate -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MapPointColors.Obsidian)
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MapPointColors.SuccessGreen,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = "Up to date",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MapPointColors.InkPrimary
                                    )
                                    Text(
                                        text = "v${state.currentVersion} is the latest available release.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MapPointColors.InkSecondary
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                            ) {
                                OutlinedButton(
                                    onClick = onCheckAgain,
                                    shape = RoundedCornerShape(9.dp),
                                    border = BorderStroke(1.dp, MapPointColors.BorderStrong)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Check Again")
                                }
                                Button(
                                    onClick = onDismiss,
                                    shape = RoundedCornerShape(9.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MapPointColors.InkPrimary,
                                        contentColor = MapPointColors.Obsidian
                                    )
                                ) {
                                    Text("Done", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        is UpdateUiState.UpdateAvailable -> {
                            val release = state.release
                            ReleaseSummaryCard(currentVersion = currentVersion, release = release)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                            ) {
                                OutlinedButton(
                                    onClick = { onOpenReleasePage(release.htmlUrl) },
                                    shape = RoundedCornerShape(9.dp),
                                    border = BorderStroke(1.dp, MapPointColors.BorderStrong)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("GitHub")
                                }
                                Button(
                                    onClick = { onDownload(release) },
                                    enabled = release.apkDownloadUrl != null,
                                    shape = RoundedCornerShape(9.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MapPointColors.InkPrimary,
                                        contentColor = MapPointColors.Obsidian
                                    )
                                ) {
                                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        text = if (release.apkSizeBytes > 0) {
                                            "Download (${formatBytes(release.apkSizeBytes)})"
                                        } else {
                                            "Download Update"
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        is UpdateUiState.Downloading -> {
                            val animatedProgress by animateFloatAsState(
                                targetValue = state.progress,
                                animationSpec = tween(140, easing = FastOutSlowInEasing),
                                label = "dlProg"
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MapPointColors.Obsidian)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Downloading v${state.release.versionName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MapPointColors.InkPrimary
                                    )
                                    Text(
                                        text = "${(animatedProgress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MapPointColors.AmberAccent
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = MapPointColors.AmberAccent,
                                    trackColor = MapPointColors.SurfaceElevated
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${formatBytes(state.downloadedBytes)} / ${
                                            if (state.totalBytes > 0) formatBytes(state.totalBytes) else "…"
                                        }",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MapPointColors.InkSecondary
                                    )
                                    if (state.speedBytesPerSec > 0L) {
                                        Text(
                                            text = "${formatBytes(state.speedBytesPerSec)}/s",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MapPointColors.InkMuted
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                OutlinedButton(
                                    onClick = onCancelDownload,
                                    shape = RoundedCornerShape(9.dp),
                                    border = BorderStroke(1.dp, MapPointColors.BorderStrong)
                                ) {
                                    Text("Cancel")
                                }
                            }
                        }

                        is UpdateUiState.ReadyToInstall -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MapPointColors.Obsidian)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Ready to install v${state.release.versionName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MapPointColors.InkPrimary
                                )
                                Text(
                                    text = if (canInstallPackages) {
                                        "Package verified (${formatBytes(state.apkFile.length())}). Tap Install to update."
                                    } else {
                                        "Enable 'Allow from this source' in Android Settings — installation will resume automatically when you return."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MapPointColors.InkSecondary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                            ) {
                                if (!canInstallPackages) {
                                    OutlinedButton(
                                        onClick = { onInstallApk(state.apkFile) },
                                        shape = RoundedCornerShape(9.dp),
                                        border = BorderStroke(1.dp, MapPointColors.BorderStrong)
                                    ) {
                                        Text("Try Install")
                                    }
                                    Button(
                                        onClick = onOpenInstallPermission,
                                        shape = RoundedCornerShape(9.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MapPointColors.AmberAccent,
                                            contentColor = Color(0xFF140E04)
                                        )
                                    ) {
                                        Text("Open Permission", fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Button(
                                        onClick = { onInstallApk(state.apkFile) },
                                        shape = RoundedCornerShape(9.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MapPointColors.SuccessGreen,
                                            contentColor = Color(0xFF04140B)
                                        )
                                    ) {
                                        Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(7.dp))
                                        Text("Install Update", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        is UpdateUiState.Error -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MapPointColors.Obsidian)
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MapPointColors.ErrorRed,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MapPointColors.InkPrimary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                            ) {
                                OutlinedButton(
                                    onClick = onDismiss,
                                    shape = RoundedCornerShape(9.dp),
                                    border = BorderStroke(1.dp, MapPointColors.BorderStrong)
                                ) {
                                    Text("Close")
                                }
                                Button(
                                    onClick = onCheckAgain,
                                    shape = RoundedCornerShape(9.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MapPointColors.InkPrimary,
                                        contentColor = MapPointColors.Obsidian
                                    )
                                ) {
                                    Text("Retry", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReleaseSummaryCard(
    currentVersion: String,
    release: AppReleaseInfo
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MapPointColors.Obsidian)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = release.title,
                style = MaterialTheme.typography.titleMedium,
                color = MapPointColors.InkPrimary
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MapPointColors.AmberDim
            ) {
                Text(
                    text = "v$currentVersion → v${release.versionName}",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MapPointColors.AmberAccent
                )
            }
        }

        if (release.publishedDate.isNotBlank()) {
            Text(
                text = "Published ${release.publishedDate}",
                style = MaterialTheme.typography.labelMedium,
                color = MapPointColors.InkMuted
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 160.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = release.releaseNotes,
                style = MaterialTheme.typography.bodyMedium,
                color = MapPointColors.InkSecondary
            )
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}
