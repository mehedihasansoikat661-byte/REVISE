package com.revise.app.ui.profile

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF101A35)
private val Gold = Color(0xFFD6B45C)
private val Background = Color(0xFFF7F8FC)

private const val PROFILE_PREFS = "revise_profile"
private const val KEY_DISPLAY_NAME = "display_name"
private const val KEY_EMAIL = "email"

@Composable
fun ProfileScreen() {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences(PROFILE_PREFS, Context.MODE_PRIVATE)
    }
    var displayName by remember {
        mutableStateOf(preferences.getString(KEY_DISPLAY_NAME, "REVISE User") ?: "REVISE User")
    }
    var email by remember {
        mutableStateOf(preferences.getString(KEY_EMAIL, "") ?: "")
    }
    var showEditDialog by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf(displayName) }
    var editEmail by remember { mutableStateOf(email) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(20.dp)
    ) {
        Text(
            "My Profile",
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            color = Navy
        )

        Spacer(Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .background(Navy, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        displayName.trim().firstOrNull()?.uppercase() ?: "R",
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold,
                        color = Gold
                    )
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    displayName,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )

                Text(
                    if (email.isBlank()) "No email added" else email,
                    fontSize = 13.sp,
                    color = Color.Gray
                )

                Spacer(Modifier.height(16.dp))

                OutlinedButton(
                    onClick = {
                        editName = displayName
                        editEmail = email
                        showEditDialog = true
                    }
                ) {
                    Text("Edit Profile", color = Navy)
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        ProfileInfoCard(
            title = "Account Information",
            description = "Your profile details are saved on this device."
        )
        ProfileInfoCard(
            title = "Google Account",
            description = "Google sign-in is not connected yet."
        )
        ProfileInfoCard(
            title = "About REVISE",
            description = "Personal Growth & Life Management App"
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Developed by MD. Mehedi Hasan Ibna Mahbub",
            modifier = Modifier.fillMaxWidth(),
            fontSize = 12.sp,
            color = Color.Gray
        )
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile", color = Navy) },
            text = {
                Column {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Display Name") },
                        singleLine = true
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = editEmail,
                        onValueChange = { editEmail = it },
                        label = { Text("Email (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val safeName = editName.trim().ifBlank { "REVISE User" }
                        val safeEmail = editEmail.trim()
                        preferences.edit()
                            .putString(KEY_DISPLAY_NAME, safeName)
                            .putString(KEY_EMAIL, safeEmail)
                            .apply()
                        displayName = safeName
                        email = safeEmail
                        showEditDialog = false
                    }
                ) {
                    Text("Save", color = Navy)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        )
    }
}

@Composable
private fun ProfileInfoCard(title: String, description: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(
                title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Navy
            )
            Spacer(Modifier.height(5.dp))
            Text(
                description,
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
}
