package com.kenalan.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kenalan.app.data.AppContainer
import com.kenalan.app.ui.screens.auth.ActivateNfcScreen
import com.kenalan.app.ui.screens.auth.ActivateNfcViewModel
import com.kenalan.app.ui.screens.auth.ForgotPasswordScreen
import com.kenalan.app.ui.screens.auth.ForgotPasswordViewModel
import com.kenalan.app.ui.screens.auth.LoginScreen
import com.kenalan.app.ui.screens.auth.LoginViewModel
import com.kenalan.app.ui.screens.auth.SessionUiState
import com.kenalan.app.ui.screens.auth.SessionViewModel
import com.kenalan.app.ui.screens.auth.WelcomeScreen
import com.kenalan.app.ui.screens.home.MainShellScreen
import com.kenalan.app.ui.screens.settings.SettingsScreen
import com.kenalan.app.ui.screens.settings.SettingsViewModel

private val AUTH_ROUTES = setOf(
    Routes.WELCOME,
    Routes.LOGIN,
    Routes.FORGOT_PASSWORD,
    Routes.ACTIVATE_NFC,
    Routes.ACTIVATE_NFC_WITH_TOKEN
)

@Composable
fun KenalanNavHost(
    container: AppContainer,
    sessionViewModel: SessionViewModel,
    modifier: Modifier = Modifier
) {
    val sessionState by sessionViewModel.sessionState.collectAsStateWithLifecycle()

    if (sessionState is SessionUiState.Loading) {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        return
    }

    val navController = rememberNavController()
    val startDestination = if (sessionState is SessionUiState.Authenticated) {
        Routes.HOME
    } else {
        Routes.WELCOME
    }

    LaunchedEffect(sessionState) {
        val currentRoute = navController.currentBackStackEntry?.destination?.route
        when (sessionState) {
            is SessionUiState.Authenticated -> {
                if (currentRoute == null || currentRoute in AUTH_ROUTES) {
                    navController.navigate(Routes.HOME) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }

            SessionUiState.Unauthenticated -> {
                if (currentRoute != null && currentRoute !in AUTH_ROUTES) {
                    navController.navigate(Routes.WELCOME) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }

            SessionUiState.Loading -> Unit
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier.fillMaxSize()
    ) {
        composable(Routes.WELCOME) {
            WelcomeScreen(
                onLoginClick = { navController.navigate(Routes.LOGIN) },
                onActivateKeychainClick = { navController.navigate(Routes.ACTIVATE_NFC) }
            )
        }

        composable(Routes.LOGIN) {
            val loginVm: LoginViewModel = viewModel(
                factory = LoginViewModel.factory(container.authRepository)
            )
            LoginScreen(
                viewModel = loginVm,
                onBack = { navController.popBackStack() },
                onLoginSuccess = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onForgotPasswordClick = { navController.navigate(Routes.FORGOT_PASSWORD) },
                onActivateKeychainClick = { navController.navigate(Routes.ACTIVATE_NFC) }
            )
        }

        composable(Routes.FORGOT_PASSWORD) {
            val forgotVm: ForgotPasswordViewModel = viewModel(
                factory = ForgotPasswordViewModel.factory(container.authRepository)
            )
            ForgotPasswordScreen(
                viewModel = forgotVm,
                onBackToLogin = { navController.popBackStack() }
            )
        }

        composable(Routes.ACTIVATE_NFC) {
            val activateVm: ActivateNfcViewModel = viewModel(
                factory = ActivateNfcViewModel.factory(container.authRepository)
            )
            ActivateNfcScreen(
                viewModel = activateVm,
                onBack = { navController.popBackStack() },
                onGoToLogin = {
                    navController.navigate(Routes.LOGIN) {
                        launchSingleTop = true
                    }
                },
                onDirectSessionReady = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Routes.ACTIVATE_NFC_WITH_TOKEN,
            arguments = listOf(navArgument("token") { type = NavType.StringType })
        ) { entry ->
            val token = entry.arguments?.getString("token")
            val activateVm: ActivateNfcViewModel = viewModel(
                factory = ActivateNfcViewModel.factory(container.authRepository, token)
            )
            ActivateNfcScreen(
                viewModel = activateVm,
                onBack = { navController.popBackStack() },
                onGoToLogin = {
                    navController.navigate(Routes.LOGIN) {
                        launchSingleTop = true
                    }
                },
                onDirectSessionReady = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.HOME) {
            val authed = sessionState as? SessionUiState.Authenticated
            if (authed != null) {
                MainShellScreen(
                    userId = authed.userId,
                    initialProfile = authed.profile,
                    container = container,
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onProfileUpdated = sessionViewModel::updateProfileInSession
                )
            }
        }

        composable(Routes.SETTINGS) {
            val authed = sessionState as? SessionUiState.Authenticated
            val settingsVm: SettingsViewModel = viewModel(
                factory = SettingsViewModel.factory(container.settingsDataStore)
            )
            SettingsScreen(
                viewModel = settingsVm,
                email = authed?.email.orEmpty(),
                onBack = { navController.popBackStack() },
                onSignOut = {
                    sessionViewModel.signOut {
                        navController.navigate(Routes.WELCOME) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }
    }
}
