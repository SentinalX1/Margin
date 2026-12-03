package com.example.margin.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.margin.domain.format.DateFormatter
import com.example.margin.domain.format.MoneyFormatter
import com.example.margin.domain.model.CategorySpend
import com.example.margin.domain.model.MonthlyCashFlow
import com.example.margin.ui.theme.MarginThemeTokens
import com.example.margin.ui.theme.tabular
import kotlin.math.max

@Composable
fun CompactProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 66.dp,
    strokeWidth: Dp = 7.dp,
    trackColor: Color = MarginThemeTokens.colors.surfaceElevated,
    indicatorColor: Color = MarginThemeTokens.colors.primary,
    centerText: String? = null,
) {
    val colors = MarginThemeTokens.colors
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = strokeWidth.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            val clamped = progress.coerceIn(0f, 1f)
            if (clamped > 0f) {
                drawArc(
                    color = indicatorColor,
                    startAngle = -90f,
                    sweepAngle = 360f * clamped,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        if (centerText != null) {
            Text(
                text = centerText,
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = colors.textPrimary,
            )
        }
    }
}

@Composable
fun CategoryDonutChart(
    categories: List<CategorySpend>,
    centerLabel: String,
    centerValue: String,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
) {
    val colors = MarginThemeTokens.colors
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val strokeWidth = 22.dp.toPx()
            if (categories.isEmpty()) {
                drawArc(
                    color = colors.surfaceElevated,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            } else {
                var currentStart = -90f
                val gap = if (categories.size > 1) 3f else 0f
                categories.forEach { cat ->
                    val sweep = (cat.shareOfExpense * 360f - gap).coerceAtLeast(2f)
                    drawArc(
                        color = Color(cat.colorHex),
                        startAngle = currentStart,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                    )
                    currentStart += (cat.shareOfExpense * 360f)
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
            Text(
                text = centerValue,
                style = MaterialTheme.typography.titleMedium.tabular(),
                color = colors.textPrimary,
            )
        }
    }
}

@Composable
fun MonthlyTrendBarChart(
    flows: List<MonthlyCashFlow>,
    currencyCode: String,
    hideBalances: Boolean,
    showIncomeBars: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val colors = MarginThemeTokens.colors
    val maxVal = max(
        1L,
        flows.maxOfOrNull { if (showIncomeBars) max(it.incomeMinor, it.expenseMinor) else it.expenseMinor } ?: 1L,
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp),
        ) {
            if (flows.isEmpty()) return@Canvas
            val groupWidth = size.width / flows.size.toFloat()
            val barWidth = if (showIncomeBars) (groupWidth * 0.24f).coerceAtMost(24.dp.toPx()) else (groupWidth * 0.36f).coerceAtMost(32.dp.toPx())
            val maxHeight = size.height - 8.dp.toPx()

            // Subtle baseline
            drawLine(
                color = colors.divider,
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = 1.dp.toPx(),
            )

            flows.forEachIndexed { idx, flow ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                if (showIncomeBars) {
                    val incRatio = (flow.incomeMinor.toDouble() / maxVal.toDouble()).toFloat().coerceIn(0f, 1f)
                    val expRatio = (flow.expenseMinor.toDouble() / maxVal.toDouble()).toFloat().coerceIn(0f, 1f)
                    val incH = (maxHeight * incRatio).coerceAtLeast(if (flow.incomeMinor > 0) 4.dp.toPx() else 0f)
                    val expH = (maxHeight * expRatio).coerceAtLeast(if (flow.expenseMinor > 0) 4.dp.toPx() else 0f)
                    val gap = 4.dp.toPx()
                    if (incH > 0f) {
                        drawRoundRect(
                            color = colors.income,
                            topLeft = Offset(centerX - barWidth - gap / 2f, size.height - incH),
                            size = Size(barWidth, incH),
                            cornerRadius = corner,
                        )
                    }
                    if (expH > 0f) {
                        drawRoundRect(
                            color = colors.coral.copy(alpha = 0.85f),
                            topLeft = Offset(centerX + gap / 2f, size.height - expH),
                            size = Size(barWidth, expH),
                            cornerRadius = corner,
                        )
                    }
                } else {
                    val expRatio = (flow.expenseMinor.toDouble() / maxVal.toDouble()).toFloat().coerceIn(0f, 1f)
                    val expH = (maxHeight * expRatio).coerceAtLeast(if (flow.expenseMinor > 0) 4.dp.toPx() else 0f)
                    if (expH > 0f) {
                        drawRoundRect(
                            color = colors.secondary,
                            topLeft = Offset(centerX - barWidth / 2f, size.height - expH),
                            size = Size(barWidth, expH),
                            cornerRadius = corner,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            flows.forEach { flow ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = DateFormatter.formatShortMonth(flow.yearMonth),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                    if (!showIncomeBars) {
                        Text(
                            text = MoneyFormatter.formatCompact(flow.expenseMinor, currencyCode, hideBalances),
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = colors.textPrimary,
                        )
                    }
                }
            }
        }

        if (showIncomeBars) {
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendDot(color = colors.income, label = "Income")
                LegendDot(color = colors.coral.copy(alpha = 0.85f), label = "Expenses")
            }
        }
    }
}

@Composable
fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MarginThemeTokens.colors.textSecondary,
        )
    }
}
