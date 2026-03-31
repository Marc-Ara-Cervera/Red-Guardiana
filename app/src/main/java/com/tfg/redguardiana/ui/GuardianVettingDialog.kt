package com.tfg.redguardiana.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class Question(
    val text: String,
    val options: List<String>,
    val correctIndex: Int
)

val preventionQuestions = listOf(
    Question(
        "Si detectas una situación de acoso y quieres intervenir como testigo, ¿qué debes evitar hacer?",
        listOf("Hacer ruido para distraer.", "Preguntar a la víctima si necesita que te quedes.", "Hacerte el héroe y usar la violencia directamente."),
        2
    ),
    Question(
        "¿Cuál es el objetivo principal del Modo Guardián (Punto Verde)?",
        listOf("Perseguir intrusos en la calle.", "Ejercer de apoyo comunitario y ofrecer vigilancia pasiva.", "Llamar a la policía ante cualquier persona sospechosa."),
        1
    ),
    Question(
        "Ante una emergencia grave donde la vida corre peligro, lo primero es:",
        listOf("Intentar detener al agresor.", "Pulsar la Alerta Roja y/o llamar al 112 inmediatamente.", "Escribir en el grupo de WhatsApp del barrio."),
        1
    )
)

@Composable
fun GuardianVettingDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    var dniText by remember { mutableStateOf("") }
    // 0 = Entrada, 1 = Simulando carga, 2 = DNI Validado
    var dniState by remember { mutableStateOf(0) } 
    var testPassed by remember { mutableStateOf(false) }
    var showTestDialog by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    if (showTestDialog) {
        MiniTestDialog(
            onDismiss = { showTestDialog = false },
            onPassed = { 
                testPassed = true
                showTestDialog = false 
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "🛡️ Validar Guardián", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Para ser un punto verde debes verificar tu identidad y conocer los protocolos de prevención.",
                    style = MaterialTheme.typography.bodyMedium
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                if (dniState == 0) {
                    OutlinedTextField(
                        value = dniText,
                        onValueChange = { dniText = it },
                        label = { Text("DNI o NIE") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (dniText.isNotBlank()) {
                                dniState = 1
                                scope.launch {
                                    delay(1500) // Simular llamada a API de validación
                                    dniState = 2
                                }
                            }
                        },
                        enabled = dniText.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Verificar Identidad")
                    }
                } else if (dniState == 1) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Verificando documento con el emisor...", color = Color.Gray)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "Validado", tint = Color(0xFF4CAF50))
                        Text(
                            text = " Identidad verificada ($dniText)",
                            color = Color(0xFF4CAF50),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { 
                        if (!testPassed) showTestDialog = true 
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (testPassed) Color(0xFF4CAF50) else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (testPassed) Color.White else MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (testPassed) "✅ Mini-test superado" else "Realizar mini-test de prevención")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = testPassed && dniState == 2,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Confirmar y Activar")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun MiniTestDialog(
    onDismiss: () -> Unit,
    onPassed: () -> Unit
) {
    var currentQuestionIndex by remember { mutableStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var showError by remember { mutableStateOf(false) }

    val question = preventionQuestions[currentQuestionIndex]

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "📚 Test de Intervención (${currentQuestionIndex + 1}/${preventionQuestions.size})")
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(text = question.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(16.dp))

                question.options.forEachIndexed { index, optionText ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (selectedOption == index),
                            onClick = { 
                                selectedOption = index
                                showError = false
                            }
                        )
                        Text(
                            text = optionText,
                            modifier = Modifier.padding(start = 8.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                if (showError) {
                    Text(
                        text = "Respuesta incorrecta. Piénsalo bien, el objetivo es la prevención comunitaria y evitar la exposición al riesgo.",
                        color = Color.Red,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedOption == question.correctIndex) {
                        if (currentQuestionIndex < preventionQuestions.size - 1) {
                            currentQuestionIndex++
                            selectedOption = null
                            showError = false
                        } else {
                            onPassed()
                        }
                    } else {
                        showError = true
                    }
                },
                enabled = selectedOption != null
            ) {
                Text(if (currentQuestionIndex < preventionQuestions.size - 1) "Siguiente" else "Finalizar Test")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}
