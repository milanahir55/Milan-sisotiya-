package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.formatInr
import com.example.model.Instrument
import com.example.model.OrderSide
import com.example.model.OrderType
import com.example.model.ProductType
import com.example.service.round2
import com.example.ui.theme.BearRed
import com.example.ui.theme.BearRedBg
import com.example.ui.theme.BullGreen
import com.example.ui.theme.BullGreenBg

@Composable
fun BuySellSheet(
    instrument: Instrument,
    initialSide: OrderSide = OrderSide.BUY,
    availableBalance: Double,
    onDismiss: () -> Unit,
    onSubmitOrder: (side: OrderSide, product: ProductType, type: OrderType, qty: Int, limitPrice: Double, triggerPrice: Double) -> Unit
) {
    var side by remember { mutableStateOf(initialSide) }
    var productType by remember { mutableStateOf(ProductType.DELIVERY) }
    var orderType by remember { mutableStateOf(OrderType.MARKET) }
    var quantityText by remember { mutableStateOf("1") }
    var limitPriceText by remember { mutableStateOf(instrument.ltp.toString()) }
    var triggerPriceText by remember { mutableStateOf((instrument.ltp * 0.98).round2().toString()) }

    val isBuy = side == OrderSide.BUY
    val primaryColor = if (isBuy) BullGreen else BearRed

    val qty = quantityText.toIntOrNull() ?: 0
    val targetPrice = when (orderType) {
        OrderType.MARKET, OrderType.SL_MARKET -> instrument.ltp
        OrderType.LIMIT, OrderType.STOP_LOSS -> limitPriceText.toDoubleOrNull() ?: instrument.ltp
    }

    val orderValue = (qty * targetPrice).round2()
    val estCharges = ((orderValue * 0.001) + 2.5).round2()
    val requiredMargin = (orderValue + estCharges).round2()

    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("buy_sell_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = instrument.symbol,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = instrument.exchange.name,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = "₹${instrument.ltp.formatInr()}  (${if (instrument.change >= 0) "+" else ""}${instrument.changePercent}%)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (instrument.change >= 0) BullGreen else BearRed
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Buy / Sell Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                    .padding(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isBuy) BullGreen else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { side = OrderSide.BUY }
                        .testTag("tab_buy")
                ) {
                    Text(
                        text = "BUY",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isBuy) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(vertical = 8.dp)
                            .align(Alignment.CenterVertically),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (!isBuy) BearRed else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { side = OrderSide.SELL }
                        .testTag("tab_sell")
                ) {
                    Text(
                        text = "SELL",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (!isBuy) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(vertical = 8.dp)
                            .align(Alignment.CenterVertically),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Product: Delivery vs Intraday
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(ProductType.DELIVERY, ProductType.INTRADAY).forEach { prod ->
                    val isSelected = productType == prod
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) primaryColor.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, primaryColor) else null,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { productType = prod }
                    ) {
                        Text(
                            text = prod.title,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(vertical = 8.dp)
                                .fillMaxWidth(),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Order Type: Market, Limit, SL, SL-M
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(OrderType.MARKET, OrderType.LIMIT, OrderType.STOP_LOSS, OrderType.SL_MARKET).forEach { oType ->
                    val isSelected = orderType == oType
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSelected) primaryColor else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { orderType = oType }
                    ) {
                        Text(
                            text = when (oType) {
                                OrderType.MARKET -> "Market"
                                OrderType.LIMIT -> "Limit"
                                OrderType.STOP_LOSS -> "SL"
                                OrderType.SL_MARKET -> "SL-M"
                            },
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(vertical = 6.dp)
                                .fillMaxWidth(),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quantity Input with quick buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Quantity", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 10, 50, 100).forEach { inc ->
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable {
                                val current = quantityText.toIntOrNull() ?: 0
                                quantityText = (current + inc).toString()
                            }
                        ) {
                            Text(
                                text = "+$inc",
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = quantityText,
                onValueChange = { if (it.all { ch -> ch.isDigit() }) quantityText = it },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_quantity"),
                singleLine = true
            )

            // Limit Price (if Limit or SL)
            if (orderType == OrderType.LIMIT || orderType == OrderType.STOP_LOSS) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = "Limit Price (₹)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = limitPriceText,
                    onValueChange = { limitPriceText = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            // Trigger Price (if SL or SL-M)
            if (orderType == OrderType.STOP_LOSS || orderType == OrderType.SL_MARKET) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = "Trigger Price (₹)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = triggerPriceText,
                    onValueChange = { triggerPriceText = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Margin & Charges Breakdown
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Order Value:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = "₹${orderValue.formatInr()}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Est. Charges & Taxes:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = "₹${estCharges.formatInr()}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Required Margin:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "₹${requiredMargin.formatInr()}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Available Virtual Funds:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = "₹${availableBalance.formatInr()}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Submit Button
            val isEnabled = qty > 0 && (!isBuy || availableBalance >= requiredMargin)
            Button(
                onClick = {
                    val lPrice = limitPriceText.toDoubleOrNull() ?: instrument.ltp
                    val tPrice = triggerPriceText.toDoubleOrNull() ?: (instrument.ltp * 0.98)
                    onSubmitOrder(side, productType, orderType, qty, lPrice, tPrice)
                },
                enabled = isEnabled,
                colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("btn_submit_order")
            ) {
                Text(
                    text = "${if (isBuy) "BUY" else "SELL"} ${instrument.symbol} ($qty)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}
