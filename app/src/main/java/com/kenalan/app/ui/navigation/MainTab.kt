package com.kenalan.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.ui.graphics.vector.ImageVector

enum class MainTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    MAP("tab_map", "Map", Icons.Rounded.LocationOn),
    EXPLORE("tab_explore", "Explore", Icons.Rounded.Explore),
    MUTUALAN("tab_mutualan", "Mutualan", Icons.Rounded.AutoAwesome),
    PROFILE("tab_profile", "Profile", Icons.Rounded.Person)
}
