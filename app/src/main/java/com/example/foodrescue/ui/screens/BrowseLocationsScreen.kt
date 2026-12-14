package com.example.foodrescue.ui.screens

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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.foodrescue.data.Categories
import com.example.foodrescue.data.DietaryTags
import com.example.foodrescue.data.OfferWithBusiness
import com.example.foodrescue.ui.viewmodel.BrowseViewModel
import com.example.foodrescue.ui.viewmodel.BusinessWithOffers
import com.example.foodrescue.ui.viewmodel.PickupTimeFilter
import java.text.NumberFormat
import java.util.Locale

/**
 * Browse Locations Screen.
 * Lists all partner businesses with active offers grouped by business.
 * Supports expanding businesses to list offers, filter chips for category/dietary/pickup time,
 * and navigating to offer details.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseLocationsScreen(
    onOfferClick: (Long) -> Unit,
    viewModel: BrowseViewModel = viewModel()
) {
    val filteredBusinesses by viewModel.filteredBusinesses.collectAsState()
    val selectedCategories by viewModel.selectedCategories.collectAsState()
    val selectedDietaryTags by viewModel.selectedDietaryTags.collectAsState()
    val pickupTimeFilter by viewModel.pickupTimeFilter.collectAsState()

    val isAnyFilterActive by viewModel.isAnyFilterActive.collectAsState()
    val activeFilterCount by viewModel.activeFilterCount.collectAsState()

    var showBottomSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Browse Partner Stores", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("🏪", fontSize = 18.sp)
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
            // Compact Horizontal Filter Bar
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

            // Business List or Empty State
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

    // Detailed Filter Bottom Sheet
    if (showBottomSheet) {
        FilterBottomSheet(
            selectedCategories = selectedCategories,
            selectedDietaryTags = selectedDietaryTags,
            pickupTimeFilter = pickupTimeFilter,
            onDismiss = { showBottomSheet = false },
            onToggleCategory = { viewModel.toggleCategory(it) },
            onToggleDietaryTag = { viewModel.toggleDietaryTag(it) },
            onSetPickupTimeFilter = { viewModel.setPickupTimeFilter(it) },
            onClearFilters = { viewModel.clearFilters() }
        )
    }
}

/**
 * Compact horizontally scrolling filter bar.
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

        // "Clear filters" button if any filter is active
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
 * Expandable Card for a Business.
 * Shows business details (name, address, type, number of offers, soonest pickup time),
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
            // Header Row: Business Name & Business Type Badge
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
                    Text(
                        text = business.businessType,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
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
 * Modal Bottom Sheet containing detailed filters.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterBottomSheet(
    selectedCategories: Set<String>,
    selectedDietaryTags: Set<String>,
    pickupTimeFilter: PickupTimeFilter,
    onDismiss: () -> Unit,
    onToggleCategory: (String) -> Unit,
    onToggleDietaryTag: (String) -> Unit,
    onSetPickupTimeFilter: (PickupTimeFilter) -> Unit,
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
                    text = "Filter Offers ⚙️",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                TextButton(onClick = onClearFilters) {
                    Text("Clear All")
                }
            }

            HorizontalDivider()

            // Pickup Time Filter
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
                            label = { Text(filter.label) }
                        )
                    }
                }
            }

            // Categories Section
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

            // Dietary Tags Section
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

            // Show Results Button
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
 * Friendly empty state displayed when no businesses match active filters.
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
                Text(text = "🏪", fontSize = 48.sp)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "No partner stores found",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isAnyFilterActive)
                        "No partner stores match your active category, dietary, or pickup time filters. Try adjusting or clearing your filters."
                    else
                        "No active surplus food offers available right now. Check back soon!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isAnyFilterActive) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = onClearFilters) {
                        Text("Clear filters")
                    }
                }
            }
        }
    }
}
