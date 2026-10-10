package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.example.ui.components.AzanAudioExperienceCard
import com.example.ui.components.GuardianSettingsCard
import com.example.ui.components.KhatmaTrackerCard
import com.example.ui.components.QiblaCompassCard
import com.example.ui.theme.RafiqTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [34])
class CaptureAppVisualsTest {

    @get:Rule val composeTestRule = createComposeRule()

    @Test
    fun capture_01_KhatmaTracker() {
        composeTestRule.setContent {
            RafiqTheme {
                Surface(modifier = Modifier.padding(16.dp)) {
                    KhatmaTrackerCard(onNavigateToPage = {})
                }
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "app/src/test/screenshots/ui_khatma_tracker.png")
    }

    @Test
    fun capture_02_QiblaCompass() {
        composeTestRule.setContent {
            RafiqTheme {
                Surface(modifier = Modifier.padding(16.dp)) {
                    QiblaCompassCard(
                        latitude = 24.7136,
                        longitude = 46.6753,
                        cityName = "الرياض"
                    )
                }
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "app/src/test/screenshots/ui_qibla_compass.png")
    }

    @Test
    fun capture_03_GuardianSettings() {
        composeTestRule.setContent {
            RafiqTheme {
                Surface(modifier = Modifier.padding(16.dp)) {
                    GuardianSettingsCard()
                }
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "app/src/test/screenshots/ui_guardian_settings.png")
    }

    @Test
    fun capture_04_AzanExperience() {
        composeTestRule.setContent {
            RafiqTheme {
                Surface(modifier = Modifier.padding(16.dp)) {
                    AzanAudioExperienceCard()
                }
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "app/src/test/screenshots/ui_azan_player.png")
    }

    @Test
    fun capture_05_QuranPageThree() {
        composeTestRule.setContent {
            RafiqTheme(darkTheme = true) {
                com.example.ui.screens.QuranReaderView(
                    currentPageNumber = 3,
                    useBoldFont = false,
                    onJumpToPage = {},
                    onToggleBoldFont = {},
                    onBookmark = { _, _, _ -> },
                    isBookmarked = false,
                    audioState = com.example.data.model.QuranAudioState(),
                    onPlaySurah = {},
                    onTogglePlayPause = {},
                    onPlayFromAyah = {},
                    onPlaySingleAyah = {},
                    onOpenReciterSelector = {},
                    allSurahs = emptyList(),
                    isFullscreen = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "app/src/test/screenshots/ui_quran_page_003.png")
    }

    @Test
    fun capture_06_QuranPage604() {
        composeTestRule.setContent {
            RafiqTheme(darkTheme = true) {
                com.example.ui.screens.QuranReaderView(
                    currentPageNumber = 604,
                    useBoldFont = false,
                    onJumpToPage = {},
                    onToggleBoldFont = {},
                    onBookmark = { _, _, _ -> },
                    isBookmarked = false,
                    audioState = com.example.data.model.QuranAudioState(),
                    onPlaySurah = {},
                    onTogglePlayPause = {},
                    onPlayFromAyah = {},
                    onPlaySingleAyah = {},
                    onOpenReciterSelector = {},
                    allSurahs = emptyList(),
                    isFullscreen = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "app/src/test/screenshots/ui_quran_page_604.png")
    }
}
