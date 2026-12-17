package org.wonderful.kernelmanager.hardware

import org.wonderful.kernelmanager.root.RootShell
import org.wonderful.kernelmanager.root.WonderfulCtl

/**
 * Release channel of a Wonderful Kernel build.
 * Ordered from most to least trustworthy.
 */
enum class ReleaseChannel(val label: String) {
    STABLE("Stable"),
    BETA("Beta"),
    ALPHA("Alpha"),
    EXPERIMENTAL("Experimental"),
    NIGHTLY("Nightly"),
    UNKNOWN("Unknown");

    companion object {
        fun parse(raw: String?): ReleaseChannel = when (raw?.trim()?.lowercase()) {
            "stable", "release" -> STABLE
            "beta", "rc" -> BETA
            "alpha" -> ALPHA
            "experimental", "experiment", "exp", "testing", "test" -> EXPERIMENTAL
            "nightly", "ci", "canary" -> NIGHTLY
            else -> UNKNOWN
        }
    }
}

/**
 * Metadata a Wonderful Kernel build publishes about itself.
 *
 * Contract (see docs/BUILD_INFO.md): a plain `key=value` file, one pair per
 * line, `#` comments allowed. Unknown keys are kept in [extra]. Readers try
 * [SOURCES] in order and use the first that exists, so the kernel can expose it
 * from sysfs directly, or a root module/flasher can drop it under /data/adb.
 */
data class WonderfulBuildInfo(
    val version: String?,
    val channel: ReleaseChannel,
    val developer: String?,
    val buildDate: String?,
    val commit: String?,
    val variant: String?,
    val device: String?,
    val notes: String?,
    val url: String?,
    val source: String,
    val extra: Map<String, String> = emptyMap(),
) {
    /** `v2.3.0 · Stable`, or just whatever is known. */
    val shortLabel: String
        get() = listOfNotNull(
            version?.let { if (it.first().isDigit()) "v$it" else it },
            channel.takeIf { it != ReleaseChannel.UNKNOWN }?.label,
        ).joinToString(" · ")

    companion object {
        val SOURCES = listOf(
            "/data/adb/wonderful/build_info",
            "/sys/kernel/wonderful/build_info",
            "/proc/wonderful/build_info",
        )

        private val KNOWN = setOf(
            "version", "channel", "developer", "build_date", "commit",
            "variant", "device", "notes", "url",
        )

        fun parse(raw: String, source: String): WonderfulBuildInfo? {
            val kv = raw.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .mapNotNull { line ->
                    val i = line.indexOf('=')
                    if (i <= 0) null
                    else line.substring(0, i).trim().lowercase() to
                        line.substring(i + 1).trim().removeSurrounding("\"")
                }
                .filter { it.second.isNotEmpty() }
                .toMap()
            if (kv.isEmpty()) return null
            return WonderfulBuildInfo(
                version = kv["version"],
                channel = ReleaseChannel.parse(kv["channel"]),
                developer = kv["developer"],
                buildDate = kv["build_date"],
                commit = kv["commit"],
                variant = kv["variant"],
                device = kv["device"],
                notes = kv["notes"],
                url = kv["url"],
                source = source,
                extra = kv.filterKeys { it !in KNOWN },
            )
        }

        suspend fun read(): WonderfulBuildInfo? {
            WonderfulCtl.readBuildInfo()?.let { raw ->
                parse(raw, "kernel supercall (root-only)")?.let { return it }
            }
            for (path in SOURCES) {
                val raw = RootShell.readFile(path)?.takeIf { it.isNotBlank() } ?: continue
                parse(raw, path)?.let { return it }
            }
            return null
        }
    }
}

/** Splits a root manager's raw `-V` / `-v` output into a clean version + UAPI. */
internal fun parseRootVersion(raw: String?): Pair<String?, Int?> {
    val s = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null to null
    // ksud prints "ksud 3.4.2 (uapi: 4)" — uapi is the kernel<->userspace API level.
    val uapi = Regex("""uapi:?\s*(\d+)""", RegexOption.IGNORE_CASE).find(s)
        ?.groupValues?.get(1)?.toIntOrNull()
    val version = s
        .replace(Regex("""\(.*?\)"""), "")
        .replace(Regex("""^(ksud|apd|magisk)\s+""", RegexOption.IGNORE_CASE), "")
        .substringBefore(':') // "27.0:MAGISK:R", "3.4.2:KernelSU-Next"
        .trim()
        .takeIf { it.isNotEmpty() }
    return version to uapi
}
