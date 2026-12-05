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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.Dictionary
import com.example.model.Exchange
import com.example.model.Instrument
import com.example.ui.components.StockRowItem

@Composable
fun SearchScreen(
    searchQuery: String,
    searchResults: List<Instrument>,
    strings: Dictionary,
    onQueryChange: (String) -> Unit,
    onSelectInstrument: (Instrument) -> Unit,
    onBack: () -> Unit
) {
    var selectedExchange by remember { mutableStateOf<Exchange?>(null) }

    val filteredList = remember(searchResults, selectedExchange) {
        if (selectedExchange == null) searchResults
        else searchResults.filter { it.exchange == selectedExchange }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("search_screen"),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onQueryChange,
                    placeholder = { Text(strings.searchPlaceholder, fontSize = 13.sp) },
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                        .testTag("input_search_query")
                )
            }
        }

        // Exchange Filter Chips (All, NSE, BSE)
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedExchange == null,
                        onClick = { selectedExchange = null },
                        label = { Text("All Exchanges", fontSize = 11.sp) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedExchange == Exchange.NSE,
                        onClick = { selectedExchange = Exchange.NSE },
                        label = { Text("NSE", fontSize = 11.sp) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedExchange == Exchange.BSE,
                        onClick = { selectedExchange = Exchange.BSE },
                        label = { Text("BSE", fontSize = 11.sp) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        items(filteredList) { stock ->
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                StockRowItem(
                    instrument = stock,
                    onClick = { onSelectInstrument(stock) },
                    onQuickBuy = { onSelectInstrument(stock) },
                    onQuickSell = { onSelectInstrument(stock) }
                )
            }
        }
    }
}
