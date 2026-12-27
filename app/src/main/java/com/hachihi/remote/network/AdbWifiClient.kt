package com.hachihi.remote.network

import android.content.Context
import android.util.Base64
import com.hachihi.remote.data.LanUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.File
import java.io.OutputStream
import java.math.BigInteger
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec

/**
 * Pure-Kotlin ADB over Wi-Fi (TCP 5555) client for Android TV Boxes / FPT / TV360 / Fire TV
 * that block Android TV Remote v2 but expose ADB TCP.
 * Uses persisted RSA-2048 identity so the user only approves "Allow USB debugging?" once.
 */
class AdbWifiClient(
    context: Context,
    private val ip: String,
    private val port: Int = 5555
) {
    private val appContext = context.applicationContext

    companion object {
        private const val A_CNXN = 0x4e584e43
        private const val A_AUTH = 0x48545541
        private const val A_OPEN = 0x4e45504f
        private const val A_OKAY = 0x59414b4f
        private const val A_WRTE = 0x45545257
        private const val A_CLSE = 0x45534c43

        private const val AUTH_TOKEN = 1
        private const val AUTH_SIGNATURE = 2
        private const val AUTH_RSAPUBLICKEY = 3

        private const val ADB_VERSION = 0x01000000
        private const val MAX_DATA = 4096

        // DER ASN.1 DigestInfo prefix for SHA-1 (required by ADB AUTH_SIGNATURE)
        private val SHA1_DIGEST_INFO_PREFIX = byteArrayOf(
            0x30, 0x21, 0x30, 0x09, 0x06, 0x05, 0x2b, 0x0e,
            0x03, 0x02, 0x1a, 0x05, 0x00, 0x04, 0x14
        )
    }

    private data class AdbPacket(val cmd: Int, val arg0: Int, val arg1: Int, val data: ByteArray)

    suspend fun probe(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(LanUtils.isPrivateIpv4(ip)) { "IP ngoài mạng LAN riêng" }
            openAuthenticatedSocket().use { }
        }
    }

    suspend fun sendKeyEvent(keyCode: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(LanUtils.isPrivateIpv4(ip)) { "IP ngoài mạng LAN riêng" }
            openAuthenticatedSocket().use { sock ->
                val out = sock.getOutputStream()
                val input = DataInputStream(sock.getInputStream())
                val localId = 1
                val cmdBytes = "shell:input keyevent $keyCode\u0000".toByteArray(Charsets.UTF_8)
                writePacket(out, A_OPEN, localId, 0, cmdBytes)

                val deadline = System.currentTimeMillis() + 5000L
                var remoteId = 0
                while (System.currentTimeMillis() < deadline) {
                    val pkt = readPacket(input)
                    when (pkt.cmd) {
                        A_OKAY -> {
                            remoteId = pkt.arg0
                        }
                        A_WRTE -> {
                            if (remoteId == 0) remoteId = pkt.arg0
                            writePacket(out, A_OKAY, localId, remoteId, ByteArray(0))
                        }
                        A_CLSE -> {
                            if (remoteId != 0) writePacket(out, A_CLSE, localId, remoteId, ByteArray(0))
                            return@runCatching
                        }
                    }
                }
            }
        }
    }

    private fun openAuthenticatedSocket(): Socket {
        val sock = Socket()
        sock.connect(InetSocketAddress(ip, port), 3500)
        sock.soTimeout = 4500
        try {
            val out = sock.getOutputStream()
            val input = DataInputStream(sock.getInputStream())
            val keyPair = loadOrCreateKeyPair()

            writePacket(out, A_CNXN, ADB_VERSION, MAX_DATA, "host::hachihi-remote\u0000".toByteArray(Charsets.UTF_8))

            var sentSignature = false
            var sentPublicKey = false
            val authDeadline = System.currentTimeMillis() + 18_000L

            while (System.currentTimeMillis() < authDeadline) {
                val pkt = readPacket(input)
                when (pkt.cmd) {
                    A_CNXN -> return sock
                    A_AUTH -> {
                        if (pkt.arg0 == AUTH_TOKEN) {
                            if (!sentSignature) {
                                sentSignature = true
                                val sig = signToken(keyPair, pkt.data)
                                writePacket(out, A_AUTH, AUTH_SIGNATURE, 0, sig)
                            } else if (!sentPublicKey) {
                                sentPublicKey = true
                                val pub = encodeAdbPublicKey(keyPair.public as RSAPublicKey)
                                writePacket(out, A_AUTH, AUTH_RSAPUBLICKEY, 0, pub)
                                // Give user extra time to tap "Allow" on TV screen
                                sock.soTimeout = 15_000
                            } else {
                                throw IllegalStateException("TV chưa cho phép kết nối ADB. Hãy bấm Cho phép trên màn hình TV rồi thử lại.")
                            }
                        }
                    }
                    else -> throw IllegalStateException("Phản hồi ADB không hợp lệ: 0x${pkt.cmd.toString(16)}")
                }
            }
            throw IllegalStateException("Hết thời gian chờ xác nhận ADB trên TV (bấm Cho phép USB debugging).")
        } catch (e: Exception) {
            try { sock.close() } catch (_: Exception) {}
            throw e
        }
    }

    private fun writePacket(out: OutputStream, cmd: Int, arg0: Int, arg1: Int, data: ByteArray) {
        var checksum = 0
        for (b in data) checksum += (b.toInt() and 0xFF)
        val header = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(cmd)
            .putInt(arg0)
            .putInt(arg1)
            .putInt(data.size)
            .putInt(checksum)
            .putInt(cmd.inv())
            .array()
        out.write(header)
        if (data.isNotEmpty()) out.write(data)
        out.flush()
    }

    private fun readPacket(input: DataInputStream): AdbPacket {
        val header = ByteArray(24)
        input.readFully(header)
        val bb = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
        val cmd = bb.int
        val arg0 = bb.int
        val arg1 = bb.int
        val len = bb.int
        bb.int // crc
        bb.int // magic
        val data = if (len in 1..65_536) {
            ByteArray(len).also { input.readFully(it) }
        } else {
            ByteArray(0)
        }
        return AdbPacket(cmd, arg0, arg1, data)
    }

    private fun signToken(kp: KeyPair, token: ByteArray): ByteArray {
        val padded = SHA1_DIGEST_INFO_PREFIX + token
        return Signature.getInstance("NONEwithRSA").run {
            initSign(kp.private)
            update(padded)
            sign()
        }
    }

    private fun encodeAdbPublicKey(pub: RSAPublicKey): ByteArray {
        val r32 = BigInteger.ONE.shiftLeft(32)
        val n = pub.modulus
        val n0inv = r32.subtract(n.mod(r32).modInverse(r32)).toInt()
        val rr = BigInteger.ONE.shiftLeft(4096).mod(n)

        val buf = ByteBuffer.allocate(524).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(64) // 2048 / 32
        buf.putInt(n0inv)
        putLeWords(buf, n, 64)
        putLeWords(buf, rr, 64)
        buf.putInt(pub.publicExponent.toInt())

        val b64 = Base64.encodeToString(buf.array(), Base64.NO_WRAP)
        return "$b64 hachihi@remote\u0000".toByteArray(Charsets.UTF_8)
    }

    private fun putLeWords(buf: ByteBuffer, value: BigInteger, words: Int) {
        var tmp = value
        val mask = BigInteger.valueOf(0xFFFFFFFFL)
        for (i in 0 until words) {
            buf.putInt(tmp.and(mask).toInt())
            tmp = tmp.shiftRight(32)
        }
    }

    private fun loadOrCreateKeyPair(): KeyPair {
        val dir = File(appContext.filesDir, "adb").apply { mkdirs() }
        val privFile = File(dir, "adb_key.priv")
        val pubFile = File(dir, "adb_key.pub")
        if (privFile.exists() && pubFile.exists()) {
            val loaded = runCatching {
                val kf = KeyFactory.getInstance("RSA")
                val priv = kf.generatePrivate(PKCS8EncodedKeySpec(privFile.readBytes()))
                val pub = kf.generatePublic(X509EncodedKeySpec(pubFile.readBytes()))
                KeyPair(pub, priv)
            }.getOrNull()
            if (loaded != null) return loaded
        }
        val kp = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        privFile.writeBytes(kp.private.encoded)
        pubFile.writeBytes(kp.public.encoded)
        return kp
    }
}
