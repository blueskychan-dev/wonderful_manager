package org.wonderful.kernelmanager.data

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.wonderful.kernelmanager.root.RootShell
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipInputStream

enum class FlashTargetSlot {
    ACTIVE,
    INACTIVE,
}

data class KernelZipInspect(
    val displayName: String,
    val cachedZipPath: String,
    val sizeBytes: Long,
    val sha256: String,
    val kernelString: String?,
    val supportedDevices: List<String>,
    val doDeviceCheck: Boolean,
    val supportedVersions: String?,
    val hasBusybox: Boolean,
    val hasImage: Boolean,
    val hasDtb: Boolean,
    val deviceMatchesCurrent: Boolean,
    val isSlotDeviceZip: Boolean = false,
    val hardcodedSlotSelect: String? = null,
)

data class FlashOutcome(
    val success: Boolean,
    val exitCode: Int,
)

object KernelFlasher {
    private const val WORK_BASE = "/data/local/tmp/wonderful_ak3"

    /** Returns the opposite A/B slot suffix (`_a` <-> `_b`), or null on A-only devices. */
    fun oppositeSlot(activeSlot: String?): String? = when (activeSlot?.trim()?.lowercase(Locale.US)) {
        "_a", "a" -> "_b"
        "_b", "b" -> "_a"
        else -> null
    }

    /** Normalizes a slot string (`a` -> `_a`, `_b` -> `_b`), or null on A-only devices. */
    fun normalizeSlot(slot: String?): String? = when (slot?.trim()?.lowercase(Locale.US)) {
        "_a", "a" -> "_a"
        "_b", "b" -> "_b"
        else -> null
    }

    fun resolveTargetSlotSuffix(activeSlot: String?, targetSlot: FlashTargetSlot): String? {
        val norm = normalizeSlot(activeSlot) ?: return null
        return when (targetSlot) {
            FlashTargetSlot.ACTIVE -> norm
            FlashTargetSlot.INACTIVE -> oppositeSlot(norm)
        }
    }

    /**
     * Copies a user-picked SAF zip into app cache and inspects its AnyKernel3
     * metadata without executing anything.
     */
    suspend fun inspectZip(
        context: Context,
        uri: Uri,
        currentCodename: String,
    ): Result<KernelZipInspect> = withContext(Dispatchers.IO) {
        runCatching {
            val displayName = resolveDisplayName(context, uri) ?: "kernel.zip"
            val flashDir = File(context.cacheDir, "flasher").apply {
                if (exists()) deleteRecursively()
                mkdirs()
            }
            val cachedZip = File(flashDir, "kernel.zip")
            val digest = MessageDigest.getInstance("SHA-256")
            var totalBytes = 0L

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(cachedZip).use { out ->
                    val buf = ByteArray(32 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        digest.update(buf, 0, n)
                        totalBytes += n
                    }
                }
            } ?: error("Could not open selected archive")

            val sha256 = digest.digest().joinToString("") { "%02x".format(it) }

            var hasUpdateBinary = false
            var hasAnyKernelSh = false
            var hasBusybox = false
            var hasImage = false
            var hasDtb = false
            var anyKernelText = ""

            ZipInputStream(FileInputStream(cachedZip)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    val name = entry.name
                    when {
                        name == "META-INF/com/google/android/update-binary" -> {
                            hasUpdateBinary = true
                            File(flashDir, "update-binary").outputStream().use { zis.copyTo(it) }
                        }
                        name == "anykernel.sh" -> {
                            hasAnyKernelSh = true
                            anyKernelText = zis.readBytes().toString(Charsets.UTF_8)
                        }
                        name == "tools/busybox" -> {
                            hasBusybox = true
                            File(flashDir, "busybox").outputStream().use { zis.copyTo(it) }
                        }
                        name.startsWith("Image") || name.endsWith("zImage") -> hasImage = true
                        name == "dtb" || name.endsWith(".dtb") -> hasDtb = true
                    }
                    zis.closeEntry()
                }
            }

            require(hasUpdateBinary && hasAnyKernelSh) {
                "Not a valid AnyKernel3 archive (missing update-binary or anykernel.sh)"
            }

            val kernelString = extractProp(anyKernelText, "kernel.string")
            val doDeviceCheck = extractProp(anyKernelText, "do.devicecheck") == "1"
            val supportedVersions = extractProp(anyKernelText, "supported.versions")
            val isSlotVal = extractScriptVar(anyKernelText, "is_slot_device")
                ?: extractScriptVar(anyKernelText, "IS_SLOT_DEVICE")
            val isSlotDeviceZip = isSlotVal == "1" || isSlotVal.equals("auto", ignoreCase = true)
            val hardcodedSlotSelect = extractScriptVar(anyKernelText, "slot_select")
                ?: extractScriptVar(anyKernelText, "SLOT_SELECT")
            val devices = Regex("^\\s*device\\.name\\d+=(.+)$", RegexOption.MULTILINE)
                .findAll(anyKernelText)
                .map { it.groupValues[1].trim().trim('"', '\'') }
                .filter { it.isNotEmpty() }
                .toList()

            val deviceMatches = !doDeviceCheck || devices.isEmpty() ||
                devices.any { it.equals(currentCodename, ignoreCase = true) }

            KernelZipInspect(
                displayName = displayName,
                cachedZipPath = cachedZip.absolutePath,
                sizeBytes = totalBytes,
                sha256 = sha256,
                kernelString = kernelString,
                supportedDevices = devices,
                doDeviceCheck = doDeviceCheck,
                supportedVersions = supportedVersions,
                hasBusybox = hasBusybox,
                hasImage = hasImage,
                hasDtb = hasDtb,
                deviceMatchesCurrent = deviceMatches,
                isSlotDeviceZip = isSlotDeviceZip,
                hardcodedSlotSelect = hardcodedSlotSelect,
            )
        }
    }

    /**
     * Executes an AnyKernel3 archive in live Android BOOTMODE as root and
     * streams every output line back to [onLine].
     *
     * When [targetSlot] is [FlashTargetSlot.INACTIVE] on an A/B device, exports
     * `SLOT_SELECT=inactive` (AnyKernel3's native inactive-slot flag for after-OTA
     * flashing) so `ak3-core.sh` flips `_a` <-> `_b` across every partition block.
     */
    suspend fun flashAnyKernelZip(
        context: Context,
        inspect: KernelZipInspect,
        targetSlot: FlashTargetSlot = FlashTargetSlot.ACTIVE,
        onLine: (String) -> Unit,
    ): FlashOutcome = withContext(Dispatchers.IO) {
        if (!RootShell.isRootAvailable) {
            onLine("ERROR: Root access is required to flash a kernel.")
            return@withContext FlashOutcome(false, -1)
        }

        val flashDir = File(context.cacheDir, "flasher")
        val updateBinary = File(flashDir, "update-binary")
        val busybox = File(flashDir, "busybox")
        val qZip = RootShell.shellQuote(inspect.cachedZipPath)
        val qUb = RootShell.shellQuote(updateBinary.absolutePath)
        val qBb = RootShell.shellQuote(busybox.absolutePath)
        val slotEnvLine = when (targetSlot) {
            FlashTargetSlot.INACTIVE -> """
                CUR_SLOT=${'$'}(getprop ro.boot.slot_suffix 2>/dev/null || true)
                case "${'$'}CUR_SLOT" in
                  _a) TARGET_SLOT="_b" ;;
                  _b) TARGET_SLOT="_a" ;;
                  *) echo "ERROR: Inactive slot requested, but device does not report an A/B slot (slot='${'$'}CUR_SLOT')."; exit 1 ;;
                esac
                if [ ! -e "/dev/block/by-name/boot${'$'}TARGET_SLOT" ] && [ ! -e "/dev/block/bootdevice/by-name/boot${'$'}TARGET_SLOT" ]; then
                  echo "ERROR: Inactive boot partition boot${'$'}TARGET_SLOT not found."
                  exit 1
                fi
                echo "==> A/B After-OTA mode: active=${'$'}CUR_SLOT -> targeting inactive slot ${'$'}TARGET_SLOT (SLOT_SELECT=inactive)"
                export SLOT_SELECT=inactive
            """.trimIndent()
            FlashTargetSlot.ACTIVE -> "unset SLOT_SELECT 2>/dev/null || true"
        }

        val script = """
            set -u
            WORK="$WORK_BASE"
            rm -rf "${'$'}WORK"
            mkdir -p "${'$'}WORK/bin" "${'$'}WORK/akhome"
            cp -f $qUb "${'$'}WORK/update-binary" || { echo "ERROR: failed to stage update-binary"; exit 1; }
            chmod 0755 "${'$'}WORK/update-binary"
            if [ -f $qBb ]; then
              cp -f $qBb "${'$'}WORK/bin/busybox"
              chmod 0755 "${'$'}WORK/bin/busybox"
              "${'$'}WORK/bin/busybox" --install -s "${'$'}WORK/bin" 2>/dev/null || true
            fi
            $slotEnvLine
            export PATH="${'$'}WORK/bin:/system/bin:/vendor/bin:${'$'}PATH"
            export AKHOME="${'$'}WORK/akhome"
            sh "${'$'}WORK/update-binary" 3 1 $qZip 2>&1
            RC=${'$'}?
            rm -rf "${'$'}WORK"
            exit ${'$'}RC
        """.trimIndent()

        var proc: Process? = null
        try {
            val pb = ProcessBuilder("su", "-c", script)
            pb.redirectErrorStream(true)
            proc = pb.start()

            BufferedReader(InputStreamReader(proc.inputStream)).use { reader ->
                while (true) {
                    val raw = reader.readLine() ?: break
                    val trimmed = raw.trimEnd()
                    when {
                        trimmed.startsWith("ui_print ") -> {
                            val msg = trimmed.removePrefix("ui_print ")
                            if (msg.isNotBlank()) onLine(msg)
                        }
                        trimmed == "ui_print" || trimmed.startsWith("progress ") || trimmed.startsWith("set_progress ") -> {
                            // Standard recovery protocol control lines
                        }
                        trimmed.isNotBlank() -> onLine(trimmed)
                    }
                }
            }
            val code = proc.waitFor()
            FlashOutcome(code == 0, code)
        } catch (t: Throwable) {
            onLine("ERROR: ${t.message ?: t::class.java.simpleName}")
            FlashOutcome(false, -1)
        } finally {
            runCatching { proc?.destroy() }
        }
    }

    /**
     * Backs up kernel partitions (`boot`, `vendor_kernel_boot`, `init_boot`, `dtbo`
     * if present) for either the [FlashTargetSlot.ACTIVE] or [FlashTargetSlot.INACTIVE]
     * slot to `Downloads/WonderfulBackups/<timestamp>[_slot]/`.
     */
    suspend fun backupBootPartitions(
        targetSlot: FlashTargetSlot = FlashTargetSlot.ACTIVE,
        onLine: (String) -> Unit,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(RootShell.isRootAvailable) { "Root access is required for partition backup" }
            val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
            val slotTag = if (targetSlot == FlashTargetSlot.INACTIVE) "-inactive" else ""
            val dlDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val outDir = File(dlDir, "WonderfulBackups/$stamp$slotTag").absolutePath
            val qOut = RootShell.shellQuote(outDir)
            val resolveSlotBlock = if (targetSlot == FlashTargetSlot.INACTIVE) {
                """
                CUR_SLOT=$(getprop ro.boot.slot_suffix 2>/dev/null || true)
                case "${'$'}CUR_SLOT" in
                  _a) SLOT="_b" ;;
                  _b) SLOT="_a" ;;
                  *) echo "ERROR: Device is not A/B (active slot='${'$'}CUR_SLOT')"; exit 1 ;;
                esac
                echo "Backing up INACTIVE slot ${'$'}SLOT (active is ${'$'}CUR_SLOT)"
                """.trimIndent()
            } else {
                """
                SLOT=$(getprop ro.boot.slot_suffix 2>/dev/null || true)
                [ -n "${'$'}SLOT" ] && echo "Backing up ACTIVE slot ${'$'}SLOT"
                """.trimIndent()
            }

            val cmd = """
                $resolveSlotBlock
                BYNAME="/dev/block/by-name"
                [ -d "${'$'}BYNAME" ] || BYNAME=$(find /dev/block/platform -type d -name by-name 2>/dev/null | head -n 1)
                mkdir -p $qOut || exit 1
                COUNT=0
                for PART in boot vendor_kernel_boot init_boot dtbo; do
                  DEV="${'$'}BYNAME/${'$'}{PART}${'$'}SLOT"
                  [ -e "${'$'}DEV" ] || [ -n "${'$'}SLOT" ] || DEV="${'$'}BYNAME/${'$'}PART"
                  if [ -e "${'$'}DEV" ]; then
                    if dd if="${'$'}DEV" of="$outDir/${'$'}{PART}${'$'}SLOT.img" bs=4M 2>/dev/null; then
                      SZ=$(stat -c %s "$outDir/${'$'}{PART}${'$'}SLOT.img" 2>/dev/null || echo 0)
                      echo "Backed up ${'$'}{PART}${'$'}SLOT.img (${'$'}((SZ / 1048576)) MB)"
                      COUNT=${'$'}((COUNT + 1))
                    else
                      echo "Warning: failed to read ${'$'}DEV"
                    fi
                  fi
                done
                [ "${'$'}COUNT" -gt 0 ] || exit 1
            """.trimIndent()

            val res = RootShell.exec(cmd)
            res.stdout.lineSequence().filter { it.isNotBlank() }.forEach(onLine)
            require(res.ok) { "Partition backup failed" }
            outDir
        }
    }

    suspend fun reboot(mode: String = ""): Boolean {
        if (!RootShell.isRootAvailable) return false
        val target = when (mode) {
            "bootloader" -> "bootloader"
            "recovery" -> "recovery"
            "fastboot" -> "fastboot"
            else -> ""
        }
        val cmd = if (target.isEmpty()) {
            "svc power reboot || /system/bin/reboot"
        } else {
            "svc power reboot $target || /system/bin/reboot $target"
        }
        return RootShell.exec(cmd).ok
    }

    private fun extractProp(script: String, key: String): String? {
        val m = Regex("^\\s*${Regex.escape(key)}=(.+)$", RegexOption.MULTILINE).find(script) ?: return null
        return m.groupValues[1].trim().trim('"', '\'').takeIf { it.isNotEmpty() }
    }

    private fun extractScriptVar(script: String, key: String): String? {
        val m = Regex("^\\s*${Regex.escape(key)}=([^;#\\s]+)", RegexOption.MULTILINE).find(script) ?: return null
        return m.groupValues[1].trim().trim('"', '\'').takeIf { it.isNotEmpty() }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
    }
}
