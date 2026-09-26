package com.example.prototype

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.example.ui.prototype.PanZoomCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Technical unit and dimensional verification test for Page 1 prototype.
 * Runs in local JVM test environment (Robolectric / JUnit).
 * NOTE: This is a headless environment test, not a physical hardware device test.
 */
class PageOneDimensionalVerificationTest {

    @Test
    fun verifyPageOneImageDimensionsAndAspect() {
        val file = File("prototype_assets/page_001_reference.png")
        assertTrue("Reference asset must exist on disk", file.exists())

        val fis = FileInputStream(file)
        val header = ByteArray(24)
        fis.read(header)
        fis.close()

        val buf = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN)
        buf.position(16)
        val width = buf.int
        val height = buf.int

        assertEquals("Width must match width_1260 standard", 1260, width)
        assertEquals("Height must match standard page height", 2038, height)

        val aspectRatio = width.toFloat() / height.toFloat()
        assertTrue("Aspect ratio must be approximately 0.6183", aspectRatio in 0.618f..0.619f)
    }

    @Test
    fun verifyPanZoomCalculationsAcrossScaleLevels() {
        // Pixel 8 container and content dimensions
        val containerSize = Size(1078f, 2399f)
        val contentSize = Size(1078f, 1743f)

        // Level 1: 1.0x (No zoom)
        val offset1x = PanZoomCalculator.clampOffset(
            proposedOffset = Offset(100f, 100f),
            contentSize = contentSize,
            containerSize = containerSize,
            scale = 1.0f
        )
        assertEquals("At 1.0x offset must be strictly zero (no empty gaps)", Offset.Zero, offset1x)

        // Level 2: 1.5x zoom
        // content becomes: 1078*1.5 = 1617 px wide, 1743*1.5 = 2614.5 px high
        // maxPanX = (1617 - 1078) / 2 = 269.5 px
        // maxPanY = (2614.5 - 2399) / 2 = 107.75 px
        val maxPanX1_5 = PanZoomCalculator.calculateMaxPan(contentSize.width, containerSize.width, 1.5f)
        val maxPanY1_5 = PanZoomCalculator.calculateMaxPan(contentSize.height, containerSize.height, 1.5f)
        assertEquals(269.5f, maxPanX1_5, 0.01f)
        assertEquals(107.75f, maxPanY1_5, 0.01f)

        // Test over-panning clamp (right, left, top, bottom)
        val clampedOverPan = PanZoomCalculator.clampOffset(
            proposedOffset = Offset(1000f, -1000f),
            contentSize = contentSize,
            containerSize = containerSize,
            scale = 1.5f
        )
        assertEquals(269.5f, clampedOverPan.x, 0.01f)
        assertEquals(-107.75f, clampedOverPan.y, 0.01f)

        // Level 3: 2.0x zoom
        val maxPanX2 = PanZoomCalculator.calculateMaxPan(contentSize.width, containerSize.width, 2.0f)
        val maxPanY2 = PanZoomCalculator.calculateMaxPan(contentSize.height, containerSize.height, 2.0f)
        assertEquals(539.0f, maxPanX2, 0.01f)
        assertEquals(543.5f, maxPanY2, 0.01f)

        // Level 4: 3.0x zoom
        val maxPanX3 = PanZoomCalculator.calculateMaxPan(contentSize.width, containerSize.width, 3.0f)
        val maxPanY3 = PanZoomCalculator.calculateMaxPan(contentSize.height, containerSize.height, 3.0f)
        assertEquals(1078.0f, maxPanX3, 0.01f)
        assertEquals(1415.0f, maxPanY3, 0.01f)

        // Repeated pan attempts past the boundary must stay strictly clamped without jumps
        var currentOffset = Offset.Zero
        for (i in 1..20) {
            currentOffset = PanZoomCalculator.clampOffset(
                proposedOffset = currentOffset + Offset(150f, 150f),
                contentSize = contentSize,
                containerSize = containerSize,
                scale = 3.0f
            )
        }
        assertEquals("Offset X must stay clamped at exactly maxPanX3", maxPanX3, currentOffset.x, 0.001f)
        assertEquals("Offset Y must stay clamped at exactly maxPanY3", maxPanY3, currentOffset.y, 0.001f)
    }

    @Test
    fun verifyNoGapOutsidePageAtMaximumPan() {
        // Pixel 8 container and content dimensions
        val containerWidth = 1078f
        val containerHeight = 2399f
        val contentWidth = 1078f
        val contentHeight = 1743f

        val containerSize = Size(containerWidth, containerHeight)
        val contentSize = Size(contentWidth, contentHeight)

        // When content is centered in container:
        val centerY = containerHeight / 2f
        val centerX = containerWidth / 2f

        val testScales = floatArrayOf(1.0f, 1.5f, 2.0f, 2.5f, 3.0f)

        for (scale in testScales) {
            val maxPanX = PanZoomCalculator.calculateMaxPan(contentWidth, containerWidth, scale)
            val maxPanY = PanZoomCalculator.calculateMaxPan(contentHeight, containerHeight, scale)

            val halfZoomedW = (contentWidth * scale) / 2f
            val halfZoomedH = (contentHeight * scale) / 2f

            // 1. Pan to maximum down (+maxPanY):
            // The top edge of the zoomed content in container coordinate space:
            val topEdgeAtMaxDown = centerY + maxPanY - halfZoomedH
            // 2. Pan to maximum up (-maxPanY):
            // The bottom edge of the zoomed content in container coordinate space:
            val bottomEdgeAtMaxUp = centerY - maxPanY + halfZoomedH

            if (scale > 1.0f) {
                // The zoomed content must completely cover the container top edge (Y <= 0)
                assertTrue(
                    "Top edge at max downward pan must not expose white gap inside container (Y <= 0): scale=$scale, topEdge=$topEdgeAtMaxDown",
                    topEdgeAtMaxDown <= 0.001f
                )
                // The zoomed content must completely cover the container bottom edge (Y >= containerHeight)
                assertTrue(
                    "Bottom edge at max upward pan must not expose white gap inside container (Y >= containerHeight): scale=$scale, bottomEdge=$bottomEdgeAtMaxUp",
                    bottomEdgeAtMaxUp >= containerHeight - 0.001f
                )
            }

            // 3. Pan to maximum right (+maxPanX):
            val leftEdgeAtMaxRight = centerX + maxPanX - halfZoomedW
            // 4. Pan to maximum left (-maxPanX):
            val rightEdgeAtMaxLeft = centerX - maxPanX + halfZoomedW

            if (scale > 1.0f) {
                assertTrue(
                    "Left edge at max right pan must not expose gap inside container (X <= 0): scale=$scale, leftEdge=$leftEdgeAtMaxRight",
                    leftEdgeAtMaxRight <= 0.001f
                )
                assertTrue(
                    "Right edge at max left pan must not expose gap inside container (X >= containerWidth): scale=$scale, rightEdge=$rightEdgeAtMaxLeft",
                    rightEdgeAtMaxLeft >= containerWidth - 0.001f
                )
            }
        }
    }
}
