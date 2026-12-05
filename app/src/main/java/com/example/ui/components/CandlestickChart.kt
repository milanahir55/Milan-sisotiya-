package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.IndicatorData
import com.example.engine.IndicatorType
import com.example.engine.TechnicalCalculator
import com.example.model.Candle
import com.example.model.ChartType
import com.example.model.TimeFrame
import com.example.service.round2
import com.example.ui.theme.BearRed
import com.example.ui.theme.BullGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdvancedStockChart(
    candles: List<Candle>,
    selectedTimeFrame: TimeFrame,
    onTimeFrameSelected: (TimeFrame) -> Unit,
    modifier: Modifier = Modifier,
    isFullscreen: Boolean = false,
    onToggleFullscreen: () -> Unit = {}
) {
    var chartType by remember { mutableStateOf(ChartType.CANDLESTICK) }
    var activeIndicators by remember {
        mutableStateOf(setOf(IndicatorType.VOLUME, IndicatorType.EMA, IndicatorType.RSI))
    }
    var zoomLevel by remember { mutableIntStateOf(45) } // visible candle count
    var panOffset by remember { mutableFloatStateOf(0f) }
    var crosshairIndex by remember { mutableStateOf<Int?>(null) }
    var showIndicatorSheet by remember { mutableStateOf(false) }

    val indicatorData by remember(candles) {
        derivedStateOf { TechnicalCalculator.calculateAll(candles) }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        // Top Toolbar: Timeframe Selector & Chart Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Timeframes
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(TimeFrame.values()) { tf ->
                    val isSelected = tf == selectedTimeFrame
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.pointerInput(tf) {
                            detectTapGestures { onTimeFrameSelected(tf) }
                        }
                    ) {
                        Text(
                            text = tf.label,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Chart Type & Fullscreen buttons
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        chartType = when (chartType) {
                            ChartType.CANDLESTICK -> ChartType.LINE
                            ChartType.LINE -> ChartType.OHLC
                            ChartType.OHLC -> ChartType.CANDLESTICK
                        }
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ShowChart,
                        contentDescription = "Chart Style",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = {
                        zoomLevel = (zoomLevel - 8).coerceAtLeast(15)
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Zoom In",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(
                    onClick = {
                        zoomLevel = (zoomLevel + 8).coerceAtMost(candles.size.coerceAtLeast(30))
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Zoom Out",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(
                    onClick = onToggleFullscreen,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                        contentDescription = "Fullscreen",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Active Indicator Chips Bar
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
        ) {
            items(IndicatorType.values()) { ind ->
                val isActive = activeIndicators.contains(ind)
                FilterChip(
                    selected = isActive,
                    onClick = {
                        activeIndicators = if (isActive) {
                            activeIndicators - ind
                        } else {
                            activeIndicators + ind
                        }
                    },
                    label = { Text(ind.label, fontSize = 10.sp) },
                    modifier = Modifier.height(26.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }

        // HUD / Crosshair Info Pill
        val activeCandle = if (crosshairIndex != null && crosshairIndex!! in candles.indices) {
            candles[crosshairIndex!!]
        } else {
            candles.lastOrNull()
        }

        if (activeCandle != null) {
            val dateStr = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(activeCandle.timestamp))
            val isBull = activeCandle.close >= activeCandle.open
            val chg = (activeCandle.close - activeCandle.open).round2()
            val chgPct = if (activeCandle.open > 0) ((chg / activeCandle.open) * 100).round2() else 0.0

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = dateStr, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "O: ${activeCandle.open}  H: ${activeCandle.high}  L: ${activeCandle.low}  C: ${activeCandle.close}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${if (chg >= 0) "+" else ""}$chg (${if (chgPct >= 0) "+" else ""}$chgPct%)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isBull) BullGreen else BearRed
                    )
                }
            }
        }

        // Interactive Canvas Chart
        val chartHeight = if (isFullscreen) 420.dp else 260.dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            val textMeasurer = rememberTextMeasurer()
            val isDark = MaterialTheme.colorScheme.background.value == 0xFF0A0E17UL
            val chartPrimaryColor = MaterialTheme.colorScheme.primary

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(candles, zoomLevel) {
                        detectDragGestures(
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val total = candles.size
                                val visibleCount = zoomLevel.coerceIn(15, total.coerceAtLeast(15))
                                val candleWidth = size.width / visibleCount
                                val indexOffset = ((change.position.x / candleWidth).toInt()).coerceIn(0, visibleCount - 1)
                                val startIndex = (total - visibleCount).coerceAtLeast(0)
                                val resolvedIndex = (startIndex + indexOffset).coerceIn(0, total - 1)
                                crosshairIndex = resolvedIndex
                            },
                            onDragEnd = {
                                crosshairIndex = null
                            },
                            onDragCancel = {
                                crosshairIndex = null
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { offset ->
                                val total = candles.size
                                val visibleCount = zoomLevel.coerceIn(15, total.coerceAtLeast(15))
                                val candleWidth = size.width / visibleCount
                                val indexOffset = ((offset.x / candleWidth).toInt()).coerceIn(0, visibleCount - 1)
                                val startIndex = (total - visibleCount).coerceAtLeast(0)
                                val resolvedIndex = (startIndex + indexOffset).coerceIn(0, total - 1)
                                crosshairIndex = if (crosshairIndex == resolvedIndex) null else resolvedIndex
                            }
                        )
                    }
            ) {
                if (candles.isEmpty()) return@Canvas

                val totalCandles = candles.size
                val visibleCount = zoomLevel.coerceIn(12, totalCandles)
                val startIndex = (totalCandles - visibleCount).coerceAtLeast(0)
                val visibleCandles = candles.subList(startIndex, totalCandles)

                // Layout partitions
                val hasRsi = activeIndicators.contains(IndicatorType.RSI)
                val hasMacd = activeIndicators.contains(IndicatorType.MACD)
                val hasVolume = activeIndicators.contains(IndicatorType.VOLUME)

                val subPaneCount = (if (hasRsi) 1 else 0) + (if (hasMacd) 1 else 0)
                val subPaneHeight = if (subPaneCount > 0) size.height * 0.18f else 0f
                val volumePaneHeight = if (hasVolume) size.height * 0.15f else 0f
                val mainPaneHeight = size.height - (subPaneHeight * subPaneCount) - volumePaneHeight

                // Calculate price bounds for main pane
                val minPrice = visibleCandles.minOf { it.low } * 0.998
                val maxPrice = visibleCandles.maxOf { it.high } * 1.002
                val priceRange = (maxPrice - minPrice).coerceAtLeast(0.1)

                val maxVolume = visibleCandles.maxOf { it.volume }.coerceAtLeast(1L).toDouble()

                val candleSlotWidth = size.width / visibleCount
                val candleBodyWidth = (candleSlotWidth * 0.72f).coerceAtLeast(2f)

                // Draw horizontal grid lines & price labels
                val gridSteps = 4
                val gridColor = if (isDark) Color(0x1FFFFFFF) else Color(0x1F000000)
                for (g in 0..gridSteps) {
                    val y = mainPaneHeight * (g / gridSteps.toFloat())
                    val priceLabel = (maxPrice - (priceRange * (g / gridSteps.toFloat()))).round2()

                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )

                    drawText(
                        textMeasurer = textMeasurer,
                        text = priceLabel.toString(),
                        topLeft = Offset(size.width - 55.dp.toPx(), y - 10.dp.toPx()),
                        style = TextStyle(
                            color = Color.Gray,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    )
                }

                // Render Candles and Overlays
                val sma20Path = Path()
                val ema9Path = Path()
                val bbUpperPath = Path()
                val bbLowerPath = Path()
                val vwapPath = Path()
                val supertrendPath = Path()
                val lineChartPath = Path()

                var sma20Started = false
                var ema9Started = false
                var bbUpStarted = false
                var bbLowStarted = false
                var vwapStarted = false
                var supertrendStarted = false
                var lineStarted = false

                visibleCandles.forEachIndexed { i, candle ->
                    val globalIdx = startIndex + i
                    val xCenter = (i * candleSlotWidth) + (candleSlotWidth / 2f)

                    val openY = (mainPaneHeight - ((candle.open - minPrice) / priceRange * mainPaneHeight)).toFloat()
                    val closeY = (mainPaneHeight - ((candle.close - minPrice) / priceRange * mainPaneHeight)).toFloat()
                    val highY = (mainPaneHeight - ((candle.high - minPrice) / priceRange * mainPaneHeight)).toFloat()
                    val lowY = (mainPaneHeight - ((candle.low - minPrice) / priceRange * mainPaneHeight)).toFloat()

                    val isBull = candle.close >= candle.open
                    val candleColor = if (isBull) BullGreen else BearRed

                    // Line chart point
                    if (!lineStarted) {
                        lineChartPath.moveTo(xCenter, closeY)
                        lineStarted = true
                    } else {
                        lineChartPath.lineTo(xCenter, closeY)
                    }

                    if (chartType == ChartType.CANDLESTICK) {
                        // Wick
                        drawLine(
                            color = candleColor,
                            start = Offset(xCenter, highY),
                            end = Offset(xCenter, lowY),
                            strokeWidth = 1.5f
                        )
                        // Body
                        val topY = minOf(openY, closeY)
                        val bodyHeight = maxOf(1.5f, kotlin.math.abs(closeY - openY))
                        drawRect(
                            color = candleColor,
                            topLeft = Offset(xCenter - (candleBodyWidth / 2f), topY),
                            size = Size(candleBodyWidth, bodyHeight)
                        )
                    } else if (chartType == ChartType.OHLC) {
                        // OHLC bar
                        drawLine(color = candleColor, start = Offset(xCenter, highY), end = Offset(xCenter, lowY), strokeWidth = 1.5f)
                        drawLine(color = candleColor, start = Offset(xCenter - (candleBodyWidth / 2f), openY), end = Offset(xCenter, openY), strokeWidth = 1.5f)
                        drawLine(color = candleColor, start = Offset(xCenter, closeY), end = Offset(xCenter + (candleBodyWidth / 2f), closeY), strokeWidth = 1.5f)
                    }

                    // Volume Bar (bottom section of main pane)
                    if (hasVolume) {
                        val volHeight = ((candle.volume.toDouble() / maxVolume) * volumePaneHeight).toFloat().coerceAtLeast(2f)
                        val volY = mainPaneHeight + volumePaneHeight - volHeight
                        drawRect(
                            color = candleColor.copy(alpha = 0.40f),
                            topLeft = Offset(xCenter - (candleBodyWidth / 2f), volY),
                            size = Size(candleBodyWidth, volHeight)
                        )
                    }

                    // Overlay Indicators
                    if (activeIndicators.contains(IndicatorType.SMA)) {
                        indicatorData.sma20.getOrNull(globalIdx)?.let { smaVal ->
                            val smaY = (mainPaneHeight - ((smaVal - minPrice) / priceRange * mainPaneHeight)).toFloat()
                            if (!sma20Started) {
                                sma20Path.moveTo(xCenter, smaY)
                                sma20Started = true
                            } else {
                                sma20Path.lineTo(xCenter, smaY)
                            }
                        }
                    }

                    if (activeIndicators.contains(IndicatorType.EMA)) {
                        indicatorData.ema9.getOrNull(globalIdx)?.let { emaVal ->
                            val emaY = (mainPaneHeight - ((emaVal - minPrice) / priceRange * mainPaneHeight)).toFloat()
                            if (!ema9Started) {
                                ema9Path.moveTo(xCenter, emaY)
                                ema9Started = true
                            } else {
                                ema9Path.lineTo(xCenter, emaY)
                            }
                        }
                    }

                    if (activeIndicators.contains(IndicatorType.BOLLINGER)) {
                        indicatorData.bollingerUpper.getOrNull(globalIdx)?.let { bbUp ->
                            val bbUpY = (mainPaneHeight - ((bbUp - minPrice) / priceRange * mainPaneHeight)).toFloat()
                            if (!bbUpStarted) { bbUpperPath.moveTo(xCenter, bbUpY); bbUpStarted = true } else bbUpperPath.lineTo(xCenter, bbUpY)
                        }
                        indicatorData.bollingerLower.getOrNull(globalIdx)?.let { bbLow ->
                            val bbLowY = (mainPaneHeight - ((bbLow - minPrice) / priceRange * mainPaneHeight)).toFloat()
                            if (!bbLowStarted) { bbLowerPath.moveTo(xCenter, bbLowY); bbLowStarted = true } else bbLowerPath.lineTo(xCenter, bbLowY)
                        }
                    }

                    if (activeIndicators.contains(IndicatorType.VWAP)) {
                        indicatorData.vwap.getOrNull(globalIdx)?.let { vVal ->
                            val vY = (mainPaneHeight - ((vVal - minPrice) / priceRange * mainPaneHeight)).toFloat()
                            if (!vwapStarted) { vwapPath.moveTo(xCenter, vY); vwapStarted = true } else vwapPath.lineTo(xCenter, vY)
                        }
                    }

                    if (activeIndicators.contains(IndicatorType.SUPERTREND)) {
                        indicatorData.supertrend.getOrNull(globalIdx)?.let { stVal ->
                            val stY = (mainPaneHeight - ((stVal - minPrice) / priceRange * mainPaneHeight)).toFloat()
                            if (!supertrendStarted) { supertrendPath.moveTo(xCenter, stY); supertrendStarted = true } else supertrendPath.lineTo(xCenter, stY)
                        }
                    }
                }

                if (chartType == ChartType.LINE) {
                    drawPath(path = lineChartPath, color = Color(0xFF3B82F6), style = Stroke(width = 2.5f))
                }

                // Render Paths
                if (sma20Started) drawPath(path = sma20Path, color = Color(0xFFF59E0B), style = Stroke(width = 1.8f))
                if (ema9Started) drawPath(path = ema9Path, color = Color(0xFF06B6D4), style = Stroke(width = 1.8f))
                if (bbUpStarted) drawPath(path = bbUpperPath, color = Color(0xFF8B5CF6), style = Stroke(width = 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))))
                if (bbLowStarted) drawPath(path = bbLowerPath, color = Color(0xFF8B5CF6), style = Stroke(width = 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))))
                if (vwapStarted) drawPath(path = vwapPath, color = Color(0xFFEC4899), style = Stroke(width = 1.8f))
                if (supertrendStarted) drawPath(path = supertrendPath, color = Color(0xFF10B981), style = Stroke(width = 2.0f))

                // Render Sub-Pane: RSI (14)
                var currentSubY = mainPaneHeight + volumePaneHeight
                if (hasRsi) {
                    val rsiPaneY = currentSubY
                    val rsiHeight = subPaneHeight
                    // Divider
                    drawLine(color = gridColor, start = Offset(0f, rsiPaneY), end = Offset(size.width, rsiPaneY), strokeWidth = 1.5f)

                    // 70 & 30 Lines
                    val rsi70Y = rsiPaneY + (rsiHeight * 0.30f)
                    val rsi30Y = rsiPaneY + (rsiHeight * 0.70f)
                    drawLine(color = Color(0x33EF4444), start = Offset(0f, rsi70Y), end = Offset(size.width, rsi70Y), strokeWidth = 1f)
                    drawLine(color = Color(0x3310B981), start = Offset(0f, rsi30Y), end = Offset(size.width, rsi30Y), strokeWidth = 1f)

                    drawText(
                        textMeasurer = textMeasurer,
                        text = "RSI(14): 70 / 30",
                        topLeft = Offset(8.dp.toPx(), rsiPaneY + 2.dp.toPx()),
                        style = TextStyle(color = Color(0xFFA855F7), fontSize = 8.sp, fontWeight = FontWeight.SemiBold)
                    )

                    val rsiPath = Path()
                    var rsiStarted = false
                    visibleCandles.forEachIndexed { i, _ ->
                        val globalIdx = startIndex + i
                        val xCenter = (i * candleSlotWidth) + (candleSlotWidth / 2f)
                        indicatorData.rsi14.getOrNull(globalIdx)?.let { rVal ->
                            val ry = rsiPaneY + (rsiHeight * (1.0f - (rVal.toFloat() / 100f)))
                            if (!rsiStarted) { rsiPath.moveTo(xCenter, ry); rsiStarted = true } else rsiPath.lineTo(xCenter, ry)
                        }
                    }
                    if (rsiStarted) {
                        drawPath(path = rsiPath, color = Color(0xFFA855F7), style = Stroke(width = 1.8f))
                    }
                    currentSubY += rsiHeight
                }

                // Render Sub-Pane: MACD
                if (hasMacd) {
                    val macdPaneY = currentSubY
                    val macdHeight = subPaneHeight
                    drawLine(color = gridColor, start = Offset(0f, macdPaneY), end = Offset(size.width, macdPaneY), strokeWidth = 1.5f)

                    drawText(
                        textMeasurer = textMeasurer,
                        text = "MACD (12, 26, 9)",
                        topLeft = Offset(8.dp.toPx(), macdPaneY + 2.dp.toPx()),
                        style = TextStyle(color = Color(0xFF38BDF8), fontSize = 8.sp, fontWeight = FontWeight.SemiBold)
                    )

                    // Find max abs hist
                    var maxHist = 1.0
                    visibleCandles.forEachIndexed { i, _ ->
                        val globalIdx = startIndex + i
                        val h = kotlin.math.abs(indicatorData.macdHistogram.getOrNull(globalIdx) ?: 0.0)
                        if (h > maxHist) maxHist = h
                    }
                    val zeroY = macdPaneY + (macdHeight / 2f)
                    drawLine(color = gridColor, start = Offset(0f, zeroY), end = Offset(size.width, zeroY), strokeWidth = 1f)

                    val macdLinePath = Path()
                    val signalLinePath = Path()
                    var macdStarted = false
                    var signalStarted = false

                    visibleCandles.forEachIndexed { i, _ ->
                        val globalIdx = startIndex + i
                        val xCenter = (i * candleSlotWidth) + (candleSlotWidth / 2f)
                        val h = indicatorData.macdHistogram.getOrNull(globalIdx)
                        if (h != null) {
                            val barH = (h / maxHist * (macdHeight * 0.45f)).toFloat()
                            val barColor = if (h >= 0) BullGreen.copy(alpha = 0.6f) else BearRed.copy(alpha = 0.6f)
                            drawRect(
                                color = barColor,
                                topLeft = Offset(xCenter - (candleBodyWidth / 2f), if (h >= 0) zeroY - barH else zeroY),
                                size = Size(candleBodyWidth, kotlin.math.abs(barH))
                            )
                        }

                        indicatorData.macdLine.getOrNull(globalIdx)?.let { ml ->
                            val my = (zeroY - (ml / maxHist * (macdHeight * 0.45f))).toFloat()
                            if (!macdStarted) { macdLinePath.moveTo(xCenter, my); macdStarted = true } else macdLinePath.lineTo(xCenter, my)
                        }
                        indicatorData.macdSignal.getOrNull(globalIdx)?.let { sl ->
                            val sy = (zeroY - (sl / maxHist * (macdHeight * 0.45f))).toFloat()
                            if (!signalStarted) { signalLinePath.moveTo(xCenter, sy); signalStarted = true } else signalLinePath.lineTo(xCenter, sy)
                        }
                    }

                    if (macdStarted) drawPath(path = macdLinePath, color = Color(0xFF38BDF8), style = Stroke(width = 1.6f))
                    if (signalStarted) drawPath(path = signalLinePath, color = Color(0xFFF97316), style = Stroke(width = 1.6f))
                }

                // Render Crosshair if user touches / drags
                if (crosshairIndex != null && crosshairIndex!! in visibleCandles.indices) {
                    val localIdx = (crosshairIndex!! - startIndex).coerceIn(0, visibleCount - 1)
                    val crossX = (localIdx * candleSlotWidth) + (candleSlotWidth / 2f)
                    val candle = visibleCandles[localIdx]
                    val crossY = (mainPaneHeight - ((candle.close - minPrice) / priceRange * mainPaneHeight)).toFloat()

                    // Vertical dashed line
                    drawLine(
                        color = Color.White.copy(alpha = 0.7f),
                        start = Offset(crossX, 0f),
                        end = Offset(crossX, size.height),
                        strokeWidth = 1f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                    )
                    // Horizontal dashed line
                    drawLine(
                        color = Color.White.copy(alpha = 0.7f),
                        start = Offset(0f, crossY),
                        end = Offset(size.width, crossY),
                        strokeWidth = 1f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                    )
                    // Pivot dot
                    drawCircle(color = Color.White, radius = 4.dp.toPx(), center = Offset(crossX, crossY))
                    drawCircle(color = chartPrimaryColor, radius = 2.dp.toPx(), center = Offset(crossX, crossY))
                }
            }
        }
    }
}
