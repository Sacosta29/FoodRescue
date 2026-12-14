package com.example.foodrescue.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.foodrescue.FoodRescueApp
import com.example.foodrescue.ui.screens.BrowseLocationsScreen
import com.example.foodrescue.ui.screens.HomeScreen
import com.example.foodrescue.ui.screens.LoginScreen
import com.example.foodrescue.ui.screens.OfferDetailScreen
import com.example.foodrescue.ui.screens.ProfileScreen
import com.example.foodrescue.ui.screens.ReservationsScreen
import com.example.foodrescue.ui.screens.SignUpScreen
import com.example.foodrescue.ui.screens.SplashLoadingScreen
import com.example.foodrescue.ui.viewmodel.ProfileViewModel
import kotlinx.coroutines.flow.first

/**
 * Top-level sealed class representing bottom navigation bar items.
 */
sealed class NavigationItem(
    val route: String,
    val title: String,
    val selectedIcon: @Composable () -> Unit,
    val unselectedIcon: @Composable () -> Unit
) {
    object Home : NavigationItem(
        route = "home",
        title = "Home",
        selectedIcon = { Icon(Icons.Default.Home, contentDescription = "Home") },
        unselectedIcon = { Icon(Icons.Outlined.Home, contentDescription = "Home") }
    )

    object Browse : NavigationItem(
        route = "browse",
        title = "Browse",
        selectedIcon = { Icon(Icons.Default.Search, contentDescription = "Browse") },
        unselectedIcon = { Icon(Icons.Outlined.Search, contentDescription = "Browse") }
    )

    object Reservations : NavigationItem(
        route = "reservations",
        title = "Reservations",
        selectedIcon = { Icon(Icons.Default.ShoppingBag, contentDescription = "Reservations") },
        unselectedIcon = { Icon(Icons.Outlined.ShoppingBag, contentDescription = "Reservations") }
    )

    object Profile : NavigationItem(
        route = "profile",
        title = "Profile",
        selectedIcon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
        unselectedIcon = { Icon(Icons.Outlined.Person, contentDescription = "Profile") }
    )
}

/**
 * Main application scaffold with Navigation Compose controller, bottom navigation bar,
 * authentication flow, and session checking on startup.
 */
@Composable
fun MainAppScaffold() {
    val context = LocalContext.current
    val app = context.applicationContext as FoodRescueApp
    val sessionManager = app.sessionManager

    // Initial destination determined asynchronously by checking saved userId in DataStore
    var startDestination by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val savedUserId = sessionManager.userId.first()
        startDestination = if (savedUserId != null) NavigationItem.Home.route else "login"
    }

    // Show a brief loading splash screen while checking DataStore session
    if (startDestination == null) {
        SplashLoadingScreen()
        return
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val navigationItems = listOf(
        NavigationItem.Home,
        NavigationItem.Browse,
        NavigationItem.Reservations,
        NavigationItem.Profile
    )

    // Show bottom bar only for top-level navigation routes when logged in
    val showBottomBar = currentRoute in navigationItems.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    navigationItems.forEach { item ->
                        val isSelected = currentRoute == item.route
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                if (currentRoute != item.route) {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                if (isSelected) item.selectedIcon() else item.unselectedIcon()
                            },
                            label = { Text(item.title) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination!!,
            modifier = Modifier.padding(innerPadding)
        ) {
            // Login destination
            composable("login") {
                LoginScreen(
                    onNavigateToSignUp = {
                        navController.navigate("signup")
                    },
                    onLoginSuccess = {
                        navController.navigate(NavigationItem.Home.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            // Sign Up destination
            composable("signup") {
                SignUpScreen(
                    onNavigateToLogin = {
                        navController.navigate("login") {
                            popUpTo("login") { inclusive = true }
                        }
                    },
                    onSignUpSuccess = {
                        navController.navigate(NavigationItem.Home.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            // Home screen
            composable(NavigationItem.Home.route) {
                HomeScreen(
                    onOfferClick = { offerId ->
                        navController.navigate("offer/$offerId")
                    }
                )
            }

            // Real Browse Locations screen (connected to Room, FusedLocation, and Filters)
            composable(NavigationItem.Browse.route) {
                BrowseLocationsScreen(
                    onOfferClick = { offerId ->
                        navController.navigate("offer/$offerId")
                    }
                )
            }

            // Real Reservations screen (connected to Room database)
            composable(NavigationItem.Reservations.route) {
                ReservationsScreen()
            }

            // Real Profile screen (connected to Room database and SessionManager)
            composable(NavigationItem.Profile.route) {
                val profileViewModel: ProfileViewModel = viewModel()
                val user by profileViewModel.user.collectAsState()
                val moneySaved by profileViewModel.moneySaved.collectAsState()

                ProfileScreen(
                    user = user,
                    moneySaved = moneySaved,
                    onLogout = {
                        profileViewModel.logout {
                            navController.navigate("login") {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    },
                    onSavePreferences = { dietary, categories, from, to ->
                        profileViewModel.updatePreferences(dietary, categories, from, to)
                    }
                )
            }

            // Real Offer Detail destination route "offer/{offerId}"
            composable(
                route = "offer/{offerId}",
                arguments = listOf(
                    navArgument("offerId") { type = NavType.LongType }
                )
            ) {
                OfferDetailScreen(
                    onBackClick = { navController.popBackStack() },
                    onNavigateToReservations = {
                        navController.navigate(NavigationItem.Reservations.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    }
}
