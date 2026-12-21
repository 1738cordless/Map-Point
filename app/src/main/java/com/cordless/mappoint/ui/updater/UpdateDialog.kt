package com.cordless.mappoint.ui.updater

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 24.dp),
            shape = RoundedCornerShape(20.dp),
            color = MapPointColors.SurfaceDark,
            border = BorderStroke(1.dp, MapPointColors.BorderStrong),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(MapPointColors.AmberDim)
                                .border(1.dp, MapPointColors.AmberAccent.copy(alpha = 0.4f), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = MapPointColors.AmberAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Map Point Updater",
                                style = MaterialTheme.typography.titleLarge,
                                color = MapPointColors.InkPrimary
                            )
                            Text(
                                text = "Installed v$currentVersion · GitHub Releases",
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

                // Body by state
                when (state) {
                    UpdateUiState.Idle, UpdateUiState.Checking -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MapPointColors.SurfaceElevated)
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = MapPointColors.AmberAccent
                            )
                            Column {
                                Text(
                                    text = "Checking GitHub Releases…",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MapPointColors.InkPrimary
                                )
                                Text(
                                    text = "1738cordless/Map-Point",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MapPointColors.InkMuted
                                )
                            }
                        }
                    }

                    is UpdateUiState.UpToDate -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MapPointColors.SurfaceElevated)
                                .border(1.dp, MapPointColors.SuccessGreen.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MapPointColors.SuccessGreen,
                                modifier = Modifier.size(26.dp)
                            )
                            Column {
                                Text(
                                    text = "You're on the latest version",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MapPointColors.InkPrimary
                                )
                                Text(
                                    text = "Map Point v${state.currentVersion} is up to date.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MapPointColors.InkSecondary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = onCheckAgain,
                                border = BorderStroke(1.dp, MapPointColors.BorderStrong)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Check Again")
                            }
                            Spacer(Modifier.width(10.dp))
                            Button(
                                onClick = onDismiss,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MapPointColors.AmberAccent,
                                    contentColor = Color(0xFF140E04)
                                )
                            ) {
                                Text("Done", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    is UpdateUiState.UpdateAvailable -> {
                        val release = state.release
                        ReleaseCard(
                            currentVersion = currentVersion,
                            release = release
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenReleasePage(release.htmlUrl) },
                                border = BorderStroke(1.dp, MapPointColors.BorderStrong)
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("GitHub")
                            }
                            Button(
                                onClick = { onDownload(release) },
                                enabled = release.apkDownloadUrl != null,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MapPointColors.AmberAccent,
                                    contentColor = Color(0xFF140E04)
                                )
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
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
                            label = "downloadProgress"
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MapPointColors.SurfaceElevated)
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
                                    .height(8.dp)
                                    .clip(CircleShape),
                                color = MapPointColors.AmberAccent,
                                trackColor = MapPointColors.SurfaceInteractive
                            )
                            Text(
                                text = "${formatBytes(state.downloadedBytes)} / ${
                                    if (state.totalBytes > 0) formatBytes(state.totalBytes) else "…"
                                }",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MapPointColors.InkSecondary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = onCancelDownload,
                                border = BorderStroke(1.dp, MapPointColors.BorderStrong)
                            ) {
                                Text("Cancel Download")
                            }
                        }
                    }

                    is UpdateUiState.ReadyToInstall -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MapPointColors.SurfaceElevated)
                                .border(1.dp, MapPointColors.SuccessGreen.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Update v${state.release.versionName} ready",
                                style = MaterialTheme.typography.titleMedium,
                                color = MapPointColors.InkPrimary
                            )
                            Text(
                                text = if (canInstallPackages) {
                                    "APK verified (${formatBytes(state.apkFile.length())}). Tap Install to update Map Point."
                                } else {
                                    "Grant 'Install unknown apps' permission for Map Point so Android can install the downloaded APK."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MapPointColors.InkSecondary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            if (!canInstallPackages) {
                                Button(
                                    onClick = onOpenInstallPermission,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MapPointColors.AmberAccent,
                                        contentColor = Color(0xFF140E04)
                                    )
                                ) {
                                    Text("Allow Installs", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Button(
                                    onClick = { onInstallApk(state.apkFile) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MapPointColors.SuccessGreen,
                                        contentColor = Color(0xFF04140B)
                                    )
                                ) {
                                    Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Install Update", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    is UpdateUiState.Error -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MapPointColors.SurfaceElevated)
                                .border(1.dp, MapPointColors.ErrorRed.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MapPointColors.ErrorRed,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MapPointColors.InkPrimary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                border = BorderStroke(1.dp, MapPointColors.BorderStrong)
                            ) {
                                Text("Close")
                            }
                            Spacer(Modifier.width(10.dp))
                            Button(
                                onClick = onCheckAgain,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MapPointColors.AmberAccent,
                                    contentColor = Color(0xFF140E04)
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

@Composable
private fun ReleaseCard(
    currentVersion: String,
    release: AppReleaseInfo
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MapPointColors.SurfaceElevated)
            .border(1.dp, MapPointColors.BorderSubtle, RoundedCornerShape(14.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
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
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(MapPointColors.AmberDim)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "v$currentVersion → v${release.versionName}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MapPointColors.AmberAccent
                )
            }
        }

        if (release.publishedDate.isNotBlank()) {
            Text(
                text = "Released ${release.publishedDate}",
                style = MaterialTheme.typography.labelMedium,
                color = MapPointColors.InkMuted
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 180.dp)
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
