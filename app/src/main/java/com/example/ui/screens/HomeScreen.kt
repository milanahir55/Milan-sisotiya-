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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.AppLanguage
import com.example.localization.Dictionary
import com.example.model.IndexItem
import com.example.model.Instrument
import com.example.model.MarketStatus
import com.example.ui.components.IndexCard
import com.example.ui.components.MarketStatusHeader
import com.example.ui.components.PaperTradingBanner
import com.example.ui.components.StockRowItem
import com.example.ui.theme.BearRed
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BullGreen

@Composable
fun HomeScreen(
    indices: List<IndexItem>,
    instruments: List<Instrument>,
    marketStatus: MarketStatus,
    strings: Dictionary,
    currentLanguage: AppLanguage,
    onSelectInstrument: (Instrument) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenNews: () -> Unit,
    onOpenIpo: () -> Unit,
    onSwitchLanguage: (AppLanguage) -> Unit,
    onResetVirtualFunds: () -> Unit
) {
    var selectedMoversTab by remember { mutableIntStateOf(0) }

    val topGainers = remember(instruments) {
        instruments.sortedByDescending { it.changePercent }.take(5)
    }
    val topLosers = remember(instruments) {
        instruments.sortedBy { it.changePercent }.take(5)
    }
    val mostActive = remember(instruments) {
        instruments.sortedByDescending { it.volume }.take(5)
    }
    val week52List = remember(instruments) {
        instruments.filter { (it.week52High - it.ltp) / it.week52High < 0.15 }.take(5)
    }

    val advancesCount = remember(instruments) { instruments.count { it.change >= 0 } }
    val declinesCount = remember(instruments) { instruments.count { it.change < 0 } }
    val totalCount = (advancesCount + declinesCount).coerceAtLeast(1)
    val advanceRatio = advancesCount.toFloat() / totalCount

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        // App Top Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Brand Logo & Title
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BrandPrimary,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "MS",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = strings.appName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Trading & Investing",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Quick Action Icons
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Language Switcher Chip
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clickable {
                                val next = when (currentLanguage) {
                                    AppLanguage.ENGLISH -> AppLanguage.GUJARATI
                                    AppLanguage.GUJARATI -> AppLanguage.HINDI
                                    AppLanguage.HINDI -> AppLanguage.ENGLISH
                                }
                                onSwitchLanguage(next)
                            }
                            .padding(end = 6.dp)
                            .testTag("btn_language_switch")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = "Language",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = currentLanguage.displayName,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("btn_home_search")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = onOpenAlerts,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("btn_home_alerts")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Alerts",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Paper Trading Banner
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                PaperTradingBanner(
                    title = strings.paperTradingTag,
                    subtitle = strings.paperTradingBanner,
                    onResetClick = onResetVirtualFunds
                )
            }
        }

        // Market Status Header (Open / Closed)
        item {
            MarketStatusHeader(
                isOpen = marketStatus.isOpen,
                sessionName = marketStatus.sessionName,
                nextEventTime = marketStatus.nextEventTime,
                feedStatus = if (marketStatus.isLiveFeed) strings.liveDataTag else strings.delayedDataTag
            )
        }

        // Indices Carousel: NIFTY 50, SENSEX, BANK NIFTY, NIFTY IT, NIFTY FIN SERVICE
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                items(indices) { index ->
                    IndexCard(
                        index = index,
                        onClick = {
                            // Can select or filter by index
                        }
                    )
                }
            }
        }

        // Market Breadth (Advances vs Declines)
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Market Breadth",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Advances $advancesCount | Declines $declinesCount",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(advanceRatio.coerceAtLeast(0.05f))
                                .fillMaxSize()
                                .background(BullGreen)
                        )
                        Box(
                            modifier = Modifier
                                .weight((1f - advanceRatio).coerceAtLeast(0.05f))
                                .fillMaxSize()
                                .background(BearRed)
                        )
                    }
                }
            }
        }

        // Quick Explore Shortcuts (IPOs & News)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenIpo() }
                        .testTag("btn_quick_ipo")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = BrandPrimary.copy(alpha = 0.15f),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Campaign,
                                    contentDescription = "IPO",
                                    tint = BrandPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(text = strings.ipoSection, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(text = "4 Ongoing & Next", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenNews() }
                        .testTag("btn_quick_news")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = BullGreen.copy(alpha = 0.15f),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Newspaper,
                                    contentDescription = "News",
                                    tint = BullGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(text = strings.marketNews, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(text = "Live Exchange Wire", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Market Movers Tabs: Top Gainers, Top Losers, Most Active, 52W High/Low
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            ) {
                TabRow(
                    selectedTabIndex = selectedMoversTab,
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    listOf(
                        strings.topGainers,
                        strings.topLosers,
                        strings.mostActive,
                        strings.week52HighLow
                    ).forEachIndexed { index, title ->
                        Tab(
                            selected = selectedMoversTab == index,
                            onClick = { selectedMoversTab = index },
                            text = {
                                Text(
                                    text = title,
                                    fontSize = 11.sp,
                                    fontWeight = if (selectedMoversTab == index) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        )
                    }
                }
            }
        }

        // Movers List items
        val currentList = when (selectedMoversTab) {
            0 -> topGainers
            1 -> topLosers
            2 -> mostActive
            else -> week52List
        }

        items(currentList) { stock ->
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                StockRowItem(
                    instrument = stock,
                    onClick = { onSelectInstrument(stock) },
                    onQuickBuy = { onSelectInstrument(stock) },
                    onQuickSell = { onSelectInstrument(stock) }
                )
            }
        }

        // Regulatory & Educational Disclaimer Footer
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = strings.paperTradingDisclaimer,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}
