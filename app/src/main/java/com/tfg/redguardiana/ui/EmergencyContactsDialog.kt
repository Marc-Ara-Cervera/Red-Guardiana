package com.tfg.redguardiana.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tfg.redguardiana.model.FriendRequest

@Composable
fun EmergencyContactsDialog(
    myPhoneNumber: String?,
    contacts: List<String>,
    verifiedFriends: Map<String, String>,
    friendRequests: List<FriendRequest>,
    searchCandidateStatus: String?,
    onUpdateMyPhone: (String) -> Unit,
    onAddContact: (String) -> Unit,
    onRemoveContact: (String) -> Unit,
    onSearchPhone: (String) -> Unit,
    onSendFriendRequest: (String) -> Unit,
    onAcceptFriendRequest: (FriendRequest) -> Unit,
    onRemoveFriend: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newPhone by remember { mutableStateOf("") }
    var searchPhone by remember { mutableStateOf("") }
    var myNewPhone by remember { mutableStateOf(myPhoneNumber ?: "") }
    var showMyPhoneEdit by remember { mutableStateOf(myPhoneNumber == null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.People, contentDescription = "Social", tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = " Red de Confianza",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 450.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // SECCIÓN: MI PERFIL
                item {
                    Text("📱 Mi Número (para ser encontrado)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                    if (showMyPhoneEdit) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = myNewPhone,
                                onValueChange = { myNewPhone = it },
                                label = { Text("Tu teléfono") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            IconButton(onClick = { 
                                if (myNewPhone.length >= 9) {
                                    onUpdateMyPhone(myNewPhone)
                                    showMyPhoneEdit = false
                                }
                            }) {
                                Icon(Icons.Filled.Check, contentDescription = "Guardar", tint = Color.Green)
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(text = myPhoneNumber ?: "No registrado", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.weight(1f))
                            TextButton(onClick = { showMyPhoneEdit = true }) {
                                Text("Editar")
                            }
                        }
                    }
                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                }

                // SECCIÓN: AMIGOS VERIFICADOS (APP)
                item {
                    Text("💚 Amigos Verificados (con la App)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF2E7D32))
                }
                if (verifiedFriends.isEmpty()) {
                    item {
                        Text("No tienes amigos confirmados aún.", fontSize = 12.sp, color = Color.Gray)
                    }
                } else {
                    items(verifiedFriends.toList()) { (uid, phone) ->
                        FriendItem(phone = phone, isFriend = true, onAction = { onRemoveFriend(uid) })
                    }
                }

                // SECCIÓN: SOLICITUDES PENDIENTES
                if (friendRequests.isNotEmpty()) {
                    item {
                        Text("📩 Solicitudes Pendientes", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFFFF9800))
                    }
                    items(friendRequests) { req ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(req.fromPhone, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                Button(
                                    onClick = { onAcceptFriendRequest(req) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text("Aceptar", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // SECCIÓN: BUSCAR Y AÑADIR
                item {
                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                    Text("🔍 Buscar amigos por teléfono", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = searchPhone,
                            onValueChange = { 
                                searchPhone = it
                                if (it.length >= 9) onSearchPhone(it)
                            },
                            placeholder = { Text("Ej: 600000000") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            trailingIcon = {
                                if (searchPhone.length >= 9) {
                                    when (searchCandidateStatus) {
                                        "found" -> Icon(Icons.Filled.CheckCircle, "Encontrado", tint = Color(0xFF4CAF50))
                                        "not_found" -> Icon(Icons.Filled.Error, "No encontrado", tint = Color.Red)
                                        "searching" -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    }
                                }
                            }
                        )
                        IconButton(onClick = { 
                            if (searchPhone.length >= 9) {
                                onSendFriendRequest(searchPhone)
                                searchPhone = ""
                            }
                        }) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = "Enviar solicitud", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    if (searchPhone.length >= 9) {
                        if (searchCandidateStatus == "found") {
                            Text("✨ ¡Usuario encontrado! Puedes enviarle una solicitud.", color = Color(0xFF2E7D32), fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                        } else if (searchCandidateStatus == "not_found") {
                            Text("Esta persona aún no tiene la aplicación.", color = Color.Gray, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }

                // SECCIÓN: CONTACTOS EXTERNOS (SMS)
                item {
                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                    Text("📞 Contactos Externos (vía SMS)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.Gray)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newPhone,
                            onValueChange = { newPhone = it },
                            placeholder = { Text("Añadir número manual") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        IconButton(onClick = { 
                            if (newPhone.length >= 9) {
                                onAddContact(newPhone)
                                newPhone = ""
                            }
                        }) {
                            Icon(Icons.Filled.Add, contentDescription = "Añadir")
                        }
                    }
                }
                items(contacts) { phone ->
                    FriendItem(phone = phone, isFriend = false, onAction = { onRemoveContact(phone) })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}

@Composable
fun FriendItem(phone: String, isFriend: Boolean, onAction: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isFriend) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isFriend) "💎 $phone" else "📞 $phone",
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            IconButton(onClick = onAction, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Filled.Delete, 
                    contentDescription = "Eliminar", 
                    tint = if (isFriend) Color.Gray else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
