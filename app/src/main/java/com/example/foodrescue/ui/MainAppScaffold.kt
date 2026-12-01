package com.example.foodrescue.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.foodrescue.ui.screens.*
import com.example.foodrescue.ui.viewmodel.FoodViewModel

sealed class Screen(val route: String, val title: String) {
    object Marketplace : Screen("marketplace", "Marketplace")
    object Reservations : Screen("reservations", "Reservations")
    object Locations : Screen("locations", "Locations")
    object Profile : Screen("profile", "Profile")
}

@Composable
fun MainAppScaffold(viewModel: FoodViewModel = viewModel()) {
    val currentUser by viewModel.currentUser.collectAsState()
    val authError by viewModel.authError.collectAsState()
    val activeOffers by viewModel.activeOffers.collectAsState()
    val businesses by viewModel.businesses.collectAsState()
    val reservations by viewModel.myReservations.collectAsState()
    val moneySaved by viewModel.moneySaved.collectAsState()

    var selectedTab by remember { mutableStateOf<String>("marketplace") }
    var selectedOfferId by remember { mutableStateOf<Long?>(null) }

    if (currentUser == null) {
        AuthScreen(
            onLogin = { email, pass -> viewModel.login(email, pass) },
            onRegister = { name, email, pass -> viewModel.register(name, email, pass) },
            authError = authError
        )
    } else {
        if (selectedOfferId != null) {
            val offer = activeOffers.find { it.offerId == selectedOfferId }
            OfferDetailScreen(
                offer = offer,
                onBack = { selectedOfferId = null },
                onReserve = { offerId -> viewModel.reserveOffer(offerId) }
            )
        } else {
            Scaffold(
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = selectedTab == "marketplace",
                            onClick = { selectedTab = "marketplace" },
                            icon = { Text("🛒") },
                            label = { Text("Marketplace") }
                        )
                        NavigationBarItem(
                            selected = selectedTab == "reservations",
                            onClick = { selectedTab = "reservations" },
                            icon = { Text("🎒") },
                            label = { Text("Reservations") }
                        )
                        NavigationBarItem(
                            selected = selectedTab == "locations",
                            onClick = { selectedTab = "locations" },
                            icon = { Text("📍") },
                            label = { Text("Locations") }
                        )
                        NavigationBarItem(
                            selected = selectedTab == "profile",
                            onClick = { selectedTab = "profile" },
                            icon = { Text("👤") },
                            label = { Text("Profile") }
                        )
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    when (selectedTab) {
                        "marketplace" -> MarketplaceScreen(
                            offers = activeOffers,
                            onSelectOffer = { offerId -> selectedOfferId = offerId }
                        )
                        "reservations" -> ReservationsScreen(
                            reservations = reservations,
                            onCancel = { id -> viewModel.cancelReservation(id) { _, _ -> } },
                            onCollect = { id -> viewModel.markCollected(id) }
                        )
                        "locations" -> LocationsScreen(businesses = businesses)
                        "profile" -> ProfileScreen(
                            user = currentUser,
                            moneySaved = moneySaved,
                            onLogout = { viewModel.logout() }
                        )
                    }
                }
            }
        }
    }
}
