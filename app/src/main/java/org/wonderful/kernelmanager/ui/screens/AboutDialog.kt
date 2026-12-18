package org.wonderful.kernelmanager.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneIphone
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
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.wonderful.kernelmanager.BuildConfig
import org.wonderful.kernelmanager.R
import org.wonderful.kernelmanager.ui.components.GitHubAvatar

private data class CreditItem(
    val name: String,
    val role: String,
    val url: String,
    val githubAvatarUrl: String?,
    val fallbackIcon: ImageVector,
    val drawableRes: Int? = null,
)

private val upstreamCredits = listOf(
    CreditItem(
        name = "Sultan Alsawaf (kerneltoast)",
        role = "Tensynos kernel optimizations & CASS scheduler",
        url = "https://github.com/kerneltoast/android_kernel_google_tensynos",
        githubAvatarUrl = "https://github.com/kerneltoast.png?size=128",
        fallbackIcon = Icons.Rounded.Memory,
    ),
    CreditItem(
        name = "Ante0",
        role = "Android 17 CP4A-LTS tensynos rebase & Pixel tooling",
        url = "https://github.com/Ante0/android_kernel_google_tensynos",
        githubAvatarUrl = "https://github.com/Ante0.png?size=128",
        fallbackIcon = Icons.Rounded.Code,
    ),
    CreditItem(
        name = "KernelSU-Next (rifsxd)",
        role = "Kernel-based root framework, UAPI & SUSFS icon",
        url = "https://github.com/KernelSU-Next/KernelSU-Next",
        githubAvatarUrl = "https://github.com/KernelSU-Next.png?size=128",
        fallbackIcon = Icons.Rounded.AdminPanelSettings,
        drawableRes = R.drawable.ic_ksu_next,
    ),
    CreditItem(
        name = "weishu (tiann)",
        role = "KernelSU & iDroid native iOS compatibility layer",
        url = "https://github.com/tiann/iDroid",
        githubAvatarUrl = "https://github.com/tiann.png?size=128",
        fallbackIcon = Icons.Rounded.PhoneIphone,
    ),
    CreditItem(
        name = "simonpunk (SUSFS)",
        role = "Kernel-level root & mount hiding subsystem",
        url = "https://gitlab.com/simonpunk/susfs4ksu",
        githubAvatarUrl = null,
        fallbackIcon = Icons.Rounded.VisibilityOff,
        drawableRes = R.drawable.ic_susfs,
    ),
    CreditItem(
        name = "maxsteeel (NoMount)",
        role = "Mountless VFS path redirection subsystem",
        url = "https://github.com/maxsteeel/nomount",
        githubAvatarUrl = "https://github.com/maxsteeel.png?size=128",
        fallbackIcon = Icons.Rounded.LayersClear,
    ),
    CreditItem(
        name = "ravindu644 (Droidspaces-OSS)",
        role = "Android Linux container runtime support",
        url = "https://github.com/ravindu644/Droidspaces-OSS",
        githubAvatarUrl = "https://github.com/ravindu644.png?size=128",
        fallbackIcon = Icons.Rounded.ViewInAr,
    ),
    CreditItem(
        name = "Google BBR Team",
        role = "BBRv3 congestion control & TCP PLB",
        url = "https://github.com/google/bbr",
        githubAvatarUrl = "https://github.com/google.png?size=128",
        fallbackIcon = Icons.Rounded.Speed,
    ),
    CreditItem(
        name = "osm0sis & topjohnwu",
        role = "AnyKernel3 installer & magiskboot tooling",
        url = "https://github.com/osm0sis/AnyKernel3",
        githubAvatarUrl = "https://github.com/osm0sis.png?size=128",
        fallbackIcon = Icons.Rounded.SystemUpdate,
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
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(72.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_wonderful_logo),
                        contentDescription = "Wonderful Kernel Manager icon",
                        modifier = Modifier
                            .padding(10.dp)
                            .clip(MaterialTheme.shapes.medium),
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Wonderful Kernel Manager",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • ${BuildConfig.APPLICATION_ID}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Kernel manager, deep hardware telemetry, and AnyKernel3 flasher for Wonderful Kernel.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider()

                // Lead Developer card with GitHub avatar
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Lead Developer",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { openUrl(context, "https://github.com/blueskychan-dev") },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            GitHubAvatar(
                                avatarUrl = "https://github.com/blueskychan-dev.png?size=256",
                                fallbackIcon = Icons.Rounded.Person,
                                contentDescription = "Phapoom Saksri GitHub avatar",
                                size = 48.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Phapoom Saksri",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "@blueskychan-dev",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "Lead Developer • Wonderful Kernel & Manager",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open GitHub profile",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                HorizontalDivider()

                // Dedicated Source Code section
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Source Code",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    SourceRepoRow(
                        title = "Wonderful Kernel Manager",
                        repoPath = "wonderful-mobile/wonderful_manager",
                        iconPainter = painterResource(id = R.drawable.ic_github),
                        onClick = { openUrl(context, "https://github.com/wonderful-mobile/wonderful_manager") },
                    )
                    SourceRepoRow(
                        title = "Wonderful Pixel Kernel",
                        repoPath = "wonderful-mobile/android_kernel_google_zumapro",
                        iconPainter = painterResource(id = R.drawable.ic_linux),
                        onClick = { openUrl(context, "https://github.com/wonderful-mobile/android_kernel_google_zumapro") },
                    )
                    SourceRepoRow(
                        title = "Wonderful Exynos 9810 Kernel",
                        repoPath = "wonderful-mobile/android_kernel_samsung_exynos9810",
                        iconPainter = painterResource(id = R.drawable.ic_linux),
                        onClick = { openUrl(context, "https://github.com/wonderful-mobile/android_kernel_samsung_exynos9810") },
                    )
                }

                HorizontalDivider()

                // Credits & Upstream Projects (with GitHub avatars / brand icons)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Credits & Upstream Projects",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    for (credit in upstreamCredits) {
                        CreditRow(item = credit, context = context)
                    }
                }

                Text(
                    text = "Open Source • GNU GPL-3.0",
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
private fun SourceRepoRow(
    title: String,
    repoPath: String,
    iconPainter: Painter,
    onClick: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = iconPainter,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = repoPath,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Open repository",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun CreditRow(
    item: CreditItem,
    context: Context,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { openUrl(context, item.url) },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (item.githubAvatarUrl != null) {
                GitHubAvatar(
                    avatarUrl = item.githubAvatarUrl,
                    fallbackIcon = item.fallbackIcon,
                    contentDescription = item.name,
                    size = 34.dp,
                )
            } else if (item.drawableRes != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(id = item.drawableRes),
                            contentDescription = item.name,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            } else {
                Icon(
                    imageVector = item.fallbackIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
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

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
