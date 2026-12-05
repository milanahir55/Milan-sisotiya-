package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val symbol: String,
    val companyName: String,
    val side: String, // BUY, SELL
    val productType: String, // DELIVERY, INTRADAY
    val orderType: String, // MARKET, LIMIT, STOP_LOSS, SL_MARKET
    val quantity: Int,
    val price: Double,
    val triggerPrice: Double,
    val status: String, // OPEN, COMPLETED, CANCELLED, REJECTED
    val averagePrice: Double,
    val filledQuantity: Int,
    val orderTimestamp: Long,
    val executedTimestamp: Long?,
    val failureReason: String?
)

@Entity(tableName = "holdings")
data class HoldingEntity(
    @PrimaryKey val symbol: String,
    val companyName: String,
    val quantity: Int,
    val avgPrice: Double,
    val closePrice: Double,
    val sector: String
)

@Entity(tableName = "alerts")
data class AlertEntity(
    @PrimaryKey val id: String,
    val symbol: String,
    val condition: String,
    val targetValue: Double,
    val createdPrice: Double,
    val isTriggered: Boolean,
    val createdAt: Long,
    val triggeredAt: Long?
)

@Entity(tableName = "watchlists")
data class WatchlistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val symbolsCsv: String // e.g. "RELIANCE,TCS,INFY"
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: String,
    val symbol: String,
    val amount: Double,
    val description: String,
    val timestamp: Long
)

@Entity(tableName = "account_state")
data class AccountStateEntity(
    @PrimaryKey val id: Int = 1,
    val totalCapital: Double,
    val availableMargin: Double,
    val usedMargin: Double,
    val realizedPnl: Double
)
