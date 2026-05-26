package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.*
import com.example.ui.Locales
import java.util.Locale

// 1. Canvas-drawn Statistics Chart
@Composable
fun AnalyticalStatsChart(
    transactions: List<TransactionEntity>,
    primaryColor: Color,
    secondaryColor: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = Locales.string("reports_stats"),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            if (transactions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(Locales.string("no_transactions"), color = Color.Gray)
                }
            } else {
                // Group transactions by date to draw daily bars
                val grouped = transactions.groupBy { it.date }
                    .mapValues { entry -> Pair(entry.value.sumOf { it.totalAmount }, entry.value.sumOf { it.debtAmount }) }
                    .entries
                    .sortedBy { it.key }
                    .takeLast(7) // Show last 7 days

                val maxAmount = grouped.maxOfOrNull { maxOf(it.value.first, 1.0) } ?: 1.0

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .background(Color.White.copy(alpha = 0.05f))
                ) {
                    val canvasWidth = size.width
                    val canvasHeight = size.height

                    val spacingX = canvasWidth / (grouped.size + 1)
                    val scaleY = (canvasHeight - 60f) / maxAmount

                    // Draw baseline
                    drawLine(
                        color = Color.Gray.copy(alpha = 0.5f),
                        start = Offset(40f, canvasHeight - 40f),
                        end = Offset(canvasWidth - 20f, canvasHeight - 40f),
                        strokeWidth = 3f
                    )

                    grouped.forEachIndexed { index, entry ->
                        val x = 60f + index * spacingX
                        val salesHeight = (entry.value.first * scaleY).toFloat()
                        val debtHeight = (entry.value.second * scaleY).toFloat()

                        // Draw sales bar (Primary Theme Color)
                        drawRect(
                            color = primaryColor,
                            topLeft = Offset(x - 25f, canvasHeight - 40f - salesHeight),
                            size = androidx.compose.ui.geometry.Size(20f, salesHeight)
                        )

                        // Draw debt bar (Red Color)
                        drawRect(
                            color = Color(0xFFD32F2F),
                            topLeft = Offset(x + 5f, canvasHeight - 40f - debtHeight),
                            size = androidx.compose.ui.geometry.Size(20f, debtHeight)
                        )

                        // Label short dates
                        val shortDate = try {
                            entry.key.substring(5) // MM-DD
                        } catch (e: Exception) {
                            entry.key
                        }
                    }
                }

                // Chart Legend
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(12.dp).background(primaryColor))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(Locales.string("total_sales"), fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(12.dp).background(Color(0xFFD32F2F)))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(Locales.string("col_debt"), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

// 2. Product Catalog Selector Dialog
@Composable
fun ProductCatalogSelectorDialog(
    products: List<ProductEntity>,
    categories: List<CategoryEntity>,
    onDismissRequest: () -> Unit,
    onItemsSelected: (String, Double) -> Unit // returns serialized items list & total added price
) {
    var selectedQuantities by remember { mutableStateOf(mapOf<Long, Int>()) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismissRequest) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = Locales.string("choose_items"),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Categories Row Tabs
                ScrollableTabRow(
                    selectedTabIndex = if (selectedCategory == null) 0 else categories.indexOfFirst { it.nameAr == selectedCategory } + 1,
                    edgePadding = 8.dp,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Tab(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        text = { Text(if (Locales.currentLanguage == "ar") "الكل" else "All") }
                    )
                    categories.forEach { cat ->
                        val name = if (Locales.currentLanguage == "ar") cat.nameAr else cat.nameEn
                        Tab(
                            selected = selectedCategory == cat.nameAr,
                            onClick = { selectedCategory = cat.nameAr },
                            text = { Text(name) }
                        )
                    }
                }

                val filteredProds = if (selectedCategory == null) {
                    products
                } else {
                    products.filter { it.category == selectedCategory }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredProds) { product ->
                        val qty = selectedQuantities[product.id] ?: 0
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(product.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text(
                                        "${String.format(Locale.US, "%.2f", product.price)} ${if (Locales.currentLanguage == "ar") "ر.س" else "SAR"}",
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            val currentQty = selectedQuantities[product.id] ?: 0
                                            if (currentQty > 0) {
                                                selectedQuantities = selectedQuantities.toMutableMap().apply {
                                                    put(product.id, currentQty - 1)
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Remove")
                                    }

                                    Text(qty.toString(), fontSize = 16.sp, fontWeight = FontWeight.Bold)

                                    IconButton(
                                        onClick = {
                                            val currentQty = selectedQuantities[product.id] ?: 0
                                            selectedQuantities = selectedQuantities.toMutableMap().apply {
                                                put(product.id, currentQty + 1)
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Add")
                                    }
                                }
                            }
                        }
                    }
                }

                // Summary Block & Action Buttons
                val computedPrice = products.sumOf { p -> (selectedQuantities[p.id] ?: 0) * p.price }
                val computedItemsString = products.filter { selectedQuantities.containsKey(it.id) && selectedQuantities[it.id]!! > 0 }
                    .joinToString(", ") { p -> "${p.name} (${selectedQuantities[p.id]})" }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(Locales.string("added_to_cart"), fontSize = 12.sp, color = Color.Gray)
                        Text(
                            "${String.format(Locale.US, "%.2f", computedPrice)} ${if (Locales.currentLanguage == "ar") "ر.س" else "SAR"}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onDismissRequest,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text(Locales.string("btn_cancel"))
                        }

                        Button(
                            onClick = {
                                onItemsSelected(computedItemsString, computedPrice)
                            }
                        ) {
                            Text(Locales.string("btn_save"))
                        }
                    }
                }
            }
        }
    }
}

// 3. Invoice Preview & Details Print Sheet
@Composable
fun InvoicePreviewDialog(
    transaction: TransactionEntity,
    onDismissRequest: () -> Unit,
    onShareWhatsapp: () -> Unit,
    onPrintLocal: () -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header Brand Accent
                Icon(
                    Icons.Default.Receipt,
                    contentDescription = "Invoice",
                    modifier = Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = Locales.string("print_invoice"),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Invoice Body List
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InvoiceDetailRow(Locales.string("col_name"), transaction.customerName)
                    InvoiceDetailRow(Locales.string("col_date_time"), "${transaction.date} - ${transaction.time}")
                    InvoiceDetailRow(Locales.string("col_items"), transaction.items)

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    InvoiceDetailRow(Locales.string("col_total"), "${String.format(Locale.US, "%.2f", transaction.totalAmount)}")
                    InvoiceDetailRow(Locales.string("col_paid"), "${String.format(Locale.US, "%.2f", transaction.paidAmount)}")

                    // Debt highlighted
                    InvoiceDetailRow(
                        label = Locales.string("col_debt"),
                        value = "${String.format(Locale.US, "%.2f", transaction.debtAmount)}",
                        valueColor = if (transaction.debtAmount > 0) Color(0xFFD32F2F) else Color(0xFF388E3C)
                    )

                    // Extra fields parsed from transaction Map details
                    transaction.getFieldsMap().forEach { (k, v) ->
                        InvoiceDetailRow(k, v)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Actions Button footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    IconButton(onClick = onShareWhatsapp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Share, contentDescription = "Share", tint = Color(0xFF25D366))
                            Text("WA", fontSize = 10.sp)
                        }
                    }

                    Button(onClick = onPrintLocal) {
                        Icon(Icons.Default.Print, contentDescription = "Print")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(Locales.string("print_invoice"))
                    }

                    TextButton(onClick = onDismissRequest) {
                        Text(Locales.string("btn_cancel"), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
fun InvoiceDetailRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(text = label, fontWeight = FontWeight.Medium, color = Color.Gray, fontSize = 14.sp)
        Text(
            text = value,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            fontSize = 14.sp,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f).padding(start = 12.dp)
        )
    }
}
