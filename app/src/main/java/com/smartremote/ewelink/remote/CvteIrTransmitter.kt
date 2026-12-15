package com.smartremote.ewelink.remote

import android.content.Context
import android.hardware.ConsumerIrManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Exact replica of Bytello Remote's CVTE 38kHz NEC infrared protocol (CvteIrEvent + NecPattern).
 */
object CvteIrTransmitter {
    private const val CARRIER_FREQUENCY = 38000
    private const val IR_USER_CODE = 0x8890

    const val IR_CODE_POWER = 0x01
    const val IR_CODE_MUTE = 0x11
    const val IR_CODE_INPUT = 0x40
    const val IR_CODE_V_ADD = 0x44
    const val IR_CODE_V_SUB = 0x45
    const val IR_CODE_MENU = 0x46
    const val IR_CODE_LEFT = 0x47
    const val IR_CODE_BACK = 0x4A
    const val IR_CODE_RIGHT = 0x4B
    const val IR_CODE_DOWN = 0x50
    const val IR_CODE_UP = 0x56
    const val IR_CODE_ENTER = 0x57
    const val IR_CODE_HOME = 0x59

    fun hasIrEmitter(context: Context): Boolean {
        val manager = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
        return manager?.hasIrEmitter() == true
    }

    suspend fun sendKey(context: Context, keyCode: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val manager =
                context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
                    ?: throw IllegalStateException("系统不支持红外控制")
            if (!manager.hasIrEmitter()) {
                throw IllegalStateException("当前手机没有红外发射器，请切换到 LAN 模式控制")
            }
            val pattern = buildNecPattern(IR_USER_CODE, keyCode)
            manager.transmit(CARRIER_FREQUENCY, pattern)
        }
    }

    /**
     * Generates the 68-element microsecond pulse array matching NecPattern.b() in base(1).apk:
     * - Leader: 9000, 4500
     * - User code 16-bit (0x8890, MSB-first 16 bits)
     * - Key code 8-bit (MSB-first 8 bits) + inverted 8-bit
     * - Trailer: 560, 2000
     */
    fun buildNecPattern(userCode: Int, keyCode: Int): IntArray {
        val pattern = IntArray(68)
        pattern[0] = 9000
        pattern[1] = 4500

        var idx = 2
        val userBits = toBinaryFixed(userCode and 0xFFFF, 16)
        val userPulses = encodeBitsToPulses(userBits)
        System.arraycopy(userPulses, 0, pattern, idx, userPulses.size)
        idx += userPulses.size

        val keyBits = toBinaryFixed(keyCode and 0xFF, 8)
        val keyPulses = encodeBitsToPulses(keyBits)
        System.arraycopy(keyPulses, 0, pattern, idx, keyPulses.size)
        idx += keyPulses.size

        val invBits = buildString(8) {
            for (ch in keyBits) {
                append(if (ch == '0') '1' else '0')
            }
        }
        val invPulses = encodeBitsToPulses(invBits)
        System.arraycopy(invPulses, 0, pattern, idx, invPulses.size)
        idx += invPulses.size

        pattern[idx++] = 560
        pattern[idx] = 2000
        return pattern
    }

    private fun toBinaryFixed(value: Int, width: Int): String {
        return Integer.toBinaryString(value).padStart(width, '0').takeLast(width)
    }

    private fun encodeBitsToPulses(bits: String): IntArray {
        val out = IntArray(bits.length * 2)
        for (i in bits.indices) {
            out[i * 2] = 565
            out[i * 2 + 1] = if (bits[i] == '0') 565 else 1690
        }
        return out
    }
}
