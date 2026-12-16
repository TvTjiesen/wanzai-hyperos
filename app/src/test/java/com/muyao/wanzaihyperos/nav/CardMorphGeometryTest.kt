package com.muyao.wanzaihyperos.nav

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CardMorphGeometryTest {
    private val viewport = Rect(12f, 34f, 412f, 834f)
    private val source = Rect(60f, 110f, 180f, 210f)
    private val hostOrigin = androidx.compose.ui.geometry.Offset(20f, 30f)
    private val destination = Rect(0f, 0f, 400f, 800f)

    @Test
    fun `endpoints are exact and interpolation is continuous`() {
        val sourceInHost = Rect(40f, 80f, 160f, 180f)
        assertEquals(sourceInHost, homeMorphBounds(source, viewport, hostOrigin, destination, 0f))
        assertEquals(destination, homeMorphBounds(source, viewport, hostOrigin, destination, 1f))
        val quarter = homeMorphBounds(source, viewport, hostOrigin, destination, 0.25f)!!
        val half = homeMorphBounds(source, viewport, hostOrigin, destination, 0.5f)!!
        val threeQuarter = homeMorphBounds(source, viewport, hostOrigin, destination, 0.75f)!!
        assertEquals(Rect(30f, 60f, 220f, 335f), quarter)
        assertEquals(Rect(20f, 40f, 280f, 490f), half)
        assertEquals(Rect(10f, 20f, 340f, 645f), threeQuarter)
        val forwardMid = interpolateHomeMorphBounds(sourceInHost, destination, 0.5f)
        val reverseMid = interpolateHomeMorphBounds(destination, sourceInHost, 0.5f)
        assertEquals(forwardMid, reverseMid)
        assertEquals(sourceInHost, interpolateHomeMorphBounds(destination, sourceInHost, 1f))
        assertEquals(destination, interpolateHomeMorphBounds(sourceInHost, destination, 1f))
    }

    @Test
    fun `visible top inset never substitutes for measured host origin`() {
        val firstVisibleFrame = Rect(12f, 34f, 412f, 834f)
        val changedVisibleFrame = Rect(12f, 58f, 412f, 834f)
        val expected = Rect(40f, 80f, 160f, 180f)
        assertEquals(expected, homeMorphBounds(source, firstVisibleFrame, hostOrigin, destination, 0f))
        assertEquals(expected, homeMorphBounds(source, changedVisibleFrame, hostOrigin, destination, 0f))
    }

    @Test
    fun `requires a measured finite host origin`() {
        assertNull(homeMorphBounds(source, viewport, null, destination, 0.5f))
        assertNull(homeMorphBounds(source, viewport, androidx.compose.ui.geometry.Offset.Unspecified, destination, 0.5f))
        assertEquals(Rect(40f, 80f, 160f, 180f), homeMorphBounds(source, viewport, hostOrigin, destination, 0f))
    }

    @Test
    fun `full page outline has an exact square endpoint`() {
        val end = HomeMorphClipShape(destination, 0f).createOutline(
            androidx.compose.ui.geometry.Size(400f, 800f),
            androidx.compose.ui.unit.LayoutDirection.Ltr,
            androidx.compose.ui.unit.Density(1f),
        )
        assertEquals(androidx.compose.ui.graphics.Outline.Rectangle(destination), end)
        val rounded = HomeMorphClipShape(source, 48f, continuous = true).createOutline(
            androidx.compose.ui.geometry.Size(400f, 800f),
            androidx.compose.ui.unit.LayoutDirection.Ltr,
            androidx.compose.ui.unit.Density(1f),
        )
        assert(rounded is androidx.compose.ui.graphics.Outline.Rounded)
    }

    @Test
    fun `source corner uses real density and capsule geometry`() {
        assertEquals(78f, HomeMorphCorners(26f, continuous = true).radiusPx(source, 3f), 0f)
        assertEquals(31.8f, HomeMorphCorners(10.6f).radiusPx(source, 3f), .001f)
        assertEquals(50f, HomeMorphCorners(capsule = true).radiusPx(source, 3f), 0f)
        assertEquals(0f, HomeMorphCorners().radiusPx(source, 3f), 0f)
    }

    @Test
    fun `rejects nonfinite geometry and progress`() {
        val destination = Rect(0f, 0f, 400f, 800f)
        assertNull(homeMorphBounds(Rect(Float.NaN, 0f, 10f, 10f), viewport, hostOrigin, destination, 0.5f))
        assertNull(homeMorphBounds(source, Rect(0f, 0f, Float.POSITIVE_INFINITY, 800f), hostOrigin, destination, 0.5f))
        assertNull(homeMorphBounds(source, viewport, hostOrigin, destination, Float.NaN))
        assertNull(homeMorphBounds(source, viewport, hostOrigin, destination, Float.POSITIVE_INFINITY))
    }
}
