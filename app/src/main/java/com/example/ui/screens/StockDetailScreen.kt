package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.formatInr
import com.example.localization.Dictionary
import com.example.model.Candle
import com.example.model.Instrument
import com.example.model.OrderSide
import com.example.model.OrderType
import com.example.model.ProductType
import com.example.model.TimeFrame
import com.example.ui.components.AdvancedStockChart
import com.example.ui.components.MarketDepthView
import com.example.ui.theme.BearRed
import com.example.ui.theme.BearRedBg
import com.example.ui.theme.BullGreen
import com.example.ui.theme.BullGreenBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockDetailScreen(
    instrument: Instrument,
    candles: List<Candle>,
    selectedTimeFrame: TimeFrame,
    availableBalance: Double,
    strings: Dictionary,
    onTimeFrameSelected: (TimeFrame) -> Unit,
    onBack: () -> Unit,
    onPlaceOrder: (side: OrderSide, product: ProductType, type: OrderType, qty: Int, limitPrice: Double, triggerPrice: Double) -> Unit,
    onOpenAlertModal: () -> Unit
) {
    var showBuySellSheet by remember { mutableStateOf(false) }
    var activeOrderSide by remember { mutableStateOf(OrderSide.BUY) }
    var isFullscreenChart by remember { mutableStateOf(false) }
    var isWatchlisted by remember { mutableStateOf(false) }

    val isPositive = instrument.change >= 0

    Scaffold(
        bottomBar = {
            if (!isFullscreenChart) {
                // Fixed Bottom Action Bar with Buy & Sell buttons
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                activeOrderSide = OrderSide.BUY
                                showBuySellSheet = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BullGreen),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("btn_stock_detail_buy")
                        ) {
                            Text(
                                text = strings.buy.uppercase(),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Button(
                            onClick = {
                                activeOrderSide = OrderSide.SELL
                                showBuySellSheet = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BearRed),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("btn_stock_detail_sell")
                        ) {
                            Text(
                                text = strings.sell.uppercase(),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("stock_detail_screen"),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            // Header Top Bar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = instrument.symbol,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = instrument.exchange.name,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = instrument.name,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row {
                        IconButton(onClick = onOpenAlertModal) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Set Alert",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { isWatchlisted = !isWatchlisted }) {
                            Icon(
                                imageVector = if (isWatchlisted) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Watchlist",
                                tint = if (isWatchlisted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Price Banner
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "₹${instrument.ltp.formatInr()}",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${if (isPositive) "+" else ""}₹${instrument.change.formatInr()}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isPositive) BullGreen else BearRed
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (isPositive) BullGreenBg else BearRedBg
                            ) {
                                Text(
                                    text = "${if (isPositive) "+" else ""}${instrument.changePercent}%",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPositive) BullGreen else BearRed,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = strings.liveDataTag,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Interactive Candlestick Chart
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    AdvancedStockChart(
                        candles = candles,
                        selectedTimeFrame = selectedTimeFrame,
                        onTimeFrameSelected = onTimeFrameSelected,
                        isFullscreen = isFullscreenChart,
                        onToggleFullscreen = { isFullscreenChart = !isFullscreenChart }
                    )
                }
            }

            // Key Statistics Grid (Open, High, Low, Prev Close, Volume, 52W H/L, Market Cap)
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Market Statistics",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        // Grid Row 1
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatBox("Open", "₹${instrument.open.formatInr()}", Modifier.weight(1f))
                            StatBox("High", "₹${instrument.high.formatInr()}", Modifier.weight(1f))
                            StatBox("Low", "₹${instrument.low.formatInr()}", Modifier.weight(1f))
                            StatBox("Prev. Close", "₹${instrument.prevClose.formatInr()}", Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        // Grid Row 2
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatBox("Volume", "%,d".format(instrument.volume), Modifier.weight(1f))
                            StatBox("52W High", "₹${instrument.week52High.formatInr()}", Modifier.weight(1f))
                            StatBox("52W Low", "₹${instrument.week52Low.formatInr()}", Modifier.weight(1f))
                            StatBox("Market Cap", instrument.marketCap, Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        // Circuits
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatBox("Upper Circuit", "₹${instrument.upperCircuit.formatInr()}", Modifier.weight(1f), BullGreen)
                            StatBox("Lower Circuit", "₹${instrument.lowerCircuit.formatInr()}", Modifier.weight(1f), BearRed)
                            StatBox("Sector", instrument.sector, Modifier.weight(2f))
                        }
                    }
                }
            }

            // Market Depth (Level 2 - 5 Bids & Asks)
            item {
                instrument.depth?.let { depth ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        MarketDepthView(depth = depth)
                    }
                }
            }

            // Company Profile & Corporate Actions
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "About ${instrument.name}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = instrument.about,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (instrument.corporateActions.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Recent Corporate Actions",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            instrument.corporateActions.forEach { ca ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = ca.title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        Text(text = ca.description, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(text = ca.date, fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Buy/Sell Bottom Sheet
    if (showBuySellSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBuySellSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            BuySellSheet(
                instrument = instrument,
                initialSide = activeOrderSide,
                availableBalance = availableBalance,
                onDismiss = { showBuySellSheet = false },
                onSubmitOrder = { side, prod, type, qty, limit, trigger ->
                    showBuySellSheet = false
                    onPlaceOrder(side, prod, type, qty, limit, trigger)
                }
            )
        }
    }
}

@Composable
private fun StatBox(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Color.Unspecified
) {
    Column(modifier = modifier) {
        Text(text = title, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (valueColor != Color.Unspecified) valueColor else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}
