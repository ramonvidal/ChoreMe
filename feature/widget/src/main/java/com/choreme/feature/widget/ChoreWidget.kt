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
        return WidgetData(widgetSummary(chores, items, LocalDate.now(), session.memberId, session.role, PendingDone.ids.toSet()))
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
    }
}

/**
 * The widget: "Needs doing" with its count, yours first and urgent ones in red, each with a Done tick; for parents
 * what waits for their OK; at the bottom the way to the grocery list, with the essentials that ran out. A small widget
 * keeps only the count and the next chore.
 */
@Composable
internal fun Content(context: Context, data: WidgetData) {
    val openApp = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent()
    val openGroceries = Intent(Intent.ACTION_VIEW, Uri.parse(DeepLinks.GROCERIES))
        .setPackage(context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    val height = LocalSize.current.height.value
    val small = height < SMALL_HEIGHT_DP
    val summary = data.summary

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(16.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .clickable(actionStartActivity(openApp)),
    ) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                context.getString(R.string.widget_title),
                style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, color = GlanceTheme.colors.onSurface),
            )
            if (summary != null && summary.count > 0) {
                Spacer(GlanceModifier.width(6.dp))
                Text(
                    summary.count.toString(),
                    style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 12.sp, color = GlanceTheme.colors.onPrimaryContainer),
                    modifier = GlanceModifier.background(GlanceTheme.colors.primaryContainer).cornerRadius(10.dp).padding(horizontal = 7.dp, vertical = 1.dp),
                )
            }
            Spacer(GlanceModifier.defaultWeight())
            // A kid's finished chore waits for a parent: say so where the parent looks.
            if (summary != null && summary.toApprove > 0) {
                Text(
                    context.resources.getQuantityString(R.plurals.widget_to_approve, summary.toApprove, summary.toApprove),
                    maxLines = 1,
                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = GlanceTheme.colors.error),
                )
            }
        }
        Spacer(GlanceModifier.height(6.dp))
        when {
            summary == null -> Text(context.getString(R.string.widget_not_set_up), style = TextStyle(color = GlanceTheme.colors.onSurface))
            summary.count == 0 -> Text(context.getString(R.string.widget_nothing), style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant))
            else -> {
                val rows = widgetRows(height)
                summary.all.take(rows).forEach { chore ->
                    ChoreRow(context, chore, mine = chore in summary.mine)
                    Spacer(GlanceModifier.height(2.dp))
                }
                if (summary.count > rows) {
                    Text(
                        context.getString(R.string.widget_more, summary.count - rows),
                        style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant),
                    )
                }
            }
        }
        if (summary != null && !small) {
            Spacer(GlanceModifier.defaultWeight())
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // Big enough for a thumb, like the Done buttons.
                Box(
                    GlanceModifier
                        .height(DONE_SIZE_DP.dp)
                        .cornerRadius((DONE_SIZE_DP / 2).dp)
                        .background(GlanceTheme.colors.primary)
                        .padding(horizontal = 18.dp)
                        .clickable(actionStartActivity(openGroceries)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        context.getString(R.string.widget_out_of),
                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onPrimary),
                    )
                }
                Spacer(GlanceModifier.width(8.dp))
                when {
                    // Essentials that ran out first, in red, like on Casa.
                    summary.missing.isNotEmpty() -> Text(
                        context.getString(R.string.widget_missing, summary.missing.joinToString(", ")),
                        maxLines = 2,
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = GlanceTheme.colors.error),
                        modifier = GlanceModifier.clickable(actionStartActivity(openGroceries)),
                    )
                    summary.toBuy > 0 -> Text(
                        context.getString(R.string.widget_to_buy, summary.toBuy),
                        style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant),
                    )
                }
            }
        }
    }
}

/** One chore: its picture (red when urgent), its name and the Done tick; yours on a green row with a "Yours" tag. */
@Composable
private fun ChoreRow(context: Context, chore: Chore, mine: Boolean) {
    // Yours stand out as in the app, where green means yours: a soft green row, a green picture and a "Yours" tag.
    val row = if (mine) {
        GlanceModifier.fillMaxWidth().background(GlanceTheme.colors.secondaryContainer).cornerRadius(14.dp).padding(horizontal = 6.dp, vertical = 2.dp)
    } else {
        GlanceModifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp)
    }
    Row(row, verticalAlignment = Alignment.CenterVertically) {
        Image(
            provider = ImageProvider(chore.template.icon),
            contentDescription = null,
            modifier = GlanceModifier.size(20.dp),
            colorFilter = ColorFilter.tint(
                when {
                    chore.urgent -> GlanceTheme.colors.error
                    mine -> GlanceTheme.colors.secondary
                    else -> GlanceTheme.colors.onSurfaceVariant
                },
            ),
        )
        Spacer(GlanceModifier.width(6.dp))
        Text(
            ChoreNames.shown(context, chore.title),
            maxLines = 1,
            style = TextStyle(
                fontSize = 15.sp,
                fontWeight = if (mine || chore.urgent) FontWeight.Medium else FontWeight.Normal,
                color = if (chore.urgent) GlanceTheme.colors.error else GlanceTheme.colors.onSurface,
            ),
            modifier = GlanceModifier.defaultWeight(),
        )
        if (mine) {
            Text(
                context.getString(R.string.widget_yours),
                maxLines = 1,
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.secondary),
            )
        }
        // Done from here: a parent's counts at once, a kid's goes to a parent (as in the app).
        Spacer(GlanceModifier.width(6.dp))
        // A big round button, easy to hit with a thumb (Android asks for 48 dp; the row around it makes up the rest).
        Box(
            GlanceModifier
                .size(DONE_SIZE_DP.dp)
                .cornerRadius((DONE_SIZE_DP / 2).dp)
                .background(GlanceTheme.colors.primaryContainer)
                .clickable(actionRunCallback<DoneAction>(actionParametersOf(CHORE_ID to chore.id))),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(com.choreme.core.ui.R.drawable.ic_check_circle),
                contentDescription = context.getString(R.string.widget_done, ChoreNames.shown(context, chore.title)),
                modifier = GlanceModifier.size(26.dp),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimaryContainer),
            )
        }
    }
}

/** Below this height the widget is one row tall: the count and the next chore only. */
private const val SMALL_HEIGHT_DP = 110f

/** The Done buttons and Out of…: round, and big enough for a thumb. */
private const val DONE_SIZE_DP = 44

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
