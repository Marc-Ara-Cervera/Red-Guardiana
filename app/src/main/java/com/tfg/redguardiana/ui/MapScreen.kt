package com.tfg.redguardiana.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import com.tfg.redguardiana.model.SafeHaven
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.tfg.redguardiana.MainViewModel
import com.tfg.redguardiana.R
import com.tfg.redguardiana.model.StaticReport

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val currentLocation by viewModel.currentLocation.collectAsState()
    val isGuardian by viewModel.isGuardian.collectAsState()
    val guardianLocations by viewModel.guardianLocations.collectAsState()
    val staticReports by viewModel.staticReports.collectAsState()
    val safeHavens by viewModel.safeHavens.collectAsState()
    val emergencyContacts by viewModel.emergencyContacts.collectAsState()
    val myEscortRequest by viewModel.myEscortRequest.collectAsState()
    val pendingEscorts by viewModel.pendingEscorts.collectAsState()
    val myUid = viewModel.myUid
    val activeAlertPins by viewModel.activeAlertPins.collectAsState()
    val activeAlertMode by viewModel.activeAlertMode.collectAsState()
    val lastRecordingPath by viewModel.lastRecordingPath.collectAsState()
    val incomingMsg by viewModel.incomingEmergencyMessage.collectAsState()
    
    // Social
    val myPhoneNumber by viewModel.myPhoneNumber.collectAsState()
    val friendRequests by viewModel.friendRequests.collectAsState()
    val verifiedFriends by viewModel.verifiedFriends.collectAsState()
    val searchCandidateStatus by viewModel.searchCandidateStatus.collectAsState()

    var selectedReport by remember { mutableStateOf<StaticReport?>(null) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(40.4168, -3.7038), 12f)
    }

    var hasCenteredCamera by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var reportLatLng by remember { mutableStateOf<LatLng?>(null) }
    var showHavensSheet by remember { mutableStateOf(false) }
    var pendingEscortToAccept by remember { mutableStateOf<com.tfg.redguardiana.model.EscortRequest?>(null) }

    LaunchedEffect(currentLocation) {
        currentLocation?.let { loc ->
            if (!hasCenteredCamera) {
                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(loc, 15f))
                hasCenteredCamera = true
            }
        }
    }

    // Fase 3: Diálogo de reporte anónimo
    if (showReportDialog && reportLatLng != null) {
        ReportDialog(
            latitude = reportLatLng!!.latitude,
            longitude = reportLatLng!!.longitude,
            onDismiss = {
                showReportDialog = false
                reportLatLng = null
            },
            onConfirm = { description ->
                viewModel.submitStaticReport(reportLatLng!!, description)
                showReportDialog = false
                reportLatLng = null
                Toast.makeText(context, "📍 Reporte enviado correctamente", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Issue 4: BottomSheet de detalle de reporte al clicar pin
    selectedReport?.let { report ->
        ReportDetailSheet(
            report = report,
            onDismiss = { selectedReport = null },
            onConfirm = { viewModel.confirmReport(report.id) }
        )
    }

    // Issue 5: Diálogo de mensaje de emergencia entrante
    incomingMsg?.let { msg ->
        AlertDialog(
            onDismissRequest = { viewModel.clearIncomingEmergencyMessage() },
            title = { Text("🚨 Alerta de emergencia", fontWeight = FontWeight.Bold, color = Color(0xFFF44336)) },
            text = { Text(msg) },
            confirmButton = {
                Button(onClick = { viewModel.clearIncomingEmergencyMessage() }) {
                    Text("Entendido")
                }
            }
        )
    }

    pendingEscortToAccept?.let { req ->
        AlertDialog(
            onDismissRequest = { pendingEscortToAccept = null },
            title = { Text("Aceptar Acompañamiento") },
            text = { Text("¿Deseas aceptar esta solicitud y compartir tu ubicación para acompañar a esta persona?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.acceptEscort(req.id)
                    pendingEscortToAccept = null
                }) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { pendingEscortToAccept = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(isMyLocationEnabled = currentLocation != null),
            uiSettings = MapUiSettings(zoomControlsEnabled = false),
            onMapLongClick = { latLng ->
                reportLatLng = latLng
                showReportDialog = true
            }
        ) {
            val safeHavenIcon = remember(context) { bitmapDescriptorFromVector(context, R.drawable.ic_safe_haven) }

            safeHavens.forEach { haven ->
                Marker(
                    state = MarkerState(position = haven.toLatLng()),
                    title = haven.name,
                    snippet = haven.type,
                    icon = safeHavenIcon
                )
            }

            val guardianIcon = if (context.resources.getIdentifier("ic_green_dot_marker", "drawable", context.packageName) != 0) {
                remember(context) { bitmapDescriptorFromVector(context, R.drawable.ic_green_dot_marker) }
            } else {
                BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
            }

            guardianLocations.forEach { (uid, latLng) ->
                Marker(
                    state = MarkerState(position = latLng),
                    title = "Guardián",
                    icon = guardianIcon
                )
            }

            // Fase 3: Reportes anónimos — ahora con onClick para Issue 4
            val reportIcon = remember(context) { bitmapDescriptorFromVector(context, R.drawable.ic_report_pin) }
            staticReports.forEach { report ->
                Marker(
                    state = MarkerState(position = report.toLatLng()),
                    title = "⚠️ Zona insegura",
                    snippet = "Toca para ver detalles",
                    icon = reportIcon,
                    onClick = {
                        selectedReport = report
                        true // consumimos el evento para no abrir el InfoWindow estándar
                    }
                )
            }

            // Issue 2: Pines de alertas activas (naranjas y rojas) en tiempo real
            activeAlertPins.forEach { pin ->
                val (color, dotIconRes) = if (pin.type == "red") {
                    Color.Red to R.drawable.ic_red_dot_marker
                } else {
                    Color(0xFFFFA500) to R.drawable.ic_orange_dot_marker
                }

                val label = if (pin.type == "red") "🆘 Alerta SOS" else "⚠️ Precaución"
                val position = LatLng(pin.latitude, pin.longitude)

                // Representación de círculo (área de efecto/visual)
                Circle(
                    center = position,
                    radius = if (pin.type == "red") 50.0 else 30.0,
                    fillColor = color.copy(alpha = 0.2f),
                    strokeColor = color,
                    strokeWidth = 2f
                )

                // Representación de punto (marcador interactivo con icono de punto)
                val alertDotIcon = remember(context, dotIconRes) { bitmapDescriptorFromVector(context, dotIconRes) }
                Marker(
                    state = MarkerState(position = position),
                    title = label,
                    snippet = if (pin.issuerType == "third_party") "Alertado por un Guardián" else "Reportado por la propia persona",
                    icon = alertDotIcon,
                    anchor = androidx.compose.ui.geometry.Offset(0.5f, 0.5f) // Centrar el punto
                )
            }

            // Fase 4: Solicitudes de Acompáñame a casa
            val defaultEscortIcon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_VIOLET)
            if (isGuardian) {
                pendingEscorts.forEach { req ->
                    Marker(
                        state = MarkerState(position = LatLng(req.latitude, req.longitude)),
                        title = "🚶 Solicitud: ${req.victimUid.take(5)}",
                        snippet = "Esperando guardián... (Toca para aceptar)",
                        icon = defaultEscortIcon,
                        onClick = {
                            pendingEscortToAccept = req
                            true
                        }
                    )
                }
            }

            myEscortRequest?.let { req ->
                Marker(
                    state = MarkerState(position = LatLng(req.latitude, req.longitude)),
                    title = "🚶 Acompañamiento Activo",
                    icon = defaultEscortIcon
                )
            }
        }

        // Issue 3: Banner de modo alerta activo (corregido a la parte de abajo)
        AnimatedVisibility(
            visible = activeAlertMode != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            val bannerColor = if (activeAlertMode == "red") Color(0xFFF44336) else Color(0xFFFF9800)
            val bannerText = if (activeAlertMode == "red") "🆘 MODO SOS ACTIVO" else "⚠️ MODO PRECAUCIÓN ACTIVO"
            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = { viewModel.cancelAlert() },
                    colors = ButtonDefaults.buttonColors(containerColor = bannerColor),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "$bannerText  —  Pulsa para desactivar",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Se superpondrán los controles aquí
        // Barra de búsqueda / Top bar del mapa
        val searchBarTopPadding = 16.dp
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = searchBarTopPadding, start = 16.dp, end = 16.dp)
                .fillMaxWidth()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 4.dp
            ) {
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier
                        .clickable { showHavensSheet = true }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(androidx.compose.material.icons.Icons.Default.AddLocation, contentDescription = "Search", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "¿A dónde vas? Busca calles o zonas...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
            }
        }

        // Eliminado botón de inyección para TFG por falta de función en ViewModel
    }

    if (showHavensSheet) {
        val sheetState = rememberModalBottomSheetState()
        ModalBottomSheet(
            onDismissRequest = { showHavensSheet = false },
            sheetState = sheetState
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Puntos Seguros Cercanos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(16.dp))
                LazyColumn {
                    items(safeHavens) { haven ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    showHavensSheet = false
                                    cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(haven.toLatLng(), 16f))
                                },
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(text = haven.name, fontWeight = FontWeight.Bold)
                                Text(text = haven.type, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (safeHavens.isEmpty()) {
                        item {
                            Text("No hay puntos seguros en tu zona.", color = Color.Gray, modifier = Modifier.padding(16.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

fun bitmapDescriptorFromVector(context: Context, @DrawableRes vectorResId: Int): BitmapDescriptor? {
    val vectorDrawable = ContextCompat.getDrawable(context, vectorResId) ?: return null
    vectorDrawable.setBounds(0, 0, vectorDrawable.intrinsicWidth * 2, vectorDrawable.intrinsicHeight * 2)
    val bitmap = Bitmap.createBitmap(
        vectorDrawable.intrinsicWidth * 2,
        vectorDrawable.intrinsicHeight * 2,
        Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(bitmap)
    vectorDrawable.draw(canvas)
    return BitmapDescriptorFactory.fromBitmap(bitmap)
}
