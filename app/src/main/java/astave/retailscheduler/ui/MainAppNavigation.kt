package astave.retailscheduler.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import astave.retailscheduler.ui.screens.CoverageScreen
import astave.retailscheduler.ui.screens.RosterScreen
import astave.retailscheduler.ui.screens.ScheduleDashboardScreen
import astave.retailscheduler.ui.screens.SettingsScreen
import astave.retailscheduler.ui.theme.ElectricIndigo
import astave.retailscheduler.ui.viewmodel.MainViewModel

enum class NavigationTab(val title: String, val icon: ImageVector) {
    SCHEDULE("Schedule", Icons.Default.DateRange),
    ROSTER("Roster", Icons.Default.Groups),
    COVERAGE("Coverage", Icons.Default.Rule),
    SETTINGS("Settings", Icons.Default.Settings)
}

@Composable
fun MainAppNavigation(viewModel: MainViewModel) {
    var selectedTab by remember { mutableStateOf(NavigationTab.SCHEDULE) }
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                NavigationTab.values().forEach { tab ->
                    val isSelected = selectedTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title, style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = ElectricIndigo,
                            selectedTextColor = ElectricIndigo,
                            indicatorColor = ElectricIndigo.copy(alpha = 0.15f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding)
        when (selectedTab) {
            NavigationTab.SCHEDULE -> ScheduleDashboardScreen(viewModel, uiState, modifier)
            NavigationTab.ROSTER -> RosterScreen(viewModel, uiState, modifier)
            NavigationTab.COVERAGE -> CoverageScreen(viewModel, uiState, modifier)
            NavigationTab.SETTINGS -> SettingsScreen(viewModel, uiState, modifier)
        }
    }
}
