package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AlertEntity
import com.example.data.local.AppDatabase
import com.example.data.local.WatchlistEntity
import com.example.engine.IBrokerGateway
import com.example.engine.OrderPlacementResult
import com.example.engine.PaperTradingEngine
import com.example.localization.AppLanguage
import com.example.localization.Dictionary
import com.example.localization.LocalizedStrings
import com.example.model.AlertCondition
import com.example.model.Candle
import com.example.model.HoldingItem
import com.example.model.IndexItem
import com.example.model.Instrument
import com.example.model.IpoItem
import com.example.model.MarketNews
import com.example.model.MarketStatus
import com.example.model.OrderItem
import com.example.model.OrderSide
import com.example.model.OrderType
import com.example.model.PositionItem
import com.example.model.PriceAlert
import com.example.model.ProductType
import com.example.model.TimeFrame
import com.example.model.VirtualAccount
import com.example.service.IMarketDataProvider
import com.example.service.IndianMarketDataProvider
import com.example.service.NewsAndIpoService
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class ScreenTab {
    HOME, MARKETS, ORDERS, PORTFOLIO, PROFILE, STOCK_DETAIL, SEARCH, ALERTS, NEWS, IPOS, ADMIN
}

data class UiNotification(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val message: String,
    val isSuccess: Boolean = true
)

class TradingViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    val marketDataProvider: IMarketDataProvider = IndianMarketDataProvider(viewModelScope)
    val brokerGateway: IBrokerGateway = PaperTradingEngine(database, marketDataProvider, viewModelScope)

    // Navigation & View State
    private val _currentTab = MutableStateFlow(ScreenTab.HOME)
    val currentTab: StateFlow<ScreenTab> = _currentTab.asStateFlow()

    private val _selectedInstrument = MutableStateFlow<Instrument?>(null)
    val selectedInstrument: StateFlow<Instrument?> = _selectedInstrument.asStateFlow()

    private val _selectedTimeFrame = MutableStateFlow(TimeFrame.D1)
    val selectedTimeFrame: StateFlow<TimeFrame> = _selectedTimeFrame.asStateFlow()

    // Language & Localization
    private val _currentLanguage = MutableStateFlow(AppLanguage.ENGLISH)
    val currentLanguage: StateFlow<AppLanguage> = _currentLanguage.asStateFlow()

    val strings: StateFlow<Dictionary> = _currentLanguage.map { LocalizedStrings.get(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, LocalizedStrings.get(AppLanguage.ENGLISH))

    // Theme Mode (True = Dark, False = Light)
    private val _isDarkTheme = MutableStateFlow(true)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    // Market & Trading Flows
    val instruments: StateFlow<List<Instrument>> = marketDataProvider.instrumentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val indices: StateFlow<List<IndexItem>> = marketDataProvider.indicesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val marketStatus: StateFlow<MarketStatus> = marketDataProvider.marketStatusFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            MarketStatus(true, "Regular Market", "Closes at 03:30 PM IST", true, "NSE Authorized Feed")
        )

    val orders: StateFlow<List<OrderItem>> = brokerGateway.ordersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val holdings: StateFlow<List<HoldingItem>> = brokerGateway.holdingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val positions: StateFlow<List<PositionItem>> = brokerGateway.positionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val virtualAccount: StateFlow<VirtualAccount> = brokerGateway.accountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VirtualAccount())

    // Watchlists
    val watchlists = database.watchlistDao().getAllWatchlists().map { list ->
        if (list.isEmpty()) {
            listOf(
                WatchlistEntity("w1", "My Stocks", "RELIANCE,TCS,HDFCBANK,INFY"),
                WatchlistEntity("w2", "NIFTY 50", "RELIANCE,TCS,HDFCBANK,INFY,TATAMOTORS,ICICIBANK,ITC,SBIN,BHARTIARTL"),
                WatchlistEntity("w3", "High Growth", "ZOMATO,TRENT,HAL")
            )
        } else {
            list
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeWatchlistId = MutableStateFlow("w1")
    val activeWatchlistId: StateFlow<String> = _activeWatchlistId.asStateFlow()

    // Alerts
    val alerts = database.alertDao().getAllAlerts().map { list ->
        list.map {
            PriceAlert(
                id = it.id,
                symbol = it.symbol,
                condition = AlertCondition.valueOf(it.condition),
                targetValue = it.targetValue,
                createdPrice = it.createdPrice,
                isTriggered = it.isTriggered,
                createdAt = it.createdAt,
                triggeredAt = it.triggeredAt
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // News & IPOs
    val news: StateFlow<List<MarketNews>> = NewsAndIpoService.newsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ipos: StateFlow<List<IpoItem>> = NewsAndIpoService.iposFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search Query
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<Instrument>> = combine(instruments, _searchQuery) { list, query ->
        if (query.isBlank()) {
            list
        } else {
            list.filter {
                it.symbol.contains(query, ignoreCase = true) ||
                        it.name.contains(query, ignoreCase = true) ||
                        it.sector.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Notifications & SnackBar Events
    private val _events = MutableSharedFlow<UiNotification>()
    val events: SharedFlow<UiNotification> = _events.asSharedFlow()

    init {
        // Pre-select default instrument for detail page
        viewModelScope.launch {
            instruments.collect { list ->
                if (_selectedInstrument.value == null && list.isNotEmpty()) {
                    _selectedInstrument.value = list.first()
                }
            }
        }

        // Initialize default watchlists if DB empty
        viewModelScope.launch {
            val current = database.watchlistDao().getAllWatchlists()
            // Watchlists are handled reactively in watchlists flow
        }
    }

    fun navigateTo(tab: ScreenTab) {
        _currentTab.value = tab
    }

    fun selectInstrument(instrument: Instrument) {
        _selectedInstrument.value = instrument
        _currentTab.value = ScreenTab.STOCK_DETAIL
    }

    fun setTimeFrame(timeFrame: TimeFrame) {
        _selectedTimeFrame.value = timeFrame
    }

    fun switchLanguage(language: AppLanguage) {
        _currentLanguage.value = language
    }

    fun toggleTheme() {
        _isDarkTheme.value = !_isDarkTheme.value
    }

    fun setActiveWatchlist(id: String) {
        _activeWatchlistId.value = id
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun getCandlesForSelected(): List<Candle> {
        val inst = _selectedInstrument.value ?: return emptyList()
        return marketDataProvider.getCandles(inst.symbol, _selectedTimeFrame.value)
    }

    fun placeOrder(
        side: OrderSide,
        productType: ProductType,
        orderType: OrderType,
        quantity: Int,
        limitPrice: Double,
        triggerPrice: Double
    ) {
        val inst = _selectedInstrument.value ?: return
        viewModelScope.launch {
            when (val result = brokerGateway.placeOrder(
                symbol = inst.symbol,
                companyName = inst.name,
                side = side,
                productType = productType,
                orderType = orderType,
                quantity = quantity,
                limitPrice = limitPrice,
                triggerPrice = triggerPrice
            )) {
                is OrderPlacementResult.Success -> {
                    _events.emit(UiNotification(title = "Order Submitted", message = result.message, isSuccess = true))
                }
                is OrderPlacementResult.Failure -> {
                    _events.emit(UiNotification(title = "Order Rejected", message = result.reason, isSuccess = false))
                }
            }
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            val ok = brokerGateway.cancelOrder(orderId)
            if (ok) {
                _events.emit(UiNotification(title = "Order Cancelled", message = "Order $orderId cancelled successfully", isSuccess = true))
            }
        }
    }

    fun modifyOrder(orderId: String, newQty: Int, newPrice: Double) {
        viewModelScope.launch {
            val ok = brokerGateway.modifyOrder(orderId, newQty, newPrice)
            if (ok) {
                _events.emit(UiNotification(title = "Order Modified", message = "Order $orderId updated to Qty $newQty @ ₹$newPrice", isSuccess = true))
            }
        }
    }

    fun createAlert(symbol: String, condition: AlertCondition, targetValue: Double) {
        viewModelScope.launch {
            val inst = marketDataProvider.getInstrument(symbol)
            val currentLtp = inst?.ltp ?: targetValue
            val alertId = UUID.randomUUID().toString()
            database.alertDao().insertAlert(
                AlertEntity(
                    id = alertId,
                    symbol = symbol,
                    condition = condition.name,
                    targetValue = targetValue,
                    createdPrice = currentLtp,
                    isTriggered = false,
                    createdAt = System.currentTimeMillis(),
                    triggeredAt = null
                )
            )
            _events.emit(UiNotification(title = "Price Alert Set", message = "Alert created for $symbol when ${condition.title} ₹$targetValue", isSuccess = true))
        }
    }

    fun deleteAlert(id: String) {
        viewModelScope.launch {
            database.alertDao().deleteAlert(id)
            _events.emit(UiNotification(title = "Alert Removed", message = "Price alert removed", isSuccess = true))
        }
    }

    fun resetVirtualFunds() {
        viewModelScope.launch {
            brokerGateway.resetVirtualBalance()
            _events.emit(UiNotification(title = "Funds Reset", message = "Virtual capital restored to ₹10,00,000", isSuccess = true))
        }
    }
}
