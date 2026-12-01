package com.example.foodrescue.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.foodrescue.data.OfferWithBusiness
import com.example.foodrescue.data.ReserveResult
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfferDetailScreen(
    offer: OfferWithBusiness?,
    onBack: () -> Unit,
    onReserve: suspend (Long) -> ReserveResult
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var reserveSuccessCode by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Offer Details") },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("← Back", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        if (offer == null) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("Offer not found or expired.")
            }
        } else {
            val currency = NumberFormat.getCurrencyInstance(Locale.US)
            val dateFormat = SimpleDateFormat("EEE, MMM d, HH:mm", Locale.getDefault())

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = offer.businessName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = offer.businessAddress, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Text(text = offer.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column {
                        Text("Price", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(currency.format(offer.discountedPrice), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(currency.format(offer.originalPrice), style = MaterialTheme.typography.bodyLarge, textDecoration = TextDecoration.LineThrough)
                        }
                    }
                }

                HorizontalDivider()

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Description", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(offer.description, style = MaterialTheme.typography.bodyMedium)
                }

                if (offer.dietaryTags.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Dietary Information", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(offer.dietaryTags, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Pickup Window", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${dateFormat.format(Date(offer.pickupStart))} - ${dateFormat.format(Date(offer.pickupEnd))}", style = MaterialTheme.typography.bodyMedium)
                }

                Spacer(modifier = Modifier.height(24.dp))

                if (reserveSuccessCode != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("🎉 Reserved Successfully!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Confirmation Code: $reserveSuccessCode", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.ExtraBold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Show this code when collecting your bag.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            scope.launch {
                                when (val result = onReserve(offer.offerId)) {
                                    is ReserveResult.Success -> {
                                        reserveSuccessCode = result.confirmationCode
                                        snackbarHostState.showSnackbar("Reservation confirmed!")
                                    }
                                    is ReserveResult.Error -> {
                                        snackbarHostState.showSnackbar(result.message)
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        enabled = offer.quantityAvailable > 0
                    ) {
                        Text(if (offer.quantityAvailable > 0) "Reserve Mystery Bag (${offer.quantityAvailable} left)" else "Sold Out", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}
