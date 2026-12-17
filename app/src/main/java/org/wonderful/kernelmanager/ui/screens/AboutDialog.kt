package org.wonderful.kernelmanager.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.wonderful.kernelmanager.BuildConfig
import org.wonderful.kernelmanager.R

private data class CreditItem(
    val name: String,
    val role: String,
    val url: String,
    val icon: ImageVector,
)

private val upstreamCredits = listOf(
    CreditItem(
        name = "Sultan Alsawaf (kerneltoast)",
        role = "Tensynos kernel optimizations & CASS scheduler",
        url = "https://github.com/kerneltoast/android_kernel_google_tensynos",
        icon = Icons.Rounded.Memory,
    ),
    CreditItem(
        name = "Ante0",
        role = "Android 17 CP4A-LTS tensynos rebase & Pixel tooling",
        url = "https://github.com/Ante0/android_kernel_google_tensynos",
        icon = Icons.Rounded.Code,
    ),
    CreditItem(
        name = "KernelSU-Next (rifsxd & tiann)",
        role = "Kernel-based root framework & UAPI",
        url = "https://github.com/KernelSU-Next/KernelSU-Next",
        icon = Icons.Rounded.AdminPanelSettings,
    ),
    CreditItem(
        name = "simonpunk (SUSFS)",
        role = "Kernel-level root & mount hiding subsystem",
        url = "https://gitlab.com/simonpunk/susfs4ksu",
        icon = Icons.Rounded.VisibilityOff,
    ),
    CreditItem(
        name = "maxsteeel (NoMount)",
        role = "Mountless VFS path redirection subsystem",
        url = "https://github.com/maxsteeel/nomount",
        icon = Icons.Rounded.LayersClear,
    ),
    CreditItem(
        name = "ravindu644 (Droidspaces-OSS)",
        role = "Android Linux container runtime support",
        url = "https://github.com/ravindu644/Droidspaces-OSS",
        icon = Icons.Rounded.ViewInAr,
    ),
    CreditItem(
        name = "Google BBR Team",
        role = "BBRv3 congestion control & TCP PLB",
        url = "https://github.com/google/bbr",
        icon = Icons.Rounded.Speed,
    ),
    CreditItem(
        name = "osm0sis & topjohnwu",
        role = "AnyKernel3 installer & magiskboot tooling",
        url = "https://github.com/osm0sis/AnyKernel3",
        icon = Icons.Rounded.SystemUpdate,
    ),
)

@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = null,
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(72.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_wonderful_logo),
                        contentDescription = "Wonderful Manager icon",
                        modifier = Modifier
                            .padding(10.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Wonderful Manager",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • ${BuildConfig.APPLICATION_ID}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Kernel manager, telemetry, and flasher for Wonderful Kernel (Pixel Tensor & Exynos).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider()

                // Lead Developer card (KernelSU-Next style)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Lead Developer",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    CreditRow(
                        item = CreditItem(
                            name = "Phapoom Saksri (blueskychan-dev)",
                            role = "Lead Developer • Wonderful Kernel & Manager",
                            url = "https://github.com/blueskychan-dev",
                            icon = Icons.Rounded.Person,
                        ),
                        context = context,
                        highlighted = true,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LinkChip(
                            label = "Manager Repo",
                            onClick = { openUrl(context, "https://github.com/blueskychan-dev/wonderful_manager") },
                            modifier = Modifier.weight(1f),
                        )
                        LinkChip(
                            label = "Kernel Repo",
                            onClick = { openUrl(context, "https://github.com/blueskychan-dev/wonderful_pixel_experiment") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                HorizontalDivider()

                // Credits & Upstream
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Credits & Upstream Projects",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    for (credit in upstreamCredits) {
                        CreditRow(item = credit, context = context, highlighted = false)
                    }
                }

                Text(
                    text = "Licensed under GNU GPL-3.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun CreditRow(
    item: CreditItem,
    context: Context,
    highlighted: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable { openUrl(context, item.url) },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = item.role,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Open link",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun LinkChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
