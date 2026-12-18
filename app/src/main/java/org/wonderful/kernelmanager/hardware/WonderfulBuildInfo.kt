package org.wonderful.kernelmanager.hardware

import android.util.Base64
import org.wonderful.kernelmanager.root.RootShell
import org.wonderful.kernelmanager.root.WonderfulCtl
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

/**
 * Release channel of a Wonderful Kernel build.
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

enum class BuildSignatureStatus {
    VERIFIED,
    INVALID,
    UNKNOWN_KEY,
    UNSIGNED,
}

data class TrustedMaintainer(
    val keyId: String,
    val name: String,
    val github: String,
    /** Base64-encoded X.509 SPKI P-256 (prime256v1) public key, or null until configured. */
    val spkiBase64: String? = null,
) {
    val githubUrl: String get() = "https://github.com/$github"
}

/**
 * Pinned maintainer public keys used to verify `build_info` ECDSA-P256 signatures.
 * See docs/BUILD_INFO.md for generating a keypair and signing builds.
 */
object TrustedMaintainers {
    private val all = listOf(
        TrustedMaintainer(
            keyId = "blueskychan-dev",
            name = "Phapoom Saksri",
            github = "blueskychan-dev",
            spkiBase64 = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAE663Vdz5SWqCle8gZfq2R/cvW67cf8Ebsx+WMe0EbresZF4rIayaRqcY2oyq2AEDBEdsKXqnuL0Cedc+qaV8V4A==",
        ),
    )

    fun find(keyId: String?): TrustedMaintainer? {
        val norm = keyId?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
        return all.firstOrNull { it.keyId.equals(norm, ignoreCase = true) }
    }
}

/**
 * Metadata a Wonderful Kernel build publishes about itself.
 *
 * Contract (see docs/BUILD_INFO.md): plain `key=value` lines, `#` comments allowed.
 * Optional `key_id` + `signature` carry a Base64 DER `SHA256withECDSA` signature over
 * the canonical sorted lines of [SIGNED_KEYS].
 */
data class WonderfulBuildInfo(
    val version: String?,
    val channel: ReleaseChannel,
    val developer: String?,
    val github: String?,
    val buildDate: String?,
    val commit: String?,
    val variant: String?,
    val device: String?,
    val notes: String?,
    val url: String?,
    val keyId: String?,
    val signature: String?,
    val signatureStatus: BuildSignatureStatus,
    val verifiedMaintainer: TrustedMaintainer?,
    val source: String,
    val extra: Map<String, String> = emptyMap(),
) {
    /** Formatted version with leading `v` when numeric, e.g. `v2.5.0`. */
    val formattedVersion: String?
        get() = version?.takeIf { it.isNotBlank() }?.let { if (it.first().isDigit()) "v$it" else it }

    /** `v2.5.0 · Experimental`, or whatever is known. */
    val shortLabel: String
        get() = listOfNotNull(
            formattedVersion,
            channel.takeIf { it != ReleaseChannel.UNKNOWN }?.label,
        ).joinToString(" · ")

    val isSignedAndVerified: Boolean
        get() = signatureStatus == BuildSignatureStatus.VERIFIED && verifiedMaintainer != null

    /** Maintainer display name (prefers verified maintainer record when signed). */
    val displayDeveloper: String?
        get() = verifiedMaintainer?.name ?: developer

    /** GitHub profile URL inferred from verified maintainer, `github=`, or `developer=Name (handle)`. */
    val githubHandle: String?
        get() {
            verifiedMaintainer?.github?.let { return it }
            github?.trim()?.removePrefix("@")?.takeIf { it.isNotEmpty() }?.let { return it }
            val dev = developer ?: return null
            val paren = Regex("""\(@?([A-Za-z0-9](?:[A-Za-z0-9-]{0,37}[A-Za-z0-9])?)\)""").find(dev)
            if (paren != null) return paren.groupValues[1]
            val u = url ?: return null
            val gh = Regex("""https?://github\.com/([A-Za-z0-9](?:[A-Za-z0-9-]{0,37}[A-Za-z0-9])?)(?:/|$)""", RegexOption.IGNORE_CASE).find(u)
            return gh?.groupValues?.get(1)
        }

    val githubUrl: String?
        get() = githubHandle?.let { "https://github.com/$it" }

    companion object {
        val SOURCES = listOf(
            "/data/adb/wonderful/build_info",
            "/sys/kernel/wonderful/build_info",
            "/proc/wonderful/build_info",
        )

        private val KNOWN = setOf(
            "version", "channel", "developer", "github", "build_date", "commit",
            "variant", "device", "notes", "url", "key_id", "signature",
        )

        val SIGNED_KEYS = listOf(
            "build_date", "channel", "commit", "developer", "device", "github", "variant", "version",
        )

        fun canonicalPayload(kv: Map<String, String>): String = buildString {
            for (k in SIGNED_KEYS) {
                val v = kv[k] ?: continue
                append(k).append('=').append(v).append('\n')
            }
        }

        private fun verify(kv: Map<String, String>): Pair<BuildSignatureStatus, TrustedMaintainer?> {
            val sigB64 = kv["signature"]?.takeIf { it.isNotBlank() }
                ?: return BuildSignatureStatus.UNSIGNED to null
            val maintainer = TrustedMaintainers.find(kv["key_id"])
                ?: return BuildSignatureStatus.UNKNOWN_KEY to null
            val spkiB64 = maintainer.spkiBase64?.takeIf { it.isNotBlank() }
                ?: return BuildSignatureStatus.UNKNOWN_KEY to null
            return try {
                val spki = Base64.decode(spkiB64, Base64.DEFAULT)
                val sigBytes = Base64.decode(sigB64, Base64.DEFAULT)
                val pubKey = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(spki))
                val verifier = Signature.getInstance("SHA256withECDSA")
                verifier.initVerify(pubKey)
                verifier.update(canonicalPayload(kv).toByteArray(Charsets.UTF_8))
                if (verifier.verify(sigBytes)) {
                    BuildSignatureStatus.VERIFIED to maintainer
                } else {
                    BuildSignatureStatus.INVALID to null
                }
            } catch (_: Throwable) {
                BuildSignatureStatus.INVALID to null
            }
        }

        fun parse(raw: String, source: String): WonderfulBuildInfo? {
            val kv = raw.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .mapNotNull { line ->
                    val i = line.indexOf('=')
                    if (i <= 0) null
                    else {
                        val k = line.substring(0, i).trim().lowercase()
                        val v = line.substring(i + 1).trim().removeSurrounding("\"")
                        if (k.matches(Regex("[a-z0-9_]+")) && v.isNotEmpty()) k to v else null
                    }
                }
                .toMap()
            if (kv.isEmpty()) return null
            val (sigStatus, maintainer) = verify(kv)
            return WonderfulBuildInfo(
                version = kv["version"],
                channel = ReleaseChannel.parse(kv["channel"]),
                developer = kv["developer"],
                github = kv["github"],
                buildDate = kv["build_date"],
                commit = kv["commit"],
                variant = kv["variant"],
                device = kv["device"],
                notes = kv["notes"],
                url = kv["url"],
                keyId = kv["key_id"],
                signature = kv["signature"],
                signatureStatus = sigStatus,
                verifiedMaintainer = maintainer,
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
    val uapi = Regex("""uapi:?\s*(\d+)""", RegexOption.IGNORE_CASE).find(s)
        ?.groupValues?.get(1)?.toIntOrNull()
    val version = s
        .replace(Regex("""\(.*?\)"""), "")
        .replace(Regex("""^(ksud|apd|magisk)\s+""", RegexOption.IGNORE_CASE), "")
        .substringBefore(':')
        .trim()
        .takeIf { it.isNotEmpty() }
    return version to uapi
}
