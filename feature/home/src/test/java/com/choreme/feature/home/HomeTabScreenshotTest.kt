package com.choreme.feature.home

import com.choreme.core.ui.LocalShowAddButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.choreme.core.model.chore.Chore
import com.choreme.core.model.home.DayTimeline
import com.choreme.core.model.home.EventEntry
import com.choreme.core.model.home.TripEntry
import com.choreme.core.model.room.Room
import com.choreme.core.model.room.RoomNudge
import com.choreme.core.model.room.RoomType
import com.choreme.core.model.room.YourTask
import com.choreme.core.model.weather.Moment
import com.choreme.core.model.weather.PlanEntry
import com.choreme.core.model.weather.TripMode
import com.choreme.core.model.weather.WeatherHour
import com.choreme.core.model.weather.adviceFor
import com.choreme.core.ui.theme.ChoreMeTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** The whole Home tab: the weather house on top, the day's card and its timeline; saved to build/outputs/roborazzi. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "en-w411dp-h1800dp")
class HomeTabScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val monday = LocalDate.of(2026, 11, 16)
    private fun hour(h: Int, temp: Double, code: Int, rain: Int = 0, mm: Double = 0.0) =
        WeatherHour(monday.atTime(h, 0), temp, temp - 3, rain, mm, 14.0, 30.0, 70, 1.0, code)

    private fun trip(who: String, title: String, at: Int, mode: TripMode, hours: List<WeatherHour>) = TripEntry(
        LocalTime.of(at, 0),
        Moment(PlanEntry("t$at", who, title, setOf(DayOfWeek.MONDAY), LocalTime.of(at, 0), 40, mode), monday.atTime(at, 0), monday.atTime(at, 40), adviceFor(hours, mode)),
        who,
    )

    private val timeline = DayTimeline(
        date = monday,
        allDay = listOf("Grandma visits"),
        entries = listOf(
            trip("Ramon", "Work", 8, TripMode.BIKE, listOf(hour(8, 6.0, 63, 80, 1.4))),
            EventEntry(LocalTime.of(15, 30), "Dentist: Mia", "Dr. Weber"),
            trip("Ana", "Gym", 18, TripMode.WALK, listOf(hour(18, 11.0, 0))),
        ),
        choresToDo = 3,
        choresMine = 1,
        groceriesToBuy = 5,
        roomTasks = 2,
        urgent = listOf(Chore("u1", "Water leak under the sink", dueDate = monday, urgent = true), Chore("u2", "Fix the fuse", dueDate = monday, urgent = true)),
    )

    private val state = HomeUiState(
        urgentGroceries = listOf("Nappies"),
        yours = listOf(
            YourTask(Chore("y1", "Water the plants", dueDate = monday), null),
            YourTask(Chore("y2", "Mop the floor", dueDate = monday, roomId = "k"), Room("k", "Kitchen", RoomType.KITCHEN)),
        ),
        nudge = RoomNudge(Room("b", "Bathroom", RoomType.BATHROOM), Chore("n1", "Clean the toilet", dueDate = monday.minusDays(9), roomId = "b"), 9),
        loading = false,
        date = monday,
        weather = HomeWeatherState(loading = false, now = hour(12, 8.0, 63, 80, 1.4), moments = emptyList(), hour = 11f, peopleHome = 2, urgent = true, animated = false),
        timeline = timeline,
    )

    /** The same day typed in Portuguese, for the Baianês store pictures. */
    private val portugueseState = state.copy(
        yours = listOf(
            YourTask(Chore("y1", "Aguar as plantas", dueDate = monday), null),
            YourTask(Chore("y2", "Passar pano", dueDate = monday, roomId = "k"), Room("k", "Cozinha", RoomType.KITCHEN)),
        ),
        urgentGroceries = listOf("Fraldas"),
        nudge = RoomNudge(Room("b", "Banheiro", RoomType.BATHROOM), Chore("n1", "Limpar o vaso", dueDate = monday.minusDays(9), roomId = "b"), 9),
        timeline = timeline.copy(
            allDay = listOf("Vovó vem visitar"),
            entries = listOf(
                trip("Ramon", "Trabalho", 8, TripMode.BIKE, listOf(hour(8, 6.0, 63, 80, 1.4))),
                EventEntry(LocalTime.of(15, 30), "Dentista: Mia", "Dr. Weber"),
                trip("Ana", "Academia", 18, TripMode.WALK, listOf(hour(18, 11.0, 0))),
            ),
            urgent = listOf(Chore("u1", "Vazamento debaixo da pia", dueDate = monday, urgent = true), Chore("u2", "Trocar o fusível", dueDate = monday, urgent = true)),
        ),
    )

    private fun shoot(name: String, state: HomeUiState, dark: Boolean) {
        compose.setContent {
            // The Play Store pictures leave out the floating Add button.
            CompositionLocalProvider(LocalShowAddButton provides !name.startsWith("store-")) {
            ChoreMeTheme(darkTheme = dark, dynamicColor = false) {
                Surface(Modifier.fillMaxSize()) { Column { HomeSubTabs(0) {}; HomeContent(state, onOpenChores = {}, onAddChore = {}, onOpenGroceries = {}, onAddEvent = {}) } }
            }
        }
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    @Test
    fun day() {
        shoot("tab-home", state, dark = false)
        compose.onAllNodesWithText("Today").assertCountEquals(2)
        compose.onNodeWithText("Dentist: Mia").assertExists()
        // The urgent chores and the missing essential, in one list inside the day card.
        compose.onAllNodesWithText("Urgent").assertCountEquals(2)
        compose.onNodeWithText("Water leak under the sink").assertExists()
        compose.onNodeWithText("Missing").assertExists()
        compose.onNodeWithText("Nappies").assertExists()
        // No buttons repeating the counts the tabs already show.
        compose.onAllNodesWithText("Chores (4)").assertCountEquals(0)
        // The gym trip shows once (in the day list), not again on the weather card.
        compose.onAllNodesWithText("Gym", substring = true).assertCountEquals(1)
        compose.onNodeWithText("2 events · 2 room tasks for you").assertExists()
        compose.onNodeWithText("Grandma visits").assertExists()
        // What this person took, with the room of a room task, and a late room nobody is on.
        compose.onNodeWithText("For you today").assertExists()
        compose.onNodeWithText("Mop the floor").assertExists()
        compose.onNodeWithText("Kitchen").assertExists()
        compose.onNodeWithText("Bathroom: Clean the toilet, 9 days overdue and nobody on it").assertExists()
    }

    @Test
    fun dayDark() = shoot("tab-home-dark", state, dark = true)

    @Test
    fun quietDay() {
        shoot("tab-home-quiet", state.copy(timeline = timeline.copy(allDay = emptyList(), entries = emptyList(), choresToDo = 0, choresMine = 0, groceriesToBuy = 0)), dark = false)
        compose.onNodeWithText("A quiet day").assertExists()
    }

    // Google Play screenshots: 1080 x 1920, in English and in Baianês.
    @Test
    @Config(qualifiers = "en-w360dp-h640dp-xxhdpi")
    fun storeEn() = shoot("store-1-home-en", state, dark = false)

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h640dp-xxhdpi")
    fun storePt() {
        shoot("store-1-home-pt", portugueseState, dark = false)
        compose.onNodeWithText("Vazamento debaixo da pia").assertExists()
    }

    /** A new family: the getting-started card with two steps done. */
    @Test
    fun gettingStarted() {
        val steps = com.choreme.core.model.home.firstRunSteps(
            com.choreme.core.model.home.SetupFacts(hasPlace = true, sharing = false, notificationsAllowed = true, hasTrip = false, isParent = true),
        )
        compose.setContent {
            ChoreMeTheme(darkTheme = false, dynamicColor = false) {
                Surface(Modifier.fillMaxSize()) {
                    Column {
                        HomeSubTabs(0) {}
                        HomeContent(state, onOpenChores = {}, onAddChore = {}, onOpenGroceries = {}, onAddEvent = {}, setupSteps = steps)
                    }
                }
            }
        }
        compose.onNodeWithText("Getting started").assertExists()
        compose.onNodeWithText("Save your home on the map").assertExists()
        compose.onNodeWithText("Hide this").assertExists()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/tab-home-getting-started.png")
    }

    /** "Done" on For you today finishes that chore, and the day's links reach the Agenda. */
    @Test
    fun doneAndAgendaLinkReachTheApp() {
        val done = mutableListOf<String>()
        var agenda = 0
        compose.setContent {
            ChoreMeTheme(darkTheme = false, dynamicColor = false) {
                Surface(Modifier.fillMaxSize()) {
                    HomeContent(state, onOpenChores = {}, onAddChore = {}, onOpenGroceries = {}, onAddEvent = {}, onDone = { done += it.title }, onOpenAgenda = { agenda++ })
                }
            }
        }
        compose.onAllNodesWithText("Done").onFirst().performScrollTo().performClick()
        org.junit.Assert.assertEquals(listOf("Water the plants"), done)
        compose.onNodeWithText("Agenda ›", substring = true).performScrollTo().performClick()
        org.junit.Assert.assertEquals(1, agenda)
    }

    /** The day card's urgent rows lead to their tab; a late room nobody is on can be taken from Casa. */
    @Test
    fun urgentRowsAndTakingARoomTask() {
        var chores = 0
        var groceries = 0
        val taken = mutableListOf<String>()
        compose.setContent {
            ChoreMeTheme(darkTheme = false, dynamicColor = false) {
                Surface(Modifier.fillMaxSize()) {
                    HomeContent(
                        state,
                        onOpenChores = { chores++ },
                        onAddChore = {},
                        onOpenGroceries = { groceries++ },
                        onAddEvent = {},
                        onTake = { taken += it.title },
                    )
                }
            }
        }
        compose.onNodeWithText("Nappies").performScrollTo().performClick()
        org.junit.Assert.assertEquals(1, groceries)
        compose.onNodeWithText("Fix the fuse").performScrollTo().performClick()
        org.junit.Assert.assertEquals(1, chores)
        compose.onNodeWithText("I'll take it").performScrollTo().performClick()
        org.junit.Assert.assertEquals(listOf("Clean the toilet"), taken)
    }
}
