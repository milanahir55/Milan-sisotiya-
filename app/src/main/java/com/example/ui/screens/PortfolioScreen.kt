package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.formatInr
import com.example.localization.Dictionary
import com.example.model.HoldingItem
import com.example.model.Instrument
import com.example.model.PositionItem
import com.example.model.VirtualAccount
import com.example.service.round2
import com.example.ui.components.HoldingCardItem
import com.example.ui.components.PaperTradingBanner
import com.example.ui.theme.BearRed
import com.example.ui.theme.BullGreen

@Composable
fun PortfolioScreen(
    holdings: List<HoldingItem>,
    positions: List<PositionItem>,
    virtualAccount: VirtualAccount,
    instruments: List<Instrument>,
    strings: Dictionary,
    onSelectInstrument: (Instrument) -> Unit,
    onResetVirtualFunds: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    val totalInvested = remember(holdings) {
        holdings.sumOf { it.investedValue }.round2()
    }
    val currentHoldingsValue = remember(holdings) {
        holdings.sumOf { it.currentValue }.round2()
    }
    val overallPnl = (currentHoldingsValue - totalInvested).round2()
    val overallPnlPct = if (totalInvested > 0) ((overallPnl / totalInvested) * 100).round2() else 0.0
    val totalDayPnl = remember(holdings) {
        holdings.sumOf { it.dayPnl }.round2()
    }

    val totalNetWorth = (virtualAccount.availableMargin + currentHoldingsValue).round2()
    val isOverallPos = overallPnl >= 0
    val isDayPos = totalDayPnl >= 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("portfolio_screen"),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = strings.portfolio,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(10.dp))
                PaperTradingBanner(
                    title = strings.paperTradingTag,
                    subtitle = "Holdings and margins tracked with zero real-capital risk",
                    onResetClick = onResetVirtualFunds
                )
            }
        }

        // Net Worth & Portfolio Summary Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Total Portfolio Value",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "₹${totalNetWorth.formatInr()}",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Available Margin",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "₹${virtualAccount.availableMargin.formatInr()}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    androidx.compose.material3.HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                        thickness = 0.5.dp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // 4-cell Metrics Grid
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Invested", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(text = "₹${totalInvested.formatInr()}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Current Value", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(text = "₹${currentHoldingsValue.formatInr()}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Day's P&L", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${if (isDayPos) "+" else ""}₹${totalDayPnl.formatInr()}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDayPos) BullGreen else BearRed
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Overall P&L", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${if (isOverallPos) "+" else ""}₹${overallPnl.formatInr()} (${if (isOverallPos) "+" else ""}$overallPnlPct%)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isOverallPos) BullGreen else BearRed
                            )
                        }
                    }
                }
            }
        }

        // Tabs: Holdings vs Positions
        item {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                listOf(
                    "${strings.holdings} (${holdings.size})",
                    "${strings.positions} (${positions.size})"
                ).forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }
        }

        if (selectedTab == 0) {
            // Holdings Tab
            if (holdings.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = "No holdings in portfolio yet", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Buy stocks via Delivery (CNC) mode to add to your long-term portfolio.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(holdings) { holding ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                        HoldingCardItem(
                            holding = holding,
                            onClick = {
                                val inst = instruments.find { it.symbol.equals(holding.symbol, ignoreCase = true) }
                                if (inst != null) onSelectInstrument(inst)
                            }
                        )
                    }
                }
            }
        } else {
            // Positions Tab
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = "No active intraday positions", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Intraday (MIS) trades will appear here during the active trading session.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
