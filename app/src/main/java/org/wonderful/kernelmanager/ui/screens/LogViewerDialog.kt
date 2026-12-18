package org.wonderful.kernelmanager.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.wonderful.kernelmanager.data.KernelLogSource
import org.wonderful.kernelmanager.data.SystemDiagnostics

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogViewerScreen(
    onClose: () -> Unit,
    onCopied: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var source by remember { mutableStateOf(KernelLogSource.DMESG) }
    var rawText by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var errorsOnly by remember { mutableStateOf(false) }

    fun reload(src: KernelLogSource = source) {
        loading = true
        scope.launch {
            rawText = SystemDiagnostics.readLogs(src, maxLines = 450)
            loading = false
        }
    }

    LaunchedEffect(source) { reload(source) }

    val lines = remember(rawText, query, errorsOnly) {
        val q = query.trim().lowercase()
        rawText.lines().filter { line ->
            val low = line.lowercase()
            val matchErr = !errorsOnly ||
                "err" in low || "fail" in low || "warn" in low || "panic" in low ||
                "oops" in low || "bug:" in low || " e " in low || " f " in low
            val matchQ = q.isEmpty() || q in low
            matchErr && matchQ
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kernel & System Logs") },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText(source.label, lines.joinToString("\n")))
                            onCopied("Copied ${lines.size} log lines")
                        },
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy logs")
                    }
                    IconButton(onClick = { reload() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh logs")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (s in KernelLogSource.entries) {
                    FilterChip(
                        selected = source == s,
                        onClick = { source = s },
                        label = { Text(s.label) },
                    )
                }
                FilterChip(
                    selected = errorsOnly,
                    onClick = { errorsOnly = !errorsOnly },
                    label = { Text("Errors & Warnings") },
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                label = { Text("Filter (${lines.size} lines)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (loading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(lines) { line ->
                        val low = line.lowercase()
                        val col = when {
                            "panic" in low || "oops" in low || "error" in low || "err:" in low || "failed" in low || " e " in low || " f " in low ->
                                MaterialTheme.colorScheme.error
                            "warn" in low || " w " in low ->
                                Color(0xFFFFB300)
                            else ->
                                MaterialTheme.colorScheme.onSurface
                        }
                        Text(
                            text = line,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = col,
                        )
                    }
                }
            }
        }
    }
}
