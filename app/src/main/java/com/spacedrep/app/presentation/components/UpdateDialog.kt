package com.spacedrep.app.presentation.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.spacedrep.app.BuildConfig
import com.spacedrep.app.R
import com.spacedrep.app.core.theme.LocalSpacedRepTokens
import com.spacedrep.app.service.update.ApkInstallerHelper
import com.spacedrep.app.service.update.DownloadState
import com.spacedrep.app.service.update.UpdateMetadata
import java.util.Locale

@Composable
fun UpdateAvailableDialog(
    metadata: UpdateMetadata,
    downloadState: DownloadState,
    onStartDownload: () -> Unit,
    onDismiss: () -> Unit,
    onResetDownloadError: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalSpacedRepTokens.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var canInstall by remember { mutableStateOf(ApkInstallerHelper.canInstallPackages(context)) }
    var showPermissionPrompt by remember { mutableStateOf(false) }

    // Recheck unknown-app installation permission when returning from system Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canInstall = ApkInstallerHelper.canInstallPackages(context)
                if (canInstall && showPermissionPrompt && downloadState is DownloadState.ReadyToInstall) {
                    showPermissionPrompt = false
                    ApkInstallerHelper.launchSystemInstaller(context, downloadState.apkFile)
                        .onFailure { err ->
                            Toast.makeText(
                                context,
                                context.getString(R.string.update_installer_err_fmt, err.localizedMessage ?: ""),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val universalLabel = stringResource(R.string.update_universal_apk)
    val sizeText = remember(metadata.apkSizeBytes, universalLabel) {
        if (metadata.apkSizeBytes > 0L) {
            String.format(Locale.US, "%.1f MB", metadata.apkSizeBytes / (1024.0 * 1024.0))
        } else {
            universalLabel
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (downloadState !is DownloadState.Downloading && downloadState !is DownloadState.Verifying) {
                onDismiss()
            }
        },
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.update_title_fmt, metadata.versionName),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, tokens.palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.update_new_version_fmt, metadata.versionName, metadata.versionCode),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = stringResource(R.string.update_cur_version_fmt, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                        Text(
                            text = stringResource(R.string.update_package_size_fmt, sizeText),
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.update_release_notes),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = metadata.releaseNotes,
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )

                when (downloadState) {
                    is DownloadState.Downloading -> {
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { downloadState.progressPercent / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = stringResource(R.string.update_downloading_fmt, downloadState.progressPercent),
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary)
                        )
                    }
                    is DownloadState.Verifying -> {
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            text = stringResource(R.string.update_verifying),
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary)
                        )
                    }
                    is DownloadState.ReadyToInstall -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (showPermissionPrompt && !canInstall) {
                                        stringResource(R.string.update_perm_needed)
                                    } else {
                                        stringResource(R.string.update_verified_ready)
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                                )
                            }
                        }
                    }
                    is DownloadState.Failed -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = downloadState.message,
                                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onErrorContainer)
                                )
                            }
                        }
                    }
                    DownloadState.Idle -> Unit
                }

                if (showPermissionPrompt && !canInstall) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.update_perm_disclaimer),
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (downloadState) {
                is DownloadState.Idle -> {
                    Button(onClick = onStartDownload) {
                        Text(stringResource(R.string.action_update), fontWeight = FontWeight.Bold)
                    }
                }
                is DownloadState.Failed -> {
                    Button(onClick = {
                        onResetDownloadError()
                        onStartDownload()
                    }) {
                        Text(stringResource(R.string.action_retry), fontWeight = FontWeight.Bold)
                    }
                }
                is DownloadState.ReadyToInstall -> {
                    if (!canInstall) {
                        Button(onClick = {
                            showPermissionPrompt = true
                            context.startActivity(ApkInstallerHelper.buildUnknownSourcesSettingsIntent(context))
                        }) {
                            Text(stringResource(R.string.update_allow_perm), fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(onClick = {
                            ApkInstallerHelper.launchSystemInstaller(context, downloadState.apkFile)
                                .onFailure { err ->
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.update_installer_err_fmt, err.localizedMessage ?: ""),
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                        }) {
                            Text(stringResource(R.string.update_install_now), fontWeight = FontWeight.Bold)
                        }
                    }
                }
                is DownloadState.Downloading, DownloadState.Verifying -> Unit
            }
        },
        dismissButton = {
            if (downloadState !is DownloadState.Downloading && downloadState !is DownloadState.Verifying) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_later))
                }
            }
        }
    )
}
