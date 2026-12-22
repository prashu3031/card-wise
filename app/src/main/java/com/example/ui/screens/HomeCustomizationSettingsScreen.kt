package com.example.ui.screens

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HomeLayoutPreferencesStore
import com.example.data.HomeWidgetId
import com.example.data.HomeWidgetStyle
import com.example.ui.theme.livelyCardSurface

@Composable
internal fun HomeCustomizationSettingsScreen(
    onFeedback: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var state by remember { mutableStateOf(HomeLayoutPreferencesStore.load(context)) }

    fun updateState(next: com.example.data.HomeLayoutState) {
        state = next
        HomeLayoutPreferencesStore.save(context, next)
    }

    fun moveWidget(index: Int, delta: Int) {
        val target = (index + delta).coerceIn(0, state.widgets.lastIndex)
        if (target == index) return
        val mutable = state.widgets.toMutableList()
        val item = mutable.removeAt(index)
        mutable.add(target, item)
        updateState(state.copy(widgets = mutable))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen_home_customization")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            SettingsModuleTopBar(
                title = "Home Dashboard",
                subtitle = "Order, visibility & card density",
                onBack = onBack,
                trailingAction = {
                    TextButton(
                        onClick = {
                            state = HomeLayoutPreferencesStore.resetToDefault(context)
                            onFeedback("Home layout reset to default")
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("customize_home_reset_button")
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset")
                    }
                }
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().testTag("home_customization_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = "Choose which sections appear on your Home screen and drag or tap arrows to reorder them. Empty sections like Monthly Budget and Expiring Rewards hide automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }

            itemsIndexed(state.widgets, key = { _, cfg -> cfg.id.name }) { idx, cfg ->
                var dragAccum by remember { mutableFloatStateOf(0f) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livelyCardSurface(shape = RoundedCornerShape(18.dp), borderWidth = 1.dp)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .pointerInput(idx, state.widgets.size) {
                                    detectVerticalDragGestures(
                                        onDragEnd = { dragAccum = 0f },
                                        onDragCancel = { dragAccum = 0f },
                                        onVerticalDrag = { _, dragAmount ->
                                            dragAccum += dragAmount
                                            if (dragAccum > 70f && idx < state.widgets.lastIndex) {
                                                moveWidget(idx, 1)
                                                dragAccum = 0f
                                            } else if (dragAccum < -70f && idx > 0) {
                                                moveWidget(idx, -1)
                                                dragAccum = 0f
                                            }
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DragHandle,
                                contentDescription = "Drag to reorder ${cfg.id.title}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = cfg.id.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = cfg.id.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { moveWidget(idx, -1) },
                            enabled = idx > 0,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("customize_up_${cfg.id.name.lowercase()}")
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = { moveWidget(idx, 1) },
                            enabled = idx < state.widgets.lastIndex,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("customize_down_${cfg.id.name.lowercase()}")
                        ) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                        }
                        Switch(
                            checked = cfg.enabled,
                            onCheckedChange = { checked ->
                                val updated = state.widgets.map {
                                    if (it.id == cfg.id) it.copy(enabled = checked) else it
                                }
                                updateState(state.copy(widgets = updated))
                            },
                            modifier = Modifier.testTag("customize_toggle_${cfg.id.name.lowercase()}")
                        )
                    }

                    if (cfg.enabled && (cfg.id == HomeWidgetId.FINANCIAL_OVERVIEW ||
                            cfg.id == HomeWidgetId.UPCOMING_PAYMENTS ||
                            cfg.id == HomeWidgetId.REWARDS_SNAPSHOT ||
                            cfg.id == HomeWidgetId.SPENDING_SNAPSHOT)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(start = 38.dp)
                        ) {
                            HomeWidgetStyle.entries.forEach { st ->
                                FilterChip(
                                    selected = cfg.style == st,
                                    onClick = {
                                        val updated = state.widgets.map {
                                            if (it.id == cfg.id) it.copy(style = st) else it
                                        }
                                        updateState(state.copy(widgets = updated))
                                    },
                                    label = { Text(st.label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }
                }
            }

            if (state.dismissedInsightIds.isNotEmpty()) {
                item {
                    OutlinedButton(
                        onClick = {
                            state = HomeLayoutPreferencesStore.restoreDismissedInsights(context)
                            onFeedback("Reviewed AI insights restored")
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("restore_dismissed_insights_button")
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Restore ${state.dismissedInsightIds.size} reviewed insight(s)")
                    }
                }
            }
        }
    }
}
