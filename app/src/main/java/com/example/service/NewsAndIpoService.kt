package com.example.service

import com.example.model.IpoItem
import com.example.model.IpoStatus
import com.example.model.MarketNews
import com.example.model.NewsSentiment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object NewsAndIpoService {

    private val _news = MutableStateFlow<List<MarketNews>>(
        listOf(
            MarketNews(
                id = "n1",
                title = "RBI Monetary Policy: Repo Rate held steady at 6.5%, Growth projection strong",
                summary = "Governor emphasizes resilient domestic macroeconomic fundamentals while watching food inflation trends closely.",
                source = "MS Trading Research / Financial Express",
                category = "Economy",
                timeAgo = "18m ago",
                sentiment = NewsSentiment.BULLISH
            ),
            MarketNews(
                id = "n2",
                title = "Reliance Jio reports 14% YoY net profit surge driven by 5G monetization",
                summary = "ARPU expands to ₹195 with fiber additions accelerating across tier-2 cities and towns.",
                source = "NSE Corporate Feed",
                category = "Corporate",
                timeAgo = "42m ago",
                sentiment = NewsSentiment.BULLISH
            ),
            MarketNews(
                id = "n3",
                title = "Nifty 50 approaches milestone as FIIs turn net buyers in cash segment",
                summary = "Foreign institutional investors pumped ₹2,450 Cr into Indian equities over the last three sessions.",
                source = "Market Ticker Desk",
                category = "Market",
                timeAgo = "1h ago",
                sentiment = NewsSentiment.BULLISH
            ),
            MarketNews(
                id = "n4",
                title = "TCS secures multi-year digital transformation deal with European logistics giant",
                summary = "Deal estimated at $450 Million over 5 years integrating AI and autonomous cloud operations.",
                source = "Exchange Disclosure",
                category = "Stocks",
                timeAgo = "2h ago",
                sentiment = NewsSentiment.BULLISH
            ),
            MarketNews(
                id = "n5",
                title = "Crude Oil prices soften below $76/bbl as OPEC+ maintains supply discipline",
                summary = "Softer oil import bill offers breathing room to Indian oil marketing companies and paints sector.",
                source = "Global Market Desk",
                category = "Global Market",
                timeAgo = "3h ago",
                sentiment = NewsSentiment.NEUTRAL
            ),
            MarketNews(
                id = "n6",
                title = "Auto Sector Preview: Tata Motors and Maruti post double-digit festive dispatches",
                summary = "SUV segment continues to command over 52% of total passenger vehicle sales volume.",
                source = "Auto Research Desk",
                category = "Stocks",
                timeAgo = "4h ago",
                sentiment = NewsSentiment.BULLISH
            )
        )
    )
    val newsFlow: Flow<List<MarketNews>> = _news.asStateFlow()

    private val _ipos = MutableStateFlow<List<IpoItem>>(
        listOf(
            IpoItem(
                id = "ipo-1",
                companyName = "Swiggy Limited",
                symbol = "SWIGGY",
                priceBand = "₹371 - ₹390",
                lotSize = 38,
                issueSize = "₹11,327 Cr",
                openDate = "06 Nov 2026",
                closeDate = "08 Nov 2026",
                listingDate = "13 Nov 2026",
                status = IpoStatus.OPEN,
                subscriptionTimes = 3.59
            ),
            IpoItem(
                id = "ipo-2",
                companyName = "NTPC Green Energy Ltd.",
                symbol = "NTPCGREEN",
                priceBand = "₹102 - ₹108",
                lotSize = 138,
                issueSize = "₹10,000 Cr",
                openDate = "19 Nov 2026",
                closeDate = "22 Nov 2026",
                listingDate = "27 Nov 2026",
                status = IpoStatus.UPCOMING,
                subscriptionTimes = 0.0
            ),
            IpoItem(
                id = "ipo-3",
                companyName = "Hyundai Motor India Ltd.",
                symbol = "HYUNDAI",
                priceBand = "₹1,865 - ₹1,960",
                lotSize = 7,
                issueSize = "₹27,870 Cr",
                openDate = "15 Oct 2026",
                closeDate = "17 Oct 2026",
                listingDate = "22 Oct 2026",
                status = IpoStatus.LISTED,
                subscriptionTimes = 2.37
            ),
            IpoItem(
                id = "ipo-4",
                companyName = "Waaree Energies Ltd.",
                symbol = "WAAREE",
                priceBand = "₹1,427 - ₹1,503",
                lotSize = 9,
                issueSize = "₹4,321 Cr",
                openDate = "21 Oct 2026",
                closeDate = "23 Oct 2026",
                listingDate = "28 Oct 2026",
                status = IpoStatus.LISTED,
                subscriptionTimes = 76.34
            )
        )
    )
    val iposFlow: Flow<List<IpoItem>> = _ipos.asStateFlow()
}
