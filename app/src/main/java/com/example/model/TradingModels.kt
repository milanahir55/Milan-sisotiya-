package com.example.model

enum class OrderSide {
    BUY, SELL
}

enum class ProductType(val code: String, val title: String) {
    DELIVERY("CNC", "Delivery (CNC)"),
    INTRADAY("MIS", "Intraday (MIS)")
}

enum class OrderType(val title: String) {
    MARKET("Market"),
    LIMIT("Limit"),
    STOP_LOSS("Stop-Loss (SL)"),
    SL_MARKET("SL-Market (SL-M)")
}

enum class OrderStatus {
    OPEN, COMPLETED, CANCELLED, REJECTED
}

data class OrderItem(
    val id: String,
    val symbol: String,
    val companyName: String,
    val side: OrderSide,
    val productType: ProductType,
    val orderType: OrderType,
    val quantity: Int,
    val price: Double,
    val triggerPrice: Double = 0.0,
    val status: OrderStatus,
    val averagePrice: Double = 0.0,
    val filledQuantity: Int = 0,
    val orderTimestamp: Long = System.currentTimeMillis(),
    val executedTimestamp: Long? = null,
    val failureReason: String? = null
)

data class HoldingItem(
    val symbol: String,
    val companyName: String,
    val quantity: Int,
    val avgPrice: Double,
    val currentPrice: Double,
    val closePrice: Double,
    val sector: String = ""
) {
    val investedValue: Double get() = quantity * avgPrice
    val currentValue: Double get() = quantity * currentPrice
    val totalPnl: Double get() = currentValue - investedValue
    val totalPnlPercent: Double get() = if (investedValue > 0) (totalPnl / investedValue) * 100 else 0.0
    val dayPnl: Double get() = quantity * (currentPrice - closePrice)
    val dayPnlPercent: Double get() = if (closePrice > 0) ((currentPrice - closePrice) / closePrice) * 100 else 0.0
}

data class PositionItem(
    val symbol: String,
    val companyName: String,
    val productType: ProductType,
    val quantity: Int, // positive for net long, negative for short
    val buyQty: Int,
    val sellQty: Int,
    val buyAvg: Double,
    val sellAvg: Double,
    val currentPrice: Double
) {
    val isClosed: Boolean get() = quantity == 0
    val pnl: Double get() {
        return if (quantity != 0) {
            val cost = buyQty * buyAvg
            val proceeds = sellQty * sellAvg
            (quantity * currentPrice) + proceeds - cost
        } else {
            (sellQty * sellAvg) - (buyQty * buyAvg)
        }
    }
}

data class WatchlistGroup(
    val id: String,
    val name: String,
    val symbolList: List<String>
)

enum class AlertCondition(val title: String) {
    PRICE_ABOVE("Price crosses above"),
    PRICE_BELOW("Price drops below"),
    PERCENT_CHANGE_UP("Rises more than %"),
    PERCENT_CHANGE_DOWN("Drops more than %")
}

data class PriceAlert(
    val id: String,
    val symbol: String,
    val condition: AlertCondition,
    val targetValue: Double,
    val createdPrice: Double,
    val isTriggered: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val triggeredAt: Long? = null
)

enum class NewsSentiment {
    BULLISH, BEARISH, NEUTRAL
}

data class MarketNews(
    val id: String,
    val title: String,
    val summary: String,
    val source: String,
    val category: String, // Market, Stocks, Economy, IPO, Corporate, Global
    val timeAgo: String,
    val sentiment: NewsSentiment
)

enum class IpoStatus {
    UPCOMING, OPEN, CLOSED, LISTED
}

data class IpoItem(
    val id: String,
    val companyName: String,
    val symbol: String,
    val priceBand: String,
    val lotSize: Int,
    val issueSize: String,
    val openDate: String,
    val closeDate: String,
    val listingDate: String,
    val status: IpoStatus,
    val subscriptionTimes: Double = 0.0
)

data class VirtualAccount(
    val totalCapital: Double = 1000000.0, // Initial ₹10,00,000 virtual balance
    val availableMargin: Double = 1000000.0,
    val usedMargin: Double = 0.0,
    val realizedPnl: Double = 0.0,
    val clientId: String = "MST-89214",
    val userName: String = "Milan Sisotiya",
    val email: String = "milan.trader@mstrading.in",
    val mobile: String = "+91 98765 43210",
    val kycStatus: String = "Verified (Paper Mode)"
)

data class TransactionRecord(
    val id: String,
    val type: String, // "BUY", "SELL", "RESET", "CHARGES"
    val symbol: String,
    val amount: Double,
    val description: String,
    val timestamp: Long = System.currentTimeMillis()
)
