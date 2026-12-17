package org.wonderful.kernelmanager.hardware

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import org.wonderful.kernelmanager.root.RootShell

/**
 * Sensitive per-device identifiers. Never collected during normal detection:
 * only read when the user explicitly asks to reveal them, never persisted and
 * never included in the copied device report.
 */
data class DeviceIdentifiers(
    val imeis: List<String>,
    val serial: String?,
    val oemSerial: String?,
    val wifiMac: String?,
    val bluetoothMac: String?,
    val androidId: String?,
)

object DeviceIdentifierReader {

    @SuppressLint("HardwareIds")
    suspend fun read(context: Context): DeviceIdentifiers {
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull()?.takeIf { it.isNotBlank() }

        if (!RootShell.isRootAvailable) {
            return DeviceIdentifiers(emptyList(), null, null, null, null, androidId)
        }

        // One round-trip. IPhoneSubInfo is a getter-only interface; transaction
        // numbers shift between Android releases, so probe the first few and
        // keep only answers that are valid 15-digit Luhn IMEIs.
        val out = RootShell.exec(
            """
            echo "SERIAL=$(getprop ro.serialno)"
            echo "BOOT_SERIAL=$(getprop ro.boot.serialno)"
            echo "OEM_SERIAL=$(getprop ril.serialnumber)"
            echo "PROP_IMEI=$(getprop persist.radio.imei) $(getprop ro.ril.oem.imei) $(getprop ril.imei)"
            echo "WIFI=$(cat /sys/class/net/wlan0/address 2>/dev/null)"
            echo "BT=$(settings get secure bluetooth_address 2>/dev/null)"
            for c in 1 2 3 4; do
              echo "SVC=$(service call iphonesubinfo ${'$'}c s16 com.android.shell 2>/dev/null | tr -d '\n')"
              for slot in 0 1; do
                echo "SVC=$(service call iphonesubinfo ${'$'}c i32 ${'$'}slot s16 com.android.shell 2>/dev/null | tr -d '\n')"
              done
            done
            """.trimIndent()
        ).stdout

        val imeis = linkedSetOf<String>()
        var serial: String? = null
        var bootSerial: String? = null
        var oemSerial: String? = null
        var wifi: String? = null
        var bt: String? = null

        for (line in out.lineSequence()) {
            val i = line.indexOf('=')
            if (i <= 0) continue
            val key = line.substring(0, i)
            val value = line.substring(i + 1).trim()
            when (key) {
                "SERIAL" -> serial = value.cleanId()
                "BOOT_SERIAL" -> bootSerial = value.cleanId()
                "OEM_SERIAL" -> oemSerial = value.cleanId()
                "PROP_IMEI" -> value.split(' ').filter(::isImei).forEach(imeis::add)
                "WIFI" -> wifi = value.cleanMac()
                "BT" -> bt = value.cleanMac()
                "SVC" -> parcelString(value)?.takeIf(::isImei)?.let(imeis::add)
            }
        }

        return DeviceIdentifiers(
            imeis = imeis.toList(),
            serial = serial ?: bootSerial,
            oemSerial = oemSerial?.takeIf { it != serial },
            wifiMac = wifi,
            bluetoothMac = bt,
            androidId = androidId,
        )
    }

    /** Extracts the ASCII payload from `service call` Parcel hex-dump output. */
    private fun parcelString(dump: String): String? {
        if (!dump.contains("Parcel(") || dump.contains("Exception", ignoreCase = true)) return null
        val text = Regex("'([^']*)'").findAll(dump).joinToString("") { it.groupValues[1] }
        return text.filter { it.isDigit() }.takeIf { it.length == 15 }
    }

    private fun isImei(s: String): Boolean {
        if (s.length != 15 || !s.all { it.isDigit() } || s.all { it == '0' }) return false
        var sum = 0
        for (idx in s.indices) {
            var d = s[idx] - '0'
            if (idx % 2 == 1) {
                d *= 2
                if (d > 9) d -= 9
            }
            sum += d
        }
        return sum % 10 == 0
    }

    private fun String.cleanId(): String? =
        trim().takeIf { it.isNotEmpty() && it != "unknown" && it.any { c -> c != '0' } }

    private fun String.cleanMac(): String? =
        trim().uppercase().takeIf {
            it.matches(Regex("([0-9A-F]{2}:){5}[0-9A-F]{2}")) && it != "02:00:00:00:00:00" && it != "00:00:00:00:00:00"
        }
}
