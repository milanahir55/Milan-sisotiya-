package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.Dictionary
import com.example.model.OrderItem
import com.example.model.OrderStatus
import com.example.ui.components.OrderCardItem
import com.example.ui.components.PaperTradingBanner

@Composable
fun OrdersScreen(
    orders: List<OrderItem>,
    strings: Dictionary,
    onCancelOrder: (String) -> Unit,
    onModifyOrder: (String, Int, Double) -> Unit,
    onResetVirtualFunds: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var orderToModify by remember { mutableStateOf<OrderItem?>(null) }
    var newQtyText by remember { mutableStateOf("") }
    var newPriceText by remember { mutableStateOf("") }

    val filteredOrders = remember(orders, selectedTab) {
        when (selectedTab) {
            0 -> orders // All
            1 -> orders.filter { it.status == OrderStatus.OPEN }
            2 -> orders.filter { it.status == OrderStatus.COMPLETED }
            3 -> orders.filter { it.status == OrderStatus.CANCELLED || it.status == OrderStatus.REJECTED }
            else -> orders
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("orders_screen"),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = strings.orders,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(10.dp))
                PaperTradingBanner(
                    title = strings.paperTradingTag,
                    subtitle = "All orders are safely executed in virtual simulation mode",
                    onResetClick = onResetVirtualFunds
                )
            }
        }

        // Tabs: All, Open, Executed, Cancelled
        item {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                listOf(
                    "All (${orders.size})",
                    "Open (${orders.count { it.status == OrderStatus.OPEN }})",
                    "Executed (${orders.count { it.status == OrderStatus.COMPLETED }})",
                    "Cancelled"
                ).forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (filteredOrders.isEmpty()) {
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
                        Text(
                            text = "No orders found",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Explore the market and place a buy or sell order to get started.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredOrders) { order ->
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) {
                    OrderCardItem(
                        order = order,
                        onCancel = { onCancelOrder(order.id) },
                        onModify = {
                            orderToModify = order
                            newQtyText = order.quantity.toString()
                            newPriceText = order.price.toString()
                        }
                    )
                }
            }
        }
    }

    // Order Modify Dialog
    if (orderToModify != null) {
        AlertDialog(
            onDismissRequest = { orderToModify = null },
            title = { Text("Modify Order: ${orderToModify!!.symbol}") },
            text = {
                Column {
                    Text("Modify quantity and limit price for this open order.")
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newQtyText,
                        onValueChange = { newQtyText = it },
                        label = { Text("New Quantity") },
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newPriceText,
                        onValueChange = { newPriceText = it },
                        label = { Text("New Price (₹)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val q = newQtyText.toIntOrNull() ?: orderToModify!!.quantity
                        val p = newPriceText.toDoubleOrNull() ?: orderToModify!!.price
                        onModifyOrder(orderToModify!!.id, q, p)
                        orderToModify = null
                    }
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { orderToModify = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
