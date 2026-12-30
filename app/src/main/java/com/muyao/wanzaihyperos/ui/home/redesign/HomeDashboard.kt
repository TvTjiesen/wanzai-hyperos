package com.muyao.wanzaihyperos.ui.home.redesign

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.data.HomeQuickActionCatalog
import com.muyao.wanzaihyperos.data.HomeQuickActionSpec
import com.muyao.wanzaihyperos.nav.HomeMorphState
import com.muyao.wanzaihyperos.nav.homeMorphSource
import com.muyao.wanzaihyperos.ui.design.BodyMark
import com.muyao.wanzaihyperos.ui.design.MarkIcon
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.rememberMotion
import com.muyao.wanzaihyperos.ui.main.pages.homePressFeedback
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.render.backdrops.LayerBackdrop
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList

@Composable
fun HomeDashboardGroup(compact: Boolean, modifier: Modifier = Modifier, narrow: Boolean = false, stretch: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val alpha = com.muyao.wanzaihyperos.ui.design.LocalThemeCustomization.current.cardOpacity / 100f
    GlasmioGroupedList(modifier = modifier.then(Modifier.clipHomeCard()), framed = false) {
        Column(
            Modifier.fillMaxWidth().then(if (stretch) Modifier.fillMaxHeight() else Modifier)
                .background(GlasmioTheme.colors.elevatedBackground.copy(alpha = alpha))
                .padding(if (narrow) 12.dp else if (compact) 16.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
fun HomeQuickActions(
    backdrop: LayerBackdrop,
    compact: Boolean,
    onOpenTimetable: () -> Unit = {},
    onOpenJw: () -> Unit = {},
    onOpenMessages: () -> Unit = {},
    onOpenAppearance: () -> Unit = {},
    modifier: Modifier = Modifier,
    actions: List<String> = HomeQuickActionCatalog.defaults,
    onOpenScan: () -> Unit = {},
    onOpenRollcall: () -> Unit = {},
    onOpenTodos: () -> Unit = {},
    onOpenSzty: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenTron: () -> Unit = {},
    onOpenZhgy: () -> Unit = {},
    onOpenApps: () -> Unit = {},
    morphState: HomeMorphState? = null,
) {
    val selected = HomeQuickActionCatalog.normalize(actions).mapNotNull(HomeQuickActionCatalog::of)
    val callbacks = mapOf(
        "timetable" to onOpenTimetable, "jw" to onOpenJw,
        "messages" to onOpenMessages, "appearance" to onOpenAppearance,
        "scan" to onOpenScan, "rollcall" to onOpenRollcall,
        "todos" to onOpenTodos, "szty" to onOpenSzty,
        "search" to onOpenSearch, "tron" to onOpenTron,
        "zhgy" to onOpenZhgy, "apps" to onOpenApps,
    )
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 304.dp && LocalDensity.current.fontScale < 1.3f) 4 else 2
        val gap = if (compact) 8.dp else 10.dp
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            selected.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { action ->
                        val routeTarget = quickActionRouteTarget(action.id)
                        val click = callbacks.getValue(action.id)
                        val onClick = {
                            if (routeTarget != null || action.id == "appearance") {
                                morphState?.prepare("quick-${action.id}")
                            }
                            click()
                        }
                        HomeQuickAction(
                            backdrop, action, onClick,
                            Modifier.weight(1f).homeMorphSource(
                                "quick-${action.id}",
                                morphState.takeIf { routeTarget != null || action.id == "appearance" },
                                armOnPress = routeTarget != null || action.id == "appearance",
                                corners = com.muyao.wanzaihyperos.nav.HomeMorphCorners(18f, continuous = true),
                            ),
                        )
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun HomeQuickAction(backdrop: LayerBackdrop, action: HomeQuickActionSpec, onClick: () -> Unit, modifier: Modifier) {
    val icon = when (action.id) {
        "timetable" -> MarkIcon.Schedule
        "jw" -> MarkIcon.Book
        "messages" -> MarkIcon.Message
        "appearance" -> MarkIcon.Appearance
        "scan" -> MarkIcon.Scan
        "rollcall" -> MarkIcon.Account
        "todos" -> MarkIcon.Todo
        "szty" -> MarkIcon.Run
        "search" -> MarkIcon.Search
        "tron" -> MarkIcon.Course
        "zhgy" -> MarkIcon.Pin
        else -> MarkIcon.App
    }
    GlassSurface(
        backdrop = backdrop,
        onClick = onClick,
        pressScaleEnabled = false,
        modifier = modifier.homePressFeedback()
            .heightIn(min = 52.dp).semantics { contentDescription = action.description },
        shape = com.kyant.capsule.ContinuousRoundedRectangle(18.dp),
        sampleBackdrop = rememberMotion().glassIsTranslucent,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            BodyMark(icon, tint = GlasmioTheme.colors.content, size = 16.dp)
            Text(action.label, fontSize = Type.caption, fontWeight = FontWeight.Medium,
                color = GlasmioTheme.colors.content, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
    }
}

private fun quickActionRouteTarget(id: String): String? = when (id) {
    "jw" -> "Route.Jw"
    "todos" -> "Route.TodoBoard"
    "rollcall" -> "Route.Rollcall"
    "szty" -> "Route.Szty"
    "search" -> "Route.Search"
    "scan" -> "Route.Scanner"
    "tron" -> "Route.TronHome"
    "zhgy" -> "Route.Zhgy"
    else -> null
}

private fun Modifier.clipHomeCard(): Modifier =
    this.then(Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(26.dp)))
