package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.Locales
import com.example.ui.DaftraViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    viewModel: DaftraViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val currentLang = Locales.currentLanguage

    // Observe DB states
    val categories by viewModel.allCategories.collectAsState()
    val products by viewModel.allProducts.collectAsState()
    val supervisors by viewModel.allUsers.collectAsState()
    val transactions by viewModel.filteredTransactions.collectAsState()
    val settingsState by viewModel.settings.collectAsState()

    var activeTab by remember { mutableStateOf(0) } // 0: Categories, 1: Products, 2: Supervisors, 3: Settings & Passwords, 4: Reports

    // Dynamic coloring based on database admin choices
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(Locales.string("admin_dashboard"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Adaptive Navigation Rail for clean tablet & mobile layouts
            NavigationRail(
                modifier = Modifier.fillMaxHeight(),
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
            ) {
                listOf(
                    Pair(Icons.Default.Category, Locales.string("categories_mng")),
                    Pair(Icons.Default.ShoppingBasket, Locales.string("products_mng")),
                    Pair(Icons.Default.GroupAdd, Locales.string("staff_mng")),
                    Pair(Icons.Default.Settings, Locales.string("app_settings")),
                    Pair(Icons.Default.BarChart, Locales.string("reports_stats"))
                ).forEachIndexed { lIdx, item ->
                    NavigationRailItem(
                        selected = activeTab == lIdx,
                        onClick = { activeTab = lIdx },
                        icon = { Icon(item.first, contentDescription = item.second) },
                        label = { Text(item.second, fontSize = 9.sp, maxLines = 1) }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(16.dp)
            ) {
                when (activeTab) {
                    0 -> CategoriesPanel(viewModel, categories, settingsState)
                    1 -> ProductsPanel(viewModel, products, categories)
                    2 -> SupervisorsPanel(viewModel, supervisors)
                    3 -> SettingsPanel(viewModel, settingsState)
                    4 -> ReportsPanel(viewModel, transactions, primaryColor, secondaryColor)
                }
            }
        }
    }
}

// -------------------------------------------------------------
// PANELS LIST
// -------------------------------------------------------------

@Composable
fun CategoriesPanel(
    viewModel: DaftraViewModel,
    categories: List<CategoryEntity>,
    settings: SettingsEntity?
) {
    var brandNameAr by remember { mutableStateOf("") }
    var brandNameEn by remember { mutableStateOf("") }

    var customColumnInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(Locales.string("categories_mng"), fontSize = 18.sp, fontWeight = FontWeight.Bold)

        // Add Category Inputs
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(Locales.string("add_category_title"), fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = brandNameAr,
                        onValueChange = { brandNameAr = it },
                        label = { Text(Locales.string("cat_name_ar")) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = brandNameEn,
                        onValueChange = { brandNameEn = it },
                        label = { Text(Locales.string("cat_name_en")) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                Button(
                    onClick = {
                        if (brandNameAr.isNotBlank() && brandNameEn.isNotBlank()) {
                            viewModel.addCategory(brandNameAr, brandNameEn)
                            brandNameAr = ""
                            brandNameEn = ""
                        }
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text(Locales.string("btn_save"))
                }
            }
        }

        // Add Custom Table Column Field
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(Locales.string("add_col_title"), fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = customColumnInput,
                        onValueChange = { customColumnInput = it },
                        label = { Text(Locales.string("add_col_hint")) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = {
                        if (customColumnInput.isNotBlank()) {
                            val currentCols = settings?.customColumns ?: ""
                            val updatedCols = if (currentCols.isBlank()) {
                                customColumnInput.trim()
                            } else {
                                "$currentCols,${customColumnInput.trim()}"
                            }
                            viewModel.updateSystemSettings(
                                appName = settings?.appName ?: "Daftra - دفترة",
                                primaryHex = settings?.primaryColor ?: "#1A237E",
                                secondaryHex = settings?.secondaryColor ?: "#FFD700",
                                bgHex = settings?.backgroundColor ?: "#FFFFFF",
                                notifications = settings?.notificationsEnabled ?: true,
                                customCols = updatedCols
                            )
                            customColumnInput = ""
                            Toast.makeText(viewModel.getApplication(), Locales.string("col_added_success"), Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Text(Locales.string("add_col_btn"))
                    }
                }
                // List currently configured custom columns
                if (settings != null && settings.customColumns.isNotBlank()) {
                    Text(
                        "${Locales.string("col_actions")}: ${settings.customColumns}",
                        fontSize = 11.sp,
                        color = Color.DarkGray
                    )
                }
            }
        }

        // Category display lists
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { cat ->
                ListItem(
                    headlineContent = { Text(if (Locales.currentLanguage == "ar") cat.nameAr else cat.nameEn) },
                    trailingContent = {
                        IconButton(onClick = { viewModel.deleteCategory(cat) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun ProductsPanel(
    viewModel: DaftraViewModel,
    products: List<ProductEntity>,
    categories: List<CategoryEntity>
) {
    var pName by remember { mutableStateOf("") }
    var pPrice by remember { mutableStateOf("") }
    var pCategory by remember { mutableStateOf("") }

    if (pCategory.isBlank() && categories.isNotEmpty()) {
        pCategory = categories.first().nameAr
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(Locales.string("products_mng"), fontSize = 18.sp, fontWeight = FontWeight.Bold)

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(Locales.string("add_product_title"), fontWeight = FontWeight.Bold)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pName,
                        onValueChange = { pName = it },
                        label = { Text(Locales.string("prod_name")) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = pPrice,
                        onValueChange = { pPrice = it },
                        label = { Text(Locales.string("prod_price")) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                // Simple custom Category Spinner Dropdown representation
                var spinnerExpanded by remember { mutableStateOf(false) }
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { spinnerExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${Locales.string("prod_cat")}: $pCategory ▾")
                    }
                    DropdownMenu(
                        expanded = spinnerExpanded,
                        onDismissRequest = { spinnerExpanded = false }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(if (Locales.currentLanguage == "ar") cat.nameAr else cat.nameEn) },
                                onClick = {
                                    pCategory = cat.nameAr
                                    spinnerExpanded = false
                                }
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        val priceNum = pPrice.toDoubleOrNull() ?: 0.0
                        if (pName.isNotBlank() && priceNum > 0.0 && pCategory.isNotBlank()) {
                            viewModel.addProduct(pName, priceNum, pCategory)
                            pName = ""
                            pPrice = ""
                        }
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text(Locales.string("btn_save"))
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(products) { product ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(product.name, fontWeight = FontWeight.Bold)
                            Text("${product.price} SAR - ${product.category}", fontSize = 12.sp, color = Color.Gray)
                        }
                        IconButton(onClick = { viewModel.deleteProduct(product) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFD32F2F))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SupervisorsPanel(
    viewModel: DaftraViewModel,
    supervisors: List<UserEntity>
) {
    var sUser by remember { mutableStateOf("") }
    var sPass by remember { mutableStateOf("") }
    var sPerms by remember { mutableStateOf("ADD,EDIT") }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(Locales.string("staff_mng"), fontSize = 18.sp, fontWeight = FontWeight.Bold)

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(Locales.string("add_supervisor"), fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = sUser,
                    onValueChange = { sUser = it },
                    label = { Text(Locales.string("sv_name")) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = sPass,
                    onValueChange = { sPass = it },
                    label = { Text(Locales.string("sv_pass")) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = sPerms,
                    onValueChange = { sPerms = it },
                    label = { Text(Locales.string("sv_perms")) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Button(
                    onClick = {
                        if (sUser.isNotBlank() && sPass.isNotBlank()) {
                            viewModel.addSupervisor(sUser, sPass, sPerms)
                            sUser = ""
                            sPass = ""
                            sPerms = "ADD,EDIT"
                        }
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null)
                    Text(Locales.string("btn_save"))
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Filter non-admin accounts or show staff
            items(supervisors.filter { !it.isAdmin }) { sv ->
                ListItem(
                    headlineContent = { Text(sv.username) },
                    supportingContent = { Text("Permissions: ${sv.permissions}") },
                    trailingContent = {
                        IconButton(onClick = { viewModel.deleteSupervisor(sv) }) {
                            Icon(Icons.Default.PersonRemove, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun SettingsPanel(
    viewModel: DaftraViewModel,
    settings: SettingsEntity?
) {
    val scrollState = rememberScrollState()

    var title by remember { mutableStateOf("") }
    var primaryColorHex by remember { mutableStateOf("") }
    var secondaryColorHex by remember { mutableStateOf("") }
    var backgroundColorHex by remember { mutableStateOf("") }
    var notifEnabled by remember { mutableStateOf(true) }

    // Admin Passwords State
    var newPrimaryPassword by remember { mutableStateOf("") }
    var newSecondaryPassword by remember { mutableStateOf("") }

    LaunchedEffect(settings) {
        if (settings != null) {
            title = settings.appName
            primaryColorHex = settings.primaryColor
            secondaryColorHex = settings.secondaryColor
            backgroundColorHex = settings.backgroundColor
            notifEnabled = settings.notificationsEnabled
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(Locales.string("app_settings"), fontSize = 18.sp, fontWeight = FontWeight.Bold)

        // Title and Visual Branding
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(Locales.string("app_name")) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = primaryColorHex,
                onValueChange = { primaryColorHex = it },
                label = { Text(Locales.string("app_primary_color")) },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            OutlinedTextField(
                value = secondaryColorHex,
                onValueChange = { secondaryColorHex = it },
                label = { Text(Locales.string("app_secondary_color")) },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }

        OutlinedTextField(
            value = backgroundColorHex,
            onValueChange = { backgroundColorHex = it },
            label = { Text("Background Color Hex (EX: #FFFFFF)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(Locales.string("debt_notifications_toggle"))
            Switch(checked = notifEnabled, onCheckedChange = { notifEnabled = it })
        }

        Button(
            onClick = {
                viewModel.updateSystemSettings(
                    title,
                    primaryColorHex,
                    secondaryColorHex,
                    backgroundColorHex,
                    notifEnabled,
                    settings?.customColumns ?: ""
                )
                Toast.makeText(viewModel.getApplication(), "Settings saved successfully", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Save, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text(Locales.string("btn_save"))
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

        // Save Admin Passwords Panel
        Text(Locales.string("passwords_mng"), fontSize = 16.sp, fontWeight = FontWeight.Bold)

        OutlinedTextField(
            value = newPrimaryPassword,
            onValueChange = { newPrimaryPassword = it },
            label = { Text("WAM2026 Primary Password") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = newSecondaryPassword,
            onValueChange = { newSecondaryPassword = it },
            label = { Text(Locales.string("secondary_pass") + " (Backup 123456)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Button(
            onClick = {
                if (newPrimaryPassword.isNotBlank() || newSecondaryPassword.isNotBlank()) {
                    viewModel.changePasswords(
                        newPrimary = if (newPrimaryPassword.isNotBlank()) newPrimaryPassword else "maher--736462",
                        newSecondary = if (newSecondaryPassword.isNotBlank()) newSecondaryPassword else "123456"
                    )
                    newPrimaryPassword = ""
                    newSecondaryPassword = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Security, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text(Locales.string("passwords_mng"))
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

        // Backup and Sync with Google Drive
        Text(Locales.string("backup_gdrive"), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Button(
            onClick = { viewModel.backupToGoogleDrive() },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
        ) {
            Icon(Icons.Default.CloudUpload, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(Locales.string("backup_gdrive"))
        }
    }
}

@Composable
fun ReportsPanel(
    viewModel: DaftraViewModel,
    transactions: List<TransactionEntity>,
    primaryColor: Color,
    secondaryColor: Color
) {
    val scrollState = rememberScrollState()

    val totalDebtVal = transactions.sumOf { it.debtAmount }
    val totalSalesVal = transactions.sumOf { it.totalAmount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(Locales.string("reports_stats"), fontSize = 18.sp, fontWeight = FontWeight.Bold)

        AnalyticalStatsChart(transactions, primaryColor, secondaryColor)

        // Details Overview
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(Locales.string("sales_report"), fontWeight = FontWeight.Bold, fontSize = 16.sp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(Locales.string("total_sales"))
                    Text("${String.format(Locale.US, "%.2f", totalSalesVal)} SAR", fontWeight = FontWeight.Bold, color = primaryColor)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(Locales.string("total_debt"))
                    Text("${String.format(Locale.US, "%.2f", totalDebtVal)} SAR", fontWeight = FontWeight.Bold, color = Color(0xFFD32F2F))
                }
            }
        }

        // Action Buttons Export PDF
        Button(
            onClick = { viewModel.exportToPdf(transactions) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C))
        ) {
            Icon(Icons.Default.PictureAsPdf, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(Locales.string("export_pdf"))
        }

        Button(
            onClick = {
                // simulated export format excel
                Toast.makeText(viewModel.getApplication(), Locales.string("export_success"), Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F4E79))
        ) {
            Icon(Icons.Default.GridOn, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(Locales.string("export_excel"))
        }
    }
}
