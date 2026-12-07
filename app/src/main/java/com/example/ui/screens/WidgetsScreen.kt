package com.example.ui.screens

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CustomizablePage
import com.example.data.LayoutDefaults
import com.example.data.PageLayoutConfig
import com.example.data.WidgetLayoutStyle
import com.example.ui.components.AppWidgetPickerDialog
import com.example.ui.components.CustomizeLayoutIconButton
import com.example.ui.components.HostedWidgetCard
import com.example.ui.components.LocalFloatingNavBottomClearance
import com.example.ui.components.PageLayoutCustomizerDialog
import com.example.ui.components.SwipeableDeckPager
import com.example.ui.components.hubGlassBorder
import com.example.ui.components.hubGlassCardColor
import com.example.ui.theme.LocalLayoutMetrics

@Composable
fun WidgetsScreen(
    hostedWidgetIds: List<Int>,
    homepageWidgetIds: List<Int> = emptyList(),
    pageLayout: PageLayoutConfig = LayoutDefaults.defaultLayoutFor(CustomizablePage.WIDGETS),
    appWidgetHost: AppWidgetHost?,
    onRequestAddWidget: (AppWidgetProviderInfo) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onTogglePinToHome: (Int) -> Unit = {},
    onReorderHostedWidgets: (List<Int>) -> Unit = {},
    onSavePageLayout: (PageLayoutConfig) -> Unit = {},
    onResetPageLayout: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val metrics = LocalLayoutMetrics.current
    val appWidgetManager = remember(context) {
        runCatching { AppWidgetManager.getInstance(context) }.getOrNull()
    }
    var showPickerDialog by rememberSaveable { mutableStateOf(false) }
    var showLayoutCustomizer by rememberSaveable { mutableStateOf(false) }
    var editMode by rememberSaveable { mutableStateOf(false) }

    val activeWidgets = remember(hostedWidgetIds, appWidgetManager) {
        if (appWidgetManager == null) emptyList()
        else hostedWidgetIds.mapNotNull { id ->
            val info = runCatching { appWidgetManager.getAppWidgetInfo(id) }.getOrNull()
            if (info != null) {
                val label = runCatching { info.loadLabel(context.packageManager) }.getOrNull().orEmpty()
                    .ifBlank { "Widget" }
                Triple(id, info, label)
            } else {
                null
            }
        }
    }

    fun moveWidget(index: Int, delta: Int) {
        val target = index + delta
        if (target !in activeWidgets.indices) return
        val ids = activeWidgets.map { it.first }.toMutableList()
        val moved = ids.removeAt(index)
        ids.add(target, moved)
        onReorderHostedWidgets(ids)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp || maxWidth > maxHeight
        val columns = if (isWide) 2 else 1
        val bottomClearance = LocalFloatingNavBottomClearance.current

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isWide) metrics.landscapePaneGap else metrics.screenHorizontalPadding, vertical = 12.dp)
        ) {
            // Top Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.widgets_title),
                    style = if (isWide) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CustomizeLayoutIconButton(
                        onClick = { showLayoutCustomizer = true },
                        testTag = "widgets_customize_layout_button",
                        size = 42.dp
                    )

                    if (activeWidgets.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { editMode = !editMode },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("widgets_edit_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (editMode) "Done" else "Edit")
                        }
                    }

                    Button(
                        onClick = { showPickerDialog = true },
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("add_widget_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.widgets_add))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (activeWidgets.isEmpty() || appWidgetHost == null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = bottomClearance)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = hubGlassCardColor(),
                        border = hubGlassBorder(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(if (isWide) 0.7f else 1f)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Widgets,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.widgets_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.widgets_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { showPickerDialog = true },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("empty_add_widget_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.widgets_add))
                            }
                        }
                    }
                }
            } else {
                when (pageLayout.widgetViewStyle) {
                    WidgetLayoutStyle.SWIPE_STACK -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(bottom = bottomClearance + 10.dp)
                        ) {
                            SwipeableDeckPager(
                                pageLabels = activeWidgets.map { it.third },
                                pagerTestTag = "widgets_board_swipe_pager",
                                modifier = Modifier.fillMaxWidth()
                            ) { index ->
                                val (widgetId, providerInfo, _) = activeWidgets[index]
                                HostedWidgetCard(
                                    widgetId = widgetId,
                                    providerInfo = providerInfo,
                                    appWidgetHost = appWidgetHost,
                                    editMode = editMode,
                                    showCompactHeader = true,
                                    pinnedToHome = widgetId in homepageWidgetIds,
                                    onTogglePinHome = { onTogglePinToHome(widgetId) },
                                    onMoveUp = if (index > 0) ({ moveWidget(index, -1) }) else null,
                                    onMoveDown = if (index < activeWidgets.lastIndex) ({ moveWidget(index, 1) }) else null,
                                    onRemove = { onRemoveWidget(widgetId) }
                                )
                            }
                        }
                    }

                    WidgetLayoutStyle.LIST -> {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = bottomClearance + 14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            itemsIndexed(activeWidgets, key = { _, item -> item.first }) { index, (widgetId, providerInfo, _) ->
                                HostedWidgetCard(
                                    widgetId = widgetId,
                                    providerInfo = providerInfo,
                                    appWidgetHost = appWidgetHost,
                                    editMode = editMode,
                                    showCompactHeader = true,
                                    pinnedToHome = widgetId in homepageWidgetIds,
                                    onTogglePinHome = { onTogglePinToHome(widgetId) },
                                    onMoveUp = if (index > 0) ({ moveWidget(index, -1) }) else null,
                                    onMoveDown = if (index < activeWidgets.lastIndex) ({ moveWidget(index, 1) }) else null,
                                    onRemove = { onRemoveWidget(widgetId) }
                                )
                            }
                        }
                    }

                    WidgetLayoutStyle.GRID -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = bottomClearance + 14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            itemsIndexed(activeWidgets, key = { _, item -> item.first }) { index, (widgetId, providerInfo, _) ->
                                HostedWidgetCard(
                                    widgetId = widgetId,
                                    providerInfo = providerInfo,
                                    appWidgetHost = appWidgetHost,
                                    editMode = editMode,
                                    showCompactHeader = true,
                                    pinnedToHome = widgetId in homepageWidgetIds,
                                    onTogglePinHome = { onTogglePinToHome(widgetId) },
                                    onMoveUp = if (index > 0) ({ moveWidget(index, -1) }) else null,
                                    onMoveDown = if (index < activeWidgets.lastIndex) ({ moveWidget(index, 1) }) else null,
                                    onRemove = { onRemoveWidget(widgetId) }
                                )
                            }

                            item(span = { GridItemSpan(columns) }) {
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPickerDialog && appWidgetManager != null) {
        AppWidgetPickerDialog(
            appWidgetManager = appWidgetManager,
            onDismiss = { showPickerDialog = false },
            onSelectProvider = { provider ->
                showPickerDialog = false
                onRequestAddWidget(provider)
            }
        )
    }

    if (showLayoutCustomizer) {
        PageLayoutCustomizerDialog(
            page = CustomizablePage.WIDGETS,
            currentConfig = pageLayout,
            onSave = onSavePageLayout,
            onReset = onResetPageLayout,
            onDismiss = { showLayoutCustomizer = false }
        )
    }
}
