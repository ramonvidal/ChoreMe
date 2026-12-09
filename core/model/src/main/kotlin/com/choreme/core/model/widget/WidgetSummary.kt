package com.choreme.core.model.widget

import com.choreme.core.model.Role
import com.choreme.core.model.chore.Chore
import com.choreme.core.model.chore.buildTodayBoard
import com.choreme.core.model.grocery.GroceryItem
import com.choreme.core.model.grocery.groceriesToBuy
import com.choreme.core.model.grocery.urgentToBuy
import java.time.LocalDate

/** What the home-screen widget shows, worked out the same way as the app's tabs (without the rooms' tasks). */
data class WidgetSummary(
    /** Chores this person took that are due by today. */
    val mine: List<Chore>,
    /** Due by today and nobody's yet: urgent first, then the oldest. */
    val toDo: List<Chore>,
    /** For parents: finished by a kid, waiting for their OK. Always 0 for kids. */
    val toApprove: Int,
    /** On the grocery list. */
    val toBuy: Int,
    /** Essentials that ran out, by name. */
    val missing: List<String>,
    /** The line under each chore's name, by chore id. */
    val notes: Map<String, RowNote> = emptyMap(),
) {
    /** Everything there is to do, yours first. */
    val all: List<Chore> get() = mine + toDo
    val count: Int get() = mine.size + toDo.size
}

/**
 * The widget's view of the family. [hidden] are chores just ticked on the widget, left out at once while the change
 * is saved, so the tap shows straight away.
 */
fun widgetSummary(
    chores: List<Chore>,
    groceries: List<GroceryItem>,
    today: LocalDate,
    memberId: String,
    role: Role,
    hidden: Set<String> = emptySet(),
    /** Member names by id, for "Leo is on it". */
    names: Map<String, String> = emptyMap(),
): WidgetSummary {
    // The house's chores only, like the Corres tab: the rooms' tasks live in Cômodos, not on the home screen.
    val board = buildTodayBoard(chores.filter { it.id !in hidden && it.roomId == null }, today, memberId)
    return WidgetSummary(
        mine = board.mine,
        toDo = board.toDo,
        toApprove = if (role == Role.PARENT) board.awaitingApproval.size else 0,
        toBuy = groceries.groceriesToBuy(),
        missing = groceries.urgentToBuy().map { it.name },
        notes = (board.mine.map { it.id to RowNote.Yours } + board.toDo.map { it.id to rowNote(it, today, names) }).toMap(),
    )
}

/** What the widget says under a chore's name: whose it is, or how it stands. */
sealed interface RowNote {
    /** Taken by, or given to, the person looking. */
    data object Yours : RowNote
    /** Urgent; [takenBy] is who is on it, null when nobody is. */
    data class Urgent(val takenBy: String?) : RowNote
    /** Someone else is on it. */
    data class TakenBy(val name: String) : RowNote
    /** Nobody's, and this many days late. */
    data class Late(val days: Int) : RowNote
    /** Nobody's, due today: anyone can do it. */
    data object Free : RowNote
}

/** The note for a chore that isn't the person's own: urgent first, then who is on it, then how late it is. */
fun rowNote(chore: Chore, today: LocalDate, names: Map<String, String>): RowNote {
    val on = chore.claimedBy?.let { names[it] }
    return when {
        chore.urgent -> RowNote.Urgent(on)
        on != null -> RowNote.TakenBy(on)
        chore.dueDate < today -> RowNote.Late(java.time.temporal.ChronoUnit.DAYS.between(chore.dueDate, today).toInt())
        else -> RowNote.Free
    }
}

/**
 * How many chore rows fit in a widget this many dp tall: one in a small widget, then one for every 48 dp (rows are
 * as tall as a thumb-sized Done button) after the title and the bottom row.
 */
fun widgetRows(heightDp: Float): Int = when {
    heightDp < 110f -> 1
    else -> ((heightDp - 100f) / 48f).toInt().coerceIn(1, 6)
}
