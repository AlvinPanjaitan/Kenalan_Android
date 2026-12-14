package com.kenalan.app.ui.screens.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kenalan.app.data.AppContainer
import com.kenalan.app.domain.model.UserProfile
import com.kenalan.app.ui.components.KenalanEmptyState
import com.kenalan.app.ui.navigation.MainTab
import com.kenalan.app.ui.screens.map.MapTabScreen
import com.kenalan.app.ui.screens.map.MapTabViewModel
import com.kenalan.app.ui.screens.profile.ProfileTabScreen
import com.kenalan.app.ui.screens.profile.ProfileTabViewModel

@Composable
fun MainShellScreen(
    userId: String,
    initialProfile: UserProfile?,
    container: AppContainer,
    onOpenSettings: () -> Unit,
    onProfileUpdated: (UserProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    val shellViewModel: MainShellViewModel = viewModel(
        key = "main_shell_$userId",
        factory = MainShellViewModel.factory(userId, container.profileRepository)
    )
    val pendingPingCount by shellViewModel.pendingPingCount.collectAsStateWithLifecycle()
    var selectedTabName by rememberSaveable { mutableStateOf(MainTab.MAP.name) }
    val selectedTab = MainTab.entries.firstOrNull { it.name == selectedTabName } ?: MainTab.MAP

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                MainTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            selectedTabName = tab.name
                            if (tab == MainTab.MUTUALAN) {
                                shellViewModel.refreshPendingPingCount()
                            }
                        },
                        icon = {
                            if (tab == MainTab.MUTUALAN && pendingPingCount > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge {
                                            Text(
                                                text = if (pendingPingCount > 9) {
                                                    "9+"
                                                } else {
                                                    pendingPingCount.toString()
                                                }
                                            )
                                        }
                                    }
                                ) {
                                    Icon(imageVector = tab.icon, contentDescription = tab.label)
                                }
                            } else {
                                Icon(imageVector = tab.icon, contentDescription = tab.label)
                            }
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            when (selectedTab) {
                MainTab.MAP -> {
                    val mapVm: MapTabViewModel = viewModel(
                        key = "map_tab_$userId",
                        factory = MapTabViewModel.factory(
                            userId = userId,
                            stampRepository = container.stampRepository,
                            locationContextRepository = container.locationContextRepository,
                            settingsDataStore = container.settingsDataStore
                        )
                    )
                    MapTabScreen(
                        currentUserId = userId,
                        currentProfile = initialProfile,
                        viewModel = mapVm,
                        onOpenProfileTab = { selectedTabName = MainTab.PROFILE.name },
                        onOpenStampThread = { stamp -> mapVm.inspectStampLocation(stamp) },
                        onOpenUserProfile = { }
                    )
                }

                MainTab.EXPLORE -> TabSectionFrame(
                    title = "Explore",
                    subtitle = "Temukan teman baru sesuai status & fakultas",
                    icon = Icons.Rounded.Explore,
                    emptyTitle = "Rekomendasi Teman Kampus",
                    emptySubtitle = "Daftar mahasiswa yang terbuka untuk diajak mutualan akan tampil di tab ini."
                )

                MainTab.MUTUALAN -> TabSectionFrame(
                    title = "Mutualan",
                    subtitle = "PING masuk, PING terkirim, dan daftar koneksi",
                    icon = Icons.Rounded.AutoAwesome,
                    emptyTitle = if (pendingPingCount > 0) {
                        "Ada $pendingPingCount PING masuk menunggu"
                    } else {
                        "Koneksi & PING"
                    },
                    emptySubtitle = "Kelola permintaan PING masuk, pantau PING terkirim, dan lihat daftar mutualan di tab ini."
                )

                MainTab.PROFILE -> {
                    val profileVm: ProfileTabViewModel = viewModel(
                        key = "profile_tab_$userId",
                        factory = ProfileTabViewModel.factory(
                            userId = userId,
                            profileRepository = container.profileRepository,
                            initialProfile = initialProfile
                        )
                    )
                    ProfileTabScreen(
                        viewModel = profileVm,
                        onOpenSettings = onOpenSettings,
                        onProfileUpdated = onProfileUpdated
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TabSectionFrame(
    title: String,
    subtitle: String,
    icon: ImageVector,
    emptyTitle: String,
    emptySubtitle: String
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            KenalanEmptyState(
                icon = icon,
                title = emptyTitle,
                subtitle = emptySubtitle
            )
        }
    }
}
