package com.choreme.feature.widget

import com.choreme.core.model.parentIds
import kotlinx.coroutines.coroutineScope
import com.choreme.core.model.chore.complete
import com.choreme.core.model.Role
import com.choreme.core.chores.ChoreChanger
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.action.actionParametersOf
import androidx.glance.action.ActionParameters
import com.choreme.core.ui.ChoreNames
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.layout.Box
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.material3.ColorProviders
import com.choreme.core.ui.theme.ChoreMeDarkColors
import com.choreme.core.ui.theme.ChoreMeLightColors
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.choreme.core.data.ChoreRepository
import com.choreme.core.data.FamilyRepository
import com.choreme.core.data.FirebaseAvailability
import com.choreme.core.data.GroceryRepository
import com.choreme.core.model.chore.Chore
import com.choreme.core.model.widget.WidgetSummary
import com.choreme.core.model.widget.widgetRows
import com.choreme.core.model.widget.widgetSummary
import androidx.glance.LocalSize
import androidx.glance.appwidget.SizeMode
import com.choreme.core.model.session.SessionState
import com.choreme.core.ui.DeepLinks
import com.choreme.core.ui.icon
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import androidx.glance.color.ColorProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.remember
import com.choreme.core.model.widget.RowNote
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Glance widgets are created by Android, not Hilt, so they ask for their dependencies here. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun availability(): FirebaseAvailability
    fun families(): FamilyRepository
    fun chores(): ChoreRepository
    fun groceries(): GroceryRepository
    fun changer(): ChoreChanger
}

/** What the widget draws: [summary] is null until the phone is in a family. */
internal data class WidgetData(val summary: WidgetSummary?)

class ChoreWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ChoreWidget()
}

/** Chores ticked on the widget whose change is still being saved: left out at once, so the tap shows straight away. */
internal object PendingDone {
    val ids: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()
}

internal class ChoreWidget : GlanceAppWidget() {
    // The real size, so a small widget shows the count and the next chore, a tall one the whole list.
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = load(context)
        provideContent {
            // The app's own colours, not the wallpaper's.
            GlanceTheme(colors = ColorProviders(light = ChoreMeLightColors, dark = ChoreMeDarkColors)) { Content(context, data) }
        }
    }

    private suspend fun load(context: Context): WidgetData {
        val deps = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
        if (!deps.availability().isConfigured) return WidgetData(null)
        val session = withTimeoutOrNull(TIMEOUT_MS) { deps.families().session.first { it != SessionState.Loading } }
            as? SessionState.InFamily ?: return WidgetData(null)
        val chores = withTimeoutOrNull(TIMEOUT_MS) { deps.chores().observeChores(session.familyId).first() }.orEmpty()
        val items = withTimeoutOrNull(TIMEOUT_MS) { deps.groceries().observeItems(session.familyId).first() }.orEmpty()
        val members = withTimeoutOrNull(TIMEOUT_MS) { deps.families().observeMembers(session.familyId).first() }.orEmpty()
        return WidgetData(
            widgetSummary(chores, items, LocalDate.now(), session.memberId, session.role, PendingDone.ids.toSet(), members.associate { it.id to it.name }),
        )
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
    }
}

/** The widget's own colours (the app's Sunny palette), for day and night; the home screen sets which. */
private object W {
    val page = ColorProvider(day = Color(0xFFFAF7F0), night = Color(0xFF14120F))
    val card = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF1F1D19))
    val tile = ColorProvider(day = Color(0xFFF3EEE3), night = Color(0xFF2C2924))
    val ink = ColorProvider(day = Color(0xFF1F1B16), night = Color(0xFFEFEAE0))
    val muted = ColorProvider(day = Color(0xFF6B645A), night = Color(0xFFB8B1A4))
    val brand = ColorProvider(day = Color(0xFFFEC204), night = Color(0xFFFEC204))
    val onBrand = ColorProvider(day = Color(0xFF1F1B16), night = Color(0xFF1F1B16))
    val onBrandSoft = ColorProvider(day = Color(0xFF5A4500), night = Color(0xFF5A4500))
    val white = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFFFFFFFF))
    val ok = ColorProvider(day = Color(0xFF2E6B52), night = Color(0xFF8FCBAE))
    val okSoft = ColorProvider(day = Color(0xFFDDEBE4), night = Color(0xFF1F4A38))
    val onOk = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF0B3524))
    val red = ColorProvider(day = Color(0xFFB42318), night = Color(0xFFFFB4AB))
    val redSoft = ColorProvider(day = Color(0xFFFDE3EE), night = Color(0xFF5C1A15))
    val button = ColorProvider(day = Color(0xFF1F1B16), night = Color(0xFFFEC204))
    val onButton = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF1F1B16))
}

/**
 * The widget: a yellow header with "Needs doing", the count and the date; each chore a little card with its picture
 * in a circle, a line saying whose it is or how it stands, and a round Done; yours green, urgent ones red. At the
 * bottom the way to the grocery list, with the essentials that ran out. A one-row widget shows the count and the
 * next chore; with nothing left, a little celebration.
 */
@Composable
internal fun Content(context: Context, data: WidgetData) {
    val openApp = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent()
    val openGroceries = Intent(Intent.ACTION_VIEW, Uri.parse(DeepLinks.GROCERIES))
        .setPackage(context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    val height = LocalSize.current.height.value
    val summary = data.summary

    if (summary != null && height < SMALL_HEIGHT_DP) {
        SmallContent(context, summary, openApp)
        return
    }
    Column(
        modifier = GlanceModifier.fillMaxSize().background(W.page).cornerRadius(24.dp).clickable(actionStartActivity(openApp)),
    ) {
        Header(context, summary)
        Column(GlanceModifier.fillMaxWidth().defaultWeight().padding(horizontal = 10.dp, vertical = 8.dp)) {
            when {
                summary == null -> Text(context.getString(R.string.widget_not_set_up), style = TextStyle(fontSize = 14.sp, color = W.ink))
                summary.count == 0 -> AllDone(context)
                else -> {
                    // A kid's finished chore waits for a parent: say so where the parent looks.
                    if (summary.toApprove > 0) {
                        Text(
                            context.resources.getQuantityString(R.plurals.widget_to_approve, summary.toApprove, summary.toApprove) + " ›",
                            maxLines = 1,
                            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = W.red),
                            modifier = GlanceModifier.padding(start = 4.dp, bottom = 6.dp),
                        )
                    }
                    val rows = widgetRows(height)
                    summary.all.take(rows).forEach { chore ->
                        ChoreRow(context, chore, summary.notes[chore.id] ?: RowNote.Free)
                        Spacer(GlanceModifier.height(6.dp))
                    }
                    if (summary.count > rows) {
                        Text(
                            context.getString(R.string.widget_more, summary.count - rows),
                            style = TextStyle(fontSize = 12.sp, color = W.muted),
                            modifier = GlanceModifier.padding(start = 6.dp),
                        )
                    }
                }
            }
        }
        if (summary != null) {
            Row(GlanceModifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    GlanceModifier.height(TOUCH_DP.dp).cornerRadius((TOUCH_DP / 2).dp).background(W.button).padding(horizontal = 16.dp)
                        .clickable(actionStartActivity(openGroceries)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        ImageProvider(com.choreme.core.ui.R.drawable.ic_shopping_cart),
                        contentDescription = null,
                        modifier = GlanceModifier.size(18.dp),
                        colorFilter = ColorFilter.tint(W.onButton),
                    )
                    Spacer(GlanceModifier.width(8.dp))
                    Text(context.getString(R.string.widget_out_of), style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = W.onButton))
                }
                Spacer(GlanceModifier.width(10.dp))
                when {
                    // Essentials that ran out first, in a pink pill, like on Casa.
                    summary.missing.isNotEmpty() -> Text(
                        context.getString(R.string.widget_missing, summary.missing.joinToString(", ")),
                        maxLines = 1,
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = W.red),
                        modifier = GlanceModifier.background(W.redSoft).cornerRadius(14.dp).padding(horizontal = 10.dp, vertical = 5.dp)
                            .clickable(actionStartActivity(openGroceries)),
                    )
                    summary.toBuy > 0 -> Text(
                        context.getString(R.string.widget_to_buy, summary.toBuy),
                        style = TextStyle(fontSize = 13.sp, color = W.muted),
                    )
                }
            }
        }
    }
}

/** The yellow band: "Needs doing", the count in a white badge, and today's date. */
@Composable
private fun Header(context: Context, summary: WidgetSummary?) {
    val date = remember { LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())).replace(".", "") }
    Row(GlanceModifier.fillMaxWidth().background(W.brand).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(context.getString(R.string.widget_title), maxLines = 1, style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = W.onBrand))
        if (summary != null && summary.count > 0) {
            Spacer(GlanceModifier.width(8.dp))
            Text(
                summary.count.toString(),
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = W.onBrand),
                modifier = GlanceModifier.background(W.white).cornerRadius(12.dp).padding(horizontal = 9.dp, vertical = 1.dp),
            )
        }
        Spacer(GlanceModifier.defaultWeight())
        Text(date, maxLines = 1, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = W.onBrandSoft))
    }
}

/** One chore as a little card: its picture in a circle, its name, whose it is or how it stands, and the round Done. */
@Composable
private fun ChoreRow(context: Context, chore: Chore, note: RowNote) {
    val mine = note == RowNote.Yours
    val urgent = chore.urgent
    Row(
        GlanceModifier.fillMaxWidth().height(ROW_DP.dp).background(if (mine) W.okSoft else W.card).cornerRadius(18.dp).padding(start = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            GlanceModifier.size(34.dp).cornerRadius(17.dp).background(
                when {
                    mine -> W.card
                    urgent -> W.redSoft
                    else -> W.tile
                },
            ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(chore.template.icon),
                contentDescription = null,
                modifier = GlanceModifier.size(20.dp),
                colorFilter = ColorFilter.tint(
                    when {
                        urgent -> W.red
                        mine -> W.ok
                        else -> W.muted
                    },
                ),
            )
        }
        Spacer(GlanceModifier.width(10.dp))
        Column(GlanceModifier.defaultWeight()) {
            Text(
                ChoreNames.shown(context, chore.title),
                maxLines = 1,
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = if (urgent) W.red else W.ink),
            )
            Text(
                noteText(context, note),
                maxLines = 1,
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = if (mine) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        mine -> W.ok
                        urgent -> W.red
                        else -> W.muted
                    },
                ),
            )
        }
        Spacer(GlanceModifier.width(6.dp))
        DoneButton(context, chore, mine)
    }
}

/** The round Done, big enough for a thumb: dark green on your own chores. */
@Composable
private fun DoneButton(context: Context, chore: Chore, mine: Boolean) {
    Box(
        GlanceModifier
            .size(TOUCH_DP.dp)
            .cornerRadius((TOUCH_DP / 2).dp)
            .background(if (mine) W.ok else W.tile)
            .clickable(actionRunCallback<DoneAction>(actionParametersOf(CHORE_ID to chore.id))),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(com.choreme.core.ui.R.drawable.ic_check_circle),
            contentDescription = context.getString(R.string.widget_done, ChoreNames.shown(context, chore.title)),
            modifier = GlanceModifier.size(24.dp),
            colorFilter = ColorFilter.tint(if (mine) W.onOk else W.ink),
        )
    }
}

/** A one-row widget: the count on a yellow square, then the next chore with its Done. */
@Composable
private fun SmallContent(context: Context, summary: WidgetSummary, openApp: Intent) {
    Row(
        GlanceModifier.fillMaxSize().background(W.page).cornerRadius(24.dp).padding(8.dp).clickable(actionStartActivity(openApp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            GlanceModifier.size(64.dp).background(W.brand).cornerRadius(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(summary.count.toString(), style = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, color = W.onBrand))
            Text(context.getString(R.string.widget_small_label), maxLines = 1, style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = W.onBrand))
        }
        Spacer(GlanceModifier.width(12.dp))
        val next = summary.all.firstOrNull()
        if (next == null) {
            Text(context.getString(R.string.widget_all_done), maxLines = 2, style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = W.ok), modifier = GlanceModifier.defaultWeight())
        } else {
            val note = summary.notes[next.id] ?: RowNote.Free
            Column(GlanceModifier.defaultWeight()) {
                Text(
                    noteText(context, note),
                    maxLines = 1,
                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (note == RowNote.Yours) W.ok else if (next.urgent) W.red else W.muted),
                )
                Text(ChoreNames.shown(context, next.title), maxLines = 1, style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = if (next.urgent) W.red else W.ink))
            }
            Spacer(GlanceModifier.width(8.dp))
            DoneButton(context, next, mine = note == RowNote.Yours)
        }
    }
}

/** Nothing left to do: a little celebration instead of an empty list. */
@Composable
private fun AllDone(context: Context) {
    Column(GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
        Box(GlanceModifier.size(52.dp).cornerRadius(26.dp).background(W.okSoft), contentAlignment = Alignment.Center) {
            Image(
                ImageProvider(com.choreme.core.ui.R.drawable.ic_celebration),
                contentDescription = null,
                modifier = GlanceModifier.size(30.dp),
                colorFilter = ColorFilter.tint(W.ok),
            )
        }
        Spacer(GlanceModifier.height(6.dp))
        Text(context.getString(R.string.widget_all_done), style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = W.ink))
        Text(context.getString(R.string.widget_nothing), style = TextStyle(fontSize = 13.sp, color = W.muted))
    }
}

private fun noteText(context: Context, note: RowNote): String = when (note) {
    RowNote.Yours -> context.getString(R.string.widget_yours)
    is RowNote.Urgent -> note.takenBy?.let { context.getString(R.string.widget_note_urgent_on, it) } ?: context.getString(R.string.widget_note_urgent)
    is RowNote.TakenBy -> context.getString(R.string.widget_note_on, note.name)
    is RowNote.Late -> context.resources.getQuantityString(R.plurals.widget_note_late, note.days, note.days)
    RowNote.Free -> context.getString(R.string.widget_note_free)
}

/** Below this height the widget is one row tall: the count and the next chore only. */
private const val SMALL_HEIGHT_DP = 110f

/** Done and Out of…: round, and big enough for a thumb. */
private const val TOUCH_DP = 44

/** A chore's card: as tall as its Done button plus a little air. */
private const val ROW_DP = 52

private val CHORE_ID = ActionParameters.Key<String>("choreId")

/** The widget's Done: the same step as the app's (see ChoreChanger), then the widget redraws. */
internal class DoneAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val choreId = parameters[CHORE_ID] ?: return
        // Gone from the widget at once; back if it can't be saved.
        PendingDone.ids += choreId
        ChoreWidget().update(context, glanceId)
        try {
            finish(context, choreId)
        } finally {
            PendingDone.ids -= choreId
            ChoreWidget().update(context, glanceId)
        }
    }

    private suspend fun finish(context: Context, choreId: String) {
        val deps = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
        if (!deps.availability().isConfigured) return
        val session = withTimeoutOrNull(TIMEOUT_MS) { deps.families().session.first { it != SessionState.Loading } }
            as? SessionState.InFamily ?: return
        val members = withTimeoutOrNull(TIMEOUT_MS) { deps.families().observeMembers(session.familyId).first() }.orEmpty()
        val me = members.firstOrNull { it.id == session.memberId } ?: return
        val chore = withTimeoutOrNull(TIMEOUT_MS) { deps.chores().observeChores(session.familyId).first() }
            ?.firstOrNull { it.id == choreId } ?: return
        val parents = members.parentIds()
        // Waits for the pings to the family to go out before the widget's work ends.
        coroutineScope {
            deps.changer().change(this, session.familyId, me, parents, chore) { who, today -> complete(who, today) }
        }
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
    }
}
