package com.tfg.redguardiana.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.tfg.redguardiana.MainViewModel
import com.tfg.redguardiana.ui.components.BottomNavigationBar
import com.tfg.redguardiana.ui.MapScreen
import com.tfg.redguardiana.ui.screens.ProfileScreen
import com.tfg.redguardiana.ui.screens.ReportsScreen
import com.tfg.redguardiana.ui.screens.SosScreen

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = { BottomNavigationBar(navController = navController) }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "map",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("map") {
                MapScreen(viewModel = viewModel)
            }
            composable("sos") {
                SosScreen(viewModel = viewModel, navController = navController)
            }
            composable("reports") {
                ReportsScreen(viewModel = viewModel)
            }
            composable("profile") {
                ProfileScreen(viewModel = viewModel)
            }
        }
    }
}
