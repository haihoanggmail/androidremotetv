package com.hachihi.remote.brands

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/** Vizio SmartCast (HTTPS JSON cổng 7345, dự phòng 9000). Cần AUTH token nếu TV yêu cầu ghép đôi. */
class VizioDriver(private val ip: String, private val port: Int = 7345) : BrandDriver {
    override val brand = Brand.VIZIO
    private var activePort: Int = port
    private var authToken: String = ""

    override suspend fun connect(credential: String?): BrandResult = io {
        authToken = credential?.trim().orEmpty()
        for (p in listOf(port, 7345, 9000).distinct()) {
            val code = runCatching {
                val req = Request.Builder()
                    .url("https://$ip:$p/state/device/power_mode")
                    .apply { if (authToken.isNotEmpty()) header("AUTH", authToken) }
                    .build()
                LanHttp.client.newCall(req).execute().use { it.code }
            }.getOrDefault(-1)
            if (code in 200..299) {
                activePort = p
                return@io BrandResult.Ok(authToken.ifBlank { null })
            }
            if (code == 401 || code == 403) {
                activePort = p
                return@io BrandResult.NeedsUserAction("Vizio cần AUTH token: mở mục Thiết bị → nhập Token ghép đôi")
            }
        }
        BrandResult.Fail("Không kết nối được Vizio SmartCast (cổng 7345/9000)")
    }

    override suspend fun send(key: RemoteKey): BrandResult {
        val pair = KEYS[key] ?: return BrandResult.Fail("Vizio chưa hỗ trợ phím này")
        val payload = JSONObject().put(
            "KEYLIST",
            JSONArray().put(
                JSONObject()
                    .put("CODESET", pair.first)
                    .put("CODE", pair.second)
                    .put("ACTION", "KEYPRESS")
            )
        )
        return io {
            runCatching {
                val req = Request.Builder()
                    .url("https://$ip:$activePort/key_command/")
                    .apply { if (authToken.isNotEmpty()) header("AUTH", authToken) }
                    .put(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()
                LanHttp.client.newCall(req).execute().use {
                    when (it.code) {
                        in 200..299 -> BrandResult.Ok()
                        401, 403 -> BrandResult.Fail("Vizio từ chối AUTH token (kiểm tra token trong Thiết bị)")
                        else -> BrandResult.Fail("HTTP ${it.code}")
                    }
                }
            }.getOrElse { BrandResult.Fail(it.message ?: "lỗi mạng") }
        }
    }

    override fun close() {}

    // SmartCast CODESET / CODE pairs
    private val KEYS = mapOf(
        RemoteKey.POWER to (11 to 2),
        RemoteKey.HOME to (4 to 3),
        RemoteKey.BACK to (4 to 0),
        RemoteKey.UP to (3 to 8),
        RemoteKey.DOWN to (3 to 0),
        RemoteKey.LEFT to (3 to 1),
        RemoteKey.RIGHT to (3 to 7),
        RemoteKey.OK to (3 to 2),
        RemoteKey.MENU to (4 to 8),
        RemoteKey.VOL_UP to (5 to 1),
        RemoteKey.VOL_DOWN to (5 to 0),
        RemoteKey.MUTE to (5 to 4),
        RemoteKey.CH_UP to (8 to 1),
        RemoteKey.CH_DOWN to (8 to 0),
        RemoteKey.PLAY_PAUSE to (2 to 3),
        RemoteKey.REWIND to (2 to 1),
        RemoteKey.FORWARD to (2 to 0)
    )
}
