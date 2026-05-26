package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TransactionEntity
import com.example.ui.Locales
import com.example.ui.DaftraViewModel
import com.example.ui.components.PromotionalFooter
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFormScreen(
    viewModel: DaftraViewModel,
    transactionId: Long?, // Null if adding, non-null if editing
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val products by viewModel.allProducts.collectAsState()
    val categories by viewModel.allCategories.collectAsState()
    val settingsState by viewModel.settings.collectAsState()

    // Form inputs state
    var customerName by remember { mutableStateOf("") }
    var totalAmountInput by remember { mutableStateOf("0.0") }
    var paidAmountInput by remember { mutableStateOf("0.0") }
    var items by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }

    // Dynamic custom columns/fields
    val customFieldsKeys = remember(settingsState) {
        settingsState?.customColumns?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: listOf("الملاحظات")
    }
    var customFieldsMap by remember { mutableStateOf(mapOf<String, String>()) }

    var isCatalogOpen by remember { mutableStateOf(false) }

    // Date/Time Pickers helper
    val calendar = Calendar.getInstance()
    val formatD = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val formatT = SimpleDateFormat("HH:mm", Locale.US)

    // Parse transaction if editing
    LaunchedEffect(transactionId) {
        if (transactionId != null) {
            val tx = viewModel.getTransactionById(transactionId)
            if (tx != null) {
                customerName = tx.customerName
                totalAmountInput = tx.totalAmount.toString()
                paidAmountInput = tx.paidAmount.toString()
                items = tx.items
                date = tx.date
                time = tx.time
                // Seed custom fields
                val seededMap = mutableMapOf<String, String>()
                customFieldsKeys.forEach { key ->
                    seededMap[key] = tx.getFieldsMap()[key] ?: ""
                }
                customFieldsMap = seededMap
            }
        } else {
            // Default pre-fills
            date = formatD.format(calendar.time)
            time = formatT.format(calendar.time)
            val cleanMap = mutableMapOf<String, String>()
            customFieldsKeys.forEach { cleanMap[it] = "" }
            customFieldsMap = cleanMap
        }
    }

    // Auto calculations logic
    val totalVal = totalAmountInput.toDoubleOrNull() ?: 0.0
    val paidVal = paidAmountInput.toDoubleOrNull() ?: 0.0
    val debtCalculated = if (paidVal >= totalVal) 0.0 else totalVal - paidVal
    val creditCalculated = if (paidVal > totalVal) paidVal - totalVal else 0.0
    val isPaidFully = paidVal >= totalVal && totalVal > 0.0
    val validationError = false

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (transactionId == null) Locales.string("btn_add_transaction") else Locales.string("btn_edit"),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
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
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Customer Name field
            OutlinedTextField(
                value = customerName,
                onValueChange = { customerName = it },
                label = { Text(Locales.string("col_name") + " *") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // 2. Select from Catalog Accordion trigger
            Button(
                onClick = { isCatalogOpen = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = Color.Black),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.ShoppingBag, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(Locales.string("choose_items"))
            }

            // 3. Items Purchased Text Field
            OutlinedTextField(
                value = items,
                onValueChange = { items = it },
                label = { Text(Locales.string("col_items")) },
                leadingIcon = { Icon(Icons.Default.List, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                shape = RoundedCornerShape(12.dp)
            )

            // 4. Total and Paid Amount Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = totalAmountInput,
                    onValueChange = { totalAmountInput = it },
                    label = { Text(Locales.string("col_total")) },
                    leadingIcon = { Icon(Icons.Default.AttachMoney, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = paidAmountInput,
                    onValueChange = { paidAmountInput = it },
                    label = { Text(Locales.string("col_paid")) },
                    leadingIcon = { Icon(Icons.Default.Payments, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Calculations feedback banners
            if (creditCalculated > 0.0) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CreditCard, contentDescription = null, tint = Color(0xFF1976D2))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${Locales.string("col_credit")}: ${String.format(Locale.US, "%.2f", creditCalculated)}",
                            color = Color(0xFF1976D2),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else if (isPaidFully) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF388E3C))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(Locales.string("is_fully_paid"), color = Color(0xFF388E3C), fontWeight = FontWeight.Bold)
                    }
                }
            } else if (debtCalculated > 0.0) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Error, contentDescription = null, tint = Color(0xFFD32F2F))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${Locales.string("col_debt")}: ${String.format(Locale.US, "%.2f", debtCalculated)}",
                            color = Color(0xFFD32F2F),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 5. Date & Time input selectors
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text(Locales.string("sort_date")) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.DateRange,
                            contentDescription = null,
                            modifier = Modifier.clickable {
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d -> date = "$y-${String.format("%02d", m + 1)}-${String.format("%02d", d)}" },
                                    calendar.get(Calendar.YEAR),
                                    calendar.get(Calendar.MONTH),
                                    calendar.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            }
                        )
                    },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it },
                    label = { Text(Locales.string("col_date_time")) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Schedule,
                            contentDescription = null,
                            modifier = Modifier.clickable {
                                TimePickerDialog(
                                    context,
                                    { _, h, min -> time = "${String.format("%02d", h)}:${String.format("%02d", min)}" },
                                    calendar.get(Calendar.HOUR_OF_DAY),
                                    calendar.get(Calendar.MINUTE),
                                    true
                                ).show()
                            }
                        )
                    },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // 6. Custom Fields added dynamically
            customFieldsKeys.forEach { key ->
                val currVal = customFieldsMap[key] ?: ""
                OutlinedTextField(
                    value = currVal,
                    onValueChange = { newVal ->
                        customFieldsMap = customFieldsMap.toMutableMap().apply { put(key, newVal) }
                    },
                    label = { Text(key) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // 7. Save / Submit Button
            Button(
                onClick = {
                    if (validationError) {
                        Toast.makeText(context, Locales.string("err_paid_greater"), Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val actionToRun: () -> Unit = {
                        Toast.makeText(context, if (transactionId == null) "Added successfully" else "Updated successfully", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }
                    val errToRun: (String) -> Unit = { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }

                    if (transactionId == null) {
                        viewModel.addTransaction(
                            customerName = customerName,
                            totalAmount = totalVal,
                            paidAmount = paidVal,
                            items = items,
                            date = date,
                            time = time,
                            additionalMap = customFieldsMap,
                            onSuccess = actionToRun,
                            onError = errToRun
                        )
                    } else {
                        viewModel.updateTransaction(
                            id = transactionId,
                            customerName = customerName,
                            totalAmount = totalVal,
                            paidAmount = paidVal,
                            items = items,
                            date = date,
                            time = time,
                            additionalMap = customFieldsMap,
                            onSuccess = actionToRun,
                            onError = errToRun
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(Locales.string("btn_save"), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    // Catalog item selector dialog invocation
    if (isCatalogOpen) {
        ProductCatalogSelectorDialog(
            products = products,
            categories = categories,
            onDismissRequest = { isCatalogOpen = false },
            onItemsSelected = { computedString, totalPrice ->
                items = computedString
                totalAmountInput = String.format(Locale.US, "%.2f", totalPrice)
                isCatalogOpen = false
            }
        )
    }
}
