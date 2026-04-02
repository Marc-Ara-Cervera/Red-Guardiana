package com.tfg.redguardiana.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tfg.redguardiana.MainViewModel
import com.tfg.redguardiana.ui.ReportDialog
import com.tfg.redguardiana.ui.ReportDetailSheet
import com.tfg.redguardiana.model.StaticReport
import androidx.compose.foundation.clickable
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

@Composable
fun ReportsScreen(viewModel: MainViewModel) {
    val staticReports by viewModel.staticReports.collectAsState()

    val currentLocation by viewModel.currentLocation.collectAsState()
    var showReportDialog by remember { mutableStateOf(false) }
    var selectedReport by remember { mutableStateOf<StaticReport?>(null) }
    
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(40.4168, -3.7038), 12f)
    }

    // Centrar mapa si hay ubicación
    androidx.compose.runtime.LaunchedEffect(currentLocation) {
        currentLocation?.let {
            cameraPositionState.position = CameraPosition.fromLatLngZoom(it, 14f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Mapa real
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState
        ) {
            staticReports.forEach { report ->
                Marker(
                    state = MarkerState(position = report.toLatLng()),
                    title = "⚠️ Zona insegura",
                    onClick = {
                        selectedReport = report
                        true
                    }
                )
            }
        }

        // Panel Inferior Unificado
        AnimatedVisibility(
            visible = true,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            enter = slideInVertically { it / 2 } + fadeIn()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                shadowElevation = 16.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(top = 16.dp, bottom = 32.dp)
                ) {
                    // Cucharón / Handle
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(6.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                            .align(Alignment.CenterHorizontally)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Zonas Críticas",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showReportDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = CircleShape,
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("REPORTAR", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Tarjetas deslizables (Row con scroll y padding interno en lugar de externo)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp), // Padding interno para que no corte repentinamente en la pantalla
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (staticReports.isEmpty()) {
                            Text("No hay reportes recientes", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 32.dp))
                        }

                        for (report in staticReports.take(10)) {
                            val timeAgo = (System.currentTimeMillis() - report.timestamp) / (1000 * 60)
                            val timeText = if (timeAgo < 60) "Hace ${timeAgo}min" else "Hace ${timeAgo / 60}h"

                            ReportCard(
                                title = "Reporte de Seguridad",
                                description = report.description,
                                time = timeText,
                                senderName = report.senderName,
                                onClick = { selectedReport = report },
                                icon = Icons.Filled.Warning,
                                iconColor = MaterialTheme.colorScheme.tertiary,
                                iconBgColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.2f)
                            )
                        }
                    }
                }
            }
        } // AnimatedVisibility
    } // outer Box

    if (showReportDialog) {
        val loc = currentLocation ?: LatLng(0.0, 0.0)
        ReportDialog(
            latitude = loc.latitude,
            longitude = loc.longitude,
            onDismiss = { showReportDialog = false },
            onConfirm = { desc ->
                viewModel.submitStaticReport(loc, desc)
                showReportDialog = false
            }
        )
    }

    selectedReport?.let { report ->
        ReportDetailSheet(
            report = report,
            onDismiss = { selectedReport = null },
            onConfirm = { viewModel.confirmReport(report.id) }
        )
    }
}

@Composable
fun ReportCard(title: String, description: String, time: String, senderName: String, onClick: () -> Unit, icon: androidx.compose.ui.graphics.vector.ImageVector, iconColor: Color, iconBgColor: Color) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.width(280.dp).clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(color = iconBgColor, shape = CircleShape) {
                    Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.padding(8.dp))
                }
                Text(text = time, style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(text = description, style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant), modifier = Modifier.padding(top = 4.dp))
            
            Spacer(modifier = Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = MaterialTheme.colorScheme.primary, shape = CircleShape, modifier = Modifier.size(24.dp).border(2.dp, Color.White, CircleShape)) {
                    Box(contentAlignment = Alignment.Center) { 
                        Text(senderName.take(1).uppercase(), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) 
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = senderName, style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
            }
        }
    }
}
