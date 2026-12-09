package com.choreme.feature.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.LocalContext
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.choreme.core.model.chore.Chore
import com.choreme.core.model.chore.ChoreStatus
import com.choreme.core.model.widget.RowNote
import com.choreme.core.model.widget.WidgetSummary
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** What the home-screen widget shows, at each size. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "en")
class ChoreWidgetTest {
    private val today = LocalDate.of(2026, 12, 6)
    private val summary = WidgetSummary(
        mine = listOf(Chore(id = "h", title = "Hoover the living room", dueDate = today, status = ChoreStatus.CLAIMED, claimedBy = "me")),
        toDo = listOf(
            Chore(id = "l", title = "Water leak under the sink", dueDate = today, urgent = true),
            Chore(id = "d", title = "Wash dishes", dueDate = today),
            Chore(id = "t", title = "Tidy the garage", dueDate = today),
        ),
        toApprove = 2,
        toBuy = 5,
        missing = listOf("Nappies"),
        notes = mapOf("h" to RowNote.Yours, "l" to RowNote.Urgent(null), "d" to RowNote.TakenBy("Leo"), "t" to RowNote.Late(2)),
    )

    @Test
    fun `a large widget shows the count, every chore, what waits for an OK and what's missing`() = runGlanceAppWidgetUnitTest {
        setContext(ApplicationProvider.getApplicationContext())
        setAppWidgetSize(DpSize(300.dp, 320.dp))
        provideComposable { Content(LocalContext.current, WidgetData(summary)) }
        onNode(hasText("Needs doing")).assertExists()
        onNode(hasText("Hoover the living room")).assertExists()
        // Under each name, whose it is or how it stands; the one given to this person is marked as theirs.
        onNode(hasText("Yours")).assertExists()
        onNode(hasText("Urgent · nobody's on it")).assertExists()
        onNode(hasText("Leo is on it")).assertExists()
        onNode(hasText("Tidy the garage")).assertExists()
        onNode(hasText("2 days late")).assertExists()
        onNode(hasText("2 waiting for your OK")).assertExists()
        onNode(hasText("Missing: Nappies")).assertExists()
        onNode(hasText("Out of…")).assertExists()
    }

    @Test
    fun `a small widget keeps the count and the next chore only`() = runGlanceAppWidgetUnitTest {
        setContext(ApplicationProvider.getApplicationContext())
        setAppWidgetSize(DpSize(250.dp, 90.dp))
        provideComposable { Content(LocalContext.current, WidgetData(summary)) }
        onNode(hasText("Hoover the living room")).assertExists()
        onNode(hasText("Wash dishes")).assertDoesNotExist()
        onNode(hasText("to do")).assertExists()
        onNode(hasText("Out of…")).assertDoesNotExist()
    }

    @Test
    fun `nothing to do, and not in a family yet`() = runGlanceAppWidgetUnitTest {
        setContext(ApplicationProvider.getApplicationContext())
        setAppWidgetSize(DpSize(250.dp, 180.dp))
        provideComposable {
            Content(LocalContext.current, WidgetData(summary.copy(mine = emptyList(), toDo = emptyList(), toApprove = 0, missing = emptyList())))
        }
        onNode(hasText("All done for today!")).assertExists()
        onNode(hasText("Nothing right now")).assertExists()
        onNode(hasText("5 to buy")).assertExists()
    }

    @Test
    fun `a phone not in a family is told to open the app`() = runGlanceAppWidgetUnitTest {
        setContext(ApplicationProvider.getApplicationContext())
        setAppWidgetSize(DpSize(250.dp, 180.dp))
        provideComposable { Content(LocalContext.current, WidgetData(null)) }
        onNode(hasText("Open Nos Corre! to join your family")).assertExists()
    }
}
