package com.tfg.redguardiana.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import android.provider.MediaStore
import java.io.ByteArrayOutputStream
import android.widget.Toast
import com.tfg.redguardiana.ui.GuardianVettingDialog
import com.tfg.redguardiana.MainViewModel

@Composable
fun ProfileScreen(viewModel: MainViewModel) {
    val isGuardian by viewModel.isGuardian.collectAsState()
    val reputation by viewModel.userReputation.collectAsState()
    val helps by viewModel.helpsCount.collectAsState()
    val escorts by viewModel.escortsCount.collectAsState()
    val isVerified by viewModel.isVerified.collectAsState()
    val avatarBase64 by viewModel.avatarBase64.collectAsState()
    val userName by viewModel.userName.collectAsState()
    val totalRating by viewModel.totalRating.collectAsState()
    val ratingCount by viewModel.ratingCount.collectAsState()
    val uid = viewModel.myUid
    
    val context = LocalContext.current
    var showVettingDialog by remember { mutableStateOf(false) }
    var isEditingName by remember { mutableStateOf(false) }
    var nameInput by remember(userName) { mutableStateOf(userName) }

    val level = when {
        reputation > 500 -> "Nivel Platino"
        reputation > 200 -> "Nivel Oro"
        reputation > 50 -> "Nivel Plata"
        else -> "Nivel Bronce"
    }
    
    val avgRating = if (ratingCount > 0) String.format("%.1f", totalRating / ratingCount) else "N/A"

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val bitmap = if (android.os.Build.VERSION.SDK_INT < 28) {
                    MediaStore.Images.Media.getBitmap(context.contentResolver, it)
                } else {
                    val source = android.graphics.ImageDecoder.createSource(context.contentResolver, it)
                    android.graphics.ImageDecoder.decodeBitmap(source)
                }
                
                // Redimensionar para reducir peso de Base64
                val ratio = bitmap.width.toFloat() / bitmap.height.toFloat()
                val width = 300
                val height = (width / ratio).toInt()
                val scaledBitmap = Bitmap.createScaledBitmap(bitmap, width, height, true)
                
                val outputStream = ByteArrayOutputStream()
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
                val byteArray = outputStream.toByteArray()
                val base64String = Base64.encodeToString(byteArray, Base64.DEFAULT)
                
                viewModel.updateAvatarUrl(base64String)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
            modifier = Modifier.fillMaxWidth(),
            shadowElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Shield, contentDescription = "Shield", tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Red Guardiana",
                    style = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(100.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.05f), shape = RoundedCornerShape(bottomStart = 100.dp))
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box {
                            Surface(
                                modifier = Modifier
                                    .size(120.dp)
                                    .border(4.dp, MaterialTheme.colorScheme.primaryContainer, CircleShape)
                                    .padding(4.dp)
                                    .clickable { imagePickerLauncher.launch("image/*") },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                if (!avatarBase64.isNullOrEmpty()) {
                                    val bitmap = try {
                                        val decodedBytes = Base64.decode(avatarBase64, Base64.DEFAULT)
                                        BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                                    } catch (e: Exception) { null }
                                    
                                    if (bitmap != null) {
                                        Image(
                                            bitmap = bitmap.asImageBitmap(),
                                            contentDescription = "Avatar",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                                        )
                                    } else {
                                        Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(24.dp))
                                    }
                                } else {
                                    Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(24.dp))
                                }
                            }
                            if (isGuardian) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(32.dp)
                                        .border(4.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                ) {
                                    Icon(Icons.Filled.Verified, contentDescription = "Verified", tint = Color.White, modifier = Modifier.padding(4.dp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isEditingName) {
                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = { nameInput = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = {
                                        if (nameInput.isNotBlank()) {
                                            viewModel.updateName(nameInput.trim())
                                            isEditingName = false
                                        }
                                    })
                                )
                                IconButton(onClick = {
                                    if (nameInput.isNotBlank()) {
                                        viewModel.updateName(nameInput.trim())
                                        isEditingName = false
                                    }
                                }) {
                                    Icon(Icons.Filled.Check, contentDescription = "Confirmar nombre", tint = MaterialTheme.colorScheme.primary)
                                }
                            } else {
                                Text(
                                    text = userName,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                )
                                IconButton(onClick = { isEditingName = true }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Editar nombre", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Text(
                            text = "UID: ${uid?.take(8) ?: "Desconocido"} • $level",
                            style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )

                        Spacer(modifier = Modifier.height(24.dp))
                        
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val dotColor by animateColorAsState(
                                        targetValue = if (isGuardian) MaterialTheme.colorScheme.primary else Color.Gray,
                                        label = "guardianDotColor"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .background(dotColor, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "Modo Guardián",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                                Switch(
                                    checked = isGuardian,
                                    onCheckedChange = { checked ->
                                        if (isVerified) {
                                            if (checked) viewModel.registerAsGuardian()
                                            else viewModel.unregisterAsGuardian()
                                        } else {
                                            Toast.makeText(context, "Debes certificar tu identidad primero.", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(text = "Vetting y Certificación", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    VettingCard(
                        icon = Icons.Filled.Badge, 
                        title = "Identidad y Test", 
                        desc = if (isVerified) "Validada oficialmente." else "Pendiente de validar.", 
                        isCompleted = isVerified,
                        onClick = { if (!isVerified) showVettingDialog = true }
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(text = "Impacto Comunitario", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ImpactCard(title = "AYUDAS REALIZADAS", value = helps.toString(), isPrimary = true, modifier = Modifier.weight(1f))
                    ImpactCard(title = "ACOMPAÑAMIENTOS", value = escorts.toString(), isPrimary = false, modifier = Modifier.weight(1f))
                }
                
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier.padding(24.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("VALORACIÓN MEDIA", style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold))
                            Row(modifier = Modifier.padding(top = 4.dp)) {
                                repeat(5) { Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp)) }
                            }
                        }
                        Text(avgRating, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black))
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(text = "Seguridad y Registros", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 1.dp
                ) {
                    Column {
                        SettingsRow(icon = Icons.Filled.Mic, title = "Grabaciones de Alarma", iconBgColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f), iconColor = MaterialTheme.colorScheme.error) {
                            Toast.makeText(context, "Los audios se guardan en la carpeta Download del dispositivo.", Toast.LENGTH_LONG).show()
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp), color = MaterialTheme.colorScheme.surfaceVariant)
                        SettingsRow(icon = Icons.Filled.ContactPhone, title = "Contactos de Emergencia", iconBgColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f), iconColor = MaterialTheme.colorScheme.tertiary) {}
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp), color = MaterialTheme.colorScheme.surfaceVariant)
                        SettingsRow(icon = Icons.Filled.NotificationsActive, title = "Preferencias de Alerta", iconBgColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f), iconColor = MaterialTheme.colorScheme.secondary) {}
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp), color = MaterialTheme.colorScheme.surfaceVariant)
                        SettingsRow(icon = Icons.Filled.School, title = "Tutorial de Intervención", iconBgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f), iconColor = MaterialTheme.colorScheme.primary) {}
                    }
                }
            }

            Spacer(modifier = Modifier.height(100.dp))
        }
    }

    if (showVettingDialog) {
        GuardianVettingDialog(
            onDismiss = { showVettingDialog = false },
            onConfirm = {
                viewModel.verifyIdentity("DNI-VERIFICADO")
                showVettingDialog = false
            }
        )
    }
}

@Composable
fun VettingCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, desc: String, isCompleted: Boolean, onClick: () -> Unit = {}) {
    Surface(
        modifier = Modifier.width(160.dp).clickable { onClick() },
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(8.dp))
                }
                if (isCompleted) {
                    Text("OK", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(desc, style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
        }
    }
}

@Composable
fun ImpactCard(title: String, value: String, isPrimary: Boolean, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.height(120.dp),
        color = if (isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.Bottom) {
            Text(text = value, style = MaterialTheme.typography.displayLarge.copy(color = if (isPrimary) Color.White else MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold))
            Text(title, style = MaterialTheme.typography.labelSmall.copy(color = if (isPrimary) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
fun SettingsRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, iconBgColor: Color, iconColor: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(24.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                color = iconBgColor,
                shape = CircleShape,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(icon, contentDescription = title, tint = iconColor, modifier = Modifier.padding(8.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
