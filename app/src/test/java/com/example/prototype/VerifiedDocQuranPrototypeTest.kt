package com.example.prototype

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.R
import com.example.ui.prototype.ExtractedQuranPage
import com.example.ui.prototype.QuranPageLayoutView
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [34])
class VerifiedDocQuranPrototypeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testExtractedDataIntegrity() {
        val candidates = listOf(
            File("src/main/assets/quran_pages_extracted.json"),
            File("app/src/main/assets/quran_pages_extracted.json"),
            File("../prototype_assets/extracted/quran_pages_extracted.json")
        )
        val jsonFile = candidates.firstOrNull { it.exists() }
        assertTrue("JSON file must exist at one candidate path", jsonFile != null && jsonFile.exists())
        val jsonString = jsonFile!!.readText()
        val jsonArray = JSONArray(jsonString)

        assertEquals("Must extract exactly 604 pages", 604, jsonArray.length())

        val page1 = jsonArray.getJSONObject(0)
        assertEquals("Page 1 number", 1, page1.getInt("pageNumber"))
        val page1Lines = page1.getJSONArray("lines")
        assertTrue("Page 1 must have at least 7 lines", page1Lines.length() >= 7)

        val l1 = page1Lines.getString(0)
        assertEquals("سُورَةُ الفَاتِحَةِ", l1)

        val l2 = page1Lines.getString(1)
        assertEquals("بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ ١", l2)

        val l3 = page1Lines.getString(2).trim()
        assertEquals("ٱلۡحَمۡدُ لِلَّهِ رَبِّ ٱلۡعَٰلَمِينَ ٢", l3)

        val lastLine = page1Lines.getString(page1Lines.length() - 1).trim()
        assertEquals("وَلَا ٱلضَّآلِّينَ ٧", lastLine)
    }

    @Test
    fun testRenderPageOneWithVerifiedFont() {
        val lines = listOf(
            "سُورَةُ الفَاتِحَةِ",
            "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ ١",
            "ٱلۡحَمۡدُ لِلَّهِ رَبِّ ٱلۡعَٰلَمِينَ ٢",
            "ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ ٣ مَٰلِكِ يَوۡمِ ٱلدِّينِ ٤",
            "إِيَّاكَ نَعۡبُدُ وَإِيَّاكَ نَسۡتَعِينُ ٥ ٱهۡدِنَا",
            "ٱلصِّرَٰطَ ٱلۡمُسۡتَقِيمَ ٦ صِرَٰطَ ٱلَّذِينَ أَنۡعَمۡتَ",
            "عَلَيۡهِمۡ غَيۡرِ ٱلۡمَغۡضُوبِ عَلَيۡهِمۡ",
            "وَلَا ٱلضَّآلِّينَ ٧"
        )
        val page1 = ExtractedQuranPage(1, lines)
        val fontFamily = FontFamily(Font(R.font.uthmanic_hafs_ver12, FontWeight.Normal))

        composeTestRule.setContent {
            QuranPageLayoutView(
                page = page1,
                fontFamily = fontFamily
            )
        }

        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/page_001_rendered_with_doc_text.png")
    }
}
