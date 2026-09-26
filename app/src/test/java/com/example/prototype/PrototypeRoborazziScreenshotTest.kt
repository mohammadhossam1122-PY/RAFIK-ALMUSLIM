package com.example.prototype

import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.ui.prototype.FixedPageViewerPrototype
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Visual Compose UI test capturing screenshots under Pixel 8 configuration:
 * 1. Default (1.0x)
 * 2. Max pan Right at 2.0x (offset.x = +539.0f)
 * 3. Max pan Left at 2.0x (offset.x = -539.0f)
 * 4. Max pan Down at 2.0x (offset.y = +543.5f)
 * 5. Max pan Up at 2.0x (offset.y = -543.5f)
 * 6. Max pan at 1.5x (offset = (269.5f, 107.75f))
 * 7. Max pan at 3.0x (offset = (1078.0f, 1415.0f))
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [34])
class PrototypeRoborazziScreenshotTest {

    @get:Rule val composeTestRule = createComposeRule()

    private fun loadReferenceBitmap(): BitmapPainter {
        val assetFile = File("prototype_assets/page_001_reference.png")
        val bitmap = BitmapFactory.decodeFile(assetFile.absolutePath)
        return BitmapPainter(bitmap.asImageBitmap())
    }

    @Test
    fun capture_01_NormalState() {
        val painter = loadReferenceBitmap()
        composeTestRule.setContent {
            FixedPageViewerPrototype(
                painter = painter,
                modifier = Modifier.fillMaxSize(),
                initialScale = 1.0f,
                initialOffset = Offset.Zero
            )
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/screenshot_01_normal_1x.png")
    }

    @Test
    fun capture_02_MaxPanRight_2x() {
        val painter = loadReferenceBitmap()
        val offset = Offset(539.0f, 0f)
        composeTestRule.setContent {
            FixedPageViewerPrototype(
                painter = painter,
                modifier = Modifier.fillMaxSize(),
                initialScale = 2.0f,
                initialOffset = offset
            )
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/screenshot_02_max_pan_right_2x.png")
    }

    @Test
    fun capture_03_MaxPanLeft_2x() {
        val painter = loadReferenceBitmap()
        val offset = Offset(-539.0f, 0f)
        composeTestRule.setContent {
            FixedPageViewerPrototype(
                painter = painter,
                modifier = Modifier.fillMaxSize(),
                initialScale = 2.0f,
                initialOffset = offset
            )
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/screenshot_03_max_pan_left_2x.png")
    }

    @Test
    fun capture_04_MaxPanDown_2x() {
        val painter = loadReferenceBitmap()
        val offset = Offset(0f, 543.5f)
        composeTestRule.setContent {
            FixedPageViewerPrototype(
                painter = painter,
                modifier = Modifier.fillMaxSize(),
                initialScale = 2.0f,
                initialOffset = offset
            )
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/screenshot_04_max_pan_down_2x.png")
    }

    @Test
    fun capture_05_MaxPanUp_2x() {
        val painter = loadReferenceBitmap()
        val offset = Offset(0f, -543.5f)
        composeTestRule.setContent {
            FixedPageViewerPrototype(
                painter = painter,
                modifier = Modifier.fillMaxSize(),
                initialScale = 2.0f,
                initialOffset = offset
            )
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/screenshot_05_max_pan_up_2x.png")
    }

    @Test
    fun capture_06_MaxPanExtremes_1_5x() {
        val painter = loadReferenceBitmap()
        val offset = Offset(269.5f, 107.75f)
        composeTestRule.setContent {
            FixedPageViewerPrototype(
                painter = painter,
                modifier = Modifier.fillMaxSize(),
                initialScale = 1.5f,
                initialOffset = offset
            )
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/screenshot_06_max_pan_1_5x.png")
    }

    @Test
    fun capture_07_MaxPanExtremes_3x() {
        val painter = loadReferenceBitmap()
        val offset = Offset(1078.0f, 1415.0f)
        composeTestRule.setContent {
            FixedPageViewerPrototype(
                painter = painter,
                modifier = Modifier.fillMaxSize(),
                initialScale = 3.0f,
                initialOffset = offset
            )
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/screenshot_07_max_pan_3x.png")
    }
}
