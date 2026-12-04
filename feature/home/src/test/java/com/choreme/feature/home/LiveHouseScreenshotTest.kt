package com.choreme.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.choreme.core.model.home.tapGags
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.choreme.core.model.home.Gag
import com.choreme.core.model.home.Occasion
import com.choreme.core.model.home.SceneInput
import com.choreme.core.model.weather.Sky
import com.choreme.core.ui.theme.ChoreMeTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The living house in its special dates and with its little events, still pictures; saved to build/outputs/roborazzi. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "en-w411dp-h2400dp")
class LiveHouseScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private fun gallery(name: String, pictures: List<Pair<SceneInput, Pair<Gag?, Float>>>) {
        compose.setContent {
            ChoreMeTheme(darkTheme = false, dynamicColor = false) {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        pictures.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                pair.forEach { (scene, gag) ->
                                    LiveHouse(scene, Modifier.weight(1f), animated = false, previewGag = gag.first, previewAt = gag.second)
                                }
                            }
                        }
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    private fun scene(hour: Float, sky: Sky = Sky.CLEAR, occasion: Occasion? = null, people: Int = 2, urgent: Boolean = false, wind: Float = 14f) =
        SceneInput(hour, sky, wind, people, urgent, occasion, homeColors = (0 until people).toList())

    /** Every special date, in the weather and at the hour that suits it. */
    @Test
    fun occasions() = gallery(
        "live-house-occasions",
        listOf(
            scene(22f, occasion = Occasion.HALLOWEEN) to (Gag.GHOST to 0.5f),
            scene(21f, Sky.SNOW, Occasion.CHRISTMAS) to (Gag.SLEIGH to 0.5f),
            scene(11f, occasion = Occasion.CHRISTMAS) to (null to 0f),
            scene(22f, occasion = Occasion.CHRISTMAS) to (null to 0f),
            scene(11f, occasion = Occasion.EASTER) to (Gag.BUNNY to 0.7f),
            scene(15f, occasion = Occasion.CARNIVAL) to (Gag.CONFETTI to 0.3f),
            scene(22f, occasion = Occasion.SAO_JOAO) to (Gag.FIREWORKS to 0.45f),
            scene(23f, occasion = Occasion.NEW_YEAR) to (Gag.FIREWORKS to 0.4f),
            scene(11f, occasion = Occasion.CHILDRENS_DAY) to (Gag.BALLOONS to 0.5f),
            scene(20.5f, occasion = Occasion.HALLOWEEN) to (Gag.BATS to 0.5f),
        ),
    )

    /** The ordinary little events, and the house in a few weathers. */
    @Test
    fun gags() = gallery(
        "live-house-gags",
        listOf(
            scene(11f) to (Gag.BIRD to 0.5f),
            scene(11f, Sky.PARTLY_CLOUDY) to (Gag.CAT to 0.5f),
            scene(11f) to (Gag.KITE to 0.5f),
            scene(15f, Sky.PARTLY_CLOUDY) to (Gag.RAINBOW to 0.5f),
            scene(23f) to (Gag.SHOOTING_STAR to 0.4f),
            scene(11f) to (Gag.BUTTERFLY to 0.4f),
            scene(11f, Sky.CLOUDY) to (null to 0f),
            scene(22f, Sky.RAIN, urgent = true) to (null to 0f),
            scene(16f, Sky.STORM, people = 3) to (null to 0f),
        ),
    )

    /** Bahia's own dates and the family days. */
    @Test
    fun bahia() = gallery(
        "live-house-bahia",
        listOf(
            scene(10f, occasion = Occasion.BONFIM) to (Gag.CONFETTI to 0.3f),
            scene(17f, occasion = Occasion.IEMANJA) to (null to 0f),
            scene(11f, occasion = Occasion.DOIS_DE_JULHO) to (Gag.BALLOONS to 0.5f),
            scene(12f, occasion = Occasion.MOTHERS_DAY) to (Gag.HEARTS to 0.5f),
            scene(10f, occasion = Occasion.SPRING) to (Gag.HUMMINGBIRD to 0.5f),
            scene(21f, occasion = Occasion.FATHERS_DAY) to (null to 0f),
        ),
    )

    /** The new little events, the family in the yard and the moon in its phases. */
    @Test
    fun family() = gallery(
        "live-house-family",
        listOf(
            scene(11f).copy(laundryOut = true, trashOut = true, arriving = listOf(3)) to (null to 0f),
            scene(6.2f, people = 1) to (Gag.PLANE_BANNER to 0.5f),
            scene(15f) to (Gag.ICE_CREAM to 0.5f),
            scene(14f, Sky.RAIN, people = 3) to (Gag.GECKO to 0.5f),
            scene(23f).copy(meteors = true) to (Gag.METEORS to 0.5f),
            scene(18.3f).copy(arriving = listOf(1, 4)) to (null to 0f),
            scene(22f).copy(moonPhase = 0.25f) to (null to 0f),
            scene(2f).copy(moonPhase = 0.8f, warm = true) to (null to 0f),
        ),
    )

    /** Left alone on screen, the house lets something happen within about twenty seconds, and again after. */
    @Test
    fun gagsHappenWhileOnScreen() {
        val seen = mutableListOf<Gag>()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            ChoreMeTheme(darkTheme = false, dynamicColor = false) {
                LiveHouse(scene(11f), Modifier.fillMaxWidth(), animated = true, onGag = { seen += it })
            }
        }
        repeat(60) { compose.mainClock.advanceTimeBy(1_000) }
        org.junit.Assert.assertTrue("no gag in a minute: $seen", seen.size >= 2)
    }

    /** A tap on the house sets one of its little animals off at once. */
    @Test
    fun aTapSetsSomethingOff() {
        val seen = mutableListOf<Gag>()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            ChoreMeTheme(darkTheme = false, dynamicColor = false) {
                LiveHouse(scene(11f), Modifier.fillMaxWidth(), animated = true, onGag = { seen += it })
            }
        }
        // Less than the first quiet wait (at least 4 seconds), so nothing has happened by itself yet.
        repeat(2) { compose.mainClock.advanceTimeBy(500) }
        org.junit.Assert.assertTrue("something happened before the tap: $seen", seen.isEmpty())
        compose.onRoot().performTouchInput { click() }
        repeat(2) { compose.mainClock.advanceTimeBy(500) }
        org.junit.Assert.assertEquals(1, seen.size)
        org.junit.Assert.assertTrue("${seen.single()} is not a tap gag", seen.single() in tapGags(scene(11f)))
    }

    /** Finishing a chore throws confetti; finishing the last one of the day, fireworks. */
    @Test
    fun finishingChoresIsCelebrated() {
        val seen = mutableListOf<Gag>()
        var done by mutableStateOf(1)
        var left by mutableStateOf(3)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            ChoreMeTheme(darkTheme = false, dynamicColor = false) {
                LiveHouse(scene(11f), Modifier.fillMaxWidth(), animated = true, doneToday = done, leftToday = left, onGag = { seen += it })
            }
        }
        repeat(2) { compose.mainClock.advanceTimeBy(500) }
        org.junit.Assert.assertTrue("opening the screen is not a celebration: $seen", seen.isEmpty())
        done = 2; left = 2
        repeat(2) { compose.mainClock.advanceTimeBy(500) }
        org.junit.Assert.assertEquals(listOf(Gag.CONFETTI), seen)
        done = 4; left = 0
        repeat(2) { compose.mainClock.advanceTimeBy(500) }
        org.junit.Assert.assertEquals(listOf(Gag.CONFETTI, Gag.FIREWORKS), seen)
    }
}
