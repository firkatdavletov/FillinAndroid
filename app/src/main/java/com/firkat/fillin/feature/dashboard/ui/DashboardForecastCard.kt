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
import com.firkat.fillin.fmdesignsystem.FMIcons
import com.firkat.fillin.fmdesignsystem.FMTheme
import kotlin.math.ceil

private const val FORECAST_MINIMUM = 65_000
private const val FORECAST_MAXIMUM = 105_000

@Composable
internal fun DashboardForecastCard(
    byLimit: List<Int>,
    byPace: List<Int>,
    padding: Dp,
    onDetailsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    DashboardCard(modifier = modifier.testTag("dashboard-widget-balance-forecast")) {
        Column(Modifier.fillMaxWidth().padding(padding)) {
            DashboardCardTitle(title = stringResource(R.string.forecast_title), icon = FMIcons.Forecast)
            Text(
                text = stringResource(R.string.budget_overview_example_period),
                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
                style = DashboardCaptionStyle,
                color = colors.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(FMIcons.Check, contentDescription = null, modifier = Modifier.size(17.dp), tint = colors.tertiary)
                Text(
                    text = stringResource(R.string.forecast_no_deficit),
                    style = FMTheme.typography.button.copy(fontSize = 14.sp),
                    color = colors.tertiary
                )
            }
            DashboardForecastPlot(
                byLimit = byLimit,
                byPace = byPace,
                modifier = Modifier.padding(top = 15.dp, bottom = 10.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(15.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ForecastLegendItem(stringResource(R.string.forecast_by_limit), colors.secondary, dashed = false)
                ForecastLegendItem(stringResource(R.string.forecast_current_pace), colors.onSurface, dashed = true)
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
    byLimit: List<Int>,
    byPace: List<Int>,
    modifier: Modifier = Modifier
) {
    val labelStyle = DashboardCaptionStyle.copy(fontSize = 10.sp, lineHeight = 14.sp)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val axis = listOf(FORECAST_MAXIMUM, (FORECAST_MINIMUM + FORECAST_MAXIMUM) / 2, FORECAST_MINIMUM)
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
                Text(
                    text = stringResource(R.string.budget_overview_chart_axis_thousands, value / 1000),
                    style = labelStyle,
                    textAlign = TextAlign.End,
                    color = muted
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ForecastLines(byLimit, byPace, Modifier.fillMaxWidth().height(height))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(5, 8, 11).forEach { day ->
                    Text(
                        text = stringResource(R.string.budget_overview_chart_axis_date, day),
                        style = labelStyle,
                        color = muted
                    )
                }
            }
        }
    }
}

@Composable
private fun ForecastLines(
    byLimit: List<Int>,
    byPace: List<Int>,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val summary = stringResource(
        R.string.budget_overview_chart_summary,
        dashboardRubles(byLimit.last()),
        dashboardRubles(byPace.last())
    )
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
        val limitPath = forecastPath(byLimit, plotInset)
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
        drawPath(
            path = forecastPath(byPace, plotInset),
            color = colors.onSurface,
            style = Stroke(width = 1.8.dp.toPx(), pathEffect = forecastDash())
        )
    }
}

private fun DrawScope.forecastPath(
    values: List<Int>,
    inset: Float
): Path = Path().apply {
    val plotHeight = size.height - 2 * inset
    val plotWidth = size.width
    val step = plotWidth / values.lastIndex
    values.forEachIndexed { index, value ->
        val fraction = (value - FORECAST_MINIMUM).toFloat() / (FORECAST_MAXIMUM - FORECAST_MINIMUM)
        val y = inset + plotHeight * (1 - fraction)
        if (index == 0) moveTo(0f, y) else lineTo(index * step, y)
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
