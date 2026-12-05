package com.example.engine

import com.example.model.Candle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class IndicatorData(
    val sma20: List<Double?>,
    val sma50: List<Double?>,
    val ema9: List<Double?>,
    val ema21: List<Double?>,
    val bollingerUpper: List<Double?>,
    val bollingerMiddle: List<Double?>,
    val bollingerLower: List<Double?>,
    val rsi14: List<Double?>,
    val macdLine: List<Double?>,
    val macdSignal: List<Double?>,
    val macdHistogram: List<Double?>,
    val vwap: List<Double?>,
    val supertrend: List<Double?>
)

enum class IndicatorType(val label: String) {
    SMA("SMA (20,50)"),
    EMA("EMA (9,21)"),
    BOLLINGER("Bollinger (20,2)"),
    RSI("RSI (14)"),
    MACD("MACD (12,26,9)"),
    VWAP("VWAP"),
    SUPERTREND("Supertrend (10,3)"),
    VOLUME("Volume")
}

object TechnicalCalculator {

    fun calculateAll(candles: List<Candle>): IndicatorData {
        val closes = candles.map { it.close }
        val sma20 = calculateSMA(closes, 20)
        val sma50 = calculateSMA(closes, 50)
        val ema9 = calculateEMA(closes, 9)
        val ema21 = calculateEMA(closes, 21)
        val (bbUp, bbMid, bbLow) = calculateBollingerBands(closes, 20, 2.0)
        val rsi14 = calculateRSI(closes, 14)
        val (macdLine, macdSignal, macdHist) = calculateMACD(closes)
        val vwap = calculateVWAP(candles)
        val supertrend = calculateSupertrend(candles, 10, 3.0)

        return IndicatorData(
            sma20 = sma20,
            sma50 = sma50,
            ema9 = ema9,
            ema21 = ema21,
            bollingerUpper = bbUp,
            bollingerMiddle = bbMid,
            bollingerLower = bbLow,
            rsi14 = rsi14,
            macdLine = macdLine,
            macdSignal = macdSignal,
            macdHistogram = macdHist,
            vwap = vwap,
            supertrend = supertrend
        )
    }

    private fun calculateSMA(data: List<Double>, period: Int): List<Double?> {
        val result = ArrayList<Double?>(data.size)
        var runningSum = 0.0
        for (i in data.indices) {
            runningSum += data[i]
            if (i >= period) {
                runningSum -= data[i - period]
            }
            if (i >= period - 1) {
                result.add(runningSum / period)
            } else {
                result.add(null)
            }
        }
        return result
    }

    private fun calculateEMA(data: List<Double>, period: Int): List<Double?> {
        val result = ArrayList<Double?>(data.size)
        if (data.isEmpty()) return result
        val multiplier = 2.0 / (period + 1.0)
        var prevEma = 0.0
        var smaSum = 0.0

        for (i in data.indices) {
            if (i < period - 1) {
                smaSum += data[i]
                result.add(null)
            } else if (i == period - 1) {
                smaSum += data[i]
                prevEma = smaSum / period
                result.add(prevEma)
            } else {
                val currentEma = (data[i] - prevEma) * multiplier + prevEma
                result.add(currentEma)
                prevEma = currentEma
            }
        }
        return result
    }

    private fun calculateBollingerBands(
        data: List<Double>,
        period: Int,
        k: Double
    ): Triple<List<Double?>, List<Double?>, List<Double?>> {
        val upper = ArrayList<Double?>(data.size)
        val middle = ArrayList<Double?>(data.size)
        val lower = ArrayList<Double?>(data.size)

        for (i in data.indices) {
            if (i < period - 1) {
                upper.add(null)
                middle.add(null)
                lower.add(null)
            } else {
                val slice = data.subList(i - period + 1, i + 1)
                val mean = slice.average()
                val variance = slice.sumOf { (it - mean) * (it - mean) } / period
                val stdDev = sqrt(variance)
                upper.add(mean + (k * stdDev))
                middle.add(mean)
                lower.add(mean - (k * stdDev))
            }
        }
        return Triple(upper, middle, lower)
    }

    private fun calculateRSI(data: List<Double>, period: Int): List<Double?> {
        val result = ArrayList<Double?>(data.size)
        if (data.size <= period) {
            return List(data.size) { null }
        }

        var avgGain = 0.0
        var avgLoss = 0.0

        for (i in data.indices) {
            if (i == 0) {
                result.add(null)
                continue
            }
            val change = data[i] - data[i - 1]
            val gain = if (change > 0) change else 0.0
            val loss = if (change < 0) -change else 0.0

            if (i < period) {
                avgGain += gain
                avgLoss += loss
                result.add(null)
            } else if (i == period) {
                avgGain = (avgGain + gain) / period
                avgLoss = (avgLoss + loss) / period
                val rs = if (avgLoss == 0.0) 100.0 else avgGain / avgLoss
                val rsi = 100.0 - (100.0 / (1.0 + rs))
                result.add(rsi.coerceIn(0.0, 100.0))
            } else {
                avgGain = ((avgGain * (period - 1)) + gain) / period
                avgLoss = ((avgLoss * (period - 1)) + loss) / period
                val rs = if (avgLoss == 0.0) 100.0 else avgGain / avgLoss
                val rsi = 100.0 - (100.0 / (1.0 + rs))
                result.add(rsi.coerceIn(0.0, 100.0))
            }
        }
        return result
    }

    private fun calculateMACD(data: List<Double>): Triple<List<Double?>, List<Double?>, List<Double?>> {
        val ema12 = calculateEMA(data, 12)
        val ema26 = calculateEMA(data, 26)
        val macdLine = ArrayList<Double?>(data.size)

        for (i in data.indices) {
            val e12 = ema12[i]
            val e26 = ema26[i]
            if (e12 != null && e26 != null) {
                macdLine.add(e12 - e26)
            } else {
                macdLine.add(null)
            }
        }

        // Calculate Signal Line (9 EMA of MACD Line)
        val nonNullMacd = macdLine.map { it ?: 0.0 }
        val signalEma = calculateEMA(nonNullMacd, 9)
        val signalLine = ArrayList<Double?>(data.size)
        val histogram = ArrayList<Double?>(data.size)

        for (i in data.indices) {
            val m = macdLine[i]
            val s = if (i >= 34) signalEma[i] else null
            signalLine.add(s)
            if (m != null && s != null) {
                histogram.add(m - s)
            } else {
                histogram.add(null)
            }
        }

        return Triple(macdLine, signalLine, histogram)
    }

    private fun calculateVWAP(candles: List<Candle>): List<Double?> {
        val result = ArrayList<Double?>(candles.size)
        var cumulativeTPV = 0.0
        var cumulativeVol = 0.0

        for (candle in candles) {
            val typicalPrice = (candle.high + candle.low + candle.close) / 3.0
            val tpv = typicalPrice * candle.volume
            cumulativeTPV += tpv
            cumulativeVol += candle.volume

            if (cumulativeVol > 0) {
                result.add(cumulativeTPV / cumulativeVol)
            } else {
                result.add(null)
            }
        }
        return result
    }

    private fun calculateSupertrend(
        candles: List<Candle>,
        period: Int,
        multiplier: Double
    ): List<Double?> {
        val result = ArrayList<Double?>(candles.size)
        if (candles.size < period) {
            return List(candles.size) { null }
        }

        // True Range
        val tr = ArrayList<Double>(candles.size)
        for (i in candles.indices) {
            val c = candles[i]
            if (i == 0) {
                tr.add(c.high - c.low)
            } else {
                val prevC = candles[i - 1]
                val tr1 = c.high - c.low
                val tr2 = abs(c.high - prevC.close)
                val tr3 = abs(c.low - prevC.close)
                tr.add(max(tr1, max(tr2, tr3)))
            }
        }

        val atr = calculateSMA(tr, period)
        var inUpTrend = true
        var prevUpperBand = 0.0
        var prevLowerBand = 0.0

        for (i in candles.indices) {
            val currentAtr = atr[i]
            if (currentAtr == null) {
                result.add(null)
                continue
            }
            val c = candles[i]
            val hl2 = (c.high + c.low) / 2.0
            var basicUpper = hl2 + (multiplier * currentAtr)
            var basicLower = hl2 - (multiplier * currentAtr)

            var finalUpper = basicUpper
            var finalLower = basicLower

            if (i > 0 && atr[i - 1] != null) {
                val prevClose = candles[i - 1].close
                if (basicUpper < prevUpperBand || prevClose > prevUpperBand) {
                    finalUpper = basicUpper
                } else {
                    finalUpper = prevUpperBand
                }

                if (basicLower > prevLowerBand || prevClose < prevLowerBand) {
                    finalLower = basicLower
                } else {
                    finalLower = prevLowerBand
                }
            }

            if (c.close > finalUpper) {
                inUpTrend = true
            } else if (c.close < finalLower) {
                inUpTrend = false
            }

            val currentSupertrend = if (inUpTrend) finalLower else finalUpper
            result.add(currentSupertrend)
            prevUpperBand = finalUpper
            prevLowerBand = finalLower
        }

        return result
    }
}
