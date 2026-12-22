package com.ams.attendance.core.design.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ams.attendance.core.design.theme.AMSThemeDefaults
import com.ams.attendance.core.design.typography.JetBrainsMono
import java.util.Locale

data class ChartBarDatum(
    val label: String,
    val value: Float, // 0f..100f
    val color: Color? = null
)

@Composable
fun AttendanceRingGauge(
    percentage: Double,
    label: String = "Attendance",
    size: Dp = 108.dp,
    strokeWidth: Dp = 10.dp,
    ringColor: Color? = null,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier
) {
    val ext = AMSThemeDefaults.colors
    val resolvedColor = ringColor ?: when {
        percentage >= 80.0 -> ext.success
        percentage >= 70.0 -> ext.warning
        else -> ext.danger
    }
    val animatedSweep by animateFloatAsState(
        targetValue = (percentage.coerceIn(0.0, 100.0).toFloat() / 100f) * 360f,
        animationSpec = tween(durationMillis = 650),
        label = "ring_sweep"
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = resolvedColor,
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = String.format(Locale.US, "%.0f%%", percentage),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = textColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = subtitleColor
            )
        }
    }
}

@Composable
fun BarChartView(
    data: List<ChartBarDatum>,
    modifier: Modifier = Modifier,
    height: Dp = 170.dp,
    defaultBarColor: Color = MaterialTheme.colorScheme.primary
) {
    if (data.isEmpty()) return
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val gridColor = AMSThemeDefaults.colors.cardBorder

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            val horizontalLines = 4
            for (i in 0..horizontalLines) {
                val y = size.height * (i / horizontalLines.toFloat())
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            val slotWidth = size.width / data.size
            val barWidth = (slotWidth * 0.54f).coerceAtMost(36.dp.toPx())
            data.forEachIndexed { index, item ->
                val centerX = slotWidth * index + slotWidth / 2f
                val left = centerX - barWidth / 2f
                val normalized = (item.value.coerceIn(0f, 100f)) / 100f
                val barHeight = size.height * normalized
                // Track
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                // Value bar
                drawRoundRect(
                    color = item.color ?: defaultBarColor,
                    topLeft = Offset(left, size.height - barHeight),
                    size = Size(barWidth, barHeight.coerceAtLeast(4.dp.toPx())),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            data.forEach { item ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        text = String.format(Locale.US, "%.0f%%", item.value),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun TrendLineChart(
    data: List<ChartBarDatum>,
    modifier: Modifier = Modifier,
    height: Dp = 150.dp,
    lineColor: Color = MaterialTheme.colorScheme.primary
) {
    if (data.size < 2) {
        BarChartView(data = data, modifier = modifier, height = height, defaultBarColor = lineColor)
        return
    }
    val gridColor = AMSThemeDefaults.colors.cardBorder
    val dotCenterColor = MaterialTheme.colorScheme.surface

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            val steps = 3
            for (i in 0..steps) {
                val y = size.height * (i / steps.toFloat())
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            val paddingX = 14.dp.toPx()
            val usableWidth = (size.width - paddingX * 2f).coerceAtLeast(1f)
            val stepX = usableWidth / (data.size - 1)
            val points = data.mapIndexed { i, d ->
                val norm = d.value.coerceIn(0f, 100f) / 100f
                Offset(
                    x = paddingX + i * stepX,
                    y = size.height - norm * (size.height - 16.dp.toPx()) - 8.dp.toPx()
                )
            }

            val fillPath = Path().apply {
                moveTo(points.first().x, size.height)
                points.forEach { lineTo(it.x, it.y) }
                lineTo(points.last().x, size.height)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.25f), Color.Transparent)
                )
            )

            val strokePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) {
                    lineTo(points[i].x, points[i].y)
                }
            }
            drawPath(
                path = strokePath,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            points.forEach { pt ->
                drawCircle(color = lineColor, radius = 5.dp.toPx(), center = pt)
                drawCircle(color = dotCenterColor, radius = 2.5.dp.toPx(), center = pt)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            data.forEach { item ->
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun HorizontalPercentageRow(
    label: String,
    subtitle: String? = null,
    percentage: Double,
    modifier: Modifier = Modifier,
    barColor: Color? = null
) {
    val ext = AMSThemeDefaults.colors
    val color = barColor ?: when {
        percentage >= 80.0 -> ext.success
        percentage >= 70.0 -> ext.warning
        else -> ext.danger
    }
    val animatedFraction by animateFloatAsState(
        targetValue = (percentage.coerceIn(0.0, 100.0) / 100.0).toFloat(),
        animationSpec = tween(durationMillis = 550),
        label = "bar_fraction"
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = String.format(Locale.US, "%.1f%%", percentage),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.SemiBold
                ),
                color = color
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}
