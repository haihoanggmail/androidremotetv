package com.hachihi.remote.brands

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/** Philips JointSpace API (HTTP JSON cổng 1925, thử v6 trước rồi v1). */
class PhilipsDriver(private val ip: String, private val port: Int = 1925) : BrandDriver {
    override val brand = Brand.PHILIPS
    private var apiVersion: Int = 6

    override suspend fun connect(credential: String?): BrandResult = io {
        for (v in listOf(6, 1)) {
            val ok = runCatching {
                LanHttp.client.newCall(
                    Request.Builder().url("http://$ip:$port/$v/system").build()
                ).execute().use { it.isSuccessful }
            }.getOrDefault(false)
            if (ok) {
                apiVersion = v
                return@io BrandResult.Ok()
            }
        }
        BrandResult.Fail("Không kết nối được Philips JointSpace (cổng $port)")
    }

    override suspend fun send(key: RemoteKey): BrandResult {
        val code = KEYS[key] ?: return BrandResult.Fail("Philips chưa hỗ trợ phím này")
        val body = JSONObject().put("key", code).toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())
        return io {
            runCatching {
                val req = Request.Builder()
                    .url("http://$ip:$port/$apiVersion/input/key")
                    .post(body)
                    .build()
                LanHttp.client.newCall(req).execute().use {
                    if (it.isSuccessful) BrandResult.Ok() else BrandResult.Fail("HTTP ${it.code}")
                }
            }.getOrElse { BrandResult.Fail(it.message ?: "lỗi mạng") }
        }
    }

    override fun close() {}

    private val KEYS = mapOf(
        RemoteKey.POWER to "Standby",
        RemoteKey.HOME to "Home",
        RemoteKey.BACK to "Back",
        RemoteKey.UP to "CursorUp",
        RemoteKey.DOWN to "CursorDown",
        RemoteKey.LEFT to "CursorLeft",
        RemoteKey.RIGHT to "CursorRight",
        RemoteKey.OK to "Confirm",
        RemoteKey.MENU to "Options",
        RemoteKey.VOL_UP to "VolumeUp",
        RemoteKey.VOL_DOWN to "VolumeDown",
        RemoteKey.MUTE to "Mute",
        RemoteKey.CH_UP to "ChannelStepUp",
        RemoteKey.CH_DOWN to "ChannelStepDown",
        RemoteKey.PLAY_PAUSE to "PlayPause",
        RemoteKey.REWIND to "Rewind",
        RemoteKey.FORWARD to "FastForward",
        RemoteKey.N0 to "Digit0",
        RemoteKey.N1 to "Digit1",
        RemoteKey.N2 to "Digit2",
        RemoteKey.N3 to "Digit3",
        RemoteKey.N4 to "Digit4",
        RemoteKey.N5 to "Digit5",
        RemoteKey.N6 to "Digit6",
        RemoteKey.N7 to "Digit7",
        RemoteKey.N8 to "Digit8",
        RemoteKey.N9 to "Digit9"
    )
}
