package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.CustomizablePage
import com.example.data.LayoutDefaults
import com.example.data.PageLayoutConfig
import com.example.data.WidgetLayoutStyle

@Composable
fun CustomizeLayoutIconButton(
    onClick: () -> Unit,
    testTag: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = hubGlassCardColor(),
        border = hubGlassBorder(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
        modifier = modifier
            .size(size)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .liquidGlassLensOverlay(size / 2)
        ) {
            Icon(
                imageVector = Icons.Default.DashboardCustomize,
                contentDescription = stringResource(R.string.cd_customize_layout),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size((size * 0.45f).coerceIn(18.dp, 22.dp))
            )
        }
    }
}

@Composable
fun PageLayoutCustomizerDialog(
    page: CustomizablePage,
    currentConfig: PageLayoutConfig,
    onSave: (PageLayoutConfig) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val specsById = remember(page) { LayoutDefaults.specsFor(page).associateBy { it.id } }
    val normalizedInitial = remember(page, currentConfig) { LayoutDefaults.normalize(page, currentConfig) }

    var orderedIds by remember(normalizedInitial) { mutableStateOf(normalizedInitial.orderedCardIds) }
    var hiddenIds by remember(normalizedInitial) { mutableStateOf(normalizedInitial.hiddenCardIds) }
    var swapLandscape by remember(normalizedInitial) { mutableStateOf(normalizedInitial.swapLandscapePanes) }
    var stackPager by remember(normalizedInitial) { mutableStateOf(normalizedInitial.stackOverflowIntoPager) }
    var widgetStyle by remember(normalizedInitial) { mutableStateOf(normalizedInitial.widgetViewStyle) }

    val supportsLandscapeSwap = page == CustomizablePage.HUB || page == CustomizablePage.ROKU || page == CustomizablePage.XBOX
    val supportsStackPager = page == CustomizablePage.HUB
    val supportsWidgetStyle = page == CustomizablePage.WIDGETS
    val hasMultipleCards = orderedIds.size > 1

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.86f)
                .heightIn(max = 580.dp)
                .testTag("layout_customizer_dialog")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${stringResource(R.string.layout_customizer_title)} • ${page.title}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.layout_customizer_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("layout_customizer_close")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (supportsWidgetStyle) {
                        item(key = "widget_style_section") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Text(
                                        text = "Widget Board Style",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        WidgetLayoutStyle.entries.forEach { style ->
                                            val selected = widgetStyle == style
                                            Surface(
                                                onClick = { widgetStyle = style },
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                                },
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(44.dp)
                                                    .testTag("widget_style_${style.name.lowercase()}")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.fillMaxSize()
                                                ) {
                                                    Text(
                                                        text = style.label,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = if (selected) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        },
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (supportsLandscapeSwap) {
                        item(key = "swap_landscape_row") {
                            LayoutToggleOptionRow(
                                title = stringResource(R.string.layout_swap_landscape),
                                subtitle = "Flip left and right columns in landscape mode",
                                checked = swapLandscape,
                                onCheckedChange = { swapLandscape = it },
                                testTag = "layout_swap_landscape_switch"
                            )
                        }
                    }

                    if (supportsStackPager) {
                        item(key = "stack_pager_row") {
                            LayoutToggleOptionRow(
                                title = stringResource(R.string.layout_stack_pager),
                                subtitle = stringResource(R.string.layout_stack_pager_sub),
                                checked = stackPager,
                                onCheckedChange = { stackPager = it },
                                testTag = "layout_stack_pager_switch"
                            )
                        }
                    }

                    if (hasMultipleCards) {
                        item(key = "cards_header") {
                            Text(
                                text = "Sections Order & Visibility",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        itemsIndexed(orderedIds, key = { _, id -> id }) { index, cardId ->
                            val spec = specsById[cardId]
                            val isVisible = cardId !in hiddenIds
                            val visibleCount = orderedIds.count { it !in hiddenIds }
                            val canHide = !isVisible || visibleCount > 1

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = if (isVisible) 0.78f else 0.42f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("layout_card_row_$cardId")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = spec?.label ?: cardId,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!spec?.description.isNullOrBlank()) {
                                            Text(
                                                text = spec!!.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            if (index > 0) {
                                                val updated = orderedIds.toMutableList()
                                                val item = updated.removeAt(index)
                                                updated.add(index - 1, item)
                                                orderedIds = updated
                                            }
                                        },
                                        enabled = index > 0,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .testTag("layout_move_up_$cardId")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowUp,
                                            contentDescription = "Move up",
                                            tint = if (index > 0) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            if (index < orderedIds.lastIndex) {
                                                val updated = orderedIds.toMutableList()
                                                val item = updated.removeAt(index)
                                                updated.add(index + 1, item)
                                                orderedIds = updated
                                            }
                                        },
                                        enabled = index < orderedIds.lastIndex,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .testTag("layout_move_down_$cardId")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Move down",
                                            tint = if (index < orderedIds.lastIndex) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                        )
                                    }

                                    Switch(
                                        checked = isVisible,
                                        enabled = canHide,
                                        onCheckedChange = { show ->
                                            hiddenIds = if (show) {
                                                hiddenIds - cardId
                                            } else if (visibleCount > 1) {
                                                hiddenIds + cardId
                                            } else {
                                                hiddenIds
                                            }
                                        },
                                        modifier = Modifier.testTag("layout_toggle_$cardId")
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            onReset()
                            onDismiss()
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("layout_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.layout_reset_default),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = {
                            val finalConfig = LayoutDefaults.normalize(
                                page,
                                PageLayoutConfig(
                                    orderedCardIds = orderedIds,
                                    hiddenCardIds = hiddenIds,
                                    swapLandscapePanes = swapLandscape,
                                    stackOverflowIntoPager = stackPager,
                                    widgetViewStyle = widgetStyle
                                )
                            )
                            onSave(finalConfig)
                            onDismiss()
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("layout_save_button")
                    ) {
                        Text(
                            text = "Save Layout",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LayoutToggleOptionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
