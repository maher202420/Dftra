package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.DaftraViewModel
import com.example.ui.DaftraViewModelFactory
import com.example.ui.theme.DaftraTheme
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.TransactionFormScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            // Get Application & Repository instances
            val app = application as DaftraApplication
            val repo = app.repository

            // Initialize ViewModel via our customized factory
            val factory = DaftraViewModelFactory(app, repo)
            val viewModel: DaftraViewModel = viewModel(factory = factory)

            // Dynamic Styling State observed in real-time
            val settingsState by viewModel.settings.collectAsState()
            val primaryColor = settingsState?.primaryColor ?: "#1A237E"
            val secondaryColor = settingsState?.secondaryColor ?: "#FFD700"
            val backgroundColor = settingsState?.backgroundColor ?: "#FFFFFF"

            // Central Navigation Control
            val navController = rememberNavController()

            DaftraTheme(
                primaryHex = primaryColor,
                secondaryHex = secondaryColor,
                bgHex = backgroundColor
            ) {
                NavHost(
                    navController = navController,
                    startDestination = "login"
                ) {
                    // 1. Authorization Login Endpoint
                    composable("login") {
                        LoginScreen(
                            viewModel = viewModel,
                            onLoginSuccess = {
                                navController.navigate("dashboard") {
                                    popUpTo("login") { inclusive = true }
                                }
                            }
                        )
                    }

                    // 2. Central Accounts Ledger Dashboard
                    composable("dashboard") {
                        DashboardScreen(
                            viewModel = viewModel,
                            onNavigateToAddEdit = { txId ->
                                if (txId != null) {
                                    navController.navigate("form/$txId")
                                } else {
                                    navController.navigate("form/new")
                                }
                            },
                            onNavigateToAdmin = {
                                navController.navigate("admin")
                            },
                            onLogout = {
                                viewModel.logout()
                                navController.navigate("login") {
                                    popUpTo("dashboard") { inclusive = true }
                                }
                            }
                        )
                    }

                    // 3. Admin Control Board
                    composable("admin") {
                        AdminScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // 4. Formula Ledger Inputs (Add / Edit) Page
                    composable(
                        route = "form/{txId}",
                        arguments = listOf(navArgument("txId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val txIdParam = backStackEntry.arguments?.getString("txId")
                        val cleanTxId = if (txIdParam == "new") null else txIdParam?.toLongOrNull()

                        TransactionFormScreen(
                            viewModel = viewModel,
                            transactionId = cleanTxId,
                            onDismiss = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
