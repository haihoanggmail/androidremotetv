package com.hachihi.remote.data

import org.json.JSONArray
import org.json.JSONObject
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Locale

object LanUtils {
    const val MAX_SCAN_HOSTS = 2048
    const val MAX_EXTRA_RANGES = 8

    fun isPrivateIpv4(ip: String): Boolean {
        val parts = ip.trim().split('.')
        if (parts.size != 4) return false
        val octets = parts.map { it.toIntOrNull() ?: return false }
        if (octets.any { it !in 0..255 }) return false
        val a = octets[0]
        val b = octets[1]
        return a == 10 ||
            (a == 172 && b in 16..31) ||
            (a == 192 && b == 168)
    }

    fun ipToLong(ip: String): Long {
        val parts = ip.trim().split('.')
        if (parts.size != 4) return -1L
        var result = 0L
        for (p in parts) {
            val n = p.toIntOrNull() ?: return -1L
            if (n !in 0..255) return -1L
            result = (result shl 8) or n.toLong()
        }
        return result
    }

    fun longToIp(value: Long): String {
        return "${(value ushr 24) and 0xFF}.${(value ushr 16) and 0xFF}.${(value ushr 8) and 0xFF}.${value and 0xFF}"
    }

    data class CidrRange(val networkLong: Long, val prefixLen: Int) {
        val mask: Long = if (prefixLen == 0) 0L else (-1L shl (32 - prefixLen)) and 0xFFFFFFFFL
        val start: Long = networkLong and mask
        val end: Long = start or (mask.inv() and 0xFFFFFFFFL)
        val cidrString: String = "${longToIp(start)}/$prefixLen"

        fun contains(ip: String): Boolean {
            val v = ipToLong(ip)
            return v in start..end
        }

        fun hosts(): List<String> {
            if (prefixLen == 32) return listOf(longToIp(start))
            if (prefixLen == 31) return listOf(longToIp(start), longToIp(end))
            val out = ArrayList<String>()
            var cur = start + 1
            val limit = end - 1
            while (cur <= limit && out.size < MAX_SCAN_HOSTS + 1) {
                out.add(longToIp(cur))
                cur++
            }
            return out
        }

        fun isPrivateSubnet(): Boolean {
            return isPrivateIpv4(longToIp(start)) && isPrivateIpv4(longToIp(end))
        }
    }

    data class LocalNetworkInfo(val ranges: List<CidrRange>, val ownIps: Set<String>)

    fun detectLocalNetworks(): LocalNetworkInfo {
        val ranges = LinkedHashSet<CidrRange>()
        val ownIps = LinkedHashSet<String>()
        try {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return LocalNetworkInfo(emptyList(), emptySet())
            for (iface in ifaces) {
                if (!iface.isUp || iface.isLoopback) continue
                for (addr in iface.interfaceAddresses) {
                    val inet = addr.address
                    if (inet is Inet4Address && !inet.isLoopbackAddress) {
                        val ip = inet.hostAddress ?: continue
                        if (!isPrivateIpv4(ip)) continue
                        ownIps.add(ip)
                        val prefix = addr.networkPrefixLength.toInt().coerceIn(24, 32)
                        val ipLong = ipToLong(ip)
                        val mask = (-1L shl (32 - prefix)) and 0xFFFFFFFFL
                        ranges.add(CidrRange(ipLong and mask, prefix))
                    }
                }
            }
        } catch (_: Exception) {
            // Best-effort network enumeration
        }
        return LocalNetworkInfo(ranges.sortedBy { it.cidrString }, ownIps)
    }

    fun getPrimaryLocalIp(): String? {
        val info = detectLocalNetworks()
        return info.ownIps.firstOrNull { it.startsWith("192.168.") }
            ?: info.ownIps.firstOrNull()
    }

    fun parseExtraRanges(rawRanges: List<String>): Pair<List<CidrRange>, List<String>> {
        val cleaned = rawRanges.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.size > MAX_EXTRA_RANGES) {
            return emptyList<CidrRange>() to listOf("Chỉ nhập tối đa $MAX_EXTRA_RANGES dải mạng")
        }
        val valid = LinkedHashSet<CidrRange>()
        val errors = mutableListOf<String>()
        for (raw in cleaned) {
            val candidate = if ('/' in raw) raw else "$raw/24"
            val parts = candidate.split('/')
            if (parts.size != 2) {
                errors.add("$raw: không đúng định dạng, ví dụ 192.168.1.0/24")
                continue
            }
            val ipVal = ipToLong(parts[0])
            val prefix = parts[1].toIntOrNull()
            if (ipVal < 0 || prefix == null || prefix !in 0..32) {
                errors.add("$raw: không đúng định dạng, ví dụ 192.168.1.0/24")
                continue
            }
            val range = CidrRange(ipVal, prefix)
            if (!range.isPrivateSubnet()) {
                errors.add("$raw: chỉ nhận IPv4 riêng (192.168.x, 10.x, 172.16-31.x)")
            } else if (prefix < 21) {
                errors.add("$raw: dải quá lớn, tối đa /21")
            } else {
                valid.add(range)
            }
        }
        return valid.toList() to errors
    }

    data class ScanBatch(val network: String, val scope: String, val hosts: List<String>)

    fun planScan(
        local: LocalNetworkInfo,
        extra: List<CidrRange>
    ): Pair<List<ScanBatch>, List<String>> {
        val seen = local.ownIps.toMutableSet()
        val batches = mutableListOf<ScanBatch>()
        var total = 0

        for (r in local.ranges) {
            val hosts = r.hosts().filter { isPrivateIpv4(it) && seen.add(it) }
            total += hosts.size
            batches.add(ScanBatch(r.cidrString, "local", hosts))
        }
        for (r in extra) {
            val hosts = r.hosts().filter { isPrivateIpv4(it) && seen.add(it) }
            total += hosts.size
            batches.add(ScanBatch(r.cidrString, "extra", hosts))
        }
        val warnings = mutableListOf<String>()
        if (total > MAX_SCAN_HOSTS) {
            if (extra.isNotEmpty()) {
                throw IllegalArgumentException("Có $total IP cần quét, vượt giới hạn $MAX_SCAN_HOSTS. Hãy bỏ bớt dải hoặc chia lượt.")
            }
            var remaining = MAX_SCAN_HOSTS
            val trimmed = batches.map { b ->
                val slice = b.hosts.take(remaining)
                remaining -= slice.size
                b.copy(hosts = slice)
            }
            warnings.add("Mạng LAN vượt $MAX_SCAN_HOSTS IP; chỉ quét $MAX_SCAN_HOSTS địa chỉ đầu.")
            return trimmed to warnings
        }
        return batches to warnings
    }

    fun normalizeMac(value: String?): String {
        if (value.isNullOrBlank()) return ""
        var v = value.trim().take(40).replace('-', ':').lowercase(Locale.ROOT)
        if (Regex("^[0-9a-f]{12}$").matches(v)) {
            v = v.chunked(2).joinToString(":")
        }
        if (!Regex("^(?:[0-9a-f]{2}:){5}[0-9a-f]{2}$").matches(v)) return ""
        if (v == "00:00:00:00:00:00") return ""
        val firstOctet = v.substring(0, 2).toInt(16)
        if ((firstOctet and 1) != 0) return "" // reject multicast MAC
        return v
    }

    private val OUI_VENDORS: Map<String, String> = mapOf(
        // Samsung
        "00:07:ab" to "Samsung", "00:12:fb" to "Samsung", "00:15:99" to "Samsung", "00:16:32" to "Samsung",
        "00:1d:25" to "Samsung", "00:23:39" to "Samsung", "00:26:37" to "Samsung", "08:08:c2" to "Samsung",
        "14:49:e0" to "Samsung", "28:39:5e" to "Samsung", "34:23:ba" to "Samsung", "40:16:3b" to "Samsung",
        "50:85:69" to "Samsung", "5c:49:7d" to "Samsung", "64:b3:10" to "Samsung", "68:27:37" to "Samsung",
        "78:47:1d" to "Samsung", "80:18:a7" to "Samsung", "84:25:db" to "Samsung", "90:f1:aa" to "Samsung",
        "98:83:89" to "Samsung", "a0:82:1f" to "Samsung", "b0:c5:54" to "Samsung", "bc:72:b1" to "Samsung",
        "c0:bd:d1" to "Samsung", "cc:07:ab" to "Samsung", "d0:66:7b" to "Samsung", "e4:7c:f9" to "Samsung",
        "f4:7b:5e" to "Samsung", "fc:f1:36" to "Samsung",
        // LG
        "00:1c:62" to "LG", "00:1e:75" to "LG", "00:22:a9" to "LG", "00:e0:91" to "LG",
        "10:68:3f" to "LG", "14:c9:13" to "LG", "20:3d:bd" to "LG", "28:39:26" to "LG",
        "30:cd:a7" to "LG", "38:8c:50" to "LG", "40:b0:fa" to "LG", "58:fd:b1" to "LG",
        "64:99:5d" to "LG", "70:91:8f" to "LG", "78:5d:c8" to "LG", "88:c9:d0" to "LG",
        "a0:39:f7" to "LG", "a8:23:fe" to "LG", "b4:e6:2a" to "LG", "c4:36:6c" to "LG",
        "cc:2d:8c" to "LG", "e8:5b:5b" to "LG", "f8:0c:f3" to "LG",
        // Sony
        "00:01:4a" to "Sony", "00:13:a9" to "Sony", "00:1d:ba" to "Sony", "00:24:be" to "Sony",
        "04:5d:4b" to "Sony", "10:4f:a8" to "Sony", "28:0d:fc" to "Sony", "30:f9:ed" to "Sony",
        "54:42:49" to "Sony", "70:9e:29" to "Sony", "ac:9b:0a" to "Sony", "d8:d4:3c" to "Sony",
        "f0:bf:97" to "Sony", "fc:0f:e6" to "Sony",
        // TCL / TTE / Hisense / Skyworth
        "00:1e:c0" to "TCL", "28:56:5a" to "TCL", "44:6d:57" to "TCL", "68:39:43" to "TCL",
        "74:37:3b" to "TCL", "a8:8c:3e" to "TCL", "d4:6a:91" to "TCL", "dc:cd:2f" to "TCL",
        "00:0d:f0" to "Hisense", "24:4c:e3" to "Hisense", "5c:c3:07" to "Hisense", "80:6a:00" to "Hisense",
        "a0:f4:79" to "Hisense", "c8:a8:23" to "Hisense",
        // Xiaomi
        "00:9e:c8" to "Xiaomi", "0c:1d:af" to "Xiaomi", "14:f6:5a" to "Xiaomi", "18:59:36" to "Xiaomi",
        "28:6c:07" to "Xiaomi", "34:ce:00" to "Xiaomi", "50:64:2b" to "Xiaomi", "64:09:80" to "Xiaomi",
        "78:11:dc" to "Xiaomi", "8c:be:be" to "Xiaomi", "9c:99:a0" to "Xiaomi", "b0:e2:35" to "Xiaomi",
        "d4:97:0b" to "Xiaomi", "f8:a4:5f" to "Xiaomi",
        // Roku
        "00:0d:4b" to "Roku", "08:05:81" to "Roku", "10:59:32" to "Roku", "20:ef:bd" to "Roku",
        "84:ea:ed" to "Roku", "b0:a7:37" to "Roku", "b8:3e:59" to "Roku", "c8:3a:6b" to "Roku",
        "cc:6d:a0" to "Roku", "d0:4d:2c" to "Roku", "d8:31:34" to "Roku",
        // Google / NVIDIA / Apple / Amazon
        "18:b4:30" to "Google", "30:fd:38" to "Google", "44:07:0b" to "Google", "54:60:09" to "Google",
        "6c:ad:f8" to "Google", "a4:77:33" to "Google", "d8:6c:63" to "Google", "f4:f5:d8" to "Google",
        "00:04:4b" to "NVIDIA", "48:b0:2d" to "NVIDIA",
        "00:03:93" to "Apple", "00:17:f2" to "Apple", "18:af:61" to "Apple", "28:cf:e9" to "Apple",
        "70:56:81" to "Apple", "a8:20:66" to "Apple", "c8:69:cd" to "Apple", "d0:03:4b" to "Apple",
        "00:fc:8b" to "Amazon", "0c:47:c9" to "Amazon", "34:d2:70" to "Amazon", "44:65:0d" to "Amazon",
        "50:f5:da" to "Amazon", "68:37:e9" to "Amazon", "74:c2:46" to "Amazon", "84:d6:d0" to "Amazon",
        "a0:02:dc" to "Amazon", "fc:65:de" to "Amazon",
        // Philips / Panasonic / Vizio
        "00:00:f0" to "Philips", "00:17:88" to "Philips", "00:90:3e" to "Philips", "1c:5a:6b" to "Philips",
        "00:0b:97" to "Panasonic", "00:80:45" to "Panasonic", "04:20:9a" to "Panasonic", "20:c6:eb" to "Panasonic",
        "60:5b:b4" to "Panasonic", "b0:52:16" to "Panasonic",
        "00:19:9d" to "Vizio", "2c:64:1f" to "Vizio", "70:2f:97" to "Vizio", "a4:8d:3b" to "Vizio",
        "b0:39:56" to "Vizio"
    )

    fun lookupVendorByMac(mac: String?): String {
        val norm = normalizeMac(mac)
        if (norm.length < 8) return ""
        return OUI_VENDORS[norm.substring(0, 8)].orEmpty()
    }

    /** Best-effort ARP lookup (restricted on Android 10+ SELinux, returns empty string if blocked). */
    fun readArpMac(ip: String): String {
        if (!isPrivateIpv4(ip)) return ""
        return try {
            val f = java.io.File("/proc/net/arp")
            if (!f.canRead()) return ""
            f.useLines { lines ->
                lines.drop(1).firstNotNullOfOrNull { line ->
                    val cols = line.trim().split(Regex("\\s+"))
                    if (cols.size >= 4 && cols[0] == ip) {
                        normalizeMac(cols[3]).ifEmpty { null }
                    } else null
                }.orEmpty()
            }
        } catch (_: Exception) {
            ""
        }
    }

    /** Sends a Wake-on-LAN Magic Packet (UDP port 9) to both the device's /24 broadcast and 255.255.255.255. */
    fun sendWakeOnLan(mac: String, targetIp: String = ""): Boolean {
        val norm = normalizeMac(mac)
        if (norm.isEmpty()) return false
        val macBytes = norm.split(':').map { it.toInt(16).toByte() }.toByteArray()
        val packet = ByteArray(6 + 16 * 6)
        for (i in 0 until 6) packet[i] = 0xFF.toByte()
        for (i in 0 until 16) {
            System.arraycopy(macBytes, 0, packet, 6 + i * 6, 6)
        }
        val targets = linkedSetOf("255.255.255.255")
        if (isPrivateIpv4(targetIp)) {
            val parts = targetIp.trim().split('.')
            if (parts.size == 4) {
                targets.add("${parts[0]}.${parts[1]}.${parts[2]}.255")
            }
        }
        var sent = false
        java.net.DatagramSocket().use { socket ->
            socket.broadcast = true
            for (addr in targets) {
                for (port in listOf(9, 7)) {
                    try {
                        val inet = java.net.InetAddress.getByName(addr)
                        socket.send(java.net.DatagramPacket(packet, packet.size, inet, port))
                        sent = true
                    } catch (_: Exception) {}
                }
            }
        }
        return sent
    }

    fun buildScanReportCsv(report: ScanReport): String {
        val headers = listOf(
            "ip", "name", "brand", "model", "device_kind", "confidence_level",
            "confidence_score", "os_platform", "mac", "mac_source", "reported_macs",
            "ports", "verified_protocols", "sources", "hostname", "net", "scope",
            "mode", "added", "last_seen"
        )
        fun escapeCell(raw: Any?): String {
            var s = when (raw) {
                is List<*> -> raw.joinToString(" | ")
                null -> ""
                else -> raw.toString()
            }
            // Excel formula neutralization matching index.html scanReportCSV
            if (Regex("^[\\s]*[=+@-]|^[\\t\\r\\n]").containsMatchIn(s)) {
                s = "'$s"
            }
            return "\"" + s.replace("\"", "\"\"") + "\""
        }
        val sb = StringBuilder("\uFEFF")
        sb.append(headers.joinToString(",")).append("\r\n")
        val all = report.devices + report.reportOthers
        for (d in all) {
            val row = listOf(
                d.ip, d.name, d.brand, d.model, d.deviceKind, d.confidenceLevel,
                d.confidenceScore, d.osPlatform, d.mac, d.macSource, d.reportedMacs,
                d.ports, d.verifiedProtocols, d.sources, d.hostname, d.network, d.scope,
                d.mode?.id ?: "", d.added, d.lastSeen
            )
            sb.append(row.joinToString(",") { escapeCell(it) }).append("\r\n")
        }
        return sb.toString()
    }

    fun buildScanReportJson(report: ScanReport): String {
        fun deviceToJson(d: DiscoveredDevice): JSONObject = JSONObject().apply {
            put("ip", d.ip)
            put("name", d.name)
            put("brand", d.brand)
            put("model", d.model)
            put("device_kind", d.deviceKind)
            put("confidence_level", d.confidenceLevel)
            put("confidence_score", d.confidenceScore)
            put("os_platform", d.osPlatform)
            put("mac", d.mac)
            put("mac_source", d.macSource)
            put("reported_macs", JSONArray(d.reportedMacs))
            put("ports", JSONArray(d.ports))
            put("verified_protocols", JSONArray(d.verifiedProtocols))
            put("sources", JSONArray(d.sources))
            put("hostname", d.hostname)
            put("net", d.network)
            put("scope", d.scope)
            put("mode", d.mode?.id ?: JSONObject.NULL)
            put("added", d.added)
            put("last_seen", d.lastSeen)
        }
        return JSONObject().apply {
            put("generated_at", report.generatedAtIso)
            put("networks", JSONArray(report.networks))
            put("scanned", report.scannedCount)
            put("seconds", report.durationSeconds)
            put("alive", report.aliveCount)
            put("warnings", JSONArray(report.warnings))
            put("scan_summary", JSONArray().apply {
                for (s in report.summary) {
                    put(JSONObject().apply {
                        put("network", s.network)
                        put("scope", s.scope)
                        put("scanned", s.scanned)
                        put("detected", s.detected)
                    })
                }
            })
            put("devices", JSONArray().apply { report.devices.forEach { put(deviceToJson(it)) } })
            put("others", JSONArray().apply { report.reportOthers.forEach { put(deviceToJson(it)) } })
        }.toString(2)
    }
}
