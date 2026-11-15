package com.tinypalette.app.ui.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun ParentLockDialog(
    onDismiss: () -> Unit,
    onToggleKioskMode: () -> Unit
) {
    var num1 by remember { mutableIntStateOf((3..9).random()) }
    var num2 by remember { mutableIntStateOf((3..9).random()) }
    var answerInput by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            border = androidx.compose.foundation.BorderStroke(3.dp, Color(0xFF455A64)),
            shadowElevation = 16.dp,
            modifier = Modifier.width(320.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🔒 Parents & Teachers Gate",
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    color = Color(0xFF263238)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Solve to unlock settings & kiosk mode:\n$num1 × $num2 = ?",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF37474F)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = answerInput,
                    onValueChange = {
                        answerInput = it
                        isError = false
                    },
                    isError = isError,
                    placeholder = { Text("Answer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(0.8f)
                )

                if (isError) {
                    Text(
                        text = "Incorrect, please try again",
                        color = Color.Red,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = Color.Gray)
                    }

                    Button(
                        onClick = {
                            val expected = num1 * num2
                            if (answerInput.trim().toIntOrNull() == expected) {
                                onToggleKioskMode()
                                onDismiss()
                            } else {
                                isError = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00897B))
                    ) {
                        Text("Lock / Unlock App", color = Color.White)
                    }
                }
            }
        }
    }
}
