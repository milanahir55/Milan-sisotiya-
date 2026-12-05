package com.example.engine

import com.example.data.local.AccountStateEntity
import com.example.data.local.AppDatabase
import com.example.data.local.HoldingEntity
import com.example.data.local.OrderEntity
import com.example.data.local.TransactionEntity
import com.example.model.HoldingItem
import com.example.model.OrderItem
import com.example.model.OrderSide
import com.example.model.OrderStatus
import com.example.model.OrderType
import com.example.model.PositionItem
import com.example.model.ProductType
import com.example.model.TransactionRecord
import com.example.model.VirtualAccount
import com.example.service.IMarketDataProvider
import com.example.service.round2
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.UUID

sealed class OrderPlacementResult {
    data class Success(val orderId: String, val message: String) : OrderPlacementResult()
    data class Failure(val reason: String) : OrderPlacementResult()
}

/**
 * Clean Broker Gateway abstraction.
 * Allows effortless transition to an authorized Indian Broker API (e.g. Angel SmartAPI, Upstox API, KiteConnect)
 * without touching mobile UI.
 */
interface IBrokerGateway {
    val accountFlow: Flow<VirtualAccount>
    val ordersFlow: Flow<List<OrderItem>>
    val holdingsFlow: Flow<List<HoldingItem>>
    val positionsFlow: Flow<List<PositionItem>>
    suspend fun placeOrder(
        symbol: String,
        companyName: String,
        side: OrderSide,
        productType: ProductType,
        orderType: OrderType,
        quantity: Int,
        limitPrice: Double = 0.0,
        triggerPrice: Double = 0.0
    ): OrderPlacementResult
    suspend fun cancelOrder(orderId: String): Boolean
    suspend fun modifyOrder(orderId: String, newQty: Int, newPrice: Double): Boolean
    suspend fun resetVirtualBalance(): Boolean
}

class PaperTradingEngine(
    private val database: AppDatabase,
    private val marketDataProvider: IMarketDataProvider,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) : IBrokerGateway {

    private val _positions = MutableStateFlow<List<PositionItem>>(emptyList())
    override val positionsFlow: Flow<List<PositionItem>> = _positions.asStateFlow()

    private val orderDao = database.orderDao()
    private val holdingDao = database.holdingDao()
    private val accountDao = database.accountStateDao()
    private val transactionDao = database.transactionDao()

    override val accountFlow: Flow<VirtualAccount> = accountDao.getAccountState().map { entity ->
        if (entity != null) {
            VirtualAccount(
                totalCapital = entity.totalCapital,
                availableMargin = entity.availableMargin,
                usedMargin = entity.usedMargin,
                realizedPnl = entity.realizedPnl
            )
        } else {
            // Default 10 Lakhs Virtual Capital
            VirtualAccount()
        }
    }

    override val ordersFlow: Flow<List<OrderItem>> = orderDao.getAllOrders().map { entities ->
        entities.map { it.toDomain() }
    }

    override val holdingsFlow: Flow<List<HoldingItem>> = holdingDao.getAllHoldings().map { entities ->
        entities.map { entity ->
            val ltp = marketDataProvider.getInstrument(entity.symbol)?.ltp ?: entity.closePrice
            HoldingItem(
                symbol = entity.symbol,
                companyName = entity.companyName,
                quantity = entity.quantity,
                avgPrice = entity.avgPrice,
                currentPrice = ltp,
                closePrice = entity.closePrice,
                sector = entity.sector
            )
        }
    }

    init {
        scope.launch {
            // Ensure default account state exists
            val current = accountDao.getAccountStateSync()
            if (current == null) {
                accountDao.saveAccountState(
                    AccountStateEntity(
                        id = 1,
                        totalCapital = 1000000.0,
                        availableMargin = 1000000.0,
                        usedMargin = 0.0,
                        realizedPnl = 0.0
                    )
                )
                // Also preload a sample beginner holding for rich initial experience
                holdingDao.insertHolding(
                    HoldingEntity(
                        symbol = "RELIANCE",
                        companyName = "Reliance Industries Ltd.",
                        quantity = 25,
                        avgPrice = 2890.0,
                        closePrice = 2918.0,
                        sector = "Energy"
                    )
                )
                holdingDao.insertHolding(
                    HoldingEntity(
                        symbol = "TCS",
                        companyName = "Tata Consultancy Services",
                        quantity = 15,
                        avgPrice = 4150.0,
                        closePrice = 4220.0,
                        sector = "IT"
                    )
                )
            }

            // Start monitoring tick prices to execute open Limit/SL orders
            observeMarketTicksForPendingOrders()
        }
    }

    private suspend fun observeMarketTicksForPendingOrders() {
        marketDataProvider.instrumentsFlow.collect { instruments ->
            val openOrders = orderDao.getOpenOrdersSync()
            if (openOrders.isEmpty()) return@collect

            for (entity in openOrders) {
                val inst = instruments.find { it.symbol.equals(entity.symbol, ignoreCase = true) } ?: continue
                val ltp = inst.ltp
                val orderType = OrderType.valueOf(entity.orderType)
                val side = OrderSide.valueOf(entity.side)

                var shouldExecute = false
                var execPrice = ltp

                when (orderType) {
                    OrderType.LIMIT -> {
                        if (side == OrderSide.BUY && ltp <= entity.price) {
                            shouldExecute = true
                            execPrice = entity.price
                        } else if (side == OrderSide.SELL && ltp >= entity.price) {
                            shouldExecute = true
                            execPrice = entity.price
                        }
                    }
                    OrderType.STOP_LOSS, OrderType.SL_MARKET -> {
                        if (side == OrderSide.BUY && ltp >= entity.triggerPrice) {
                            shouldExecute = true
                            execPrice = if (orderType == OrderType.STOP_LOSS) entity.price else ltp
                        } else if (side == OrderSide.SELL && ltp <= entity.triggerPrice) {
                            shouldExecute = true
                            execPrice = if (orderType == OrderType.STOP_LOSS) entity.price else ltp
                        }
                    }
                    OrderType.MARKET -> {
                        shouldExecute = true
                        execPrice = ltp
                    }
                }

                if (shouldExecute) {
                    finalizeExecution(entity, execPrice)
                }
            }
        }
    }

    override suspend fun placeOrder(
        symbol: String,
        companyName: String,
        side: OrderSide,
        productType: ProductType,
        orderType: OrderType,
        quantity: Int,
        limitPrice: Double,
        triggerPrice: Double
    ): OrderPlacementResult {
        if (quantity <= 0) {
            return OrderPlacementResult.Failure("Quantity must be at least 1")
        }

        val inst = marketDataProvider.getInstrument(symbol)
            ?: return OrderPlacementResult.Failure("Symbol $symbol not found")

        val targetPrice = when (orderType) {
            OrderType.MARKET -> inst.ltp
            OrderType.LIMIT -> limitPrice
            OrderType.STOP_LOSS -> limitPrice
            OrderType.SL_MARKET -> inst.ltp
        }

        val orderValue = (quantity * targetPrice).round2()
        val charges = calculateEstimatedCharges(orderValue, side, productType)
        val requiredMargin = orderValue + charges

        val accountState = accountDao.getAccountStateSync() ?: AccountStateEntity(
            id = 1,
            totalCapital = 1000000.0,
            availableMargin = 1000000.0,
            usedMargin = 0.0,
            realizedPnl = 0.0
        )

        val orderId = "MST-" + UUID.randomUUID().toString().take(8).uppercase()

        if (side == OrderSide.BUY) {
            if (accountState.availableMargin < requiredMargin) {
                return OrderPlacementResult.Failure(
                    "Insufficient virtual balance. Required: ₹${requiredMargin.formatInr()}, Available: ₹${accountState.availableMargin.formatInr()}"
                )
            }

            if (orderType == OrderType.MARKET) {
                // Immediate fill
                val newAvailable = (accountState.availableMargin - requiredMargin).round2()
                val newUsed = (accountState.usedMargin + requiredMargin).round2()
                accountDao.saveAccountState(accountState.copy(availableMargin = newAvailable, usedMargin = newUsed))

                updateHoldingOnBuy(symbol, companyName, quantity, targetPrice, inst.prevClose, inst.sector)

                val orderEntity = OrderEntity(
                    id = orderId,
                    symbol = symbol,
                    companyName = companyName,
                    side = side.name,
                    productType = productType.name,
                    orderType = orderType.name,
                    quantity = quantity,
                    price = targetPrice,
                    triggerPrice = triggerPrice,
                    status = OrderStatus.COMPLETED.name,
                    averagePrice = targetPrice,
                    filledQuantity = quantity,
                    orderTimestamp = System.currentTimeMillis(),
                    executedTimestamp = System.currentTimeMillis(),
                    failureReason = null
                )
                orderDao.insertOrder(orderEntity)

                transactionDao.insertTransaction(
                    TransactionEntity(
                        id = UUID.randomUUID().toString(),
                        type = "BUY",
                        symbol = symbol,
                        amount = -requiredMargin,
                        description = "Bought $quantity shares of $symbol @ ₹$targetPrice (Charges: ₹$charges)",
                        timestamp = System.currentTimeMillis()
                    )
                )

                return OrderPlacementResult.Success(orderId, "Market Buy executed for $quantity shares @ ₹$targetPrice")
            } else {
                // Pending limit / stop-loss order
                val newAvailable = (accountState.availableMargin - requiredMargin).round2()
                val newUsed = (accountState.usedMargin + requiredMargin).round2()
                accountDao.saveAccountState(accountState.copy(availableMargin = newAvailable, usedMargin = newUsed))

                val orderEntity = OrderEntity(
                    id = orderId,
                    symbol = symbol,
                    companyName = companyName,
                    side = side.name,
                    productType = productType.name,
                    orderType = orderType.name,
                    quantity = quantity,
                    price = limitPrice,
                    triggerPrice = triggerPrice,
                    status = OrderStatus.OPEN.name,
                    averagePrice = 0.0,
                    filledQuantity = 0,
                    orderTimestamp = System.currentTimeMillis(),
                    executedTimestamp = null,
                    failureReason = null
                )
                orderDao.insertOrder(orderEntity)

                return OrderPlacementResult.Success(orderId, "Open ${orderType.title} Order placed @ ₹$limitPrice")
            }
        } else {
            // SELL
            val existingHolding = holdingDao.getHoldingBySymbol(symbol)
            if (productType == ProductType.DELIVERY) {
                if (existingHolding == null || existingHolding.quantity < quantity) {
                    return OrderPlacementResult.Failure("Insufficient holdings. Available: ${existingHolding?.quantity ?: 0} shares")
                }
            }

            if (orderType == OrderType.MARKET) {
                val proceeds = (orderValue - charges).round2()
                val avgBuy = existingHolding?.avgPrice ?: targetPrice
                val realizedPnl = ((targetPrice - avgBuy) * quantity).round2()

                val newAvailable = (accountState.availableMargin + proceeds).round2()
                val newUsed = (accountState.usedMargin - (quantity * avgBuy)).coerceAtLeast(0.0).round2()
                val newRealizedPnl = (accountState.realizedPnl + realizedPnl).round2()
                val newCapital = (accountState.totalCapital + realizedPnl).round2()

                accountDao.saveAccountState(
                    accountState.copy(
                        totalCapital = newCapital,
                        availableMargin = newAvailable,
                        usedMargin = newUsed,
                        realizedPnl = newRealizedPnl
                    )
                )

                updateHoldingOnSell(symbol, quantity)

                val orderEntity = OrderEntity(
                    id = orderId,
                    symbol = symbol,
                    companyName = companyName,
                    side = side.name,
                    productType = productType.name,
                    orderType = orderType.name,
                    quantity = quantity,
                    price = targetPrice,
                    triggerPrice = triggerPrice,
                    status = OrderStatus.COMPLETED.name,
                    averagePrice = targetPrice,
                    filledQuantity = quantity,
                    orderTimestamp = System.currentTimeMillis(),
                    executedTimestamp = System.currentTimeMillis(),
                    failureReason = null
                )
                orderDao.insertOrder(orderEntity)

                transactionDao.insertTransaction(
                    TransactionEntity(
                        id = UUID.randomUUID().toString(),
                        type = "SELL",
                        symbol = symbol,
                        amount = proceeds,
                        description = "Sold $quantity shares of $symbol @ ₹$targetPrice (P&L: ₹$realizedPnl)",
                        timestamp = System.currentTimeMillis()
                    )
                )

                return OrderPlacementResult.Success(orderId, "Market Sell executed for $quantity shares @ ₹$targetPrice")
            } else {
                val orderEntity = OrderEntity(
                    id = orderId,
                    symbol = symbol,
                    companyName = companyName,
                    side = side.name,
                    productType = productType.name,
                    orderType = orderType.name,
                    quantity = quantity,
                    price = limitPrice,
                    triggerPrice = triggerPrice,
                    status = OrderStatus.OPEN.name,
                    averagePrice = 0.0,
                    filledQuantity = 0,
                    orderTimestamp = System.currentTimeMillis(),
                    executedTimestamp = null,
                    failureReason = null
                )
                orderDao.insertOrder(orderEntity)

                return OrderPlacementResult.Success(orderId, "Open Sell ${orderType.title} Order placed @ ₹$limitPrice")
            }
        }
    }

    private suspend fun finalizeExecution(order: OrderEntity, execPrice: Double) {
        val side = OrderSide.valueOf(order.side)
        val inst = marketDataProvider.getInstrument(order.symbol)
        val prevClose = inst?.prevClose ?: execPrice
        val sector = inst?.sector ?: "General"

        if (side == OrderSide.BUY) {
            updateHoldingOnBuy(order.symbol, order.companyName, order.quantity, execPrice, prevClose, sector)
        } else {
            updateHoldingOnSell(order.symbol, order.quantity)
        }

        val updated = order.copy(
            status = OrderStatus.COMPLETED.name,
            averagePrice = execPrice,
            filledQuantity = order.quantity,
            executedTimestamp = System.currentTimeMillis()
        )
        orderDao.updateOrder(updated)
    }

    private suspend fun updateHoldingOnBuy(
        symbol: String,
        companyName: String,
        qty: Int,
        price: Double,
        prevClose: Double,
        sector: String
    ) {
        val existing = holdingDao.getHoldingBySymbol(symbol)
        if (existing != null) {
            val totalQty = existing.quantity + qty
            val totalCost = (existing.quantity * existing.avgPrice) + (qty * price)
            val newAvg = (totalCost / totalQty).round2()
            holdingDao.insertHolding(
                existing.copy(
                    quantity = totalQty,
                    avgPrice = newAvg,
                    closePrice = prevClose
                )
            )
        } else {
            holdingDao.insertHolding(
                HoldingEntity(
                    symbol = symbol,
                    companyName = companyName,
                    quantity = qty,
                    avgPrice = price,
                    closePrice = prevClose,
                    sector = sector
                )
            )
        }
    }

    private suspend fun updateHoldingOnSell(symbol: String, qty: Int) {
        val existing = holdingDao.getHoldingBySymbol(symbol) ?: return
        val remaining = existing.quantity - qty
        if (remaining <= 0) {
            holdingDao.deleteHolding(symbol)
        } else {
            holdingDao.insertHolding(existing.copy(quantity = remaining))
        }
    }

    override suspend fun cancelOrder(orderId: String): Boolean {
        val order = orderDao.getOrderById(orderId) ?: return false
        if (order.status != OrderStatus.OPEN.name) return false

        // Release blocked margin if BUY order
        if (order.side == OrderSide.BUY.name) {
            val blocked = order.quantity * order.price
            val account = accountDao.getAccountStateSync()
            if (account != null) {
                val newAvailable = (account.availableMargin + blocked).round2()
                val newUsed = (account.usedMargin - blocked).coerceAtLeast(0.0).round2()
                accountDao.saveAccountState(account.copy(availableMargin = newAvailable, usedMargin = newUsed))
            }
        }

        orderDao.updateOrder(order.copy(status = OrderStatus.CANCELLED.name))
        return true
    }

    override suspend fun modifyOrder(orderId: String, newQty: Int, newPrice: Double): Boolean {
        val order = orderDao.getOrderById(orderId) ?: return false
        if (order.status != OrderStatus.OPEN.name) return false

        orderDao.updateOrder(order.copy(quantity = newQty, price = newPrice))
        return true
    }

    override suspend fun resetVirtualBalance(): Boolean {
        accountDao.saveAccountState(
            AccountStateEntity(
                id = 1,
                totalCapital = 1000000.0,
                availableMargin = 1000000.0,
                usedMargin = 0.0,
                realizedPnl = 0.0
            )
        )
        holdingDao.clearHoldings()
        transactionDao.clearTransactions()
        return true
    }

    private fun calculateEstimatedCharges(orderValue: Double, side: OrderSide, productType: ProductType): Double {
        val stt = if (productType == ProductType.DELIVERY) orderValue * 0.001 else 0.0
        val exchangeCharges = orderValue * 0.0000345
        val stampDuty = if (side == OrderSide.BUY) orderValue * 0.00015 else 0.0
        val gst = (exchangeCharges) * 0.18
        val total = stt + exchangeCharges + stampDuty + gst
        return total.round2()
    }

    private fun OrderEntity.toDomain() = OrderItem(
        id = id,
        symbol = symbol,
        companyName = companyName,
        side = OrderSide.valueOf(side),
        productType = ProductType.valueOf(productType),
        orderType = OrderType.valueOf(orderType),
        quantity = quantity,
        price = price,
        triggerPrice = triggerPrice,
        status = OrderStatus.valueOf(status),
        averagePrice = averagePrice,
        filledQuantity = filledQuantity,
        orderTimestamp = orderTimestamp,
        executedTimestamp = executedTimestamp,
        failureReason = failureReason
    )
}

fun Double.formatInr(): String {
    return String.format(java.util.Locale.US, "%,.2f", this)
}
