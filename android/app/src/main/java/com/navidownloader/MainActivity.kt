package com.navidownloader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.navidownloader.ui.screens.AtlanScreen
import com.navidownloader.ui.screens.INaviScreen
import com.navidownloader.ui.screens.SettingsScreen
import com.navidownloader.ui.theme.*
import com.navidownloader.viewmodel.AtlanViewModel
import com.navidownloader.viewmodel.INaviViewModel
import com.navidownloader.viewmodel.SettingsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settingsVm: SettingsViewModel = viewModel()
            val amoledBlack by settingsVm.amoledBlack.collectAsState()

            NaviDownloaderTheme(amoledBlack = amoledBlack) {
                NaviApp(settingsVm)
            }
        }
    }
}

enum class NaviTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    INAVI("아이나비", Icons.Filled.Navigation, Icons.Outlined.Navigation),
    ATLAN("아틀란", Icons.Filled.Map, Icons.Outlined.Map),
    SETTINGS("설정", Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun NaviApp(settingsVm: SettingsViewModel) {
    var selectedTab by remember { mutableStateOf(NaviTab.INAVI) }
    val concurrentDownloads by settingsVm.concurrentDownloads.collectAsState()
    val amoledBlack by settingsVm.amoledBlack.collectAsState()

    val inaviVm: INaviViewModel = viewModel()
    val atlanVm: AtlanViewModel = viewModel()

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            NaviBottomBar(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(tween(300)) + scaleIn(
                        initialScale = 0.95f,
                        animationSpec = tween(300)
                    ) togetherWith fadeOut(tween(200))
                },
                label = "tabContent"
            ) { tab ->
                when (tab) {
                    NaviTab.INAVI -> INaviScreen(
                        vm = inaviVm,
                        concurrentDownloads = concurrentDownloads
                    )
                    NaviTab.ATLAN -> AtlanScreen(
                        vm = atlanVm,
                        concurrentDownloads = concurrentDownloads
                    )
                    NaviTab.SETTINGS -> SettingsScreen(
                        concurrentDownloads = concurrentDownloads,
                        onConcurrentChange = { settingsVm.setConcurrentDownloads(it) },
                        amoledBlack = amoledBlack,
                        onAmoledChange = { settingsVm.setAmoledBlack(it) }
                    )
                }
            }
        }
    }
}

@Composable
fun NaviBottomBar(
    selectedTab: NaviTab,
    onTabSelected: (NaviTab) -> Unit
) {
    NavigationBar(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(24.dp)),
        containerColor = NavyBlue.copy(alpha = 0.95f),
        tonalElevation = 0.dp
    ) {
        NaviTab.entries.forEach { tab ->
            val selected = selectedTab == tab
            val iconScale by animateFloatAsState(
                targetValue = if (selected) 1.1f else 1f,
                animationSpec = spring(Spring.DampingRatioMediumBouncy),
                label = "iconScale"
            )

            NavigationBarItem(
                selected = selected,
                onClick = { onTabSelected(tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        modifier = Modifier.size((24 * iconScale).dp)
                    )
                },
                label = {
                    Text(
                        tab.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = when (tab) {
                        NaviTab.INAVI -> AccentBlue
                        NaviTab.ATLAN -> AccentPurple
                        NaviTab.SETTINGS -> AccentCyan
                    },
                    selectedTextColor = when (tab) {
                        NaviTab.INAVI -> AccentBlue
                        NaviTab.ATLAN -> AccentPurple
                        NaviTab.SETTINGS -> AccentCyan
                    },
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted,
                    indicatorColor = when (tab) {
                        NaviTab.INAVI -> AccentBlue.copy(alpha = 0.15f)
                        NaviTab.ATLAN -> AccentPurple.copy(alpha = 0.15f)
                        NaviTab.SETTINGS -> AccentCyan.copy(alpha = 0.15f)
                    }
                )
            )
        }
    }
}
