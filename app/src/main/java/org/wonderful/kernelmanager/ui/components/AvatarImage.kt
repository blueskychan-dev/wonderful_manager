package org.wonderful.kernelmanager.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

private object AvatarCache {
    private val memory = ConcurrentHashMap<String, ImageBitmap>()

    suspend fun load(context: Context, url: String): ImageBitmap? {
        memory[url]?.let { return it }
        return withContext(Dispatchers.IO) {
            val cacheDir = File(context.cacheDir, "avatars").apply { mkdirs() }
            val cacheFile = File(cacheDir, sha1Hex(url) + ".img")

            // 1) Try local disk cache first
            if (cacheFile.exists() && cacheFile.length() > 128L) {
                val bmp = runCatching {
                    BitmapFactory.decodeFile(cacheFile.absolutePath)?.asImageBitmap()
                }.getOrNull()
                if (bmp != null) {
                    memory[url] = bmp
                    return@withContext bmp
                }
            }

            // 2) Fetch from GitHub (follows 302 redirect to avatars.githubusercontent.com)
            val bytes = runCatching {
                var currentUrl = url
                var redirects = 0
                var conn: HttpURLConnection? = null
                try {
                    while (redirects < 5) {
                        conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                            instanceFollowRedirects = true
                            connectTimeout = 5000
                            readTimeout = 5000
                            setRequestProperty("User-Agent", "WonderfulManager/2.2")
                        }
                        val code = conn.responseCode
                        if (code in 300..399) {
                            val loc = conn.getHeaderField("Location") ?: break
                            conn.disconnect()
                            currentUrl = loc
                            redirects++
                            continue
                        }
                        if (code == HttpURLConnection.HTTP_OK) {
                            return@runCatching conn.inputStream.use { it.readBytes() }
                        }
                        break
                    }
                    null
                } finally {
                    conn?.disconnect()
                }
            }.getOrNull() ?: return@withContext null

            val bmp = runCatching {
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull() ?: return@withContext null

            runCatching { cacheFile.writeBytes(bytes) }
            memory[url] = bmp
            bmp
        }
    }

    private fun sha1Hex(text: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(text.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}

@Composable
fun GitHubAvatar(
    avatarUrl: String?,
    fallbackIcon: ImageVector,
    contentDescription: String,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var bitmap by remember(avatarUrl) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(avatarUrl) {
        if (!avatarUrl.isNullOrBlank()) {
            bitmap = AvatarCache.load(context, avatarUrl)
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        val img = bitmap
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(size * 0.55f),
            )
        }
    }
}
