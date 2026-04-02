package com.tfg.redguardiana.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tfg.redguardiana.model.StaticReport
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDetailSheet(
    report: StaticReport,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    val timeAgo = run {
        val diff = System.currentTimeMillis() - report.timestamp
        val minutes = diff / 60_000
        val hours = minutes / 60
        when {
            hours >= 24 -> "${hours / 24}d atrás"
            hours >= 1 -> "${hours}h atrás"
            minutes >= 1 -> "${minutes}min atrás"
            else -> "Ahora mismo"
        }
    }

    val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        .format(Date(report.timestamp))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Warning,
                    contentDescription = "Zona insegura",
                    tint = Color(0xFFFF9800),
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = "Zona Insegura Reportada",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "📝 Descripción",
                fontWeight = FontWeight.SemiBold,
                color = Color.Gray,
                fontSize = 13.sp
            )
            Text(
                text = report.description.ifBlank { "Sin descripción adicional." },
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row {
                Column(modifier = Modifier.weight(1f)) {
                    Text("🕐 Hace", color = Color.Gray, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(timeAgo, fontSize = 15.sp)
                    Text(dateStr, color = Color.Gray, fontSize = 12.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("📍 Coordenadas", color = Color.Gray, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "%.4f, %.4f".format(abs(report.latitude), abs(report.longitude)),
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cerrar")
                }
                Spacer(modifier = Modifier.width(12.dp))
                Button(
                    onClick = {
                        onConfirm()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("⚠️ Confirmar zona (${report.confirmations})", fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
