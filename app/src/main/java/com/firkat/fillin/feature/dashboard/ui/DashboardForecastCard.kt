package com.firkat.fillin.feature.dashboard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.firkat.fillin.R
import com.firkat.fillin.feature.dashboard.domain.model.BalanceForecastProjection
import com.firkat.fillin.feature.dashboard.domain.model.BalanceForecastStatus
import com.firkat.fillin.feature.dashboard.domain.model.ForecastPoint
import com.firkat.fillin.feature.dashboard.widgets.balanceforecast.ui.ForecastChartGeometry
import com.firkat.fillin.feature.dashboard.widgets.balanceforecast.ui.forecastPeriod
import com.firkat.fillin.fmdesignsystem.FMIcons
import com.firkat.fillin.fmdesignsystem.FMTheme
import com.firkat.fillin.ui.format.formatMoney
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.temporal.ChronoUnit
import kotlin.math.ceil

@Composable
internal fun DashboardForecastCard(
    projection: BalanceForecastProjection,
    padding: Dp,
    onDetailsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    DashboardCard(modifier = modifier.testTag("dashboard-widget-balance-forecast")) {
        Column(Modifier.fillMaxWidth().padding(padding)) {
            DashboardCardTitle(title = stringResource(R.string.forecast_title), icon = FMIcons.Forecast)
            if (projection.points.isEmpty()) {
                Text(
                    text = stringResource(R.string.budget_overview_forecast_unavailable),
                    modifier = Modifier.padding(top = 6.dp),
                    style = DashboardCaptionStyle,
                    color = colors.onSurfaceVariant
                )
                return@Column
            }

            Text(
                text = forecastPeriod(projection.startDate, projection.endDate),
                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
                style = DashboardCaptionStyle,
                color = colors.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val status = projection.status
                val color = when (status) {
                    BalanceForecastStatus.NORMAL -> colors.tertiary
                    BalanceForecastStatus.INSUFFICIENT_DATA -> colors.onSurfaceVariant
                    BalanceForecastStatus.CURRENT_PACE_RISK, BalanceForecastStatus.STRUCTURAL_DEFICIT -> colors.error
                }
                if (status == BalanceForecastStatus.NORMAL) {
                    Icon(FMIcons.Check, contentDescription = null, modifier = Modifier.size(17.dp), tint = color)
                }
                Text(
                    text = when (status) {
                        BalanceForecastStatus.NORMAL -> stringResource(R.string.forecast_no_deficit)
                        BalanceForecastStatus.INSUFFICIENT_DATA -> stringResource(R.string.forecast_insufficient)
                        BalanceForecastStatus.STRUCTURAL_DEFICIT -> stringResource(R.string.forecast_structural)
                        BalanceForecastStatus.CURRENT_PACE_RISK -> stringResource(
                            R.string.forecast_pace_risk,
                            requireNotNull(projection.currentPace?.firstDeficitDate).format(dashboardShortDate)
                        )
                    },
                    style = FMTheme.typography.button.copy(fontSize = 14.sp),
                    color = color
                )
            }
            DashboardForecastPlot(
                byLimit = projection.points,
                byPace = projection.currentPacePoints.orEmpty(),
                modifier = Modifier.padding(top = 15.dp, bottom = 10.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(15.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ForecastLegendItem(stringResource(R.string.forecast_by_limit), colors.secondary, dashed = false)
                if (!projection.currentPacePoints.isNullOrEmpty()) {
                    ForecastLegendItem(stringResource(R.string.forecast_current_pace), colors.onSurface, dashed = true)
                }
            }
            HorizontalDivider(Modifier.padding(top = 13.dp), color = colors.outlineVariant)
            TextButton(
                onClick = onDetailsClick,
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                contentPadding = PaddingValues(top = 4.dp),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.secondary)
            ) {
                Text(
                    text = stringResource(R.string.forecast_details),
                    modifier = Modifier.weight(1f),
                    style = FMTheme.typography.button.copy(fontSize = 14.sp)
                )
                Icon(FMIcons.ArrowForward, contentDescription = null, modifier = Modifier.size(21.dp))
            }
        }
    }
}

@Composable
private fun DashboardForecastPlot(
    byLimit: List<ForecastPoint>,
    byPace: List<ForecastPoint>,
    modifier: Modifier = Modifier
) {
    val labelStyle = DashboardCaptionStyle.copy(fontSize = 10.sp, lineHeight = 14.sp)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val start = byLimit.first().date
    val end = byLimit.last().date
    val geometry = remember(byLimit, byPace) {
        ForecastChartGeometry(byLimit + byPace, start, end)
    }
    val axis = listOf(geometry.maximum, (geometry.minimum + geometry.maximum) / BigDecimal(2), geometry.minimum)
    val inThousands = geometry.maximum - geometry.minimum >= BigDecimal(2_000)
    val numberFormat = NumberFormat.getNumberInstance(dashboardDateLocale).apply {
        maximumFractionDigits = if (inThousands) 1 else 3
    }
    val height = 88.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Column(
            modifier = Modifier.height(height),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End
        ) {
            axis.forEach { value ->
                val label = if (inThousands) {
                    stringResource(
                        R.string.budget_overview_chart_axis_thousands,
                        numberFormat.format(value.movePointLeft(3))
                    )
                } else {
                    numberFormat.format(value)
                }
                Text(
                    text = label,
                    style = labelStyle,
                    textAlign = TextAlign.End,
                    color = muted
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ForecastLines(byLimit, byPace, geometry, Modifier.fillMaxWidth().height(height))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val midpoint = start.plusDays(ChronoUnit.DAYS.between(start, end) / 2)
                listOf(start, midpoint, end).distinct().forEach { date ->
                    Text(
                        text = date.format(dashboardShortDate),
                        modifier = Modifier.weight(1f),
                        style = labelStyle,
                        color = muted,
                        textAlign = when {
                            start == end -> TextAlign.Center
                            date == start -> TextAlign.Start
                            date == end -> TextAlign.End
                            else -> TextAlign.Center
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ForecastLines(
    byLimit: List<ForecastPoint>,
    byPace: List<ForecastPoint>,
    geometry: ForecastChartGeometry,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val end = byLimit.last()
    val date = end.date.format(dashboardShortDate)
    val limitAmount = formatMoney(end.balance.amount, end.balance.currency)
    val summary = byPace.lastOrNull()?.balance?.let {
        stringResource(R.string.budget_overview_chart_summary, date, limitAmount, formatMoney(it.amount, it.currency))
    } ?: stringResource(R.string.budget_overview_chart_summary_limit_only, date, limitAmount)
    Canvas(
        modifier.semantics {
            role = Role.Image
            contentDescription = summary
        }
    ) {
        val plotInset = 2.dp.toPx()
        listOf(plotInset, center.y, size.height - plotInset).forEach { y ->
            drawLine(colors.outlineVariant, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        fun position(
            point: ForecastPoint
        ): Offset {
            val x = if (geometry.start == geometry.end) center.x else size.width * geometry.x(point.date)
            val y = plotInset + (size.height - 2 * plotInset) * geometry.y(point.balance.amount)
            return Offset(x, y)
        }

        val limitPositions = byLimit.map(::position)
        if (limitPositions.size == 1) {
            drawCircle(colors.secondary, radius = 2.5.dp.toPx(), center = limitPositions.single())
        } else {
            val limitPath = forecastPath(limitPositions)
            val area = Path().apply {
                addPath(limitPath)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            clipPath(area) {
                val step = 6.dp.toPx()
                val hatchCount = ceil((size.width + size.height) / step).toInt()
                for (index in 0..hatchCount) {
                    val x = index * step
                    drawLine(
                        color = colors.secondary.copy(alpha = 0.19f),
                        start = Offset(x, 0f),
                        end = Offset(x - size.height, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
            drawPath(limitPath, colors.secondary, style = Stroke(width = 2.5.dp.toPx(), join = StrokeJoin.Round))
        }
        val pacePositions = byPace.map(::position)
        when {
            pacePositions.size == 1 -> drawCircle(
                colors.onSurface,
                radius = 1.8.dp.toPx(),
                center = pacePositions.single()
            )
            pacePositions.isNotEmpty() -> drawPath(
                path = forecastPath(pacePositions),
                color = colors.onSurface,
                style = Stroke(width = 1.8.dp.toPx(), pathEffect = forecastDash())
            )
        }
    }
}

private fun forecastPath(
    points: List<Offset>
): Path = Path().apply {
    points.forEachIndexed { index, point ->
        if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
    }
}

private fun DrawScope.forecastDash(): PathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))

@Composable
private fun ForecastLegendItem(
    label: String,
    color: Color,
    dashed: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(Modifier.size(width = 18.dp, height = 8.dp)) {
            drawLine(
                color = color,
                start = Offset(0f, center.y),
                end = Offset(size.width, center.y),
                strokeWidth = 2.dp.toPx(),
                pathEffect = if (dashed) forecastDash() else null
            )
        }
        Text(
            text = label,
            style = DashboardCaptionStyle.copy(fontSize = 11.sp, lineHeight = 16.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
