package com.example.foodrescue.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.foodrescue.data.Categories
import com.example.foodrescue.data.OfferWithBusiness
import com.example.foodrescue.ui.viewmodel.HomeViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Main Home Screen Composable.
 * Displays category filter chips, dietary preference filtering banner with Show All toggle,
 * featured offers horizontal row, active offers vertical list, and friendly empty state.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOfferClick: (Long) -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val filteredOffers by viewModel.filteredOffers.collectAsState()
    val featuredOffers by viewModel.featuredOffers.collectAsState()
    val userDietaryPrefs by viewModel.userDietaryPrefs.collectAsState()
    val showAllOffers by viewModel.showAllOffers.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("FoodRescue", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("🌱", fontSize = 18.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // 1. Welcome Banner
            item {
                HomeBanner()
            }

            // 2. Dietary Filter Banner (Requirement 3)
            if (userDietaryPrefs.isNotEmpty()) {
                item {
                    DietaryFilterBanner(
                        userDietaryPrefs = userDietaryPrefs,
                        showAllOffers = showAllOffers,
                        onToggleShowAll = { viewModel.toggleShowAllOffers() }
                    )
                }
            }

            // 3. Category Filter Chips Row
            item {
                CategoryFilterChips(
                    categories = Categories.all,
                    selectedCategory = selectedCategory,
                    onCategorySelected = { category ->
                        viewModel.toggleCategoryFilter(category)
                    }
                )
            }

            // 4. Featured Offers Horizontal Row
            if (featuredOffers.isNotEmpty()) {
                item {
                    Column {
                        Text(
                            text = "Featured Offers 🔥",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) {
                            items(featuredOffers, key = { it.offerId }) { offer ->
                                FeaturedOfferCard(
                                    offer = offer,
                                    onClick = { onOfferClick(offer.offerId) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            // 5. Vertical List Title
            item {
                Text(
                    text = "Available mystery bags & discounts 🛍️",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
                )
            }

            // 6. Active Offers Vertical List OR Empty State
            if (filteredOffers.isEmpty()) {
                item {
                    FriendlyEmptyState(
                        selectedCategory = selectedCategory,
                        userDietaryPrefs = userDietaryPrefs,
                        showAllOffers = showAllOffers,
                        onClearCategoryFilter = {
                            selectedCategory?.let { viewModel.toggleCategoryFilter(it) }
                        },
                        onToggleShowAll = { viewModel.toggleShowAllOffers() }
                    )
                }
            } else {
                items(filteredOffers, key = { it.offerId }) { offer ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        HomeOfferCard(
                            offer = offer,
                            onClick = { onOfferClick(offer.offerId) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Top promotional banner introducing the mission.
 */
@Composable
private fun HomeBanner() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Rescue Delicious Surplus Food!",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Save up to 70% on quality meals and mystery bags from local bakeries, delis, and restaurants.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
            )
        }
    }
}

/**
 * Banner displaying user's saved dietary preferences filter status with "Show all" toggle.
 */
@Composable
private fun DietaryFilterBanner(
    userDietaryPrefs: Set<String>,
    showAllOffers: Boolean,
    onToggleShowAll: () -> Unit
) {
    val prefsText = userDietaryPrefs.joinToString(", ")

    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (!showAllOffers) "Filtered by saved preferences" else "Showing all offers",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (!showAllOffers) "Matching: $prefsText" else "Saved preferences: $prefsText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            TextButton(
                onClick = onToggleShowAll,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (!showAllOffers) "Show all" else "Filter by prefs",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

/**
 * Filter chips row for food categories.
 */
@Composable
private fun CategoryFilterChips(
    categories: List<String>,
    selectedCategory: String?,
    onCategorySelected: (String) -> Unit
) {
    Column {
        Text(
            text = "Categories",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
        ) {
            items(categories) { category ->
                val isSelected = selectedCategory.equals(category, ignoreCase = true)
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelected(category) },
                    label = {
                        Text("${getCategoryEmoji(category)} $category")
                    },
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

/**
 * Horizontal Featured Offer Card.
 */
@Composable
private fun FeaturedOfferCard(
    offer: OfferWithBusiness,
    onClick: () -> Unit
) {
    val currencyFormatter = NumberFormat.getCurrencyInstance(Locale.US)

    Card(
        modifier = Modifier
            .width(260.dp)
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .background(getCategoryColor(offer.category)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = getCategoryEmoji(offer.category),
                    fontSize = 42.sp
                )

                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(bottomEnd = 8.dp),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        text = "⭐ FEATURED",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "${offer.quantityAvailable} left",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = offer.businessName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = offer.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                if (offer.isMysteryBag) {
                    MysteryBagBadge()
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = currencyFormatter.format(offer.discountedPrice),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = currencyFormatter.format(offer.originalPrice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = TextDecoration.LineThrough
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = "Pickup time",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = formatPickupWindow(offer.pickupStart, offer.pickupEnd),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Vertical Offer Card for the main list.
 */
@Composable
private fun HomeOfferCard(
    offer: OfferWithBusiness,
    onClick: () -> Unit
) {
    val currencyFormatter = NumberFormat.getCurrencyInstance(Locale.US)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(
                        color = getCategoryColor(offer.category),
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = getCategoryEmoji(offer.category),
                    fontSize = 32.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = offer.businessName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "${offer.quantityAvailable} left",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = offer.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                if (offer.isMysteryBag) {
                    MysteryBagBadge()
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = currencyFormatter.format(offer.discountedPrice),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = currencyFormatter.format(offer.originalPrice),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = TextDecoration.LineThrough
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = "Pickup time",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = formatPickupWindow(offer.pickupStart, offer.pickupEnd),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Reusable Mystery Bag badge label.
 */
@Composable
private fun MysteryBagBadge() {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ShoppingBag,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Mystery bag",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

/**
 * Friendly empty state displayed when no offers match active category or dietary preference filters.
 */
@Composable
private fun FriendlyEmptyState(
    selectedCategory: String?,
    userDietaryPrefs: Set<String>,
    showAllOffers: Boolean,
    onClearCategoryFilter: () -> Unit,
    onToggleShowAll: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = "🍱", fontSize = 48.sp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "No matching offers found",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = when {
                    selectedCategory != null && userDietaryPrefs.isNotEmpty() && !showAllOffers ->
                        "No '$selectedCategory' mystery bags match your dietary preferences (${userDietaryPrefs.joinToString(", ")})."
                    selectedCategory != null ->
                        "There are currently no active mystery bags available for '$selectedCategory'."
                    userDietaryPrefs.isNotEmpty() && !showAllOffers ->
                        "No active offers match your dietary preferences (${userDietaryPrefs.joinToString(", ")})."
                    else ->
                        "Check back soon for new surplus food offers from local businesses!"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (selectedCategory != null) {
                    OutlinedButton(onClick = onClearCategoryFilter) {
                        Text("Clear Category")
                    }
                }
                if (userDietaryPrefs.isNotEmpty() && !showAllOffers) {
                    Button(onClick = onToggleShowAll) {
                        Text("Show All Offers")
                    }
                }
            }
        }
    }
}

/**
 * Formats pickup start and end times in epoch millis to human readable window.
 */
fun formatPickupWindow(pickupStartMillis: Long, pickupEndMillis: Long): String {
    val startCal = Calendar.getInstance().apply { timeInMillis = pickupStartMillis }
    val endCal = Calendar.getInstance().apply { timeInMillis = pickupEndMillis }
    val todayCal = Calendar.getInstance()
    val tomorrowCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }

    val timeFormat = SimpleDateFormat("h:mm a", Locale.US)
    val startTimeStr = timeFormat.format(startCal.time)
    val endTimeStr = timeFormat.format(endCal.time)

    val datePrefix = when {
        isSameDay(startCal, todayCal) -> "Today"
        isSameDay(startCal, tomorrowCal) -> "Tomorrow"
        else -> SimpleDateFormat("E, MMM d", Locale.US).format(startCal.time)
    }

    return "$datePrefix $startTimeStr - $endTimeStr"
}

private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
    return (cal1[Calendar.YEAR] == cal2[Calendar.YEAR]) &&
            (cal1[Calendar.DAY_OF_YEAR] == cal2[Calendar.DAY_OF_YEAR])
}

/**
 * Returns a category emoji icon.
 */
private fun getCategoryEmoji(category: String): String {
    return when (category.lowercase(Locale.US)) {
        "bakery" -> "🥖"
        "deli" -> "🥪"
        "restaurant" -> "🍝"
        "groceries" -> "🥦"
        "desserts" -> "🍰"
        "drinks" -> "🥤"
        else -> "🛍️"
    }
}

/**
 * Returns a soft pastel background color.
 */
private fun getCategoryColor(category: String): Color {
    return when (category.lowercase(Locale.US)) {
        "bakery" -> Color(0xFFFFF3E0)
        "deli" -> Color(0xFFE8F5E9)
        "restaurant" -> Color(0xFFFFEBEE)
        "groceries" -> Color(0xFFE0F2F1)
        "desserts" -> Color(0xFFF3E5F5)
        "drinks" -> Color(0xFFE1F5FE)
        else -> Color(0xFFF5F5F5)
    }
}
