package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MarketDepth
import com.example.ui.theme.BearRed
import com.example.ui.theme.BearRedBg
import com.example.ui.theme.BullGreen
import com.example.ui.theme.BullGreenBg

@Composable
fun MarketDepthView(
    depth: MarketDepth,
    modifier: Modifier = Modifier
) {
    val maxQty = maxOf(
        depth.bids.maxOfOrNull { it.quantity } ?: 1,
        depth.asks.maxOfOrNull { it.quantity } ?: 1
    ).toFloat()

    val totalQty = (depth.totalBuyQuantity + depth.totalSellQuantity).coerceAtLeast(1L).toFloat()
    val buyRatio = (depth.totalBuyQuantity / totalQty).coerceIn(0.05f, 0.95f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Market Depth (Level 2)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Best 5 Bids & Asks",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Table Header
        Row(modifier = Modifier.fillMaxWidth()) {
            // Bid side (left)
            Row(modifier = Modifier.weight(1f)) {
                Text(text = "Orders", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.7f))
                Text(text = "Qty", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(text = "Bid", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = BullGreen, modifier = Modifier.weight(1.2f))
            }
            // Ask side (right)
            Row(modifier = Modifier.weight(1f)) {
                Text(text = "Ask", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = BearRed, modifier = Modifier.weight(1.2f))
                Text(text = "Qty", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(text = "Orders", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.7f))
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // 5 Rows of depth
        val rowCount = maxOf(depth.bids.size, depth.asks.size).coerceAtMost(5)
        for (i in 0 until rowCount) {
            val bid = depth.bids.getOrNull(i)
            val ask = depth.asks.getOrNull(i)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Bid Box with background depth proportion
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (bid != null) {
                        val fraction = (bid.quantity / maxQty).coerceIn(0.05f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .align(Alignment.CenterEnd)
                                .background(BullGreenBg)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "${bid.orders}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.7f))
                            Text(text = "${bid.quantity}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                            Text(text = "₹${bid.price}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = BullGreen, modifier = Modifier.weight(1.2f), fontFamily = FontFamily.Monospace)
                        }
                    }
                }

                // Ask Box with background depth proportion
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (ask != null) {
                        val fraction = (ask.quantity / maxQty).coerceIn(0.05f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .align(Alignment.CenterStart)
                                .background(BearRedBg)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "₹${ask.price}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = BearRed, modifier = Modifier.weight(1.2f), fontFamily = FontFamily.Monospace)
                            Text(text = "${ask.quantity}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                            Text(text = "${ask.orders}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.7f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Total buy vs total sell ratio bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Total Buy: %,d".format(depth.totalBuyQuantity),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = BullGreen
            )
            Text(
                text = "Total Sell: %,d".format(depth.totalSellQuantity),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = BearRed
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(Color.Transparent, RoundedCornerShape(3.dp))
        ) {
            Box(
                modifier = Modifier
                    .weight(buyRatio)
                    .fillMaxHeight()
                    .background(BullGreen, RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp))
            )
            Box(
                modifier = Modifier
                    .weight(1f - buyRatio)
                    .fillMaxHeight()
                    .background(BearRed, RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
            )
        }
    }
}
