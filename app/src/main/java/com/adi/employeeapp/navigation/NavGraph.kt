package com.adi.employeeapp.navigation

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.adi.employeeapp.ui.theme.AddEditScreen
import com.adi.employeeapp.ui.theme.DetailScreen
import com.adi.employeeapp.ui.theme.EmployeeListScreen
import com.adi.employeeapp.ui.theme.LoginScreen
import com.adi.employeeapp.util.Result
import com.adi.employeeapp.viewmodel.AuthViewModel
import com.adi.employeeapp.viewmodel.EmployeeViewModel

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object EmployeeList : Screen("employee_list")
    object AddEdit : Screen("add_edit/{employeeId}") {
        fun pass(id: Int = -1) = "add_edit/$id"
    }
    object Detail : Screen("detail/{employeeId}") {
        fun pass(id: Int) = "detail/$id"
    }
}

@Composable
fun AppNavGraph() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val authViewModel: AuthViewModel = viewModel()
    val employeeViewModel: EmployeeViewModel = viewModel()

    val isLoggedIn by authViewModel.isLoggedIn.collectAsState()

    // Show exit confirmation on back press at EmployeeList
    var showExitDialog by remember { mutableStateOf(false) }

    // Handle auth state changes (logout / 401) → navigate to login
    LaunchedEffect(isLoggedIn) {
        if (!isLoggedIn && navController.currentDestination?.route != Screen.Login.route) {
            navController.navigate(Screen.Login.route) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = if (isLoggedIn) Screen.EmployeeList.route else Screen.Login.route
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                authViewModel = authViewModel,
                onLoginSuccess = {
                    authViewModel.refreshAuthState()
                    navController.navigate(Screen.EmployeeList.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.EmployeeList.route) {
            // BackHandler untuk konfirmasi keluar dari aplikasi
            BackHandler {
                showExitDialog = true
            }

            if (showExitDialog) {
                AlertDialog(
                    onDismissRequest = { showExitDialog = false },
                    title = { Text("Konfirmasi") },
                    text = { Text("Keluar dari aplikasi?") },
                    confirmButton = {
                        TextButton(onClick = {
                            showExitDialog = false
                            (context as? Activity)?.finish()
                        }) {
                            Text("Ya")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showExitDialog = false }) {
                            Text("Tidak")
                        }
                    }
                )
            }

            // Observe logout state for UI feedback
            val logoutState by authViewModel.logoutState.collectAsState()
            LaunchedEffect(logoutState) {
                when (logoutState) {
                    is Result.Success -> {
                        authViewModel.refreshAuthState()
                        authViewModel.resetLogoutState()
                    }
                    else -> {}
                }
            }

            EmployeeListScreen(
                employeeViewModel = employeeViewModel,
                onAddClick = {
                    navController.navigate(Screen.AddEdit.pass())
                },
                onDetailClick = { employeeId ->
                    navController.navigate(Screen.Detail.pass(employeeId))
                },
                onLogout = {
                    authViewModel.logout()
                }
            )
        }
        composable(
            route = Screen.AddEdit.route,
            arguments = listOf(navArgument("employeeId") { type = NavType.IntType; defaultValue = -1 })
        ) { backStackEntry ->
            val employeeId = backStackEntry.arguments?.getInt("employeeId") ?: -1
            AddEditScreen(
                employeeViewModel = employeeViewModel,
                employeeId = employeeId,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Screen.Detail.route,
            arguments = listOf(navArgument("employeeId") { type = NavType.IntType })
        ) { backStackEntry ->
            val employeeId = backStackEntry.arguments?.getInt("employeeId") ?: 0
            DetailScreen(
                employeeId = employeeId,
                employeeViewModel = employeeViewModel,
                onEditClick = { id ->
                    navController.navigate(Screen.AddEdit.pass(id))
                },
                onBack = { navController.popBackStack() }
            )
        }
    }
}
