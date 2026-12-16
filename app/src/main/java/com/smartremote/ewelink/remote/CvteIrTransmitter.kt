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
     * Generates the 68-element microsecond pulse array matching NecPattern.b()/d()/e() in base(1).apk:
     * - Leader: 9000, 4500
     * - User code 16-bit (0x8890): high byte (0x88) first, low byte (0x90) second, each byte LSB-first
     * - Key code 8-bit + inverted 8-bit, each byte LSB-first
     * - Trailer: 560, 2000
     */
    fun buildNecPattern(userCode: Int, keyCode: Int): IntArray {
        val pattern = IntArray(68)
        pattern[0] = 9000
        pattern[1] = 4500

        val highUserByte = (userCode ushr 8) and 0xFF
        val lowUserByte = userCode and 0xFF
        val keyByte = keyCode and 0xFF
        val invKeyByte = keyCode.inv() and 0xFF

        var idx = 2
        idx = writeByteLsbFirst(pattern, idx, highUserByte)
        idx = writeByteLsbFirst(pattern, idx, lowUserByte)
        idx = writeByteLsbFirst(pattern, idx, keyByte)
        idx = writeByteLsbFirst(pattern, idx, invKeyByte)

        pattern[idx++] = 560
        pattern[idx] = 2000
        return pattern
    }

    private fun writeByteLsbFirst(target: IntArray, startIdx: Int, byteValue: Int): Int {
        var idx = startIdx
        for (bit in 0 until 8) {
            target[idx++] = 565
            target[idx++] = if (((byteValue ushr bit) and 1) == 0) 565 else 1690
        }
        return idx
    }
}
