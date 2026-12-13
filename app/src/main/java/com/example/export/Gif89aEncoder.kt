package com.example.export

import android.graphics.Bitmap
import com.example.model.AsciiPalette
import java.io.OutputStream
import kotlin.math.abs

/**
 * Self-contained pure-Kotlin GIF89a animated image encoder with NETSCAPE2.0
 * infinite looping and variable-width LZW compression.
 */
class Gif89aEncoder(
    private val width: Int,
    private val height: Int,
    private val paletteColors: IntArray, // 256 ARGB colors
    private val isRgbCubePalette: Boolean
) {
    private val delayCsDefault = 7 // ~14.3 fps
    private val paletteR = IntArray(256)
    private val paletteG = IntArray(256)
    private val paletteB = IntArray(256)
    private val lzwTable = HashMap<Int, Int>(4096)

    init {
        require(paletteColors.size == 256) { "Palette must contain exactly 256 entries." }
        for (i in 0 until 256) {
            val c = paletteColors[i]
            paletteR[i] = (c ushr 16) and 0xFF
            paletteG[i] = (c ushr 8) and 0xFF
            paletteB[i] = c and 0xFF
        }
    }

    fun writeHeader(out: OutputStream) {
        // GIF89a magic header
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))
        // Logical Screen Descriptor
        writeShortLE(out, width)
        writeShortLE(out, height)
        out.write(0xF7) // Global Color Table = 1, 8-bit color res, 256 colors (2^(7+1))
        out.write(0x00) // Background color index 0
        out.write(0x00) // Pixel aspect ratio
        // Global Color Table (256 * 3 bytes)
        for (i in 0 until 256) {
            out.write(paletteR[i])
            out.write(paletteG[i])
            out.write(paletteB[i])
        }
        // NETSCAPE2.0 Infinite Loop Application Extension
        out.write(0x21)
        out.write(0xFF)
        out.write(0x0B)
        out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        out.write(0x03)
        out.write(0x01)
        writeShortLE(out, 0) // 0 = loop forever
        out.write(0x00)
    }

    fun writeFrame(
        out: OutputStream,
        bitmap: Bitmap,
        pixelsBuffer: IntArray,
        indexedBuffer: ByteArray,
        delayCs: Int = delayCsDefault
    ) {
        bitmap.getPixels(pixelsBuffer, 0, width, 0, 0, width, height)
        writeFramePixels(out, pixelsBuffer, indexedBuffer, delayCs)
    }

    fun writeFramePixels(
        out: OutputStream,
        pixelsBuffer: IntArray,
        indexedBuffer: ByteArray,
        delayCs: Int = delayCsDefault
    ) {
        quantizePixels(pixelsBuffer, indexedBuffer)

        // Graphic Control Extension
        out.write(0x21)
        out.write(0xF9)
        out.write(0x04)
        out.write(0x04) // Disposal method = do not dispose, no transparency
        writeShortLE(out, delayCs.coerceAtLeast(2))
        out.write(0x00)
        out.write(0x00)

        // Image Descriptor
        out.write(0x2C)
        writeShortLE(out, 0)
        writeShortLE(out, 0)
        writeShortLE(out, width)
        writeShortLE(out, height)
        out.write(0x00) // Use Global Color Table, non-interlaced

        // LZW Compressed Image Data
        writeLzwCompressed(out, indexedBuffer)
    }

    fun writeTrailer(out: OutputStream) {
        out.write(0x3B)
    }

    private fun quantizePixels(pixels: IntArray, dest: ByteArray) {
        if (isRgbCubePalette) {
            for (i in pixels.indices) {
                val px = pixels[i]
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF
                if (r < 12 && g < 12 && b < 12) {
                    dest[i] = 0
                } else {
                    val ri = (r * 5 + 127) / 255
                    val gi = (g * 5 + 127) / 255
                    val bi = (b * 5 + 127) / 255
                    dest[i] = (ri * 36 + gi * 6 + bi).toByte()
                }
            }
        } else {
            // Fast luminance-indexed mapping against our custom phosphor gradient palette
            val bgR = paletteR[0]
            val bgG = paletteG[0]
            val bgB = paletteB[0]
            for (i in pixels.indices) {
                val px = pixels[i]
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF
                if (abs(r - bgR) <= 4 && abs(g - bgG) <= 4 && abs(b - bgB) <= 4) {
                    dest[i] = 0
                } else {
                    val lum = (r * 54 + g * 183 + b * 19) shr 8 // 0..255
                    val guess = lum.coerceIn(1, 255)
                    var bestIdx = guess
                    var bestDist = colorDistSq(r, g, b, guess)
                    val lo = (guess - 14).coerceAtLeast(0)
                    val hi = (guess + 14).coerceAtMost(255)
                    for (k in lo..hi) {
                        val d = colorDistSq(r, g, b, k)
                        if (d < bestDist) {
                            bestDist = d
                            bestIdx = k
                        }
                    }
                    dest[i] = bestIdx.toByte()
                }
            }
        }
    }

    private fun colorDistSq(r: Int, g: Int, b: Int, idx: Int): Int {
        val dr = r - paletteR[idx]
        val dg = g - paletteG[idx]
        val db = b - paletteB[idx]
        return dr * dr + dg * dg + db * db
    }

    private fun writeLzwCompressed(out: OutputStream, indices: ByteArray) {
        val minCodeSize = 8
        out.write(minCodeSize)

        val clearCode = 1 shl minCodeSize // 256
        val eoiCode = clearCode + 1       // 257
        var nextCode = eoiCode + 1        // 258
        var codeSize = minCodeSize + 1    // 9
        var maxCodeForSize = 1 shl codeSize

        val subBlock = ByteArray(255)
        var subBlockLen = 0
        var bitBuf = 0
        var bitCount = 0

        fun flushSubBlock() {
            if (subBlockLen > 0) {
                out.write(subBlockLen)
                out.write(subBlock, 0, subBlockLen)
                subBlockLen = 0
            }
        }

        fun emitCode(code: Int, bits: Int) {
            bitBuf = bitBuf or (code shl bitCount)
            bitCount += bits
            while (bitCount >= 8) {
                subBlock[subBlockLen++] = (bitBuf and 0xFF).toByte()
                bitBuf = bitBuf ushr 8
                bitCount -= 8
                if (subBlockLen == 255) {
                    flushSubBlock()
                }
            }
        }

        lzwTable.clear()
        emitCode(clearCode, codeSize)

        if (indices.isNotEmpty()) {
            var prefix = indices[0].toInt() and 0xFF
            for (i in 1 until indices.size) {
                val k = indices[i].toInt() and 0xFF
                val key = (prefix shl 8) or k
                val found = lzwTable[key]
                if (found != null) {
                    prefix = found
                } else {
                    emitCode(prefix, codeSize)
                    if (nextCode < 4096) {
                        lzwTable[key] = nextCode++
                        if (nextCode > maxCodeForSize && codeSize < 12) {
                            codeSize++
                            maxCodeForSize = 1 shl codeSize
                        }
                    } else {
                        emitCode(clearCode, codeSize)
                        lzwTable.clear()
                        nextCode = eoiCode + 1
                        codeSize = minCodeSize + 1
                        maxCodeForSize = 1 shl codeSize
                    }
                    prefix = k
                }
            }
            emitCode(prefix, codeSize)
        }

        emitCode(eoiCode, codeSize)
        if (bitCount > 0) {
            subBlock[subBlockLen++] = (bitBuf and 0xFF).toByte()
        }
        flushSubBlock()
        out.write(0x00) // Block terminator
    }

    private fun writeShortLE(out: OutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
    }

    companion object {
        private fun argb(r: Int, g: Int, b: Int): Int {
            return (0xFF shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)
        }

        fun buildPaletteForAscii(palette: AsciiPalette): IntArray {
            val table = IntArray(256)
            table[0] = palette.bgHex
            val bgR = (palette.bgHex ushr 16) and 0xFF
            val bgG = (palette.bgHex ushr 8) and 0xFF
            val bgB = palette.bgHex and 0xFF

            // Entries 1..30: smooth transition from obsidian bg into low phosphor glow
            for (i in 1..30) {
                val t = i / 30f
                val target = palette.colorForIntensity(0.05f)
                val tr = (target ushr 16) and 0xFF
                val tg = (target ushr 8) and 0xFF
                val tb = target and 0xFF
                table[i] = argb(
                    (bgR + (tr - bgR) * t).toInt(),
                    (bgG + (tg - bgG) * t).toInt(),
                    (bgB + (tb - bgB) * t).toInt()
                )
            }
            // Entries 31..255: full phosphor curve sorted monotonically by luminance
            for (i in 31..255) {
                val t = (i - 30) / 225f
                table[i] = palette.colorForIntensity(t)
            }
            return table
        }

        fun buildFullColorCubePalette(): IntArray {
            val table = IntArray(256)
            var idx = 0
            val levels = intArrayOf(0, 51, 102, 153, 204, 255)
            for (r in levels) {
                for (g in levels) {
                    for (b in levels) {
                        table[idx++] = argb(r, g, b)
                    }
                }
            }
            // Fill remaining 40 slots with fine dark/grayscale ramp
            for (i in 0 until 40) {
                val v = (i * 255) / 39
                table[idx++] = argb(v, v, v)
            }
            return table
        }
    }
}
