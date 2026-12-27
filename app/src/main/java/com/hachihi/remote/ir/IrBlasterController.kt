package com.hachihi.remote.ir

import android.content.Context
import android.hardware.ConsumerIrManager

enum class IrProfile(val id: String, val label: String) {
    SAMSUNG("samsung", "Samsung IR"),
    LG("lg", "LG IR"),
    SONY("sony", "Sony IR"),
    UNIVERSAL("universal", "TCL / Chung (NEC)");

    companion object {
        fun fromId(id: String): IrProfile = entries.firstOrNull { it.id == id } ?: SAMSUNG
    }
}

/**
 * Hardware ConsumerIrManager wrapper for phones with built-in IR blaster (Xiaomi, Redmi, Poco, Huawei...).
 * Encodes real NEC (38 kHz), Samsung NECx2 (38 kHz), and Sony SIRC (40 kHz) pulse trains.
 */
class IrBlasterController(context: Context) {
    private val irManager = context.applicationContext.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    fun hasIrEmitter(): Boolean = runCatching { irManager?.hasIrEmitter() == true }.getOrDefault(false)

    fun sendKey(profile: IrProfile, keyName: String): Result<String> = runCatching {
        val mgr = irManager ?: throw IllegalStateException("Máy không có mắt hồng ngoại (IR)")
        if (!mgr.hasIrEmitter()) throw IllegalStateException("Máy không hỗ trợ hồng ngoại (IR)")

        when (profile) {
            IrProfile.SAMSUNG -> {
                val cmd = SAMSUNG_NECX[keyName] ?: throw IllegalArgumentException("Chưa có mã IR Samsung cho $keyName")
                mgr.transmit(38_000, encodeNecx2(0x07, cmd))
                "Đã phát IR Samsung ($keyName)"
            }
            IrProfile.LG -> {
                val cmd = LG_NEC[keyName] ?: throw IllegalArgumentException("Chưa có mã IR LG cho $keyName")
                mgr.transmit(38_000, encodeNec(0x04, cmd))
                "Đã phát IR LG ($keyName)"
            }
            IrProfile.SONY -> {
                val cmd = SONY_SIRC[keyName] ?: throw IllegalArgumentException("Chưa có mã IR Sony cho $keyName")
                mgr.transmit(40_000, encodeSirc12(cmd, device = 1))
                "Đã phát IR Sony ($keyName)"
            }
            IrProfile.UNIVERSAL -> {
                val cmd = TCL_NEC[keyName] ?: throw IllegalArgumentException("Chưa có mã IR cho $keyName")
                mgr.transmit(38_000, encodeNec(0x40, cmd))
                "Đã phát IR NEC ($keyName)"
            }
        }
    }

    // Standard NEC 38kHz (address + ~address + command + ~command)
    private fun encodeNec(address: Int, command: Int): IntArray {
        val pulses = ArrayList<Int>(68)
        pulses.add(9000); pulses.add(4500)
        val bytes = intArrayOf(address and 0xFF, (address.inv()) and 0xFF, command and 0xFF, (command.inv()) and 0xFF)
        for (b in bytes) {
            for (bit in 0 until 8) {
                pulses.add(560)
                pulses.add(if (((b shr bit) and 1) == 1) 1690 else 560)
            }
        }
        pulses.add(560)
        return pulses.toIntArray()
    }

    // Samsung NECx2 38kHz (address + address + command + ~command, 4500/4500 header)
    private fun encodeNecx2(address: Int, command: Int): IntArray {
        val pulses = ArrayList<Int>(68)
        pulses.add(4500); pulses.add(4500)
        val bytes = intArrayOf(address and 0xFF, address and 0xFF, command and 0xFF, (command.inv()) and 0xFF)
        for (b in bytes) {
            for (bit in 0 until 8) {
                pulses.add(560)
                pulses.add(if (((b shr bit) and 1) == 1) 1690 else 560)
            }
        }
        pulses.add(560)
        return pulses.toIntArray()
    }

    // Sony SIRC 12-bit 40kHz (7-bit command + 5-bit device, repeated 3 times)
    private fun encodeSirc12(command: Int, device: Int): IntArray {
        val pulses = ArrayList<Int>(84)
        repeat(3) {
            pulses.add(2400); pulses.add(600)
            val data = (command and 0x7F) or ((device and 0x1F) shl 7)
            for (bit in 0 until 12) {
                pulses.add(if (((data shr bit) and 1) == 1) 1200 else 600)
                pulses.add(600)
            }
            pulses.add(20_000)
        }
        return pulses.toIntArray()
    }

    // Samsung TV (NECx2 address 0x07)
    private val SAMSUNG_NECX = mapOf(
        "POWER" to 0x02, "VOLUME_UP" to 0x07, "VOLUME_DOWN" to 0x0B, "VOLUME_MUTE" to 0x0F,
        "CHANNEL_UP" to 0x12, "CHANNEL_DOWN" to 0x10,
        "DPAD_UP" to 0x60, "DPAD_DOWN" to 0x61, "DPAD_LEFT" to 0x65, "DPAD_RIGHT" to 0x62,
        "DPAD_CENTER" to 0x68, "BACK" to 0x58, "HOME" to 0x79, "MENU" to 0x1A,
        "KEYCODE_0" to 0x11, "KEYCODE_1" to 0x04, "KEYCODE_2" to 0x05, "KEYCODE_3" to 0x06,
        "KEYCODE_4" to 0x08, "KEYCODE_5" to 0x09, "KEYCODE_6" to 0x0A, "KEYCODE_7" to 0x0C,
        "KEYCODE_8" to 0x0D, "KEYCODE_9" to 0x0E
    )

    // LG TV (NEC address 0x04)
    private val LG_NEC = mapOf(
        "POWER" to 0x08, "VOLUME_UP" to 0x02, "VOLUME_DOWN" to 0x03, "VOLUME_MUTE" to 0x09,
        "CHANNEL_UP" to 0x00, "CHANNEL_DOWN" to 0x01,
        "DPAD_UP" to 0x40, "DPAD_DOWN" to 0x41, "DPAD_LEFT" to 0x07, "DPAD_RIGHT" to 0x06,
        "DPAD_CENTER" to 0x44, "BACK" to 0x28, "HOME" to 0x7C, "MENU" to 0x43,
        "KEYCODE_0" to 0x10, "KEYCODE_1" to 0x11, "KEYCODE_2" to 0x12, "KEYCODE_3" to 0x13,
        "KEYCODE_4" to 0x14, "KEYCODE_5" to 0x15, "KEYCODE_6" to 0x16, "KEYCODE_7" to 0x17,
        "KEYCODE_8" to 0x18, "KEYCODE_9" to 0x19
    )

    // Sony TV (SIRC-12 device 1)
    private val SONY_SIRC = mapOf(
        "POWER" to 0x15, "VOLUME_UP" to 0x12, "VOLUME_DOWN" to 0x13, "VOLUME_MUTE" to 0x14,
        "CHANNEL_UP" to 0x10, "CHANNEL_DOWN" to 0x11,
        "DPAD_UP" to 0x74, "DPAD_DOWN" to 0x75, "DPAD_LEFT" to 0x34, "DPAD_RIGHT" to 0x33,
        "DPAD_CENTER" to 0x65, "HOME" to 0x60, "MENU" to 0x60, "BACK" to 0x23,
        "KEYCODE_0" to 0x09, "KEYCODE_1" to 0x00, "KEYCODE_2" to 0x01, "KEYCODE_3" to 0x02,
        "KEYCODE_4" to 0x03, "KEYCODE_5" to 0x04, "KEYCODE_6" to 0x05, "KEYCODE_7" to 0x06,
        "KEYCODE_8" to 0x07, "KEYCODE_9" to 0x08
    )

    // Common TCL / Hisense / Universal TV NEC (address 0x40)
    private val TCL_NEC = mapOf(
        "POWER" to 0x12, "VOLUME_UP" to 0x1A, "VOLUME_DOWN" to 0x1E, "VOLUME_MUTE" to 0x10,
        "CHANNEL_UP" to 0x1B, "CHANNEL_DOWN" to 0x1F,
        "DPAD_UP" to 0x40, "DPAD_DOWN" to 0x41, "DPAD_LEFT" to 0x42, "DPAD_RIGHT" to 0x43,
        "DPAD_CENTER" to 0x44, "BACK" to 0x45, "HOME" to 0x46, "MENU" to 0x47
    )
}
