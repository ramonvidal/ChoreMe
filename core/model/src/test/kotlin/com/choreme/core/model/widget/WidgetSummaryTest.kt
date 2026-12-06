package com.choreme.core.model.widget

import com.choreme.core.model.Role
import com.choreme.core.model.chore.Chore
import com.choreme.core.model.chore.ChoreStatus
import com.choreme.core.model.grocery.GroceryCategory
import com.choreme.core.model.grocery.GroceryItem
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class WidgetSummaryTest {
    private val today = LocalDate.of(2026, 12, 6)
    private val chores = listOf(
        Chore(id = "mine", title = "Hoover", dueDate = today, status = ChoreStatus.CLAIMED, claimedBy = "me"),
        Chore(id = "open", title = "Dishes", dueDate = today),
        Chore(id = "leak", title = "Leak", dueDate = today, urgent = true),
        Chore(id = "later", title = "Windows", dueDate = today.plusDays(3)),
        Chore(id = "check", title = "Bathroom", dueDate = today, status = ChoreStatus.PENDING_APPROVAL),
    )
    private val groceries = listOf(
        GroceryItem("n", "Nappies", GroceryCategory.PRODUCE, isNeeded = true, isStaple = false, urgent = true),
        GroceryItem("m", "Milk", GroceryCategory.PRODUCE, isNeeded = true, isStaple = true),
        GroceryItem("b", "Bread", GroceryCategory.BAKERY, isNeeded = false, isStaple = true),
    )

    @Test
    fun `yours first, then the rest with urgent ones on top, today's only`() {
        val summary = widgetSummary(chores, groceries, today, "me", Role.PARENT)
        assertEquals(listOf("mine", "leak", "open"), summary.all.map { it.id })
        assertEquals(3, summary.count)
    }

    @Test
    fun `parents see what waits for their OK, kids don't`() {
        assertEquals(1, widgetSummary(chores, groceries, today, "me", Role.PARENT).toApprove)
        assertEquals(0, widgetSummary(chores, groceries, today, "me", Role.KID).toApprove)
    }

    @Test
    fun `groceries to buy and the missing essentials`() {
        val summary = widgetSummary(chores, groceries, today, "me", Role.KID)
        assertEquals(2, summary.toBuy)
        assertEquals(listOf("Nappies"), summary.missing)
    }

    @Test
    fun `a chore just ticked on the widget is gone at once`() {
        val summary = widgetSummary(chores, groceries, today, "me", Role.PARENT, hidden = setOf("leak"))
        assertEquals(listOf("mine", "open"), summary.all.map { it.id })
    }

    @Test
    fun `rows grow with the widget's height`() {
        assertEquals(1, widgetRows(80f))
        assertEquals(1, widgetRows(110f))
        assertEquals(3, widgetRows(180f))
        assertEquals(8, widgetRows(600f))
    }

    @Test
    fun `the rooms' tasks stay off the widget`() {
        val withRoom = chores + Chore(id = "room", title = "Clean the toilet", dueDate = today, roomId = "bathroom") +
            Chore(id = "myroom", title = "Mop", dueDate = today, status = ChoreStatus.CLAIMED, claimedBy = "me", roomId = "kitchen")
        assertEquals(listOf("mine", "leak", "open"), widgetSummary(withRoom, groceries, today, "me", Role.PARENT).all.map { it.id })
    }
}
