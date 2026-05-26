package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.Locales
import com.example.ui.DaftraViewModel
import java.io.UnsupportedEncodingException
import java.net.URLEncoder
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DaftraViewModel,
    onNavigateToAddEdit: (Long?) -> Unit,
    onNavigateToAdmin: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val currentLang = Locales.currentLanguage

    // Observe flows
    val currentUser by viewModel.currentUser.collectAsState()
    val transactions by viewModel.filteredTransactions.collectAsState()
    val appSettings by viewModel.settings.collectAsState()

    val totalDebtVal by viewModel.totalDebt.collectAsState()
    val totalSalesVal by viewModel.totalSales.collectAsState()
    val totalCustomersVal by viewModel.customersCount.collectAsState()

    val searchQueryState by viewModel.searchQuery.collectAsState()
    val sortTypeState by viewModel.sortType.collectAsState()

    // Invoice selection state
    var selectedTxForInvoice by remember { mutableStateOf<TransactionEntity?>(null) }
    var showDeleteConfirmTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val adminColor = MaterialTheme.colorScheme.primary

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = appSettings?.appName ?: Locales.string("app_name"),
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp
                        )
                        Text(
                            text = if (currentUser?.isAdmin == true) Locales.string("admin_dashboard") else Locales.string("staff_view"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    // Language Switch
                    TextButton(onClick = { Locales.toggleLanguage(context) }) {
                        Text(
                            text = Locales.string("lang_btn_text"),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Admin Dashboard key link
                    if (currentUser?.isAdmin == true) {
                        IconButton(onClick = onNavigateToAdmin) {
                            Icon(
                                Icons.Default.AdminPanelSettings,
                                contentDescription = "Admin Area",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    // Logout
                    IconButton(onClick = onLogout) {
                        Icon(Icons.Default.Logout, contentDescription = "Logout", tint = MaterialTheme.colorScheme.error)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNavigateToAddEdit(null) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add ledger item")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // 1. Dashboard Counter Statistics Panel at the Top
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DashboardMetricCard(
                    title = Locales.string("total_sales"),
                    value = String.format(Locale.US, "%.1f", totalSalesVal),
                    color = MaterialTheme.colorScheme.primary,
                    icon = Icons.Default.Analytics,
                    modifier = Modifier.weight(1f)
                )

                DashboardMetricCard(
                    title = Locales.string("total_debt"),
                    value = String.format(Locale.US, "%.1f", totalDebtVal),
                    color = Color(0xFFD32F2F),
                    icon = Icons.Default.TrendingDown,
                    modifier = Modifier.weight(1f)
                )

                DashboardMetricCard(
                    title = Locales.string("customers_count"),
                    value = totalCustomersVal.toString(),
                    color = Color(0xFF388E3C),
                    icon = Icons.Default.People,
                    modifier = Modifier.weight(1f)
                )
            }

            // 2. Advanced Search & Sorting Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQueryState,
                    onValueChange = { viewModel.searchQuery.value = it },
                    placeholder = { Text(Locales.string("search_hint"), fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary
                    )
                )

                // Quick Sort Dropdown
                var sortMenuExpanded by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { sortMenuExpanded = true }) {
                        Icon(Icons.Default.FilterList, contentDescription = "Filter")
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(Locales.string("sort_date")) },
                            onClick = {
                                viewModel.sortType.value = "date"
                                sortMenuExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(Locales.string("sort_name")) },
                            onClick = {
                                viewModel.sortType.value = "name"
                                sortMenuExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(Locales.string("sort_debt")) },
                            onClick = {
                                viewModel.sortType.value = "debt"
                                sortMenuExpanded = false
                            }
                        )
                    }
                }
            }

            // 3. Transactions Accounts Ledger Table Grid
            Text(
                text = "${Locales.string("sort_by")} ${
                    when (sortTypeState) {
                        "name" -> Locales.string("sort_name")
                        "debt" -> Locales.string("sort_debt")
                        else -> Locales.string("sort_date")
                    }
                }",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 2.dp)
            )

            if (transactions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(Locales.string("no_transactions"), color = Color.Gray)
                    }
                }
            } else {
                // Outer horizontal scroll container so table grid columns stretch beautifully is professional!
                val horizontalScrollState = rememberScrollState()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .horizontalScroll(horizontalScrollState)
                ) {
                    Column(modifier = Modifier.widthIn(min = 720.dp, max = 1200.dp)) {
                        // 1. Table Header Row
                        Surface(
                            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp, horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TableHeaderCell(Locales.string("col_name"), Modifier.width(130.dp))
                                TableHeaderCell(Locales.string("col_total"), Modifier.width(90.dp))
                                TableHeaderCell(Locales.string("col_paid"), Modifier.width(90.dp))
                                TableHeaderCell(Locales.string("col_debt"), Modifier.width(90.dp))
                                TableHeaderCell(Locales.string("col_items"), Modifier.width(140.dp))
                                TableHeaderCell(Locales.string("col_date_time"), Modifier.width(110.dp))
                                TableHeaderCell(Locales.string("col_actions"), Modifier.width(100.dp))
                            }
                        }

                        // 2. Table Rows List
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(transactions) { tx ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedTxForInvoice = tx },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(0.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 14.dp, horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Customer Name (Bold Highlight)
                                        Text(
                                            text = tx.customerName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            modifier = Modifier.width(130.dp)
                                        )

                                        // Total Purchases
                                        Text(
                                            text = String.format(Locale.US, "%.1f", tx.totalAmount),
                                            fontSize = 13.sp,
                                            modifier = Modifier.width(90.dp)
                                        )

                                        // Paid
                                        Text(
                                            text = String.format(Locale.US, "%.1f", tx.paidAmount),
                                            fontSize = 13.sp,
                                            modifier = Modifier.width(90.dp)
                                        )

                                        // Debt (Red Alert vs Green fully paid)
                                        if (tx.debtAmount > 0) {
                                            Text(
                                                text = String.format(Locale.US, "%.1f", tx.debtAmount),
                                                color = Color(0xFFD32F2F),
                                                fontWeight = FontWeight.Black,
                                                fontSize = 14.sp,
                                                modifier = Modifier.width(90.dp)
                                            )
                                        } else {
                                            Text(
                                                text = Locales.string("is_fully_paid"),
                                                color = Color(0xFF388E3C),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                modifier = Modifier.width(90.dp)
                                            )
                                        }

                                        // Items details
                                        Text(
                                            text = tx.items,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            color = Color.DarkGray,
                                            modifier = Modifier.width(140.dp)
                                        )

                                        // Date & Time
                                        Text(
                                            text = "${tx.date}\n${tx.time}",
                                            fontSize = 11.sp,
                                            color = Color.Gray,
                                            modifier = Modifier.width(110.dp)
                                        )

                                        // Row Controls
                                        Row(
                                            modifier = Modifier.width(100.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            // Edit Button (Staff/Accountant has full rights)
                                            IconButton(
                                                onClick = { onNavigateToAddEdit(tx.id) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Edit,
                                                    contentDescription = "Edit",
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }

                                            // Delete Button (ONLY administrators!)
                                            if (currentUser?.isAdmin == true) {
                                                IconButton(
                                                    onClick = { showDeleteConfirmTx = tx },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Delete,
                                                        contentDescription = "Delete",
                                                        modifier = Modifier.size(16.dp),
                                                        tint = Color(0xFFD32F2F)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }
    }

    // 4. Detailed Invoice & Printing Sheet Modal Dialog
    if (selectedTxForInvoice != null) {
        InvoicePreviewDialog(
            transaction = selectedTxForInvoice!!,
            onDismissRequest = { selectedTxForInvoice = null },
            onShareWhatsapp = {
                // Share receipt via Whatsapp URI Scheme helper!
                val tx = selectedTxForInvoice!!
                val invoiceText = """
                    *${Locales.string("app_name")} - فاتورة العميل*
                    ----------------------------
                    *العميل:* ${tx.customerName}
                    *التاريخ:* ${tx.date} - ${tx.time}
                    *المشتريات:* ${tx.items}
                    *المبلغ الإجمالي:* ${tx.totalAmount} ر.س
                    *المبلغ المخالص:* ${tx.paidAmount} ر.س
                    *المبلغ المدين:* ${tx.debtAmount} ر.س
                    ----------------------------
                    شكرًا لتعاملكم معنا!
                """.trimIndent()
                try {
                    val encoded = URLEncoder.encode(invoiceText, "UTF-8")
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?text=$encoded"))
                    context.startActivity(intent)
                } catch (e: UnsupportedEncodingException) {
                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            },
            onPrintLocal = {
                // Local print invoice as PDF documents
                viewModel.exportToPdf(listOf(selectedTxForInvoice!!))
            }
        )
    }

    // 5. Delete transaction confirmation Dialog
    if (showDeleteConfirmTx != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmTx = null },
            title = { Text(Locales.string("warning")) },
            text = { Text(Locales.string("delete_confirm")) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteTransaction(showDeleteConfirmTx!!)
                        showDeleteConfirmTx = null
                    }
                ) {
                    Text(Locales.string("btn_delete"), color = Color(0xFFD32F2F))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmTx = null }) {
                    Text(Locales.string("btn_cancel"))
                }
            }
        )
    }
}

@Composable
fun TableHeaderCell(label: String, modifier: Modifier) {
    Text(
        text = label,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier
    )
}

@Composable
fun DashboardMetricCard(
    title: String,
    value: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.08f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.Gray)
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = color)
            }
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                color = color
            )
        }
    }
}
