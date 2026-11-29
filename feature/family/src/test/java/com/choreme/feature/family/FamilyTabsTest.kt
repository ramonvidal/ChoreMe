package com.choreme.feature.family

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.choreme.core.ui.theme.ChoreMeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The Family tab's two sub-tabs: People, and the Map handed in by the app. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "en-w411dp-h800dp")
class FamilyTabsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the sub-tabs switch between people and the map`() {
        compose.setContent {
            ChoreMeTheme(darkTheme = false, dynamicColor = false) {
                FamilyTabs(map = { Text("the map") }, people = { Text("the people") })
            }
        }
        compose.onNodeWithText("the people").assertExists()
        compose.onNodeWithText("Map").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("the map").assertExists()
        compose.onNodeWithText("People").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("the people").assertExists()
    }

    @Test
    fun `Casa's first steps open the map directly`() {
        var opened = 0
        compose.setContent {
            ChoreMeTheme(darkTheme = false, dynamicColor = false) {
                FamilyTabs(map = { Text("the map") }, openMap = true, onMapOpened = { opened++ }, people = { Text("the people") })
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("the map").assertExists()
        assertEquals(1, opened)
    }
}
