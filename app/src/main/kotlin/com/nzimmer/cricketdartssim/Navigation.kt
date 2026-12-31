package com.nzimmer.cricketdartssim

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nzimmer.cricketdartssim.ui.CricketViewModel
import com.nzimmer.cricketdartssim.ui.screens.AdvisorScreen
import com.nzimmer.cricketdartssim.ui.screens.PlayBotScreen
import com.nzimmer.cricketdartssim.ui.screens.PlaybookScreen
import com.nzimmer.cricketdartssim.ui.screens.SimulatorScreen
import com.nzimmer.cricketdartssim.ui.theme.CardDark
import com.nzimmer.cricketdartssim.ui.theme.SurfaceDark

private data class NavTab(
    val label: String,
    val icon: ImageVector
)

@Composable
fun MainNavigation(cricketViewModel: CricketViewModel = viewModel()) {
    val tabs = listOf(
        NavTab("Advisor", Icons.Default.AutoAwesome),
        NavTab("VS Bot", Icons.Default.SportsEsports),
        NavTab("Simulator", Icons.Default.Analytics),
        NavTab("Playbook", Icons.AutoMirrored.Filled.MenuBook)
    )
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        containerColor = SurfaceDark,
        bottomBar = {
            NavigationBar(containerColor = CardDark) {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> AdvisorScreen(cricketViewModel, onPlayBot = { selectedTab = 1 })
                1 -> PlayBotScreen(cricketViewModel)
                2 -> SimulatorScreen(cricketViewModel)
                3 -> PlaybookScreen(cricketViewModel)
            }
        }
    }
}
