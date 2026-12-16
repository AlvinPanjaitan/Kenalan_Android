package com.kenalan.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.ui.graphics.vector.ImageVector

enum class MainTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    MAP("tab_map", "Map", Icons.Outlined.LocationOn),
    EXPLORE("tab_explore", "Explore", Icons.Outlined.Explore),
    MUTUALAN("tab_mutualan", "Mutualan", Icons.Outlined.AutoAwesome),
    PROFILE("tab_profile", "Profile", Icons.Outlined.PersonOutline)
}
