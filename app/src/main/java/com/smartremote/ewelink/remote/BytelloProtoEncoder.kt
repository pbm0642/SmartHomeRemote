package com.smartremote.ewelink.remote

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Minimal Protobuf wire encoder matching Bytello MessageProto (Le/i/b/d) & Pointer (Le/i/b/c).
 */
object BytelloProtoEncoder {
    private const val EVENT_KEY = 1
    private const val EVENT_MOUSE_MOVE = 3
    private const val EVENT_MOUSE_CLICK = 4

    fun encodeKeyEvent(androidKeyCode: Int): ByteArray {
        return encodeMessage(type = EVENT_KEY, action = androidKeyCode.toString())
    }

    fun encodeMouseMove(x: Float, y: Float): ByteArray {
        return encodeMessage(
            type = EVENT_MOUSE_MOVE,
            action = "2",
            pointerX = x,
            pointerY = y
        )
    }

    fun encodeMouseClick(): ByteArray {
        return encodeMessage(type = EVENT_MOUSE_CLICK)
    }

    fun encodeMessage(
        type: Int,
        action: String? = null,
        pointerX: Float? = null,
        pointerY: Float? = null
    ): ByteArray {
        val out = ByteArrayOutputStream()
        if (type != 0) {
            out.write(0x08) // field 1, wire type 0 (varint)
            writeVarint(out, type)
        }
        if (!action.isNullOrEmpty()) {
            val bytes = action.toByteArray(Charsets.UTF_8)
            out.write(0x12) // field 2, wire type 2 (length-delimited)
            writeVarint(out, bytes.size)
            out.write(bytes)
        }
        if (pointerX != null && pointerY != null) {
            val ptr = encodePointer(pointerX, pointerY)
            out.write(0x1A) // field 3, wire type 2 (length-delimited)
            writeVarint(out, ptr.size)
            out.write(ptr)
        }
        return out.toByteArray()
    }

    private fun encodePointer(x: Float, y: Float): ByteArray {
        val buf = ByteBuffer.allocate(10).order(ByteOrder.LITTLE_ENDIAN)
        buf.put(0x0D.toByte()) // field 1, wire type 5 (32-bit float)
        buf.putFloat(x)
        buf.put(0x15.toByte()) // field 2, wire type 5 (32-bit float)
        buf.putFloat(y)
        return buf.array()
    }

    private fun writeVarint(out: ByteArrayOutputStream, value: Int) {
        var v = value
        while ((v and 0x7F.inv()) != 0) {
            out.write((v and 0x7F) or 0x80)
            v = v ushr 7
        }
        out.write(v and 0x7F)
    }
}
