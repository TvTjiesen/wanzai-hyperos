package com.muyao.wanzaihyperos.ui.home

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ColorSpace
import android.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WallpaperExifDecodeTest {
    @Test fun allEightExifOrientationsKeepDimensionsAndCornerMapping() = inFixture { directory ->
        for (orientation in 1..8) {
            val bitmap = requireNotNull(decodeWallpaperBitmap(jpeg(directory, orientation), 96, 96))
            try {
                assertEquals("orientation=$orientation width", if (orientation >= 5) 64 else 96, bitmap.width)
                assertEquals("orientation=$orientation height", if (orientation >= 5) 96 else 64, bitmap.height)
                assertArgbSrgb(bitmap)
                assertCorners(bitmap, orientation)
            } finally { bitmap.recycle() }
        }
    }

    @Test fun orientedOutputHonorsPixelAndByteBudgetsIndependently() = inFixture { directory ->
        val budgets = listOf(WallpaperBudget(384, 24_576), WallpaperBudget(6_144, 1_536))
        for (orientation in 1..8) {
            val file = jpeg(directory, orientation)
            for (budget in budgets) {
                val bitmap = requireNotNull(decodeWallpaperBitmap(file, 96, 96, budget))
                try {
                    assertEquals(if (orientation >= 5) 16 else 24, bitmap.width)
                    assertEquals(if (orientation >= 5) 24 else 16, bitmap.height)
                    assertTrue(bitmap.width.toLong() * bitmap.height <= budget.maxPixels)
                    assertTrue(bitmap.allocationByteCount.toLong() <= budget.maxArgbBytes)
                    assertArgbSrgb(bitmap)
                    assertCorners(bitmap, orientation)
                } finally { bitmap.recycle() }
            }
        }
    }

    @Test fun corruptMissingAndInvalidTargetInputsReturnNull() = inFixture { directory ->
        val empty = File(directory, "empty.img").apply { writeBytes(byteArrayOf()) }
        val corrupt = File(directory, "corrupt.img").apply { writeBytes(byteArrayOf(1, 7, 3, 9)) }
        val valid = jpeg(directory, 6)
        val truncated = File(directory, "truncated.jpg").apply { writeBytes(valid.readBytes().copyOf(16)) }
        listOf(empty, corrupt, truncated, File(directory, "missing.jpg")).forEach {
            assertNull(it.name, decodeWallpaperBitmap(it, 96, 96))
        }
        assertNull(decodeWallpaperBitmap(valid, 0, 96))
        assertNull(decodeWallpaperBitmap(valid, 96, 0))
    }

    @Test fun mainThreadStillRefusesDecode() = inFixture { directory ->
        val file = jpeg(directory, 6)
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            assertNull(decodeWallpaperBitmap(file, 96, 96))
        }
    }

    @Test fun suspendLoaderPublishesOrientedImageAndReusesCache() = inFixture { directory ->
        val file = jpeg(directory, 6)
        val first = requireNotNull(loadWallpaper(file, 96, 96))
        val second = requireNotNull(loadWallpaper(file, 96, 96))
        assertEquals(64, first.bitmap.width)
        assertEquals(96, first.bitmap.height)
        assertSame(first, second)
        assertTrue(first.stats.topBand.red.isFinite())
        assertTrue(first.stats.overall.blue.isFinite())
        // The cache owns this bitmap; do not recycle it here.
    }

    private fun inFixture(test: suspend (File) -> Unit) = runBlocking {
        withContext(Dispatchers.IO) {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val directory = File(context.cacheDir, "wallpaper-exif-${UUID.randomUUID()}")
            check(directory.mkdirs())
            try { test(directory) } finally { directory.deleteRecursively() }
        }
    }

    private fun jpeg(directory: File, orientation: Int): File {
        val file = File(directory, "orientation-$orientation.jpg")
        val source = Bitmap.createBitmap(96, 64, Bitmap.Config.ARGB_8888)
        try {
            for (y in 0 until source.height) for (x in 0 until source.width) {
                val color = when {
                    y < 32 && x < 48 -> Color.RED
                    y < 32 -> Color.GREEN
                    x < 48 -> Color.BLUE
                    else -> Color.YELLOW
                }
                source.setPixel(x, y, color)
            }
            file.outputStream().use { check(source.compress(Bitmap.CompressFormat.JPEG, 100, it)) }
        } finally { source.recycle() }
        ExifInterface(file.absolutePath).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
            saveAttributes()
        }
        assertEquals(orientation, ExifInterface(file.absolutePath).getAttributeInt(
            ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED))
        return file
    }

    private fun assertArgbSrgb(bitmap: Bitmap) {
        assertEquals(Bitmap.Config.ARGB_8888, bitmap.config)
        assertEquals(ColorSpace.get(ColorSpace.Named.SRGB), bitmap.colorSpace)
    }

    private fun assertCorners(bitmap: Bitmap, orientation: Int) {
        val colors = intArrayOf(Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW)
        val permutation = when (orientation) {
            1 -> intArrayOf(0, 1, 2, 3)
            2 -> intArrayOf(1, 0, 3, 2)
            3 -> intArrayOf(3, 2, 1, 0)
            4 -> intArrayOf(2, 3, 0, 1)
            5 -> intArrayOf(0, 2, 1, 3)
            6 -> intArrayOf(2, 0, 3, 1)
            7 -> intArrayOf(3, 1, 2, 0)
            8 -> intArrayOf(1, 3, 0, 2)
            else -> error("Invalid fixture orientation")
        }
        for (corner in 0..3) {
            val x = bitmap.width * (if (corner % 2 == 0) 1 else 3) / 4
            val y = bitmap.height * (if (corner < 2) 1 else 3) / 4
            val actual = bitmap.getPixel(x, y)
            val expected = colors[permutation[corner]]
            val message = "orientation=$orientation corner=$corner actual=$actual expected=$expected"
            assertEquals(message, Color.red(expected).toDouble(), Color.red(actual).toDouble(), 32.0)
            assertEquals(message, Color.green(expected).toDouble(), Color.green(actual).toDouble(), 32.0)
            assertEquals(message, Color.blue(expected).toDouble(), Color.blue(actual).toDouble(), 32.0)
        }
    }
}
