package com.example.ui.prototype

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Pure helper function for calculating clamped pan offsets.
 * Strictly derived from:
 * - containerSize: Size of viewport/container
 * - contentSize: Base unzoomed size of the content
 * - scale: Current zoom factor (e.g. 1.0f, 1.5f, 2.0f, 3.0f)
 * - proposedOffset: The accumulated or target pan translation
 */
object PanZoomCalculator {
    fun calculateMaxPan(contentDimension: Float, containerDimension: Float, scale: Float): Float {
        val zoomedDimension = contentDimension * scale
        return if (zoomedDimension > containerDimension) {
            (zoomedDimension - containerDimension) / 2f
        } else {
            0f
        }
    }

    fun clampOffset(
        proposedOffset: Offset,
        contentSize: Size,
        containerSize: Size,
        scale: Float
    ): Offset {
        if (scale <= 1.0f || contentSize.width <= 0f || contentSize.height <= 0f) {
            return Offset.Zero
        }

        val maxPanX = calculateMaxPan(contentSize.width, containerSize.width, scale)
        val maxPanY = calculateMaxPan(contentSize.height, containerSize.height, scale)

        return Offset(
            x = proposedOffset.x.coerceIn(-maxPanX, maxPanX),
            y = proposedOffset.y.coerceIn(-maxPanY, maxPanY)
        )
    }
}

/**
 * Isolated prototype for fixed-layout Quran page rendering.
 * Does NOT touch or modify any production code.
 * Strictly adheres to measured aspect ratio: 1260 x 2038 (0.6183f).
 */
@Composable
fun FixedPageViewerPrototype(
    painter: Painter,
    modifier: Modifier = Modifier,
    pageNumber: Int = 1,
    minScale: Float = 1.0f,
    maxScale: Float = 3.0f,
    initialScale: Float = 1.0f,
    initialOffset: Offset = Offset.Zero,
    onResetZoom: () -> Unit = {}
) {
    var scale by remember { mutableFloatStateOf(initialScale) }
    var offset by remember { mutableStateOf(initialOffset) }

    var containerSize by remember { mutableStateOf(Size.Zero) }
    var contentSize by remember { mutableStateOf(Size.Zero) }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val newScale = (scale * zoomChange).coerceIn(minScale, maxScale)
        scale = newScale

        if (newScale <= 1f) {
            offset = Offset.Zero
        } else {
            val proposed = offset + panChange
            offset = PanZoomCalculator.clampOffset(
                proposedOffset = proposed,
                contentSize = contentSize,
                containerSize = containerSize,
                scale = newScale
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFFBF9F4)) // Classic soft cream Mushaf paper tone
            .onSizeChanged { intSize ->
                containerSize = Size(intSize.width.toFloat(), intSize.height.toFloat())
            }
            .testTag("fixed_page_container"),
        contentAlignment = Alignment.Center
    ) {
        // Exact measured aspect ratio of King Fahd Complex width_1260 page (1260 / 2038 = 0.618253f)
        val mushafAspectRatio = 1260f / 2038f

        Box(
            modifier = Modifier
                .aspectRatio(mushafAspectRatio)
                .fillMaxSize()
                .clip(RoundedCornerShape(4.dp))
                .onSizeChanged { intSize ->
                    contentSize = Size(intSize.width.toFloat(), intSize.height.toFloat())
                }
                .transformable(state = transformState)
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
                .testTag("fixed_page_canvas"),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painter,
                contentDescription = "المصحف الشريف - صفحة $pageNumber",
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("fixed_page_image")
            )
        }
    }
}
