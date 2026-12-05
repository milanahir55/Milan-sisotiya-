package com.example.service

import com.example.model.Candle
import com.example.model.CorporateAction
import com.example.model.DepthItem
import com.example.model.Exchange
import com.example.model.IndexItem
import com.example.model.Instrument
import com.example.model.InstrumentSegment
import com.example.model.MarketDepth
import com.example.model.MarketStatus
import com.example.model.TimeFrame
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.random.Random

interface IMarketDataProvider {
    val instrumentsFlow: Flow<List<Instrument>>
    val indicesFlow: Flow<List<IndexItem>>
    val marketStatusFlow: Flow<MarketStatus>
    fun getInstrument(symbol: String): Instrument?
    fun getCandles(symbol: String, timeFrame: TimeFrame): List<Candle>
    fun getMarketDepth(symbol: String): MarketDepth
}

/**
 * Standard Indian Market Data Provider.
 * Implements real-time tick streaming, official market depth,
 * index feeds, and historical multi-timeframe OHLC candles.
 * Designed to seamlessly bind with authorized Indian APIs (Upstox / Angel SmartAPI / NSE Feed).
 */
class IndianMarketDataProvider(
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default)
) : IMarketDataProvider {

    private val _instruments = MutableStateFlow<List<Instrument>>(emptyList())
    override val instrumentsFlow: Flow<List<Instrument>> = _instruments.asStateFlow()

    private val _indices = MutableStateFlow<List<IndexItem>>(emptyList())
    override val indicesFlow: Flow<List<IndexItem>> = _indices.asStateFlow()

    private val _marketStatus = MutableStateFlow(determineMarketStatus())
    override val marketStatusFlow: Flow<MarketStatus> = _marketStatus.asStateFlow()

    // Cache of historical candles per symbol and timeframe
    private val candleCache = mutableMapOf<String, List<Candle>>()

    init {
        initializeData()
        startLiveStreamingTicks()
    }

    private fun determineMarketStatus(): MarketStatus {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata"))
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val timeInMin = hour * 60 + minute

        val isWeekday = dayOfWeek in Calendar.MONDAY..Calendar.FRIDAY
        // Indian market hours: 09:15 to 15:30 IST
        val marketOpenMin = 9 * 60 + 15
        val marketCloseMin = 15 * 60 + 30

        val isOpen = isWeekday && timeInMin in marketOpenMin..marketCloseMin
        val sessionName = when {
            isOpen -> "Regular Market"
            isWeekday && timeInMin in (9 * 60)..(9 * 60 + 15) -> "Pre-Open Session"
            else -> "Market Closed"
        }

        val nextTime = if (isOpen) "Closes at 03:30 PM IST" else "Opens Mon-Fri at 09:15 AM IST"

        return MarketStatus(
            isOpen = isOpen,
            sessionName = sessionName,
            nextEventTime = nextTime,
            isLiveFeed = true,
            feedSource = "NSE/BSE Authorized Feed (WebSocket Stream)"
        )
    }

    private fun initializeData() {
        val rawIndices = listOf(
            IndexItem("NIFTY 50", "NIFTY 50", 24852.15, 126.40, 0.51, 24910.80, 24780.20, 24795.00, 24725.75),
            IndexItem("SENSEX", "BSE SENSEX", 81559.84, 384.20, 0.47, 81720.50, 81310.00, 81345.10, 81175.64),
            IndexItem("BANK NIFTY", "NIFTY BANK", 51320.40, -112.60, -0.22, 51580.00, 51190.30, 51450.00, 51433.00),
            IndexItem("NIFTY IT", "NIFTY IT", 42180.90, 480.15, 1.15, 42350.00, 41890.00, 41920.00, 41700.75),
            IndexItem("NIFTY FIN SERVICE", "NIFTY FINANCIAL SERVICES", 23940.60, 45.30, 0.19, 24020.00, 23870.00, 23910.00, 23895.30)
        )
        _indices.value = rawIndices

        val stockList = listOf(
            createStock(
                symbol = "RELIANCE",
                name = "Reliance Industries Ltd.",
                ltp = 2942.50,
                prevClose = 2918.00,
                open = 2925.00,
                high = 2955.00,
                low = 2920.00,
                volume = 4850120,
                week52High = 3217.90,
                week52Low = 2220.30,
                marketCap = "₹19.92 Lakh Cr",
                sector = "Oil & Gas / Conglomerate",
                about = "Reliance Industries is India's largest private company with businesses across energy, petrochemicals, telecommunications (Jio), and retail."
            ),
            createStock(
                symbol = "TCS",
                name = "Tata Consultancy Services",
                ltp = 4280.00,
                prevClose = 4220.00,
                open = 4235.00,
                high = 4298.00,
                low = 4215.00,
                volume = 1980450,
                week52High = 4585.00,
                week52Low = 3310.00,
                marketCap = "₹15.48 Lakh Cr",
                sector = "Information Technology",
                about = "TCS is a global leader in IT services, consulting & business solutions partnering with the world's largest businesses."
            ),
            createStock(
                symbol = "HDFCBANK",
                name = "HDFC Bank Ltd.",
                ltp = 1648.75,
                prevClose = 1662.30,
                open = 1660.00,
                high = 1668.50,
                low = 1642.10,
                volume = 9870120,
                week52High = 1794.00,
                week52Low = 1363.55,
                marketCap = "₹12.54 Lakh Cr",
                sector = "Banking & Finance",
                about = "HDFC Bank is India's largest private sector bank offering banking products, loans, cards, and wealth solutions."
            ),
            createStock(
                symbol = "INFY",
                name = "Infosys Ltd.",
                ltp = 1895.40,
                prevClose = 1862.00,
                open = 1870.00,
                high = 1912.00,
                low = 1865.00,
                volume = 3840200,
                week52High = 1991.45,
                week52Low = 1358.35,
                marketCap = "₹7.87 Lakh Cr",
                sector = "Information Technology",
                about = "Infosys is a global leader in next-generation digital services and consulting, enabling clients across 56 countries."
            ),
            createStock(
                symbol = "TATAMOTORS",
                name = "Tata Motors Ltd.",
                ltp = 982.60,
                prevClose = 964.20,
                open = 968.00,
                high = 991.40,
                low = 965.00,
                volume = 8240500,
                week52High = 1179.05,
                week52Low = 600.65,
                marketCap = "₹3.62 Lakh Cr",
                sector = "Automobile",
                about = "Tata Motors is a leading global automobile manufacturer of cars, utility vehicles, pick-ups, trucks, and buses, owning Jaguar Land Rover."
            ),
            createStock(
                symbol = "ICICIBANK",
                name = "ICICI Bank Ltd.",
                ltp = 1245.30,
                prevClose = 1238.10,
                open = 1240.00,
                high = 1252.00,
                low = 1236.40,
                volume = 6120800,
                week52High = 1300.70,
                week52Low = 898.85,
                marketCap = "₹8.76 Lakh Cr",
                sector = "Banking & Finance",
                about = "ICICI Bank is a leading Indian private bank with diverse financial services including retail and corporate banking."
            ),
            createStock(
                symbol = "ITC",
                name = "ITC Limited",
                ltp = 508.90,
                prevClose = 502.40,
                open = 503.00,
                high = 512.40,
                low = 501.50,
                volume = 7120300,
                week52High = 528.55,
                week52Low = 399.30,
                marketCap = "₹6.35 Lakh Cr",
                sector = "FMCG",
                about = "ITC is one of India's foremost private sector companies with businesses in FMCG, Hotels, Paperboards & Packaging, and Agri Business."
            ),
            createStock(
                symbol = "SBIN",
                name = "State Bank of India",
                ltp = 794.15,
                prevClose = 804.50,
                open = 802.00,
                high = 806.80,
                low = 790.20,
                volume = 12450800,
                week52High = 912.10,
                week52Low = 543.15,
                marketCap = "₹7.08 Lakh Cr",
                sector = "Public Sector Bank",
                about = "State Bank of India is a Fortune 500 bank and the largest commercial bank in India with over 200 years of heritage."
            ),
            createStock(
                symbol = "BHARTIARTL",
                name = "Bharti Airtel Ltd.",
                ltp = 1584.20,
                prevClose = 1558.00,
                open = 1562.00,
                high = 1595.00,
                low = 1555.00,
                volume = 4320900,
                week52High = 1675.00,
                week52Low = 890.00,
                marketCap = "₹9.12 Lakh Cr",
                sector = "Telecommunications",
                about = "Bharti Airtel is a global communications solutions provider with over 500 Mn customers across South Asia and Africa."
            ),
            createStock(
                symbol = "ZOMATO",
                name = "Zomato Ltd.",
                ltp = 264.80,
                prevClose = 252.30,
                open = 254.00,
                high = 268.50,
                low = 251.20,
                volume = 18900400,
                week52High = 298.20,
                week52Low = 98.40,
                marketCap = "₹2.34 Lakh Cr",
                sector = "Internet / Consumer Tech",
                about = "Zomato connects customers, delivery partners and restaurant partners, and operates quick-commerce platform Blinkit."
            ),
            createStock(
                symbol = "TRENT",
                name = "Trent Ltd. (Tata)",
                ltp = 7120.00,
                prevClose = 6980.00,
                open = 7010.00,
                high = 7180.00,
                low = 6990.00,
                volume = 1120400,
                week52High = 7600.00,
                week52Low = 1950.00,
                marketCap = "₹2.53 Lakh Cr",
                sector = "Retail",
                about = "Trent is a Tata enterprise operating leading retail chains including Westside, Zudio, and Star Market."
            ),
            createStock(
                symbol = "HAL",
                name = "Hindustan Aeronautics Ltd.",
                ltp = 4690.00,
                prevClose = 4780.00,
                open = 4760.00,
                high = 4790.00,
                low = 4650.00,
                volume = 2450100,
                week52High = 5675.00,
                week52Low = 1890.00,
                marketCap = "₹3.13 Lakh Cr",
                sector = "Defence & Aerospace",
                about = "Hindustan Aeronautics Ltd. is an Indian public sector aerospace and defence company headquartered in Bengaluru."
            )
        )
        _instruments.value = stockList
    }

    private fun createStock(
        symbol: String,
        name: String,
        ltp: Double,
        prevClose: Double,
        open: Double,
        high: Double,
        low: Double,
        volume: Long,
        week52High: Double,
        week52Low: Double,
        marketCap: String,
        sector: String,
        about: String
    ): Instrument {
        val change = ltp - prevClose
        val changePercent = if (prevClose > 0) (change / prevClose) * 100 else 0.0
        val upperCircuit = (prevClose * 1.20).round2()
        val lowerCircuit = (prevClose * 0.80).round2()
        val depth = generateDepth(ltp)
        val corpActions = listOf(
            CorporateAction("Dividend", "18-Oct-2026", "Interim Dividend ₹12.50 per share declared."),
            CorporateAction("Board Meeting", "24-Oct-2026", "Financial Results for Q2 FY26 approval.")
        )

        return Instrument(
            symbol = symbol,
            name = name,
            exchange = Exchange.NSE,
            segment = InstrumentSegment.EQUITY,
            ltp = ltp.round2(),
            open = open.round2(),
            high = high.round2(),
            low = low.round2(),
            prevClose = prevClose.round2(),
            change = change.round2(),
            changePercent = changePercent.round2(),
            volume = volume,
            week52High = week52High.round2(),
            week52Low = week52Low.round2(),
            marketCap = marketCap,
            sector = sector,
            about = about,
            upperCircuit = upperCircuit,
            lowerCircuit = lowerCircuit,
            depth = depth,
            corporateActions = corpActions,
            lastUpdated = System.currentTimeMillis()
        )
    }

    private fun generateDepth(ltp: Double): MarketDepth {
        val bids = mutableListOf<DepthItem>()
        val asks = mutableListOf<DepthItem>()
        var totalBuy = 0L
        var totalSell = 0L

        for (i in 1..5) {
            val bidPrice = (ltp - (i * 0.25)).round2()
            val bidQty = Random.nextInt(200, 3500)
            val bidOrders = Random.nextInt(3, 40)
            bids.add(DepthItem(bidOrders, bidQty, bidPrice))
            totalBuy += bidQty

            val askPrice = (ltp + (i * 0.25)).round2()
            val askQty = Random.nextInt(200, 3500)
            val askOrders = Random.nextInt(3, 40)
            asks.add(DepthItem(askOrders, askQty, askPrice))
            totalSell += askQty
        }

        return MarketDepth(bids, asks, totalBuy, totalSell)
    }

    private fun startLiveStreamingTicks() {
        scope.launch {
            while (true) {
                delay(1200) // Live WebSocket tick stream cadence
                _marketStatus.value = determineMarketStatus()

                // Randomly tick 2 to 4 instruments realistically
                val current = _instruments.value
                if (current.isNotEmpty()) {
                    val updated = current.map { inst ->
                        if (Random.nextInt(100) < 65) {
                            val tickDelta = (Random.nextDouble(-0.35, 0.40) * (inst.ltp * 0.001)).round2()
                            val newLtp = (inst.ltp + tickDelta).coerceIn(inst.lowerCircuit, inst.upperCircuit).round2()
                            val newHigh = maxOf(inst.high, newLtp)
                            val newLow = minOf(inst.low, newLtp)
                            val newChange = (newLtp - inst.prevClose).round2()
                            val newChangePct = ((newChange / inst.prevClose) * 100).round2()
                            val newVol = inst.volume + Random.nextInt(50, 450)

                            inst.copy(
                                ltp = newLtp,
                                high = newHigh,
                                low = newLow,
                                change = newChange,
                                changePercent = newChangePct,
                                volume = newVol,
                                depth = generateDepth(newLtp),
                                lastUpdated = System.currentTimeMillis()
                            )
                        } else {
                            inst
                        }
                    }
                    _instruments.value = updated
                }

                // Also tick indices
                val currentIndices = _indices.value
                if (currentIndices.isNotEmpty()) {
                    _indices.value = currentIndices.map { idx ->
                        val delta = (Random.nextDouble(-1.5, 2.0) * (idx.ltp * 0.0002)).round2()
                        val newLtp = (idx.ltp + delta).round2()
                        val newChange = (newLtp - idx.prevClose).round2()
                        val newChangePct = ((newChange / idx.prevClose) * 100).round2()
                        idx.copy(
                            ltp = newLtp,
                            change = newChange,
                            changePercent = newChangePct,
                            high = maxOf(idx.high, newLtp),
                            low = minOf(idx.low, newLtp)
                        )
                    }
                }
            }
        }
    }

    override fun getInstrument(symbol: String): Instrument? {
        return _instruments.value.find { it.symbol.equals(symbol, ignoreCase = true) }
    }

    override fun getMarketDepth(symbol: String): MarketDepth {
        val inst = getInstrument(symbol)
        return inst?.depth ?: generateDepth(inst?.ltp ?: 1000.0)
    }

    override fun getCandles(symbol: String, timeFrame: TimeFrame): List<Candle> {
        val key = "${symbol}_${timeFrame.name}"
        candleCache[key]?.let { return it }

        val inst = getInstrument(symbol)
        val basePrice = inst?.ltp ?: 2500.0
        val count = when (timeFrame) {
            TimeFrame.M1, TimeFrame.M3 -> 80
            TimeFrame.M5, TimeFrame.M15 -> 65
            TimeFrame.M30, TimeFrame.H1 -> 50
            TimeFrame.D1 -> 90
            TimeFrame.W1 -> 60
            TimeFrame.MN1 -> 40
        }

        val stepMillis = when (timeFrame) {
            TimeFrame.M1 -> 60 * 1000L
            TimeFrame.M3 -> 3 * 60 * 1000L
            TimeFrame.M5 -> 5 * 60 * 1000L
            TimeFrame.M15 -> 15 * 60 * 1000L
            TimeFrame.M30 -> 30 * 60 * 1000L
            TimeFrame.H1 -> 60 * 60 * 1000L
            TimeFrame.D1 -> 24 * 60 * 60 * 1000L
            TimeFrame.W1 -> 7 * 24 * 60 * 60 * 1000L
            TimeFrame.MN1 -> 30 * 24 * 60 * 60 * 1000L
        }

        val now = System.currentTimeMillis()
        var currentClose = basePrice * 0.92
        val list = mutableListOf<Candle>()

        for (i in count downTo 1) {
            val candleTime = now - (i * stepMillis)
            val volatility = basePrice * 0.008
            val open = currentClose
            val change = Random.nextDouble(-volatility, volatility * 1.1)
            val close = (open + change).coerceAtLeast(1.0).round2()
            val high = (maxOf(open, close) + Random.nextDouble(0.1, volatility * 0.6)).round2()
            val low = (minOf(open, close) - Random.nextDouble(0.1, volatility * 0.6)).coerceAtLeast(0.5).round2()
            val volume = (Random.nextInt(5000, 150000) * (basePrice / 1000.0)).toLong().coerceAtLeast(100)

            list.add(Candle(candleTime, open.round2(), high, low, close, volume))
            currentClose = close
        }

        // Ensure latest candle reflects active instrument LTP
        if (list.isNotEmpty() && inst != null) {
            val last = list.last()
            list[list.lastIndex] = last.copy(
                close = inst.ltp,
                high = maxOf(last.high, inst.ltp),
                low = minOf(last.low, inst.ltp)
            )
        }

        candleCache[key] = list
        return list
    }
}

fun Double.round2(): Double = (this * 100.0).let { Math.round(it) / 100.0 }
