package com.example.budgetapp.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.budgetapp.data.AppCurrency
import com.example.budgetapp.ui.theme.CoralRed
import com.example.budgetapp.ui.theme.Emerald

@Composable
fun SpendingDonutChart(
    slices: List<CategoryProgress>,
    totalSpentCents: Long,
    currency: AppCurrency,
    modifier: Modifier = Modifier
) {
    val animProgress = remember(slices) { Animatable(0f) }
    LaunchedEffect(slices) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, tween(durationMillis = 650, easing = FastOutSlowInEasing))
    }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Box(
            modifier = Modifier.size(144.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(144.dp)) {
                val strokeWidth = 18.dp.toPx()
                val diameter = size.minDimension - strokeWidth
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                val arcSize = Size(diameter, diameter)

                if (totalSpentCents <= 0L || slices.isEmpty()) {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )
                } else {
                    var startAngle = -90f
                    val gapDegrees = if (slices.size > 1) 3f else 0f
                    slices.forEach { slice ->
                        val rawSweep = (slice.spentCents.toFloat() / totalSpentCents.toFloat()) * 360f
                        val sweep = ((rawSweep - gapDegrees).coerceAtLeast(1.5f)) * animProgress.value
                        val color = CategoryCatalog.metaFor(slice.category).color
                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        startAngle += rawSweep * animProgress.value
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Spent",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = currency.format(totalSpentCents),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slices.take(4).forEach { slice ->
                val meta = CategoryCatalog.metaFor(slice.category)
                val pct = if (totalSpentCents > 0) {
                    ((slice.spentCents * 100.0) / totalSpentCents).toInt()
                } else 0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(meta.color)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = slice.category,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (slices.size > 4) {
                Text(
                    text = "+${slices.size - 4} more categories",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SixMonthBarChart(
    points: List<MonthlyBarPoint>,
    modifier: Modifier = Modifier
) {
    val maxVal = points.maxOfOrNull { maxOf(it.incomeCents, it.expenseCents) }?.coerceAtLeast(1L) ?: 1L
    val anim = remember(points) { Animatable(0f) }
    LaunchedEffect(points) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
    }

    val baselineColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LegendDot(color = Emerald, label = "Income")
            LegendDot(color = CoralRed, label = "Expenses")
        }
        Spacer(Modifier.height(14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            val groupWidth = size.width / points.size.coerceAtLeast(1)
            val barWidth = (groupWidth * 0.28f).coerceAtMost(16.dp.toPx())
            val gap = 4.dp.toPx()
            val chartHeight = size.height - 4.dp.toPx()

            drawLine(
                color = baselineColor,
                start = Offset(0f, chartHeight),
                end = Offset(size.width, chartHeight),
                strokeWidth = 1.dp.toPx()
            )

            points.forEachIndexed { idx, pt ->
                val centerX = idx * groupWidth + groupWidth / 2f
                val incH = (pt.incomeCents.toFloat() / maxVal) * (chartHeight - 8.dp.toPx()) * anim.value
                val expH = (pt.expenseCents.toFloat() / maxVal) * (chartHeight - 8.dp.toPx()) * anim.value

                if (incH > 0f) {
                    drawRoundRect(
                        color = Emerald.copy(alpha = if (pt.isSelected) 1f else 0.55f),
                        topLeft = Offset(centerX - barWidth - gap / 2f, chartHeight - incH),
                        size = Size(barWidth, incH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
                if (expH > 0f) {
                    drawRoundRect(
                        color = CoralRed.copy(alpha = if (pt.isSelected) 1f else 0.55f),
                        topLeft = Offset(centerX + gap / 2f, chartHeight - expH),
                        size = Size(barWidth, expH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { pt ->
                Text(
                    text = pt.monthLabel,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (pt.isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (pt.isSelected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
