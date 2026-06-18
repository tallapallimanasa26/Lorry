package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.FuelLog
import com.example.data.ParkingSpot
import com.example.data.RoutePlan
import com.example.ui.*
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                LorryAppMainScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LorryAppMainScreen() {
    val viewModel: LorryViewModel = viewModel()
    val activeTab by viewModel.activeTab.collectAsState()
    val scope = rememberCoroutineScope()

    // Periodically simulate parking spot occupancy changes (live alert simulator)
    LaunchedEffect(Unit) {
        while (true) {
            delay(15000) // update a spot every 15 seconds
            viewModel.simulateRealtimeParkingUpdates()
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = activeTab == 0,
                    onClick = { viewModel.selectTab(0) },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Dashboard") },
                    label = { Text("Fuel Log") },
                    modifier = Modifier.testTag("nav_tab_dashboard")
                )
                NavigationBarItem(
                    selected = activeTab == 1,
                    onClick = { viewModel.selectTab(1) },
                    icon = { Icon(Icons.Default.LocationOn, contentDescription = "Parking") },
                    label = { Text("Secure Park") },
                    modifier = Modifier.testTag("nav_tab_parking")
                )
                NavigationBarItem(
                    selected = activeTab == 2,
                    onClick = { viewModel.selectTab(2) },
                    icon = { Icon(Icons.Default.Send, contentDescription = "Route Optimize") },
                    label = { Text("Optimize") },
                    modifier = Modifier.testTag("nav_tab_route")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // App Bar Title Block
            HeaderToolbar()

            // Main Tab Contents switcher
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    fadeIn() togetherWith fadeOut()
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "TabTransition"
            ) { tab ->
                when (tab) {
                    0 -> DashboardTab(viewModel)
                    1 -> SecureParkingTab(viewModel)
                    2 -> RouteOptimizeTab(viewModel)
                }
            }
        }
    }
}

@Composable
fun HeaderToolbar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFF97316), Color(0xFFFF9F1C))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Logo",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "LorryFuel India",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "Eco-routing, Secure Rest Stops & Tank Logs",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardTab(viewModel: LorryViewModel) {
    val logs by viewModel.fuelLogs.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    // Aggregate statistics
    val totalSpend = logs.sumOf { it.totalCost }
    val totalLiters = logs.sumOf { it.liters }
    val sortedAsc = logs.sortedBy { it.dateTime }
    
    val totalDistance = if (sortedAsc.size >= 2) {
        sortedAsc.last().odometer - sortedAsc.first().odometer
    } else 0.0

    val averageMileage = if (totalDistance > 0 && totalLiters > 0) {
        // Average Economy overall is (MaxOdometer - MinOdometer) / (Total liters excluding first entry)
        // Since we filled 'totalLiters', let's find the sum of liters of subsequent fill ups.
        // For simple robust tracker presentation, we will do: Total distance covered divided by total consumption logs (or direct fallback ratio)
        val subsecLiters = sortedAsc.drop(1).sumOf { it.liters }
        if (subsecLiters > 0) totalDistance / subsecLiters else totalDistance / totalLiters
    } else 0.0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        item {
            LorryBannerCard()
        }

        // Stats Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Overview Performance",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricOverviewCard(
                        title = "Fuel Economy",
                        value = if (averageMileage > 0) String.format("%.2f", averageMileage) else "--.-",
                        unit = "km/L",
                        subtitle = "Target: 4.2+ km/L",
                        icon = { Icon(Icons.Default.Info, contentDescription = "Economy", tint = Color(0xFF0061A4)) },
                        colorAccent = Color(0xFF0061A4),
                        bentoType = 0, // Light Blue Bento Container
                        modifier = Modifier.weight(1f)
                    )

                    MetricOverviewCard(
                        title = "Total Distance",
                        value = if (totalDistance > 0) String.format("%.0f", totalDistance) else "--",
                        unit = "KM",
                        subtitle = "${logs.size} logs registered",
                        icon = { Icon(Icons.Default.List, contentDescription = "Distance", tint = Color(0xFF1A1C1E)) },
                        colorAccent = Color(0xFF44474E),
                        bentoType = 2, // Secondary Slate Gray Container
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricOverviewCard(
                        title = "Total Expenses",
                        value = if (totalSpend > 0) "₹" + String.format("%.0f", totalSpend) else "₹0",
                        unit = "",
                        subtitle = "Diesel purchases",
                        icon = { Icon(Icons.Default.Home, contentDescription = "Cost", tint = Color(0xFF0061A4)) },
                        colorAccent = Color(0xFF0061A4),
                        bentoType = 1, // White outline container
                        modifier = Modifier.weight(1f)
                    )

                    // Log Quick Shortcut FAB inside Bento style
                    Card(
                        onClick = { showAddDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(130.dp)
                            .testTag("btn_quick_log_short"),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFD3E4FF)),
                        shape = RoundedCornerShape(28.dp),
                        border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFF0061A4))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Add Log",
                                modifier = Modifier.size(32.dp),
                                tint = Color(0xFF001D36)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "LOG FUEL UP",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                color = Color(0xFF001D36),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Liters, ODO, INR",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                                color = Color(0xFF001D36).copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }

        // Live economy trend line custom map
        item {
            FuelEconomyGraph(logs = logs)
        }

        // Recent Logs Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Historical Diesel Purchases",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (logs.isNotEmpty()) {
                    TextButton(
                        onClick = { viewModel.clearFuelLogs() },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Reset Logs", fontSize = 12.sp)
                    }
                }
            }
        }

        if (logs.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                    border = BorderStroke(1.dp, Color(0xFFC3C7CF))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = "Empty",
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No log records found",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Begin by saving diesel fill-ups over the road. We calculate live truck mileage.",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(logs) { log ->
                FuelLogItemCard(log = log, logsList = sortedAsc, onDelete = {
                    viewModel.deleteFuelLog(log.id)
                })
            }
        }
    }

    if (showAddDialog) {
        AddFuelDialog(
            onDismiss = { showAddDialog = false },
            onSave = { liters, odo, cost, loc, notes ->
                viewModel.logFuel(liters, odo, cost, loc, notes)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun FuelLogItemCard(
    log: FuelLog,
    logsList: List<FuelLog>,
    onDelete: () -> Unit
) {
    val index = logsList.indexOfFirst { it.id == log.id }
    
    // Efficiency calculation from previous entry
    val prevLog = if (index > 0) logsList[index - 1] else null
    val efficiencyStr = if (prevLog != null) {
        val distance = log.odometer - prevLog.odometer
        if (distance > 0 && log.liters > 0) {
            String.format("%.2f km/L", distance / log.liters)
        } else "Initial Base"
    } else "Initial Base"

    val dateStr = remember(log.dateTime) {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        sdf.format(Date(log.dateTime))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fuel_log_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, Color(0xFFC3C7CF))
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = log.locationName,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(24.dp).testTag("delete_log_btn")
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete log",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("DIESEL ADDED", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("${log.liters} L", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                }
                Column {
                    Text("ODOMETER", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("${String.format("%.0f", log.odometer)} km", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                }
                Column {
                    Text("TOTAL COST", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("₹${String.format("%.0f", log.totalCost)}", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color(0xFF10B981))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("ECONOMY", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = efficiencyStr,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (log.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Note: ${log.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFuelDialog(
    onDismiss: () -> Unit,
    onSave: (Double, Double, Double, String, String) -> Unit
) {
    var litersInput by remember { mutableStateOf("") }
    var odometerInput by remember { mutableStateOf("") }
    var costInput by remember { mutableStateOf("") }
    var locationInput by remember { mutableStateOf("") }
    var notesInput by remember { mutableStateOf("") }

    var litersError by remember { mutableStateOf(false) }
    var odometerError by remember { mutableStateOf(false) }
    var costError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log New Fuel Purchase", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // High contrast quick helper
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFFFAF0))
                        .border(1.dp, Color(0xFFF97316).copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Text(
                        text = "Fuel logs calculated automatically between consecutive odometer readings. Ensure total odometer kilometers entered are accurate.",
                        fontSize = 11.sp,
                        color = Color(0xFFC2410C),
                        fontWeight = FontWeight.Medium
                    )
                }

                OutlinedTextField(
                    value = litersInput,
                    onValueChange = {
                        litersInput = it
                        litersError = it.toDoubleOrNull() == null
                    },
                    label = { Text("Diesel Quantity (Liters) *") },
                    isError = litersError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("input_liters"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = odometerInput,
                    onValueChange = {
                        odometerInput = it
                        odometerError = it.toDoubleOrNull() == null
                    },
                    label = { Text("Total Odometer Reading (km) *") },
                    isError = odometerError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("input_odo"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = costInput,
                    onValueChange = {
                        costInput = it
                        costError = it.toDoubleOrNull() == null
                    },
                    label = { Text("Total Cost (₹ INR) *") },
                    isError = costError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("input_cost"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = locationInput,
                    onValueChange = { locationInput = it },
                    label = { Text("Fuel Station / Location Name") },
                    placeholder = { Text("e.g. IndianOil Swagat, NH-48") },
                    modifier = Modifier.fillMaxWidth().testTag("input_location"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = notesInput,
                    onValueChange = { notesInput = it },
                    label = { Text("Driver Notes") },
                    placeholder = { Text("e.g. Diesel rate ₹95/L, toll delay") },
                    modifier = Modifier.fillMaxWidth().testTag("input_notes"),
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val liters = litersInput.toDoubleOrNull()
                    val odo = odometerInput.toDoubleOrNull()
                    val cost = costInput.toDoubleOrNull()

                    litersError = liters == null
                    odometerError = odo == null
                    costError = cost == null

                    if (liters != null && odo != null && cost != null) {
                        onSave(liters, odo, cost, locationInput, notesInput)
                    }
                },
                modifier = Modifier.testTag("btn_save_fuel_log")
            ) {
                Text("Save Log")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SecureParkingTab(viewModel: LorryViewModel) {
    val spots by viewModel.parkingSpots.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val highwayFilter by viewModel.selectedHighwayFilter.collectAsState()

    // Filter logic
    val filteredSpots = remember(spots, searchQuery, highwayFilter) {
        spots.filter { spot ->
            val matchQuery = spot.name.contains(searchQuery, ignoreCase = true) || 
                             spot.cityState.contains(searchQuery, ignoreCase = true) ||
                             spot.highway.contains(searchQuery, ignoreCase = true)
            val matchHighway = highwayFilter == "ALL" || spot.highway.contains(highwayFilter, ignoreCase = true)
            matchQuery && matchHighway
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFD3E4FF)),
                border = BorderStroke(1.dp, Color(0xFF0061A4))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Secure Parking Patrol",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFF001D36)
                    )
                    Text(
                        text = "Real-time vacancy alerts for fortified logistics depots & highway dhabas along major national trunks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF001D36).copy(alpha = 0.8f)
                    )
                }
            }
        }

        // Search Bar and Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    modifier = Modifier.fillMaxWidth().testTag("parking_search_bar"),
                    placeholder = { Text("Search by city, highway or dhaba etc.") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp)
                )

                // Quick highway filters
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val highways = listOf("ALL", "NH-48", "NH-44", "NH-19", "NH-16")
                    highways.forEach { hw ->
                        FilterChip(
                            selected = highwayFilter == hw,
                            onClick = { viewModel.setHighwayFilter(hw) },
                            label = { Text(hw, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("filter_chip_$hw")
                        )
                    }
                }
            }
        }

        // Live updating simulator notification
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFEFF6FF))
                    .border(1.dp, Color(0xFFD3E4FF), RoundedCornerShape(20.dp))
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Notifications,
                        contentDescription = "Alert",
                        tint = Color(0xFF3B82F6),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Live Dispatch Network Connected",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFF1E3A8A)
                        )
                        Text(
                            text = "Parking occupancy status changes automatically to simulate live highway bookings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF1E40AF),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        if (filteredSpots.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No secure parking stops found. Try setting filters to ALL.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredSpots, key = { it.id }) { spot ->
                ParkingSpotCard(
                    spot = spot,
                    onToggleFav = { viewModel.toggleFavoriteParking(spot.id, !spot.isFavorite) }
                )
            }
        }
    }
}

@Composable
fun ParkingSpotCard(
    spot: ParkingSpot,
    onToggleFav: () -> Unit
) {
    val occupancyRatio = spot.availableSlots.toFloat() / spot.totalSlots
    
    val indicatorColor = when {
        occupancyRatio <= 0.1f -> Color(0xFFEF4444) // Critical (red)
        occupancyRatio <= 0.3f -> Color(0xFFF59E0B) // Congested (orange)
        else -> Color(0xFF10B981) // Spacious (green)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("parking_spot_card_${spot.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Color(0xFFC3C7CF))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // First row: Name & Favorite
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = spot.name,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${spot.highway} • ${spot.cityState}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onToggleFav,
                    modifier = Modifier.size(28.dp).testTag("fav_btn_${spot.id}")
                ) {
                    Icon(
                        imageVector = if (spot.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Set favorite",
                        tint = if (spot.isFavorite) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Real-Time Alert Callout
            if (spot.alertMessage.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(indicatorColor.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(indicatorColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = spot.alertMessage,
                            color = if (occupancyRatio <= 0.3f) Color(0xFFB45309) else Color(0xFF065F46),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Occupancy slider summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lorry parking vacancy:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${spot.availableSlots} of ${spot.totalSlots} slots free",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    color = indicatorColor
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = occupancyRatio,
                color = indicatorColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Amenity Chip flow
            Text(
                text = "SECURITY & FACILITIES:",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (spot.hasCCTV) AmenityBadge(iconStr = "📹", label = "CCTV")
                if (spot.hasFencing) AmenityBadge(iconStr = "🔏", label = "Fenced Gate")
                if (spot.hasDhaba) AmenityBadge(iconStr = "🍲", label = "Dhaba")
                if (spot.hasShower) AmenityBadge(iconStr = "🚿", label = "Shower")
                if (spot.hasMechanic) AmenityBadge(iconStr = "🔧", label = "Mechanic")
            }
        }
    }
}

@Composable
fun AmenityBadge(iconStr: String, label: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(iconStr, fontSize = 11.sp)
            Spacer(modifier = Modifier.width(3.dp))
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun RouteOptimizeTab(viewModel: LorryViewModel) {
    val source by viewModel.routeSource.collectAsState()
    val destination by viewModel.routeDestination.collectAsState()
    val weight by viewModel.cargoWeight.collectAsState()
    val vehicle by viewModel.vehicleModel.collectAsState()
    val isOptimizing by viewModel.isOptimizing.collectAsState()
    val result by viewModel.optimizationResult.collectAsState()
    val savedPlans by viewModel.routePlans.collectAsState()

    val popularIndianNodes = listOf(
        "Mumbai Port / Nhava Sheva",
        "Delhi NCR Terminal (Gurugram)",
        "Bangalore Logistics Node",
        "Chennai Port Hub",
        "Kolkata Port Terminal",
        "Hyderabad Industrial Estate",
        "Mundra Port (Gujarat)"
    )

    var showSourceDropdown by remember { mutableStateOf(false) }
    var showDestDropdown by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFC3C7CF)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Fuel & Speed Optimizer",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Calculates terrain speeds, ideal gears, and overlays secure stopping zones tailored specifically for laden Indian trucks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Source Selector
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = source,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Starting Transit Point") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showSourceDropdown = true }
                                .testTag("route_source_input"),
                            trailingIcon = { Icon(Icons.Default.ArrowDropDown, "Select Source") },
                            enabled = false,
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )
                        DropdownMenu(
                            expanded = showSourceDropdown,
                            onDismissRequest = { showSourceDropdown = false },
                            modifier = Modifier.fillMaxWidth(0.9f)
                        ) {
                            popularIndianNodes.forEach { node ->
                                DropdownMenuItem(
                                    text = { Text(node) },
                                    onClick = {
                                        viewModel.setRouteSource(node)
                                        showSourceDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Destination Selector
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = destination,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Destination / Unloading Hub") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDestDropdown = true }
                                .testTag("route_dest_input"),
                            trailingIcon = { Icon(Icons.Default.ArrowDropDown, "Select Destination") },
                            enabled = false,
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )
                        DropdownMenu(
                            expanded = showDestDropdown,
                            onDismissRequest = { showDestDropdown = false },
                            modifier = Modifier.fillMaxWidth(0.9f)
                        ) {
                            popularIndianNodes.forEach { node ->
                                DropdownMenuItem(
                                    text = { Text(node) },
                                    onClick = {
                                        viewModel.setRouteDestination(node)
                                        showDestDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Cargo and Vehicle selectors
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = weight,
                            onValueChange = { viewModel.setCargoWeight(it) },
                            label = { Text("Cargo Payload (Tons)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("cargo_weight_input"),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = vehicle,
                            onValueChange = { viewModel.setVehicleModel(it) },
                            label = { Text("Lorry Rig Specs") },
                            modifier = Modifier.weight(1.5f).testTag("vehicle_rig_input"),
                            singleLine = true
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { viewModel.requestRouteOptimization() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_trigger_optimize"),
                        enabled = !isOptimizing
                    ) {
                        if (isOptimizing) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Running Heavy-rig Calculations...")
                        } else {
                            Icon(Icons.Default.Send, contentDescription = "", modifier = Modifier.padding(end = 8.dp))
                            Text("GET OPTIMIZED ROUTE")
                        }
                    }
                }
            }
        }

        // Display results of optimization
        if (isOptimizing) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFC3C7CF)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Analyzing terrain gradients of Ghats, NH toll junctions, and fuel costs on the Swagat logistics corridors...",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (result != null) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("optimization_result_card"),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFC3C7CF)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEFF6FF)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("💡", fontSize = 16.sp)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Optimized Eco-Routing Intelligence",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        // Parse simple text block response nicely with borders
                        Text(
                            text = result ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 22.sp
                        )
                    }
                }
            }
        }

        // Historical Saved routes
        if (savedPlans.isNotEmpty()) {
            item {
                Text(
                    text = "Previously Optimized Transits",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            items(savedPlans) { plan ->
                SavedRoutePlanCard(plan = plan, onDelete = { viewModel.removeRoutePlan(plan.id) })
            }
        }
    }
}

@Composable
fun SavedRoutePlanCard(
    plan: RoutePlan,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, Color(0xFFC3C7CF)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("📍", fontSize = 16.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${plan.source} ➔ ${plan.destination}",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column {
                    Text("DISTANCE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${plan.distanceKm} KM", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Column {
                    Text("EST. TRANSIT", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${String.format("%.1f", plan.estimatedHours)} Hours", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}
