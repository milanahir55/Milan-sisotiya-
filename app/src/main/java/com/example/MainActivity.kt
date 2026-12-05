package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NewsAndIpoScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PortfolioScreen
import com.example.ui.screens.ProfileAndAdminScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.StockDetailScreen
import com.example.ui.screens.WatchlistScreen
import com.example.ui.theme.MSTradingTheme
import com.example.viewmodel.ScreenTab
import com.example.viewmodel.TradingViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: TradingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val isDarkTheme by viewModel.isDarkTheme.collectAsState()

            MSTradingTheme(darkTheme = isDarkTheme) {
                MainApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MainApp(viewModel: TradingViewModel) {
    val currentTab by viewModel.currentTab.collectAsState()
    val strings by viewModel.strings.collectAsState()
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()

    val indices by viewModel.indices.collectAsState()
    val instruments by viewModel.instruments.collectAsState()
    val marketStatus by viewModel.marketStatus.collectAsState()
    val orders by viewModel.orders.collectAsState()
    val holdings by viewModel.holdings.collectAsState()
    val positions by viewModel.positions.collectAsState()
    val virtualAccount by viewModel.virtualAccount.collectAsState()
    val watchlists by viewModel.watchlists.collectAsState()
    val activeWatchlistId by viewModel.activeWatchlistId.collectAsState()
    val alerts by viewModel.alerts.collectAsState()
    val news by viewModel.news.collectAsState()
    val ipos by viewModel.ipos.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val selectedInstrument by viewModel.selectedInstrument.collectAsState()
    val selectedTimeFrame by viewModel.selectedTimeFrame.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { notification ->
            snackbarHostState.showSnackbar(
                message = "${notification.title}: ${notification.message}"
            )
        }
    }

    // Intercept hardware back button for sub-screens
    BackHandler(
        enabled = currentTab != ScreenTab.HOME &&
                currentTab != ScreenTab.MARKETS &&
                currentTab != ScreenTab.ORDERS &&
                currentTab != ScreenTab.PORTFOLIO &&
                currentTab != ScreenTab.PROFILE
    ) {
        viewModel.navigateTo(ScreenTab.HOME)
    }

    val isTopLevelScreen = currentTab in listOf(
        ScreenTab.HOME,
        ScreenTab.MARKETS,
        ScreenTab.ORDERS,
        ScreenTab.PORTFOLIO,
        ScreenTab.PROFILE
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (isTopLevelScreen) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.testTag("bottom_nav_bar")
                ) {
                    NavigationBarItem(
                        icon = { Icon(imageVector = Icons.Default.Home, contentDescription = strings.home) },
                        label = { Text(strings.home, fontSize = 10.sp, fontWeight = FontWeight.Medium) },
                        selected = currentTab == ScreenTab.HOME,
                        onClick = { viewModel.navigateTo(ScreenTab.HOME) },
                        modifier = Modifier.testTag("nav_home")
                    )
                    NavigationBarItem(
                        icon = { Icon(imageVector = Icons.Default.FormatListBulleted, contentDescription = strings.watchlist) },
                        label = { Text(strings.watchlist, fontSize = 10.sp, fontWeight = FontWeight.Medium) },
                        selected = currentTab == ScreenTab.MARKETS,
                        onClick = { viewModel.navigateTo(ScreenTab.MARKETS) },
                        modifier = Modifier.testTag("nav_markets")
                    )
                    NavigationBarItem(
                        icon = { Icon(imageVector = Icons.Default.ReceiptLong, contentDescription = strings.orders) },
                        label = { Text(strings.orders, fontSize = 10.sp, fontWeight = FontWeight.Medium) },
                        selected = currentTab == ScreenTab.ORDERS,
                        onClick = { viewModel.navigateTo(ScreenTab.ORDERS) },
                        modifier = Modifier.testTag("nav_orders")
                    )
                    NavigationBarItem(
                        icon = { Icon(imageVector = Icons.Default.AccountBalanceWallet, contentDescription = strings.portfolio) },
                        label = { Text(strings.portfolio, fontSize = 10.sp, fontWeight = FontWeight.Medium) },
                        selected = currentTab == ScreenTab.PORTFOLIO,
                        onClick = { viewModel.navigateTo(ScreenTab.PORTFOLIO) },
                        modifier = Modifier.testTag("nav_portfolio")
                    )
                    NavigationBarItem(
                        icon = { Icon(imageVector = Icons.Default.Person, contentDescription = strings.profile) },
                        label = { Text(strings.profile, fontSize = 10.sp, fontWeight = FontWeight.Medium) },
                        selected = currentTab == ScreenTab.PROFILE,
                        onClick = { viewModel.navigateTo(ScreenTab.PROFILE) },
                        modifier = Modifier.testTag("nav_profile")
                    )
                }
            }
        }
    ) { innerPadding ->
        Crossfade(
            targetState = currentTab,
            label = "ScreenTransition",
            modifier = Modifier.padding(innerPadding)
        ) { targetTab ->
            when (targetTab) {
                ScreenTab.HOME -> {
                    HomeScreen(
                        indices = indices,
                        instruments = instruments,
                        marketStatus = marketStatus,
                        strings = strings,
                        currentLanguage = currentLanguage,
                        onSelectInstrument = { viewModel.selectInstrument(it) },
                        onOpenSearch = { viewModel.navigateTo(ScreenTab.SEARCH) },
                        onOpenAlerts = { viewModel.navigateTo(ScreenTab.ALERTS) },
                        onOpenNews = { viewModel.navigateTo(ScreenTab.NEWS) },
                        onOpenIpo = { viewModel.navigateTo(ScreenTab.IPOS) },
                        onSwitchLanguage = { viewModel.switchLanguage(it) },
                        onResetVirtualFunds = { viewModel.resetVirtualFunds() }
                    )
                }
                ScreenTab.MARKETS -> {
                    WatchlistScreen(
                        watchlists = watchlists,
                        activeWatchlistId = activeWatchlistId,
                        instruments = instruments,
                        strings = strings,
                        onSelectWatchlist = { viewModel.setActiveWatchlist(it) },
                        onSelectInstrument = { viewModel.selectInstrument(it) },
                        onOpenSearch = { viewModel.navigateTo(ScreenTab.SEARCH) }
                    )
                }
                ScreenTab.ORDERS -> {
                    OrdersScreen(
                        orders = orders,
                        strings = strings,
                        onCancelOrder = { viewModel.cancelOrder(it) },
                        onModifyOrder = { id, q, p -> viewModel.modifyOrder(id, q, p) },
                        onResetVirtualFunds = { viewModel.resetVirtualFunds() }
                    )
                }
                ScreenTab.PORTFOLIO -> {
                    PortfolioScreen(
                        holdings = holdings,
                        positions = positions,
                        virtualAccount = virtualAccount,
                        instruments = instruments,
                        strings = strings,
                        onSelectInstrument = { viewModel.selectInstrument(it) },
                        onResetVirtualFunds = { viewModel.resetVirtualFunds() }
                    )
                }
                ScreenTab.PROFILE, ScreenTab.ADMIN -> {
                    ProfileAndAdminScreen(
                        virtualAccount = virtualAccount,
                        strings = strings,
                        currentLanguage = currentLanguage,
                        isDarkTheme = isDarkTheme,
                        onSwitchLanguage = { viewModel.switchLanguage(it) },
                        onToggleTheme = { viewModel.toggleTheme() },
                        onResetVirtualFunds = { viewModel.resetVirtualFunds() }
                    )
                }
                ScreenTab.STOCK_DETAIL -> {
                    selectedInstrument?.let { stock ->
                        StockDetailScreen(
                            instrument = stock,
                            candles = viewModel.getCandlesForSelected(),
                            selectedTimeFrame = selectedTimeFrame,
                            availableBalance = virtualAccount.availableMargin,
                            strings = strings,
                            onTimeFrameSelected = { viewModel.setTimeFrame(it) },
                            onBack = { viewModel.navigateTo(ScreenTab.HOME) },
                            onPlaceOrder = { side, prod, type, qty, limit, trigger ->
                                viewModel.placeOrder(side, prod, type, qty, limit, trigger)
                            },
                            onOpenAlertModal = { viewModel.navigateTo(ScreenTab.ALERTS) }
                        )
                    }
                }
                ScreenTab.SEARCH -> {
                    SearchScreen(
                        searchQuery = searchQuery,
                        searchResults = searchResults,
                        strings = strings,
                        onQueryChange = { viewModel.setSearchQuery(it) },
                        onSelectInstrument = { viewModel.selectInstrument(it) },
                        onBack = { viewModel.navigateTo(ScreenTab.HOME) }
                    )
                }
                ScreenTab.ALERTS -> {
                    AlertsScreen(
                        alerts = alerts,
                        instruments = instruments,
                        strings = strings,
                        onBack = { viewModel.navigateTo(ScreenTab.HOME) },
                        onCreateAlert = { sym, cond, target -> viewModel.createAlert(sym, cond, target) },
                        onDeleteAlert = { viewModel.deleteAlert(it) }
                    )
                }
                ScreenTab.NEWS -> {
                    NewsAndIpoScreen(
                        news = news,
                        ipos = ipos,
                        strings = strings,
                        initialTab = 0,
                        onBack = { viewModel.navigateTo(ScreenTab.HOME) }
                    )
                }
                ScreenTab.IPOS -> {
                    NewsAndIpoScreen(
                        news = news,
                        ipos = ipos,
                        strings = strings,
                        initialTab = 1,
                        onBack = { viewModel.navigateTo(ScreenTab.HOME) }
                    )
                }
            }
        }
    }
}
