package com.kenalan.app.ui.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kenalan.app.R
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
import com.kenalan.app.ui.screens.history.StampHistoryScreen
import com.kenalan.app.ui.screens.history.StampHistoryViewModel
import com.kenalan.app.ui.screens.home.MainShellScreen
import com.kenalan.app.ui.screens.profile.EditProfileScreen
import com.kenalan.app.ui.screens.profile.EditProfileViewModel
import com.kenalan.app.ui.screens.profile.UserProfileScreen
import com.kenalan.app.ui.screens.profile.UserProfileViewModel
import com.kenalan.app.ui.screens.settings.SettingsScreen
import com.kenalan.app.ui.screens.settings.SettingsViewModel
import com.kenalan.app.ui.screens.thread.StampThreadScreen
import com.kenalan.app.ui.screens.thread.StampThreadViewModel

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
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_kenalan),
                        contentDescription = "Logo Kenalan",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(24.dp))
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.5.dp
                    )
                }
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
                    currentProfile = authed.profile,
                    container = container,
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onOpenEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                    onOpenStampThread = { stampId -> navController.navigate(Routes.stampThread(stampId)) },
                    onOpenStampHistory = { uid -> navController.navigate(Routes.stampHistory(uid)) },
                    onOpenUserProfile = { uid ->
                        if (uid != authed.userId) {
                            navController.navigate(Routes.userProfile(uid))
                        }
                    },
                    onProfileUpdated = sessionViewModel::updateProfileInSession
                )
            }
        }

        composable(Routes.SETTINGS) {
            val authed = sessionState as? SessionUiState.Authenticated
            if (authed != null) {
                val settingsVm: SettingsViewModel = viewModel(
                    key = "settings_${authed.userId}",
                    factory = SettingsViewModel.factory(
                        userId = authed.userId,
                        settingsDataStore = container.settingsDataStore,
                        authRepository = container.authRepository,
                        socialRepository = container.socialRepository
                    )
                )
                SettingsScreen(
                    viewModel = settingsVm,
                    email = authed.email,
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

        composable(Routes.EDIT_PROFILE) {
            val authed = sessionState as? SessionUiState.Authenticated
            if (authed != null) {
                val editVm: EditProfileViewModel = viewModel(
                    key = "edit_profile_${authed.userId}",
                    factory = EditProfileViewModel.factory(
                        userId = authed.userId,
                        profileRepository = container.profileRepository,
                        stampRepository = container.stampRepository
                    )
                )
                EditProfileScreen(
                    viewModel = editVm,
                    onBack = { navController.popBackStack() },
                    onSaved = { updated ->
                        sessionViewModel.updateProfileInSession(updated)
                        navController.popBackStack()
                    }
                )
            }
        }

        composable(
            route = Routes.STAMP_THREAD,
            arguments = listOf(navArgument("stampId") { type = NavType.StringType })
        ) { entry ->
            val authed = sessionState as? SessionUiState.Authenticated
            val stampId = entry.arguments?.getString("stampId").orEmpty()
            if (authed != null && stampId.isNotBlank()) {
                val threadVm: StampThreadViewModel = viewModel(
                    key = "thread_$stampId",
                    factory = StampThreadViewModel.factory(
                        stampId = stampId,
                        currentUserId = authed.userId,
                        stampRepository = container.stampRepository
                    )
                )
                StampThreadScreen(
                    currentUserId = authed.userId,
                    viewModel = threadVm,
                    onBack = { navController.popBackStack() },
                    onDeleted = { navController.popBackStack() },
                    onOpenUserProfile = { uid ->
                        if (uid != authed.userId) {
                            navController.navigate(Routes.userProfile(uid))
                        }
                    }
                )
            }
        }

        composable(
            route = Routes.STAMP_HISTORY,
            arguments = listOf(navArgument("userId") { type = NavType.StringType })
        ) { entry ->
            val authed = sessionState as? SessionUiState.Authenticated
            val targetId = entry.arguments?.getString("userId").orEmpty()
            if (authed != null && targetId.isNotBlank()) {
                val historyVm: StampHistoryViewModel = viewModel(
                    key = "history_$targetId",
                    factory = StampHistoryViewModel.factory(
                        targetUserId = targetId,
                        currentUserId = authed.userId,
                        profileRepository = container.profileRepository,
                        stampRepository = container.stampRepository
                    )
                )
                StampHistoryScreen(
                    viewModel = historyVm,
                    onBack = { navController.popBackStack() },
                    onOpenThread = { stamp ->
                        navController.navigate(Routes.stampThread(stamp.id))
                    }
                )
            }
        }

        composable(
            route = Routes.USER_PROFILE,
            arguments = listOf(navArgument("userId") { type = NavType.StringType })
        ) { entry ->
            val authed = sessionState as? SessionUiState.Authenticated
            val targetId = entry.arguments?.getString("userId").orEmpty()
            if (authed != null && targetId.isNotBlank()) {
                val visitorVm: UserProfileViewModel = viewModel(
                    key = "user_profile_$targetId",
                    factory = UserProfileViewModel.factory(
                        targetUserId = targetId,
                        currentUserId = authed.userId,
                        profileRepository = container.profileRepository,
                        socialRepository = container.socialRepository,
                        stampRepository = container.stampRepository
                    )
                )
                UserProfileScreen(
                    viewModel = visitorVm,
                    onBack = { navController.popBackStack() },
                    onOpenStampHistory = { uid ->
                        navController.navigate(Routes.stampHistory(uid))
                    }
                )
            }
        }
    }
}
