package com.tfg.redguardiana.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import com.tfg.redguardiana.ui.FeedbackDialog
import com.tfg.redguardiana.MainViewModel

@Composable
fun SosScreen(viewModel: MainViewModel, navController: androidx.navigation.NavController) {
    val context = LocalContext.current
    val myEscortRequest by viewModel.myEscortRequest.collectAsState()
    val nearestGuardian by viewModel.nearestGuardianInfo.collectAsState()
    val isGuardian by viewModel.isGuardian.collectAsState()
    val activeAlertMode by viewModel.activeAlertMode.collectAsState()
    var showFeedbackDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Bar "Centro de Emergencia"
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Shield, contentDescription = "Shield", tint = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Centro de Emergencia",
                        style = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }

        // Main Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Mantén la calma. Selecciona tu nivel de alerta.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 32.dp, top = 16.dp)
            )

            // Banner cancelar
            androidx.compose.animation.AnimatedVisibility(
                visible = activeAlertMode != null,
                modifier = Modifier.padding(bottom = 24.dp).fillMaxWidth()
            ) {
                val bannerColor = if (activeAlertMode == "red") Color(0xFFF44336) else Color(0xFFFF9800)
                val bannerText = if (activeAlertMode == "red") "🆘 MODO SOS ACTIVO" else "⚠️ MODO PRECAUCIÓN ACTIVO"
                Button(
                    onClick = { viewModel.cancelAlert() },
                    colors = ButtonDefaults.buttonColors(containerColor = bannerColor),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Text(
                        text = "$bannerText  —  DESACTIVAR",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                }
            }

            // ALERTA ROJA
            val infiniteTransition = rememberInfiniteTransition(label = "sosPulse")
            val sosScale by infiniteTransition.animateFloat(
                initialValue = 0.97f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 900),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "sosScale"
            )
            Button(
                onClick = { 
                    viewModel.triggerSos(context)
                    navController.navigate("map") { launchSingleTop = true }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { scaleX = sosScale; scaleY = sosScale }
                    .shadow(20.dp, RoundedCornerShape(24.dp), ambientColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f))
            ) {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)) {
                    // Texto principal
                    Column(modifier = Modifier.align(Alignment.CenterStart)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = CircleShape,
                                modifier = Modifier.size(56.dp)
                            ) {
                                Icon(Icons.Filled.Emergency, contentDescription = null, tint = Color.White, modifier = Modifier.padding(12.dp))
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = "ALERTA ROJA / SOS",
                                style = MaterialTheme.typography.titleLarge.copy(color = Color.White, fontWeight = FontWeight.Bold)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Emergencia Real. Notifica a todos y llama al 112",
                            style = MaterialTheme.typography.bodyLarge.copy(color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ALERTA NARANJA
            Button(
                onClick = { 
                    viewModel.triggerOrangeAlert()
                    navController.navigate("map") { launchSingleTop = true }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)) {
                    Column(modifier = Modifier.align(Alignment.CenterStart)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = CircleShape,
                                modifier = Modifier.size(56.dp)
                            ) {
                                Icon(Icons.Filled.Error, contentDescription = null, tint = Color.White, modifier = Modifier.padding(12.dp))
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = "ALERTA NARANJA",
                                style = MaterialTheme.typography.titleLarge.copy(color = Color.White, fontWeight = FontWeight.Bold)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Siento Inseguridad. Notifica a guardianes cercanos",
                            style = MaterialTheme.typography.bodyLarge.copy(color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // ACOMPAÑAME A CASA
            Surface(
                color = if (myEscortRequest == null) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().shadow(if (myEscortRequest != null) 8.dp else 0.dp, RoundedCornerShape(24.dp)),
                onClick = {
                    if (myEscortRequest == null) {
                        viewModel.requestEscort()
                    } else {
                        showFeedbackDialog = true
                    }
                }
            ) {
                Row(
                    modifier = Modifier.padding(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Icon(Icons.Filled.DirectionsWalk, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(16.dp))
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            val escortText = if (myEscortRequest == null) "ACOMPÁÑAME A CASA" else "CANCELAR ACOMPAÑAMIENTO"
                            Text(text = escortText, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface))
                            val subtext = if (myEscortRequest == null) "Monitoreo activo en tiempo real" else "Compartiendo ubicación con guardianes"
                            Text(text = subtext, style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                        }
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // INFO GUARDIÁN CERCANO
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(24.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                        shape = CircleShape,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(12.dp))
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        val statusText = if (isGuardian) "MODO GUARDIÁN ACTIVO" else "TU GUARDIÁN MÁS CERCANO"
                        Text(text = statusText, style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold))
                        Text(text = nearestGuardian ?: "Buscando...", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface))
                    }
                }
            }
        }
    }

    if (showFeedbackDialog && myEscortRequest != null) {
        FeedbackDialog(
            isGuardian = isGuardian,
            onDismiss = { showFeedbackDialog = false },
            onSubmit = { rating ->
                viewModel.finishEscort(myEscortRequest!!.id, rating)
                showFeedbackDialog = false
            }
        )
    }
}
