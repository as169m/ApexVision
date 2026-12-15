package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.model.DayCompletionState
import com.example.core.model.HabitCompletionStatus
import com.example.ui.theme.LocalApexColors
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ApexCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    accentGlow: Color? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val borderBrush = if (accentGlow != null) {
        Brush.linearGradient(
            listOf(accentGlow.copy(alpha = 0.45f), cs.outline.copy(alpha = 0.25f))
        )
    } else {
        Brush.linearGradient(
            listOf(cs.outline.copy(alpha = 0.45f), cs.outline.copy(alpha = 0.15f))
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(22.dp),
        color = cs.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, borderBrush)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun ApexSectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun AnimatedProgressRing(
    percent: Float,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    strokeWidth: Dp = 6.dp,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    reducedMotion: Boolean = false,
    centerLabel: String = "${percent.toInt()}%"
) {
    val target = percent.coerceIn(0f, 100f) / 100f
    val sweepFraction by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 650, easing = FastOutSlowInEasing),
        label = "progress_ring"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val secondaryAccent = LocalApexColors.current.gold

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Progress ${percent.toInt()} percent" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            val pad = strokeWidth.toPx() / 2f
            val arcSize = Size(this.size.width - strokeWidth.toPx(), this.size.height - strokeWidth.toPx())
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = stroke
            )
            if (sweepFraction > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(accentColor, secondaryAccent, accentColor)),
                    startAngle = -90f,
                    sweepAngle = 360f * sweepFraction,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = stroke
                )
            }
        }
        Text(
            text = centerLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    ctaLabel: String? = null,
    onCta: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    ApexCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(cs.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(28.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
            if (ctaLabel != null && onCta != null) {
                Button(onClick = onCta, modifier = Modifier.padding(top = 4.dp)) {
                    Text(ctaLabel)
                }
            }
        }
    }
}

/**
 * Interactive 10-axis Wheel of Life Radar Chart drawn natively on Compose Canvas.
 */
@Composable
fun LifeBalanceRadarChart(
    dimensions: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val gold = LocalApexColors.current.gold
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val summaryDesc = dimensions.joinToString(", ") { "${it.first} ${it.second} out of 10" }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(260.dp)
            .semantics { contentDescription = "Life balance wheel chart: $summaryDesc" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(220.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = size.minDimension * 0.44f
            val count = dimensions.size.coerceAtLeast(3)

            // Concentric rings (2, 4, 6, 8, 10)
            for (step in 1..5) {
                val r = maxR * (step / 5f)
                drawCircle(
                    color = gridColor,
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Spokes & data polygon
            val polygon = Path()
            dimensions.forEachIndexed { idx, (_, score) ->
                val angle = (-PI / 2.0) + (2.0 * PI * idx / count)
                val endX = cx + (maxR * cos(angle)).toFloat()
                val endY = cy + (maxR * sin(angle)).toFloat()
                drawLine(
                    color = gridColor,
                    start = Offset(cx, cy),
                    end = Offset(endX, endY),
                    strokeWidth = 1.dp.toPx()
                )

                val ratio = (score.coerceIn(0, 10)) / 10f
                val px = cx + (maxR * ratio * cos(angle)).toFloat()
                val py = cy + (maxR * ratio * sin(angle)).toFloat()
                if (idx == 0) polygon.moveTo(px, py) else polygon.lineTo(px, py)
            }
            polygon.close()

            drawPath(
                path = polygon,
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.42f), gold.copy(alpha = 0.20f)),
                    center = Offset(cx, cy),
                    radius = maxR
                )
            )
            drawPath(
                path = polygon,
                color = primary,
                style = Stroke(width = 2.5.dp.toPx())
            )

            // Vertex dots
            dimensions.forEachIndexed { idx, (_, score) ->
                val angle = (-PI / 2.0) + (2.0 * PI * idx / count)
                val ratio = (score.coerceIn(0, 10)) / 10f
                val px = cx + (maxR * ratio * cos(angle)).toFloat()
                val py = cy + (maxR * ratio * sin(angle)).toFloat()
                drawCircle(color = gold, radius = 4.dp.toPx(), center = Offset(px, py))
            }
        }
    }
}

/**
 * 28-day Habit Consistency Heatmap (distinguishes Completed, Skipped grace, and Empty).
 */
@Composable
fun HabitHeatmap28Days(
    days: List<DayCompletionState>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val surfaceVar = MaterialTheme.colorScheme.surfaceVariant
    val gold = LocalApexColors.current.gold

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        days.chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                week.forEach { cell ->
                    val fill = when (cell.status) {
                        HabitCompletionStatus.COMPLETED -> accentColor
                        HabitCompletionStatus.PARTIAL -> accentColor.copy(alpha = 0.55f)
                        HabitCompletionStatus.SKIPPED -> gold.copy(alpha = 0.45f)
                        null -> surfaceVar
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(fill)
                    )
                }
            }
        }
    }
}

/**
 * Category progress horizontal bars drawn cleanly with accessible text labels.
 */
@Composable
fun CategoryProgressChart(
    items: List<Triple<String, Float, Color>>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items.forEach { (label, ratio, color) ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "${(ratio * 100f).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = color
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(ratio.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(color)
                    )
                }
            }
        }
    }
}

object ApexFormatters {
    fun formatEpochDay(epochDay: Long): String {
        val millis = epochDay * 86_400_000L
        return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(millis))
    }

    fun formatTodayHeader(): String {
        return SimpleDateFormat("EEEE, dd MMMM", Locale.getDefault()).format(Date())
    }

    fun formatMetric(value: Double, unit: String): String {
        val nf = NumberFormat.getNumberInstance(Locale.getDefault()).apply {
            maximumFractionDigits = if (value % 1.0 == 0.0) 0 else 2
        }
        val numStr = nf.format(value)
        return when (unit) {
            "₹", "$", "€", "£" -> "$unit$numStr"
            "%" -> "$numStr%"
            else -> "$numStr $unit".trim()
        }
    }

    fun iconForKey(key: String): ImageVector = when (key) {
        "savings" -> Icons.Rounded.Savings
        "work" -> Icons.Rounded.WorkOutline
        "rocket" -> Icons.Rounded.RocketLaunch
        "favorite" -> Icons.Rounded.FavoriteBorder
        "auto_awesome" -> Icons.Rounded.AutoAwesome
        "code" -> Icons.Rounded.Code
        "spa" -> Icons.Rounded.Spa
        "home" -> Icons.Rounded.Home
        "flight" -> Icons.Rounded.FlightTakeoff
        "palette" -> Icons.Rounded.Palette
        "flag" -> Icons.Rounded.Flag
        "emoji_events" -> Icons.Rounded.EmojiEvents
        "military_tech" -> Icons.Rounded.MilitaryTech
        "local_fire_department" -> Icons.Rounded.LocalFireDepartment
        "self_improvement" -> Icons.Rounded.SelfImprovement
        "dashboard" -> Icons.Rounded.DashboardCustomize
        "edit_note" -> Icons.Rounded.EditNote
        "timer" -> Icons.Rounded.Timer
        "donut_large" -> Icons.Rounded.DonutLarge
        else -> Icons.Rounded.StarOutline
    }
}
