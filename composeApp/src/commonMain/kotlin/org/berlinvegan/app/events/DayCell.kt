package org.berlinvegan.app.events

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import org.berlinvegan.app.DateTexts
import org.berlinvegan.app.isDark

private val DayShape = RoundedCornerShape(12.dp)
private val DotSize = 5.dp
private val DotGap = 2.dp

/** Counts for a day with at least [from] events. */
private class EventLevel(val from: Int, val light: Color, val dark: Color)

/**
 * Each level adds a dot and a stronger color. The colors differ clearly in lightness (L* 94, 81, 68, 55 and in the dark
 * theme 22, 32, 42, 60), so people with a color vision deficiency can tell them apart.
 */
private val EventLevels = listOf(
    EventLevel(from = 1, light = Color(0xFFE9F1D7), dark = Color(0xFF303723)),
    EventLevel(from = 3, light = Color(0xFFBBD192), dark = Color(0xFF42502A)),
    EventLevel(from = 5, light = Color(0xFF8FB156), dark = Color(0xFF556A32)),
    EventLevel(from = 7, light = Color(0xFF68902A), dark = Color(0xFF7A9C42)),
)

/** One day of the month or of the row above the list. The color and the dots show how many events it has. */
@Composable
internal fun DayCell(
    day: LocalDate,
    today: LocalDate,
    isSelected: Boolean,
    enabled: Boolean,
    eventCount: Int,
    texts: DateTexts,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    emptyColor: Color = Color.Transparent,
) {
    val colors = MaterialTheme.colorScheme
    val level = if (enabled) EventLevels.count { eventCount >= it.from } else 0
    val background = when {
        isSelected -> colors.primary
        level == 0 -> emptyColor
        else -> EventLevels[level - 1].let { if (colors.isDark) it.dark else it.light }
    }
    val textColor = when {
        isSelected -> colors.onPrimary
        !enabled -> colors.onSurface.copy(alpha = 0.38f)
        // The strongest color of the dark theme is too light for light text.
        background.luminance() > 0.2f && colors.isDark -> colors.surface
        else -> colors.onSurface
    }
    Column(
        modifier
            .clip(DayShape)
            .background(background)
            .then(if (day == today && !isSelected) Modifier.border(2.dp, textColor, DayShape) else Modifier)
            .selectable(selected = isSelected, enabled = enabled, onClick = onSelect)
            .clearAndSetSemantics { contentDescription = texts.withEvents(day, today, eventCount) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        if (label != null) {
            Text(
                text = label,
                modifier = Modifier.padding(start = 6.dp, top = 4.dp, end = 6.dp),
                color = textColor,
                softWrap = false,
                style = MaterialTheme.typography.labelSmall,
            )
        }
        Text(day.day.toString(), color = textColor, fontWeight = if (day == today) FontWeight.Bold else null)
        // Drawn, because a component for each dot makes the month too slow to build during a swipe.
        Spacer(
            Modifier.padding(bottom = 4.dp).size(DotSize).drawBehind {
                val step = (DotSize + DotGap).toPx()
                repeat(level) {
                    drawCircle(textColor, center = center.copy(x = center.x + (it - (level - 1) / 2f) * step))
                }
            },
        )
    }
}
