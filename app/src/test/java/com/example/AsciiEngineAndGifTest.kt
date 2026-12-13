package com.example

import com.example.engine.AsciiSimulationEngine
import com.example.engine.PhotoAsciiSource
import com.example.export.Gif89aEncoder
import com.example.model.AsciiConfig
import com.example.model.AsciiMode
import com.example.model.AsciiPalette
import com.example.model.PhotoMotionMode
import com.example.model.ProceduralScene
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

class AsciiEngineAndGifTest {

    @Test
    fun allProceduralScenesRenderValidCharacters() {
        val engine = AsciiSimulationEngine()
        val grid = engine.computeGrid(1080f, 1920f, 0.55f)
        assertTrue(grid.cols in 18..96)
        assertTrue(grid.rows in 12..120)

        for (scene in ProceduralScene.entries) {
            val config = AsciiConfig(mode = AsciiMode.PROCEDURAL, scene = scene)
            engine.addTouchRipple(0.5f, 0.5f, 0.5f)
            engine.renderFrame(grid, 1.25f, config, null)
            val nonBlankCount = engine.chars.count { it != ' ' }
            assertTrue("Scene $scene should render visible glyphs", nonBlankCount > 10)
        }
    }

    @Test
    fun allPhotoMotionModesRenderSourceLuminance() {
        val engine = AsciiSimulationEngine()
        val grid = engine.computeGrid(720f, 1280f, 0.6f)
        val w = 32
        val h = 32
        val lum = FloatArray(w * h) { 0.8f }
        val cols = IntArray(w * h) { 0xFF00FF88.toInt() }
        val photo = PhotoAsciiSource("test", w, h, lum, cols)

        for (motion in PhotoMotionMode.entries) {
            val config = AsciiConfig(
                mode = AsciiMode.PHOTO,
                photoMotion = motion,
                usePhotoOriginalColors = true
            )
            engine.renderFrame(grid, 0.9f, config, photo)
            val nonBlankCount = engine.chars.count { it != ' ' }
            assertTrue("Photo motion $motion should render visible glyphs", nonBlankCount > 50)
        }
    }

    @Test
    fun gifEncoderProducesValidDecodableAnimatedGif() {
        val width = 80
        val height = 100
        val asciiPal = Gif89aEncoder.buildPaletteForAscii(AsciiPalette.PHOSPHOR_GREEN)
        assertEquals(256, asciiPal.size)

        val out = ByteArrayOutputStream()
        val encoder = Gif89aEncoder(width, height, asciiPal, isRgbCubePalette = false)
        val pixels = IntArray(width * height)
        val indexed = ByteArray(width * height)

        encoder.writeHeader(out)
        for (frame in 0 until 6) {
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val intensity = ((x * 3 + y * 5 + frame * 13) % 100) / 99f
                    pixels[y * width + x] = AsciiPalette.PHOSPHOR_GREEN.colorForIntensity(intensity)
                }
            }
            encoder.writeFramePixels(out, pixels, indexed, delayCs = 7)
        }
        encoder.writeTrailer(out)

        val bytes = out.toByteArray()
        assertEquals("GIF89a", String(bytes, 0, 6, Charsets.US_ASCII))
        assertEquals(0x3B.toByte(), bytes.last())

        // Verify standard JVM ImageIO GIF decoder reads every frame cleanly (proves LZW table sync!)
        val reader = ImageIO.getImageReadersByFormatName("gif").next()
        val iis = ImageIO.createImageInputStream(ByteArrayInputStream(bytes))
        reader.input = iis
        val frameCount = reader.getNumImages(true)
        assertEquals(6, frameCount)
        for (i in 0 until frameCount) {
            val decoded = reader.read(i)
            assertNotNull(decoded)
            assertEquals(width, decoded.width)
            assertEquals(height, decoded.height)
        }
    }
}
