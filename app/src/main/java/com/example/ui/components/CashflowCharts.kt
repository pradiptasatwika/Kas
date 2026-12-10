package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.BudgetProgressItem
import com.example.domain.CategoryBreakdownItem
import com.example.domain.DailyFlowPoint
import com.example.ui.theme.LocalFlowColors
import com.example.ui.theme.MoneyRowStyle
import com.example.ui.theme.tr
import com.example.util.FormatUtils
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun InOutComparisonBar(
    totalInflow: Long,
    totalOutflow: Long,
    currency: String,
    modifier: Modifier = Modifier
) {
    val flowColors = LocalFlowColors.current
    val total = totalInflow + totalOutflow
    val targetInRatio = if (total > 0L) (totalInflow.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0.5f
    val animatedInRatio by animateFloatAsState(
        targetValue = targetInRatio,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "inOutRatio"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(flowColors.inflow)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${tr("Masuk", "In")} ${if (total > 0L) "${(targetInRatio * 100f).roundToInt()}%" else "0%"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${tr("Keluar", "Out")} ${if (total > 0L) "${((1f - targetInRatio) * 100f).roundToInt()}%" else "0%"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(flowColors.outflow)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(8.dp))
        ) {
            val w = size.width
            val h = size.height
            if (total == 0L) {
                drawRoundRect(
                    color = flowColors.cardBorder,
                    size = Size(w, h),
                    cornerRadius = CornerRadius(h / 2f, h / 2f)
                )
            } else {
                val gap = if (totalInflow > 0L && totalOutflow > 0L) 6.dp.toPx() else 0f
                val inWidth = ((w - gap) * animatedInRatio).coerceAtLeast(0f)
                val outWidth = (w - gap - inWidth).coerceAtLeast(0f)
                if (inWidth > 0f) {
                    drawRoundRect(
                        color = flowColors.inflow,
                        topLeft = Offset.Zero,
                        size = Size(inWidth, h),
                        cornerRadius = CornerRadius(h / 2f, h / 2f)
                    )
                }
                if (outWidth > 0f) {
                    drawRoundRect(
                        color = flowColors.outflow,
                        topLeft = Offset(inWidth + gap, 0f),
                        size = Size(outWidth, h),
                        cornerRadius = CornerRadius(h / 2f, h / 2f)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = FormatUtils.formatRupiah(totalInflow, currency = currency),
                style = MaterialTheme.typography.bodySmall,
                color = flowColors.inflow,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = FormatUtils.formatRupiah(totalOutflow, currency = currency),
                style = MaterialTheme.typography.bodySmall,
                color = flowColors.outflow,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun DailyCashflowBarChart(
    points: List<DailyFlowPoint>,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 112.dp
) {
    val flowColors = LocalFlowColors.current
    val gridColor = flowColors.cardBorder

    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(84.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = tr(
                    "Belum ada pergerakan kas pada periode ini",
                    "No cashflow activity in this period"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = flowColors.subtleText
            )
        }
        return
    }

    val maxVal = max(1L, points.maxOf { max(it.inflow, it.outflow) })

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
                .padding(horizontal = 4.dp)
        ) {
            val h = size.height
            val w = size.width
            // Subtle baseline & mid-line
            drawLine(
                color = gridColor,
                start = Offset(0f, h),
                end = Offset(w, h),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = gridColor.copy(alpha = 0.55f),
                start = Offset(0f, h * 0.5f),
                end = Offset(w, h * 0.5f),
                strokeWidth = 1.dp.toPx()
            )

            val slotWidth = w / points.size
            val barWidth = (slotWidth * 0.28f).coerceIn(8.dp.toPx(), 18.dp.toPx())
            val barGap = 4.dp.toPx()

            points.forEachIndexed { index, point ->
                val centerX = slotWidth * index + slotWidth / 2f
                val inHeight = if (point.inflow > 0L) {
                    ((point.inflow.toFloat() / maxVal.toFloat()) * (h - 8.dp.toPx())).coerceAtLeast(6.dp.toPx())
                } else 0f
                val outHeight = if (point.outflow > 0L) {
                    ((point.outflow.toFloat() / maxVal.toFloat()) * (h - 8.dp.toPx())).coerceAtLeast(6.dp.toPx())
                } else 0f

                if (inHeight > 0f) {
                    drawRoundRect(
                        color = flowColors.inflow,
                        topLeft = Offset(centerX - barWidth - barGap / 2f, h - inHeight),
                        size = Size(barWidth, inHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
                if (outHeight > 0f) {
                    drawRoundRect(
                        color = flowColors.outflow,
                        topLeft = Offset(centerX + barGap / 2f, h - outHeight),
                        size = Size(barWidth, outHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { point ->
                Text(
                    text = point.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = flowColors.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

@Composable
fun ExpenseDonutChart(
    items: List<CategoryBreakdownItem>,
    totalAmount: Long,
    currency: String,
    centerLabel: String = "Total Keluar",
    modifier: Modifier = Modifier,
    donutSize: Dp = 160.dp,
    maxLegendItems: Int = 6
) {
    val flowColors = LocalFlowColors.current
    val trackColor = flowColors.cardBorder

    if (items.isEmpty() || totalAmount <= 0L) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = tr(
                    "Belum ada data tercatat di periode ini",
                    "No data recorded in this period"
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = flowColors.subtleText
            )
        }
        return
    }

    val sweepProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "donutSweep"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(donutSize + 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(donutSize)) {
                val strokeWidth = if (donutSize <= 140.dp) 20.dp.toPx() else 24.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(inset, inset)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )

                var startAngle = -90f
                val gapDegrees = if (items.size > 1) 3f else 0f
                items.forEach { item ->
                    val rawSweep = (item.percentage / 100f) * 360f * sweepProgress
                    val adjustedSweep = (rawSweep - gapDegrees).coerceAtLeast(2f)
                    val segColor = CategoryVisuals.parseColor(item.category.color)
                    drawArc(
                        color = segColor,
                        startAngle = startAngle,
                        sweepAngle = adjustedSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    startAngle += rawSweep
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = flowColors.subtleText
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = FormatUtils.formatCompactRupiah(totalAmount, currency),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.take(maxLegendItems).forEach { item ->
                val catColor = CategoryVisuals.parseColor(item.category.color)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(catColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = CategoryVisuals.iconForKey(item.category.icon),
                            contentDescription = item.category.name,
                            tint = catColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.category.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tr("${item.transactionCount} transaksi", "${item.transactionCount} tx"),
                            style = MaterialTheme.typography.bodySmall,
                            color = flowColors.subtleText
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = FormatUtils.formatRupiah(item.totalAmount, currency = currency),
                            style = MoneyRowStyle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${item.percentage.roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = catColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BudgetProgressRow(
    item: BudgetProgressItem,
    currency: String,
    modifier: Modifier = Modifier
) {
    val flowColors = LocalFlowColors.current
    val catColor = CategoryVisuals.parseColor(item.category.color)
    val clampedProgress = (item.utilizationPercent / 100f).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "budgetProgress"
    )
    val barColor = when {
        item.utilizationPercent >= 100f -> flowColors.outflow
        item.utilizationPercent >= 75f -> flowColors.warning
        else -> flowColors.inflow
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(catColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = CategoryVisuals.iconForKey(item.category.icon),
                    contentDescription = item.category.name,
                    tint = catColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.category.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val statusText = if (item.remainingAmount >= 0L) {
                    tr(
                        "Sisa ${FormatUtils.formatRupiah(item.remainingAmount, currency = currency)}",
                        "${FormatUtils.formatRupiah(item.remainingAmount, currency = currency)} left"
                    )
                } else {
                    tr(
                        "Melebihi ${FormatUtils.formatRupiah(-item.remainingAmount, currency = currency)}",
                        "Over by ${FormatUtils.formatRupiah(-item.remainingAmount, currency = currency)}"
                    )
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (item.remainingAmount < 0L) flowColors.outflow else flowColors.subtleText
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(barColor.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${item.utilizationPercent.roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = barColor
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        ) {
            drawRoundRect(
                color = flowColors.cardBorder,
                size = size,
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            if (animatedProgress > 0f) {
                drawRoundRect(
                    color = barColor,
                    size = Size(size.width * animatedProgress, size.height),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = tr(
                    "Terpakai ${FormatUtils.formatRupiah(item.spentAmount, currency = currency)}",
                    "Spent ${FormatUtils.formatRupiah(item.spentAmount, currency = currency)}"
                ),
                style = MaterialTheme.typography.labelSmall,
                color = flowColors.subtleText
            )
            Text(
                text = tr(
                    "Batas ${FormatUtils.formatRupiah(item.monthlyBudget, currency = currency)}",
                    "Limit ${FormatUtils.formatRupiah(item.monthlyBudget, currency = currency)}"
                ),
                style = MaterialTheme.typography.labelSmall,
                color = flowColors.subtleText
            )
        }
    }
}
