package com.tfg.redguardiana.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.tfg.redguardiana.model.EscortRequest
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

@Composable
fun ControlsOverlay(
    isGuardian: Boolean,
    myUid: String?,
    emergencyContacts: List<String>,
    myEscortRequest: EscortRequest?,
    pendingEscorts: List<EscortRequest>,
    lastRecordingPath: String?,
    myPhoneNumber: String?,
    verifiedFriends: Map<String, String>,
    friendRequests: List<com.tfg.redguardiana.model.FriendRequest>,
    searchCandidateStatus: String?,
    onRequestEscort: () -> Unit,
    onAcceptEscort: (String) -> Unit,
    onFinishEscort: (String, String?) -> Unit,
    onAddContact: (String) -> Unit,
    onRemoveContact: (String) -> Unit,
    onUpdateMyPhone: (String) -> Unit,
    onSearchPhone: (String) -> Unit,
    onSendFriendRequest: (String) -> Unit,
    onAcceptFriendRequest: (com.tfg.redguardiana.model.FriendRequest) -> Unit,
    onRemoveFriend: (String) -> Unit,
    onGuardianRegisterContent: () -> Unit,
    onSosTriggered: () -> Unit,
    onSosForEscortTriggered: (EscortRequest) -> Unit,
    onOrangeAlertTriggered: () -> Unit
) {
    val context = LocalContext.current
    var showVettingDialog by remember { mutableStateOf(false) }
    var showContactsDialog by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }

    if (showVettingDialog) {
        GuardianVettingDialog(
            onDismiss = { showVettingDialog = false },
            onConfirm = {
                onGuardianRegisterContent()
                showVettingDialog = false
            }
        )
    }

    if (showContactsDialog) {
        EmergencyContactsDialog(
            myPhoneNumber = myPhoneNumber,
            contacts = emergencyContacts,
            verifiedFriends = verifiedFriends,
            friendRequests = friendRequests,
            searchCandidateStatus = searchCandidateStatus,
            onUpdateMyPhone = onUpdateMyPhone,
            onAddContact = onAddContact,
            onRemoveContact = onRemoveContact,
            onSearchPhone = onSearchPhone,
            onSendFriendRequest = onSendFriendRequest,
            onAcceptFriendRequest = onAcceptFriendRequest,
            onRemoveFriend = onRemoveFriend,
            onDismiss = { showContactsDialog = false }
        )
    }

    if (showFeedbackDialog && myEscortRequest != null) {
        FeedbackDialog(
            isGuardian = isGuardian,
            onDismiss = { showFeedbackDialog = false },
            onSubmit = { feedbackStr ->
                onFinishEscort(myEscortRequest.id, feedbackStr)
                showFeedbackDialog = false
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {

            // Sección Guardianes: Solicitudes pendientes
            if (isGuardian && pendingEscorts.isNotEmpty() && myEscortRequest == null) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("🔔 Solicitudes de acompañamiento:", color = Color.White, fontWeight = FontWeight.Bold)
                    pendingEscorts.forEach { req ->
                        Button(
                            onClick = { onAcceptEscort(req.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF673AB7)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Aceptar a ${req.victimUid.take(5)}...")
                        }
                    }
                }
            }

            // Botón Acompáñame a casa / Estado actual
            if (myEscortRequest == null) {
                Button(
                    onClick = onRequestEscort,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    Text(
                        text = "🚶 Acompáñame a casa",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                val isPending = myEscortRequest.status == "pending"
                val buttonText = if (isPending) "📍 Buscando Guardián... (Cancelar)" else "🛡️ Acompañamiento Activo (Parar)"
                val containerColor = if (isPending) Color(0xFF9E9E9E) else Color(0xFF4CAF50)

                Button(
                    onClick = { 
                        if (isPending) {
                            onFinishEscort(myEscortRequest.id, null)
                        } else {
                            showFeedbackDialog = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = containerColor),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    Text(
                        text = buttonText,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                // NUEVO FASE 5: Botón de SOS por Defensa
                if (!isPending && isGuardian && myUid != null && myUid == myEscortRequest.guardianUid) {
                    Button(
                        onClick = { onSosForEscortTriggered(myEscortRequest) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(0.9f)
                    ) {
                        Text(
                            text = "🚨 Lanza SOS por el Defendido",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Fila de alertas
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Alerta Naranja (Fase 3: conectada)
                Button(
                    onClick = onOrangeAlertTriggered,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = "Precaución", tint = Color.White)
                    Text(
                        text = " PRECAUCIÓN",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Alerta Roja (SOS)
                Button(
                    onClick = onSosTriggered,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF44336)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = "🆘 SOS / AYUDA",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Modo Guardián
            if (!isGuardian) {
                Button(
                    onClick = { showVettingDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("🛡️ Convertirse en Guardián", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Text(
                    text = "💚 Modo Guardián Activo",
                    color = Color(0xFF4CAF50),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            // Issue 6: Chip de grabación SOS disponible
            if (lastRecordingPath != null) {
                val file = File(lastRecordingPath)
                if (file.exists()) {
                    Button(
                        onClick = {
                            val uri = androidx.core.content.FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.provider",
                                file
                            )
                            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                                setDataAndType(uri, "audio/mp4")
                                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            try { context.startActivity(intent) } catch (e: Exception) { e.printStackTrace() }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4A148C)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(0.9f)
                    ) {
                        Text("🎤 Grabación SOS disponible", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Contactos de emergencia
            OutlinedButton(
                onClick = { showContactsDialog = true },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("📞 Contactos SOS (${emergencyContacts.size})", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
