package com.example.model

enum class Exchange {
    NSE, BSE
}

enum class InstrumentSegment {
    EQUITY, INDEX, ETF, FO
}

data class DepthItem(
    val orders: Int,
    val quantity: Int,
    val price: Double
)

data class MarketDepth(
    val bids: List<DepthItem>,
    val asks: List<DepthItem>,
    val totalBuyQuantity: Long,
    val totalSellQuantity: Long
)

data class CorporateAction(
    val title: String,
    val date: String,
    val description: String
)

data class Instrument(
    val symbol: String,
    val name: String,
    val exchange: Exchange = Exchange.NSE,
    val segment: InstrumentSegment = InstrumentSegment.EQUITY,
    val ltp: Double,
    val open: Double,
    val high: Double,
    val low: Double,
    val prevClose: Double,
    val change: Double,
    val changePercent: Double,
    val volume: Long,
    val week52High: Double,
    val week52Low: Double,
    val marketCap: String, // e.g. "₹19.4 Lakh Cr"
    val sector: String,
    val about: String,
    val upperCircuit: Double,
    val lowerCircuit: Double,
    val depth: MarketDepth? = null,
    val corporateActions: List<CorporateAction> = emptyList(),
    val isFavorite: Boolean = false,
    val lastUpdated: Long = System.currentTimeMillis()
)

data class Candle(
    val timestamp: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Long
)

enum class TimeFrame(val label: String) {
    M1("1m"),
    M3("3m"),
    M5("5m"),
    M15("15m"),
    M30("30m"),
    H1("1h"),
    D1("1D"),
    W1("1W"),
    MN1("1M")
}

enum class ChartType {
    CANDLESTICK, LINE, OHLC
}

data class IndexItem(
    val symbol: String,
    val name: String,
    val ltp: Double,
    val change: Double,
    val changePercent: Double,
    val high: Double,
    val low: Double,
    val open: Double,
    val prevClose: Double
)

data class MarketStatus(
    val isOpen: Boolean,
    val sessionName: String, // "Regular Market", "Pre-Open", "Post-Close"
    val nextEventTime: String, // "Opens at 09:15 AM IST"
    val isLiveFeed: Boolean,
    val feedSource: String // "Licensed Market Feed", "Delayed (15m)"
)
