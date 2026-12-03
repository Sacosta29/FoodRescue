package com.example.foodrescue.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.foodrescue.data.Categories
import com.example.foodrescue.data.DietaryTags
import com.example.foodrescue.data.OfferWithBusiness
import com.example.foodrescue.ui.viewmodel.BrowseViewModel
import com.example.foodrescue.ui.viewmodel.BusinessWithOffers
import com.example.foodrescue.ui.viewmodel.LocationSource
import com.example.foodrescue.ui.viewmodel.PickupTimeFilter
import com.example.foodrescue.ui.viewmodel.SortOption
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Browse Locations Screen.
 * Displays partner businesses sorted by distance, with interactive category/dietary/distance/pickup filters,
 * runtime location permission handling, expandable business cards, and offer navigation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseLocationsScreen(
    onOfferClick: (Long) -> Unit,
    viewModel: BrowseViewModel = viewModel()
) {
    val context = LocalContext.current

    val locationSource by viewModel.locationSource.collectAsState()
    val hasPermissionDenied by viewModel.hasPermissionDenied.collectAsState()
    val filteredBusinesses by viewModel.filteredBusinesses.collectAsState()

    val selectedCategories by viewModel.selectedCategories.collectAsState()
    val selectedDietaryTags by viewModel.selectedDietaryTags.collectAsState()
    val pickupTimeFilter by viewModel.pickupTimeFilter.collectAsState()
    val maxDistanceKm by viewModel.maxDistanceKm.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()

    val isAnyFilterActive by viewModel.isAnyFilterActive.collectAsState()
    val activeFilterCount by viewModel.activeFilterCount.collectAsState()

    var showBottomSheet by remember { mutableStateOf(false) }

    // Runtime location permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        if (fineGranted || coarseGranted) {
            viewModel.fetchDeviceLocation()
        } else {
            viewModel.onPermissionDenied()
        }
    }

    // Check location permission status on launch
    LaunchedEffect(Unit) {
        val finePermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarsePermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (finePermission || coarsePermission) {
            viewModel.fetchDeviceLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Browse Locations", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("📍", fontSize = 18.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 1. Location Source Banner (Requirement 1)
            LocationStatusBanner(
                locationSource = locationSource,
                hasPermissionDenied = hasPermissionDenied,
                onRequestPermission = {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            )

            // 2. Compact Horizontal Filter Bar (Requirement 9)
            CompactFilterBar(
                activeFilterCount = activeFilterCount,
                isAnyFilterActive = isAnyFilterActive,
                selectedCategories = selectedCategories,
                selectedDietaryTags = selectedDietaryTags,
                onOpenFilterSheet = { showBottomSheet = true },
                onToggleCategory = { viewModel.toggleCategory(it) },
                onToggleDietaryTag = { viewModel.toggleDietaryTag(it) },
                onClearFilters = { viewModel.clearFilters() }
            )

            HorizontalDivider()

            // 3. Business List or Empty State (Requirements 3, 7, 8)
            if (filteredBusinesses.isEmpty()) {
                BrowseEmptyState(
                    isAnyFilterActive = isAnyFilterActive,
                    onClearFilters = { viewModel.clearFilters() }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredBusinesses, key = { it.businessId }) { business ->
                        ExpandableBusinessCard(
                            business = business,
                            onOfferClick = onOfferClick
                        )
                    }
                }
            }
        }
    }

    // 4. Detailed Filter Bottom Sheet (Requirements 4 & 9)
    if (showBottomSheet) {
        FilterBottomSheet(
            selectedCategories = selectedCategories,
            selectedDietaryTags = selectedDietaryTags,
            pickupTimeFilter = pickupTimeFilter,
            maxDistanceKm = maxDistanceKm,
            sortOption = sortOption,
            onDismiss = { showBottomSheet = false },
            onToggleCategory = { viewModel.toggleCategory(it) },
            onToggleDietaryTag = { viewModel.toggleDietaryTag(it) },
            onSetPickupTimeFilter = { viewModel.setPickupTimeFilter(it) },
            onSetMaxDistance = { viewModel.setMaxDistanceKm(it) },
            onSetSortOption = { viewModel.setSortOption(it) },
            onClearFilters = { viewModel.clearFilters() }
        )
    }
}

/**
 * Small banner showing which location source is currently being used (Requirement 1).
 */
@Composable
private fun LocationStatusBanner(
    locationSource: LocationSource,
    hasPermissionDenied: Boolean,
    onRequestPermission: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = locationSource.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            if (hasPermissionDenied && locationSource != LocationSource.DEVICE_GPS) {
                TextButton(
                    onClick = onRequestPermission,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = "Enable GPS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Compact horizontally scrolling filter bar (Requirement 9).
 */
@Composable
private fun CompactFilterBar(
    activeFilterCount: Int,
    isAnyFilterActive: Boolean,
    selectedCategories: Set<String>,
    selectedDietaryTags: Set<String>,
    onOpenFilterSheet: () -> Unit,
    onToggleCategory: (String) -> Unit,
    onToggleDietaryTag: (String) -> Unit,
    onClearFilters: () -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // "Filters" button with active badge count
        item {
            OutlinedButton(
                onClick = onOpenFilterSheet,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = "Filters",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Filters")
                if (activeFilterCount > 0) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = activeFilterCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Category Filter Chips
        items(Categories.all) { category ->
            val isSelected = selectedCategories.contains(category)
            FilterChip(
                selected = isSelected,
                onClick = { onToggleCategory(category) },
                label = { Text(category) }
            )
        }

        // Dietary Tag Filter Chips
        items(DietaryTags.all) { tag ->
            val isSelected = selectedDietaryTags.contains(tag)
            FilterChip(
                selected = isSelected,
                onClick = { onToggleDietaryTag(tag) },
                label = { Text(tag) }
            )
        }

        // "Clear All" button if any filter is active
        if (isAnyFilterActive) {
            item {
                TextButton(onClick = onClearFilters) {
                    Text("Clear filters")
                }
            }
        }
    }
}

/**
 * Expandable Card for a Business (Requirement 3).
 * Shows business details, computed distance, offer count, soonest pickup time,
 * and expands to reveal individual active offers.
 */
@Composable
private fun ExpandableBusinessCard(
    business: BusinessWithOffers,
    onOfferClick: (Long) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row: Business Name & Distance Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = business.businessName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = formatDistance(business.distanceMeters),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Business Address
            Text(
                text = business.businessAddress,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Details & Expand Control Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    // Available offers count
                    Text(
                        text = "${business.offers.size} ${if (business.offers.size == 1) "offer" else "offers"} available",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Soonest pickup window
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Soonest: ${formatPickupWindow(business.soonestPickupStart, business.offers.first().pickupEnd)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand"
                    )
                }
            }

            // Expanded Section: List of Active Offers for this business
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider()
                    Text(
                        text = "Available Mystery Bags & Offers:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    business.offers.forEach { offer ->
                        BusinessOfferItem(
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
 * Individual offer row rendered inside an expanded Business Card.
 */
@Composable
private fun BusinessOfferItem(
    offer: OfferWithBusiness,
    onClick: () -> Unit
) {
    val currencyFormatter = NumberFormat.getCurrencyInstance(Locale.US)

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = offer.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = currencyFormatter.format(offer.discountedPrice),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = currencyFormatter.format(offer.originalPrice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = TextDecoration.LineThrough
                    )
                    Text(
                        text = "• ${offer.quantityAvailable} left",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (offer.dietaryTags.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = offer.dietaryTags,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            TextButton(onClick = onClick) {
                Text("View →", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Modal Bottom Sheet containing detailed filters (Requirements 4 & 9).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterBottomSheet(
    selectedCategories: Set<String>,
    selectedDietaryTags: Set<String>,
    pickupTimeFilter: PickupTimeFilter,
    maxDistanceKm: Float,
    sortOption: SortOption,
    onDismiss: () -> Unit,
    onToggleCategory: (String) -> Unit,
    onToggleDietaryTag: (String) -> Unit,
    onSetPickupTimeFilter: (PickupTimeFilter) -> Unit,
    onSetMaxDistance: (Float) -> Unit,
    onSetSortOption: (SortOption) -> Unit,
    onClearFilters: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Filters & Sort ⚙️",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                TextButton(onClick = onClearFilters) {
                    Text("Clear All")
                }
            }

            HorizontalDivider()

            // 1. Sort Option
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Sort Businesses By",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SortOption.entries.forEach { option ->
                        val isSelected = sortOption == option
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSetSortOption(option) },
                            label = { Text(option.label) }
                        )
                    }
                }
            }

            // 2. Max Distance Slider (Requirement 4)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Max Distance",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${maxDistanceKm.roundToInt()} km",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Slider(
                    value = maxDistanceKm,
                    onValueChange = { onSetMaxDistance(it) },
                    valueRange = 1f..20f,
                    steps = 18
                )
            }

            // 3. Pickup Time Filter
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Pickup Time Window",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PickupTimeFilter.entries.forEach { filter ->
                        val isSelected = pickupTimeFilter == filter
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSetPickupTimeFilter(filter) },
                            label = { Text(filter.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
            }

            // 4. Categories Section
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Categories",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Categories.all) { category ->
                        val isSelected = selectedCategories.contains(category)
                        FilterChip(
                            selected = isSelected,
                            onClick = { onToggleCategory(category) },
                            label = { Text(category) }
                        )
                    }
                }
            }

            // 5. Dietary Tags Section
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Dietary Requirements",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DietaryTags.all) { tag ->
                        val isSelected = selectedDietaryTags.contains(tag)
                        FilterChip(
                            selected = isSelected,
                            onClick = { onToggleDietaryTag(tag) },
                            label = { Text(tag) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Done Button
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Show Results", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Friendly empty state displayed when no businesses match active filters (Requirement 7).
 */
@Composable
private fun BrowseEmptyState(
    isAnyFilterActive: Boolean,
    onClearFilters: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(text = "📍", fontSize = 48.sp)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "No partner locations found",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isAnyFilterActive)
                        "No partner stores match your active filters or distance range. Try adjusting your distance slider or clearing dietary/category filters."
                    else
                        "No active surplus food offers available nearby right now. Check back soon!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isAnyFilterActive) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = onClearFilters) {
                        Text("Clear All Filters")
                    }
                }
            }
        }
    }
}

/**
 * Formats distance meters to readable format (e.g., "850 m" or "2.3 km").
 */
private fun formatDistance(distanceMeters: Float): String {
    return if (distanceMeters < 1000) {
        "${distanceMeters.toInt()} m"
    } else {
        val km = distanceMeters / 1000f
        String.format(Locale.US, "%.1f km", km)
    }
}
