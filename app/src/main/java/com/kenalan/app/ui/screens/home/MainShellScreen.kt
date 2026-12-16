package com.kenalan.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kenalan.app.data.AppContainer
import com.kenalan.app.domain.model.UserProfile
import com.kenalan.app.ui.navigation.MainTab
import com.kenalan.app.ui.screens.explore.ExploreTabScreen
import com.kenalan.app.ui.screens.explore.ExploreViewModel
import com.kenalan.app.ui.screens.map.MapTabScreen
import com.kenalan.app.ui.screens.map.MapTabViewModel
import com.kenalan.app.ui.screens.mutualan.MutualanTabScreen
import com.kenalan.app.ui.screens.mutualan.MutualanViewModel
import com.kenalan.app.ui.screens.profile.ProfileTabScreen
import com.kenalan.app.ui.screens.profile.ProfileTabViewModel
import com.kenalan.app.ui.theme.BlushDefault

@Composable
fun MainShellScreen(
    userId: String,
    currentProfile: UserProfile?,
    container: AppContainer,
    onOpenSettings: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenStampThread: (String) -> Unit,
    onOpenStampHistory: (String) -> Unit,
    onOpenUserProfile: (String) -> Unit,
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
            KenalanBottomNavBar(
                selectedTab = selectedTab,
                pendingPingCount = pendingPingCount,
                onSelectTab = { tab ->
                    selectedTabName = tab.name
                    if (tab == MainTab.MUTUALAN) {
                        shellViewModel.refreshPendingPingCount()
                    }
                }
            )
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
                        currentProfile = currentProfile,
                        viewModel = mapVm,
                        onOpenProfileTab = { selectedTabName = MainTab.PROFILE.name },
                        onOpenStampThread = { stamp -> onOpenStampThread(stamp.id) },
                        onOpenUserProfile = onOpenUserProfile
                    )
                }

                MainTab.EXPLORE -> {
                    val exploreVm: ExploreViewModel = viewModel(
                        key = "explore_tab_$userId",
                        factory = ExploreViewModel.factory(
                            currentUserId = userId,
                            socialRepository = container.socialRepository,
                            profileRepository = container.profileRepository,
                            stampRepository = container.stampRepository
                        )
                    )
                    ExploreTabScreen(
                        currentProfile = currentProfile,
                        viewModel = exploreVm,
                        onOpenUserProfile = onOpenUserProfile,
                        onProfileUpdated = onProfileUpdated
                    )
                }

                MainTab.MUTUALAN -> {
                    val mutualanVm: MutualanViewModel = viewModel(
                        key = "mutualan_tab_$userId",
                        factory = MutualanViewModel.factory(
                            currentUserId = userId,
                            socialRepository = container.socialRepository
                        )
                    )
                    MutualanTabScreen(
                        viewModel = mutualanVm,
                        onOpenUserProfile = onOpenUserProfile,
                        onOpenExploreTab = { selectedTabName = MainTab.EXPLORE.name },
                        onPendingCountChanged = shellViewModel::updatePendingPingCount
                    )
                }

                MainTab.PROFILE -> {
                    val profileVm: ProfileTabViewModel = viewModel(
                        key = "profile_tab_$userId",
                        factory = ProfileTabViewModel.factory(
                            userId = userId,
                            profileRepository = container.profileRepository,
                            initialProfile = currentProfile
                        )
                    )
                    LaunchedEffect(currentProfile) {
                        profileVm.syncProfile(currentProfile)
                    }
                    ProfileTabScreen(
                        viewModel = profileVm,
                        onOpenEditProfile = onOpenEditProfile,
                        onOpenMutualanTab = { selectedTabName = MainTab.MUTUALAN.name },
                        onOpenStampHistory = { onOpenStampHistory(userId) },
                        onOpenSettings = onOpenSettings,
                        onProfileUpdated = onProfileUpdated
                    )
                }
            }
        }
    }
}

@Composable
private fun KenalanBottomNavBar(
    selectedTab: MainTab,
    pendingPingCount: Int,
    onSelectTab: (MainTab) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val tint = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelectTab(tab) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .width(38.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = tint,
                                    modifier = Modifier.size(if (isSelected) 24.dp else 22.dp)
                                )
                                if (tab == MainTab.MUTUALAN && pendingPingCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 7.dp, y = (-4).dp)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(BlushDefault),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (pendingPingCount > 9) "9+" else pendingPingCount.toString(),
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Text(
                                text = tab.label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = tint
                            )
                        }
                    }
                }
            }
        }
    }
}
