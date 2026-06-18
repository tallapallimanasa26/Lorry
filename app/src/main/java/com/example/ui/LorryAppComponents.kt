package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FuelLog
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun LorryBannerCard(
    modifier: Modifier = Modifier,
    driverName: String = "Lorry Captain"
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xFF1E293B))
            .border(1.dp, Color(0xFFC3C7CF), RoundedCornerShape(28.dp))
    ) {
        // Draw the beautiful generated hero illustration
        androidx.compose.foundation.Image(
            painter = painterResource(id = R.drawable.img_lorry_banner_1781796714457),
            contentDescription = "Scenic Indian Highways",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Overlay gradient for elite readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xCC0B132B)),
                        startY = 0f
                    )
                )
        )

        // Text Content
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            Text(
                text = "Namaste, $driverName 🚚",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 20.sp
                )
            )
            Text(
                text = "Safe Travels on India's Highways • Optimize Fuel, Save Costs",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color(0xFFE2E8F0),
                    fontWeight = FontWeight.Medium
                )
            )
        }

        // India Standard Time Badge
        _root_ide_package_date_badge(Modifier.align(Alignment.TopEnd))
    }
}

@Composable
fun _root_ide_package_date_badge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(12.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xE60F172A))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = "IST Live",
            color = Color(0xFFF97316),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun MetricOverviewCard(
    title: String,
    value: String,
    unit: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    colorAccent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    bentoType: Int = 0 // 0: Blue, 1: White Outlined, 2: Secondary Gray
) {
    val containerColor = when (bentoType) {
        0 -> Color(0xFFD3E4FF)
        1 -> Color.White
        else -> Color(0xFFE1E2E5)
    }

    val contentColor = when (bentoType) {
        0 -> Color(0xFF001D36)
        else -> Color(0xFF1A1C1E)
    }

    val subtitleColor = when (bentoType) {
        0 -> Color(0xFF0061A4)
        1 -> Color(0xFF0061A4)
        else -> Color(0xFF44474E)
    }

    Card(
        modifier = modifier
            .height(130.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = if (bentoType == 1) androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFC3C7CF)) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = when (bentoType) {
                        0 -> Color(0xFF001D36).copy(alpha = 0.7f)
                        else -> Color(0xFF44474E)
                    }
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (bentoType == 0) Color.White.copy(alpha = 0.5f) else Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    icon()
                }
            }

            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 24.sp
                        ),
                        color = contentColor
                    )
                    if (unit.isNotBlank()) {
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = unit,
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor.copy(alpha = 0.8f),
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }
                
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = subtitleColor
                )
            }
        }
    }
}

/**
 * A beautiful interactive Canvas Fuel Economy chart
 * Displays km/L over consecutive fill-ups
 */
@Composable
fun FuelEconomyGraph(
    logs: List<FuelLog>,
    modifier: Modifier = Modifier
) {
    // Sort logs chronologically to compute economy points correctly
    val sortedLogs = logs.sortedBy { it.dateTime }
    
    // Calculate intermediate economies: (odometer_now - odometer_prev) / liters_now
    val economies = mutableListOf<Float>()
    for (i in 1 until sortedLogs.size) {
        val dist = sortedLogs[i].odometer - sortedLogs[i - 1].odometer
        if (dist > 0 && sortedLogs[i].liters > 0) {
            val kmL = (dist / sortedLogs[i].liters).toFloat()
            economies.add(kmL)
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(230.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFC3C7CF)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text(
                text = "Fuel Economy Trend (km/L)",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Tank-to-tank diesel mileage over consecutive transits",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            if (economies.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Complete at least 2 fuel purchases to draw trend line",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val secondaryColor = MaterialTheme.colorScheme.secondary

                    Canvas(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        val width = size.width
                        val height = size.height
                        val paddingX = 40f
                        val paddingY = 45f

                        val chartWidth = width - 2 * paddingX
                        val chartHeight = height - 2 * paddingY

                        val minVal = (economies.minOrNull() ?: 3.0f) - 0.5f
                        val maxVal = (economies.maxOrNull() ?: 5.0f) + 0.5f
                        val valRange = if (maxVal - minVal == 0f) 1f else maxVal - minVal

                        val points = economies.mapIndexed { idx, value ->
                            val x = paddingX + idx * (chartWidth / (economies.size - 1).coerceAtLeast(1))
                            val y = height - paddingY - ((value - minVal) / valRange) * chartHeight
                            Offset(x, y)
                        }

                        // Draw Grid Horizontal Lines & Labels
                        val gridLines = 3
                        for (i in 0..gridLines) {
                            val ratio = i.toFloat() / gridLines
                            val gridY = height - paddingY - ratio * chartHeight
                            val valAtY = minVal + ratio * valRange
                            
                            drawLine(
                                color = Color.LightGray.copy(alpha = 0.4f),
                                start = Offset(paddingX, gridY),
                                end = Offset(width - paddingX, gridY),
                                strokeWidth = 2f
                            )

                            drawContext.canvas.nativeCanvas.drawText(
                                String.format("%.1f", valAtY),
                                5f,
                                gridY + 8f,
                                android.graphics.Paint().apply {
                                    color = android.graphics.Color.GRAY
                                    textSize = 24f
                                    typeface = android.graphics.Typeface.SANS_SERIF
                                }
                            )
                        }

                        // Fill under the curve gradient path
                        if (points.size > 1) {
                            val fillPath = Path().apply {
                                moveTo(points.first().x, height - paddingY)
                                for (p in points) {
                                    lineTo(p.x, p.y)
                                }
                                lineTo(points.last().x, height - paddingY)
                                close()
                            }
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(primaryColor.copy(alpha = 0.35f), Color.Transparent)
                                )
                            )
                        }

                        // Draw Curve Stroke
                        val path = Path().apply {
                            if (points.isNotEmpty()) {
                                moveTo(points.first().x, points.first().y)
                                for (i in 1 until points.size) {
                                    lineTo(points[i].x, points[i].y)
                                }
                            }
                        }

                        drawPath(
                            path = path,
                            color = primaryColor,
                            style = Stroke(width = 6f)
                        )

                        // Draw points and labels
                        points.forEachIndexed { i, pt ->
                            drawCircle(
                                color = secondaryColor,
                                radius = 10f,
                                center = pt
                            )
                            drawCircle(
                                color = primaryColor,
                                radius = 6f,
                                center = pt
                            )

                            // Numerical values text overlay
                            val valueStr = String.format("%.1f", economies[i])
                            drawContext.canvas.nativeCanvas.drawText(
                                valueStr,
                                pt.x - 30f,
                                pt.y - 18f,
                                android.graphics.Paint().apply {
                                    color = android.graphics.Color.DKGRAY
                                    textSize = 26f
                                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                                }
                            )

                            // Log ID or Index Label at bottom axis
                            val labelStr = "#${i + 1}"
                            drawContext.canvas.nativeCanvas.drawText(
                                labelStr,
                                pt.x - 15f,
                                height - 10f,
                                android.graphics.Paint().apply {
                                    color = android.graphics.Color.GRAY
                                    textSize = 24f
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
