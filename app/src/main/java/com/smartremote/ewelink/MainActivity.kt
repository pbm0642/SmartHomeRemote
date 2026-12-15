package com.smartremote.ewelink

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.smartremote.ewelink.ui.AppScreen
import com.smartremote.ewelink.ui.HomeScreen
import com.smartremote.ewelink.ui.HomeTab
import com.smartremote.ewelink.ui.LanScreen
import com.smartremote.ewelink.ui.MainViewModel
import com.smartremote.ewelink.ui.MineScreen
import com.smartremote.ewelink.ui.RemoteScreen
import com.smartremote.ewelink.ui.theme.EwelinkBlue
import com.smartremote.ewelink.ui.theme.EwelinkTextSecondary
import com.smartremote.ewelink.ui.theme.SmartHomeRemoteTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SmartHomeRemoteTheme {
                val currentScreen by viewModel.currentScreen.collectAsState()
                val currentTab by viewModel.currentTab.collectAsState()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(Unit) {
                    viewModel.toastMessage.collect { msg ->
                        snackbarHostState.showSnackbar(msg)
                    }
                }

                // System back inside TV Remote returns directly to eWeLink Home
                BackHandler(enabled = currentScreen == AppScreen.REMOTE) {
                    viewModel.returnToEwelinkHome()
                }

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (currentScreen == AppScreen.HOME) {
                            NavigationBar(containerColor = Color.White) {
                                val itemColors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EwelinkBlue,
                                    selectedTextColor = EwelinkBlue,
                                    unselectedIconColor = EwelinkTextSecondary,
                                    unselectedTextColor = EwelinkTextSecondary,
                                    indicatorColor = Color(0xFFEBF2FE)
                                )
                                NavigationBarItem(
                                    selected = currentTab == HomeTab.DEVICES,
                                    onClick = { viewModel.selectTab(HomeTab.DEVICES) },
                                    icon = { Icon(Icons.Rounded.Home, contentDescription = "首页") },
                                    label = { Text("首页") },
                                    colors = itemColors
                                )
                                NavigationBarItem(
                                    selected = currentTab == HomeTab.LAN,
                                    onClick = { viewModel.selectTab(HomeTab.LAN) },
                                    icon = { Icon(Icons.Rounded.Wifi, contentDescription = "局域网") },
                                    label = { Text("局域网") },
                                    colors = itemColors
                                )
                                NavigationBarItem(
                                    selected = currentTab == HomeTab.MINE,
                                    onClick = { viewModel.selectTab(HomeTab.MINE) },
                                    icon = { Icon(Icons.Rounded.Person, contentDescription = "我的") },
                                    label = { Text("我的") },
                                    colors = itemColors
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
                        when (currentScreen) {
                            AppScreen.REMOTE -> RemoteScreen(viewModel)
                            AppScreen.HOME -> when (currentTab) {
                                HomeTab.DEVICES -> HomeScreen(viewModel)
                                HomeTab.LAN -> LanScreen(viewModel)
                                HomeTab.MINE -> MineScreen(viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}
