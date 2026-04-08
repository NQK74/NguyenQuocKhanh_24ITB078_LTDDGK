package com.example.androidgk.presentation.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.androidgk.data.models.ManagedUser
import com.example.androidgk.presentation.ui.screens.*
import com.example.androidgk.presentation.viewmodels.AuthViewModel
import com.example.androidgk.presentation.viewmodels.UserManagementViewModel
import com.google.gson.Gson

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Register : Screen("register")
    object UserList : Screen("users")
    object UserAdd : Screen("user_add")
    object UserEdit : Screen("user_edit/{userJson}") {
        fun createRoute(user: ManagedUser): String {
            return "user_edit/${Uri.encode(Gson().toJson(user))}"
        }
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel()
    val userManagementViewModel: UserManagementViewModel = viewModel()
    val authUiState by authViewModel.uiState.collectAsState()

    NavHost(
        navController = navController,
        startDestination = if (authUiState.isLoggedIn) Screen.UserList.route else Screen.Login.route
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                viewModel = authViewModel,
                onLoginSuccess = {
                    navController.navigate(Screen.UserList.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                viewModel = authViewModel,
                onRegisterSuccess = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Register.route) { inclusive = true }
                    }
                },
                onNavigateToLogin = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.UserList.route) {
            UserListScreen(
                viewModel = userManagementViewModel,
                currentUserId = authUiState.user?.id ?: "",
                currentUsername = authUiState.user?.username ?: "",
                currentUserRole = authUiState.user?.role ?: "user",
                currentUserFilePath = authUiState.user?.filePath ?: "",
                onAddUser = {
                    navController.navigate(Screen.UserAdd.route)
                },
                onEditUser = { user ->
                    navController.navigate(Screen.UserEdit.createRoute(user))
                },
                onEditMyAccount = { user ->
                    navController.navigate(Screen.UserEdit.createRoute(user))
                },
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(route = Screen.UserAdd.route) {
            UserAddEditScreen(
                viewModel = userManagementViewModel,
                user = null,
                onUserSaved = {
                    authViewModel.refreshCurrentUser()
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.UserEdit.route,
            arguments = listOf(
                navArgument("userJson") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val userJson = backStackEntry.arguments?.getString("userJson")
            val user = if (!userJson.isNullOrEmpty()) {
                try {
                    Gson().fromJson(Uri.decode(userJson), ManagedUser::class.java)
                } catch (e: Exception) {
                    null
                }
            } else {
                null
            }

            UserAddEditScreen(
                viewModel = userManagementViewModel,
                user = user,
                canEditRole = authUiState.user?.role == "admin",
                onUserSaved = {
                    authViewModel.refreshCurrentUser()
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
