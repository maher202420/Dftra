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
import com.example.ui.components.PromotionalFooter
import kotlinx.coroutines.launch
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

    // Backdoor tap-to-trigger developer name customization
    var logoTaps by remember { mutableStateOf(0) }
    var showDeveloperAuthDialog by remember { mutableStateOf(false) }
    var showDeveloperChangeNameDialog by remember { mutableStateOf(false) }
    var devBackdoorPasswordInput by remember { mutableStateOf("") }
    var devNewAppNameInput by remember { mutableStateOf("") }

    // Invoice selection state
    var selectedTxForInvoice by remember { mutableStateOf<TransactionEntity?>(null) }
    var showDeleteConfirmTx by remember { mutableStateOf<TransactionEntity?>(null) }

    // Sidebar navigation, drawer, and custom dialog states
    var sidebarFilterMode by remember { mutableStateOf("all") } // all, debit, credit, customers
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val suppliers by viewModel.allSuppliers.collectAsState()
    val products by viewModel.allProducts.collectAsState()
    val categories by viewModel.allCategories.collectAsState()

    var showProductsDialog by remember { mutableStateOf(false) }
    var showSuppliersDialog by remember { mutableStateOf(false) }

    data class CustomerSummaryRec(
        val name: String,
        val totalPurchases: Double,
        val totalPaid: Double,
        val netDebt: Double,
        val netCredit: Double
    )

    val displayedTransactions = remember(transactions, sidebarFilterMode) {
        when (sidebarFilterMode) {
            "debit" -> transactions.filter { it.debtAmount > 0.0 }
            "credit" -> transactions.filter { it.creditAmount > 0.0 }
            else -> transactions
        }
    }

    val customerSummaries = remember(transactions) {
        transactions.groupBy { it.customerName }.map { (name, txs) ->
            CustomerSummaryRec(
                name = name,
                totalPurchases = txs.sumOf { it.totalAmount },
                totalPaid = txs.sumOf { it.paidAmount },
                netDebt = txs.sumOf { it.debtAmount },
                netCredit = txs.sumOf { it.creditAmount }
            )
        }
    }

    val adminColor = MaterialTheme.colorScheme.primary

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                // Header Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(24.dp)
                ) {
                    Column {
                        Icon(
                            Icons.Default.BusinessCenter,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = appSettings?.appName ?: Locales.string("app_name"),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = if (currentUser?.isAdmin == true) "المسؤول العام (Admin)" else "الموظف المالي (Staff)",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Navigation Drawer Items
                NavigationDrawerItem(
                    label = { Text("السجل الرئيسي للعمليات") },
                    selected = sidebarFilterMode == "all",
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    onClick = {
                        sidebarFilterMode = "all"
                        scope.launch { drawerState.close() }
                    }
                )

                NavigationDrawerItem(
                    label = { Text("كشف الديون المتبقية") },
                    selected = sidebarFilterMode == "debit",
                    icon = { Icon(Icons.Default.TrendingDown, contentDescription = null, tint = Color(0xFFD32F2F)) },
                    onClick = {
                        sidebarFilterMode = "debit"
                        scope.launch { drawerState.close() }
                    }
                )

                NavigationDrawerItem(
                    label = { Text("كشف الأرصدة الدائنة") },
                    selected = sidebarFilterMode == "credit",
                    icon = { Icon(Icons.Default.CreditCard, contentDescription = null, tint = Color(0xFF1976D2)) },
                    onClick = {
                        sidebarFilterMode = "credit"
                        scope.launch { drawerState.close() }
                    }
                )

                NavigationDrawerItem(
                    label = { Text("دليل ومطالبة العملاء") },
                    selected = sidebarFilterMode == "customers",
                    icon = { Icon(Icons.Default.People, contentDescription = null, tint = Color(0xFF388E3C)) },
                    onClick = {
                        sidebarFilterMode = "customers"
                        scope.launch { drawerState.close() }
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                // Product catalog item
                NavigationDrawerItem(
                    label = { Text("المنتجات والسلع") },
                    selected = false,
                    icon = { Icon(Icons.Default.Category, contentDescription = null) },
                    onClick = {
                        scope.launch { drawerState.close() }
                        showProductsDialog = true
                    }
                )

                // Suppliers management item
                NavigationDrawerItem(
                    label = { Text("إدارة شؤون الموردين") },
                    selected = false,
                    icon = { Icon(Icons.Default.LocalShipping, contentDescription = null) },
                    onClick = {
                        scope.launch { drawerState.close() }
                        showSuppliersDialog = true
                    }
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column(
                            modifier = Modifier.clickable {
                                logoTaps += 1
                                if (logoTaps >= 5) {
                                    logoTaps = 0
                                    showDeveloperAuthDialog = true
                                }
                            }
                        ) {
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
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu")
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
        },
        bottomBar = {
            PromotionalFooter()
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

            if (sidebarFilterMode == "customers") {
                // Show Customers summary table!
                if (customerSummaries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("لا توجد مراجعات عملاء حالية", color = Color.Gray)
                        }
                    }
                } else {
                    val horizontalScrollState = rememberScrollState()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .horizontalScroll(horizontalScrollState)
                    ) {
                        Column(modifier = Modifier.widthIn(min = 650.dp, max = 1200.dp)) {
                            // Header Row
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
                                    TableHeaderCell("اسم العميل", Modifier.width(180.dp))
                                    TableHeaderCell("إجمالي المشتريات", Modifier.width(110.dp))
                                    TableHeaderCell("إجمالي المدفوع", Modifier.width(110.dp))
                                    TableHeaderCell("إجمالي الديون", Modifier.width(110.dp))
                                    TableHeaderCell("إجمالي الرصيد الدائن", Modifier.width(110.dp))
                                }
                            }

                            // Body Rows List
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(customerSummaries) { rec ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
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
                                            Text(rec.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.width(180.dp))
                                            Text(String.format(Locale.US, "%.1f", rec.totalPurchases), fontSize = 13.sp, modifier = Modifier.width(110.dp))
                                            Text(String.format(Locale.US, "%.1f", rec.totalPaid), fontSize = 13.sp, modifier = Modifier.width(110.dp))
                                            Text(
                                                text = String.format(Locale.US, "%.1f", rec.netDebt),
                                                color = if (rec.netDebt > 0) Color(0xFFD32F2F) else Color(0xFF388E3C),
                                                fontWeight = if (rec.netDebt > 0) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 13.sp,
                                                modifier = Modifier.width(110.dp)
                                            )
                                            Text(
                                                text = String.format(Locale.US, "%.1f", rec.netCredit),
                                                color = if (rec.netCredit > 0) Color(0xFF1976D2) else Color.Gray,
                                                fontWeight = if (rec.netCredit > 0) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 13.sp,
                                                modifier = Modifier.width(110.dp)
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }
            } else {
                if (displayedTransactions.isEmpty()) {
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
                        Column(modifier = Modifier.widthIn(min = 820.dp, max = 1350.dp)) {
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
                                    TableHeaderCell(Locales.string("col_credit"), Modifier.width(90.dp))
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
                                items(displayedTransactions) { tx ->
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

                                            // Credit (Surplus Credit - Blue Accent)
                                            Text(
                                                text = String.format(Locale.US, "%.1f", tx.creditAmount),
                                                color = if (tx.creditAmount > 0) Color(0xFF1976D2) else Color.Gray,
                                                fontWeight = if (tx.creditAmount > 0) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 13.sp,
                                                modifier = Modifier.width(90.dp)
                                            )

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

    // Backdoor 1: Developer password verification
    if (showDeveloperAuthDialog) {
        AlertDialog(
            onDismissRequest = { showDeveloperAuthDialog = false; devBackdoorPasswordInput = "" },
            title = { Text("منطقة التطوير الأمنة", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("أدخل كلمة المرور السرية للمطور لتعديل اسم النظام الخلفي:")
                    OutlinedTextField(
                        value = devBackdoorPasswordInput,
                        onValueChange = { devBackdoorPasswordInput = it },
                        label = { Text("كلمة المرور") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (devBackdoorPasswordInput == "maher--736462") {
                            showDeveloperAuthDialog = false
                            devBackdoorPasswordInput = ""
                            devNewAppNameInput = appSettings?.appName ?: "تطبيق الماهر للحسابات - Maher Accounting App"
                            showDeveloperChangeNameDialog = true
                        } else {
                            Toast.makeText(context, "كلمة مرور خاطئة!", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("التحقق")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeveloperAuthDialog = false; devBackdoorPasswordInput = "" }) {
                    Text(Locales.string("btn_cancel"))
                }
            }
        )
    }

    // Backdoor 2: Change app name dialog
    if (showDeveloperChangeNameDialog) {
        AlertDialog(
            onDismissRequest = { showDeveloperChangeNameDialog = false },
            title = { Text("تحديث اسم النظام", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تعديل اسم التطبيق الإجمالي:")
                    OutlinedTextField(
                        value = devNewAppNameInput,
                        onValueChange = { devNewAppNameInput = it },
                        label = { Text("اسم التطبيق الجديد") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (devNewAppNameInput.isNotBlank()) {
                            viewModel.updateSystemSettings(
                                appName = devNewAppNameInput,
                                primaryHex = appSettings?.primaryColor ?: "#1A237E",
                                secondaryHex = appSettings?.secondaryColor ?: "#FFD700",
                                bgHex = appSettings?.backgroundColor ?: "#FFFFFF",
                                notifications = appSettings?.notificationsEnabled ?: true,
                                customCols = appSettings?.customColumns ?: ""
                            )
                            showDeveloperChangeNameDialog = false
                            Toast.makeText(context, "تم تغيير اسم التطبيق بنجاح!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "لا يمكن ترك حقل الاسم فارغاً!", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("تأكيد وحفظ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeveloperChangeNameDialog = false }) {
                    Text(Locales.string("btn_cancel"))
                }
            }
        )
    }

    // 6. Products Directory and Administration Catalog Dialog
    if (showProductsDialog) {
        var newProdName by remember { mutableStateOf("") }
        var newProdPrice by remember { mutableStateOf("") }
        var newProdCat by remember { mutableStateOf("") }

        if (newProdCat.isBlank() && categories.isNotEmpty()) {
            newProdCat = categories.first().nameAr
        }

        AlertDialog(
            onDismissRequest = { showProductsDialog = false },
            title = {
                Text(text = "دليل المنتجات والسلع", fontWeight = FontWeight.Black)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 450.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "السلع المتاحة حالياً:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(Color.Gray.copy(alpha = 0.05f))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(products) { prod ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White, RoundedCornerShape(4.dp))
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = prod.name, fontWeight = FontWeight.Bold)
                                    Text(text = prod.category, fontSize = 11.sp, color = Color.Gray)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${prod.price} ر.س",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (currentUser?.isAdmin == true) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        IconButton(
                                            onClick = { viewModel.deleteProduct(prod) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete",
                                                tint = Color(0xFFD32F2F),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (currentUser?.isAdmin == true) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text(
                            text = "إضافة سلعة جديدة (خاص للمشرف):",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        OutlinedTextField(
                            value = newProdName,
                            onValueChange = { newProdName = it },
                            label = { Text("اسم المنتج") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newProdPrice,
                                onValueChange = { newProdPrice = it },
                                label = { Text("السعر ر.س") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = newProdCat,
                                onValueChange = { newProdCat = it },
                                label = { Text("القسم") },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Button(
                            onClick = {
                                val priceVal = newProdPrice.toDoubleOrNull() ?: 0.0
                                if (newProdName.isNotBlank() && priceVal > 0.0) {
                                    viewModel.addProduct(newProdName, priceVal, newProdCat)
                                    newProdName = ""
                                    newProdPrice = ""
                                    Toast.makeText(context, "تم إضافة المنتج بنجاح!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "يرجى التحقق من المدخلات!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("إضافة سلعة")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProductsDialog = false }) {
                    Text("إغلاق")
                }
            }
        )
    }

    // 7. Suppliers Directory and Administration Panel Dialog
    if (showSuppliersDialog) {
        var newSupName by remember { mutableStateOf("") }
        var newSupPhone by remember { mutableStateOf("") }
        var newSupAddress by remember { mutableStateOf("") }
        var newSupBalance by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showSuppliersDialog = false },
            title = {
                Text(text = "دليل وإدارة الموردين", fontWeight = FontWeight.Black)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 450.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "الموردين المعتمدين والمستحقات:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(Color.Gray.copy(alpha = 0.05f))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(suppliers) { sup ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White, RoundedCornerShape(4.dp))
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = sup.name, fontWeight = FontWeight.Bold)
                                    if (sup.phone.isNotBlank()) {
                                        Text(text = "هاتف: ${sup.phone}", fontSize = 11.sp, color = Color.Gray)
                                    }
                                    if (sup.address.isNotBlank()) {
                                        Text(text = "العنوان: ${sup.address}", fontSize = 11.sp, color = Color.Gray)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${sup.balance} ر.س",
                                        fontWeight = FontWeight.Bold,
                                        color = if (sup.balance > 0) Color(0xFFD32F2F) else Color(0xFF388E3C)
                                    )
                                    if (currentUser?.isAdmin == true) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        IconButton(
                                            onClick = { viewModel.deleteSupplier(sup) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete",
                                                tint = Color(0xFFD32F2F),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (currentUser?.isAdmin == true) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text(
                            text = "إضافة مورد جديد (عملية أمنة):",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        OutlinedTextField(
                            value = newSupName,
                            onValueChange = { newSupName = it },
                            label = { Text("اسم المورد أو الشركة") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newSupPhone,
                                onValueChange = { newSupPhone = it },
                                label = { Text("رقم الهاتف") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = newSupAddress,
                                onValueChange = { newSupAddress = it },
                                label = { Text("العنوان") },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = newSupBalance,
                            onValueChange = { newSupBalance = it },
                            label = { Text("الرصيد أو المديونية المستحقة") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                val balanceVal = newSupBalance.toDoubleOrNull() ?: 0.0
                                if (newSupName.isNotBlank()) {
                                    viewModel.addSupplier(newSupName, newSupPhone, newSupAddress, balanceVal)
                                    newSupName = ""
                                    newSupPhone = ""
                                    newSupAddress = ""
                                    newSupBalance = ""
                                    Toast.makeText(context, "تم إضافة المورد بنجاح للمنظومة!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "الاسم إلزامي لإضافة المورد!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("حفظ المورد في السجلات")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSuppliersDialog = false }) {
                    Text("إغلاق")
                }
            }
        )
    }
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
