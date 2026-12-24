package com.revise.app.ui.profile

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.revise.app.ui.DeveloperCredit
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private val Navy = Color(0xFF101A35)
private val Gold = Color(0xFFD6B45C)
private val Background = Color(0xFFF7F8FC)
private const val WEB_CLIENT_ID = "980680438555-l2nons9jrana60ju68arrak4agbhr4ri.apps.googleusercontent.com"

@Composable
fun ProfileScreen(onBack: (() -> Unit)? = null) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val auth = remember { FirebaseAuth.getInstance() }
    val credentialManager = remember { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()
    var user by remember { mutableStateOf(auth.currentUser) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var showNameEditor by remember { mutableStateOf(false) }
    var editedName by remember { mutableStateOf(user?.displayName.orEmpty()) }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        if (onBack != null) {
            TextButton(onClick = onBack) { Text("← Back", color = MaterialTheme.colorScheme.onBackground) }
        }
        Text("My Profile", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(90.dp).background(Navy, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        user?.displayName?.trim()?.firstOrNull()?.uppercase() ?: "R",
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold,
                        color = Gold
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(user?.displayName ?: "REVISE User", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Text(user?.email ?: "Not signed in", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))

                if (user == null) {
                    Button(
                        enabled = !loading && activity != null,
                        onClick = {
                            scope.launch {
                                loading = true
                                message = null
                                try {
                                    val googleOption = GetGoogleIdOption.Builder()
                                        .setFilterByAuthorizedAccounts(false)
                                        .setServerClientId(WEB_CLIENT_ID)
                                        .setAutoSelectEnabled(false)
                                        .build()
                                    val request = GetCredentialRequest.Builder()
                                        .addCredentialOption(googleOption)
                                        .build()
                                    val result = credentialManager.getCredential(activity!!, request)
                                    val credential = result.credential
                                    if (credential is CustomCredential &&
                                        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                                    ) {
                                        val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                                        val firebaseCredential = GoogleAuthProvider.getCredential(googleCredential.idToken, null)
                                        user = auth.signInWithCredential(firebaseCredential).await().user
                                        message = if (user != null) "Google account connected." else "Sign-in could not be completed."
                                    } else {
                                        message = "Google sign-in returned an unsupported credential."
                                    }
                                } catch (e: Exception) {
                                    message = e.localizedMessage ?: "Google sign-in failed. Please try again."
                                } finally {
                                    loading = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(if (loading) "Connecting..." else "Continue with Google")
                    }
                } else {
                    OutlinedButton(
                        enabled = !loading,
                        onClick = {
                            auth.signOut()
                            scope.launch {
                                try {
                                    credentialManager.clearCredentialState(
                                        androidx.credentials.ClearCredentialStateRequest()
                                    )
                                } catch (_: Exception) { }
                                user = null
                                message = "You have been signed out."
                            }
                        }
                    ) {
                        Text("Sign Out", color = MaterialTheme.colorScheme.onBackground)
                    }
                }
                message?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(it, fontSize = 12.sp, color = if (user != null) Color(0xFF287A45) else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Card(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Account Information", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                    if (user != null) TextButton(onClick = { editedName = user?.displayName.orEmpty(); showNameEditor = true }) { Text("Edit", color = Gold) }
                }
                Spacer(Modifier.height(10.dp))
                Text("Name", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(user?.displayName ?: "Not signed in", fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(8.dp))
                Text("Google Email", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(user?.email ?: "—", fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(8.dp))
                Text("Sign-in Method", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(if (user == null) "—" else "Google", fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground)
            }
        }
        if (showNameEditor) {
            AlertDialog(
                onDismissRequest = { showNameEditor = false },
                title = { Text("Edit Name") },
                text = { OutlinedTextField(value = editedName, onValueChange = { editedName = it }, label = { Text("Account Name") }, singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)) },
                confirmButton = {
                    TextButton(onClick = {
                        val newName = editedName.trim()
                        val currentUser = auth.currentUser
                        if (newName.isNotBlank() && currentUser != null) {
                            loading = true
                            val request = com.google.firebase.auth.UserProfileChangeRequest.Builder().setDisplayName(newName).build()
                            currentUser.updateProfile(request).addOnCompleteListener { task ->
                                loading = false
                                if (task.isSuccessful) { user = auth.currentUser; message = "Name updated successfully."; showNameEditor = false }
                                else message = task.exception?.localizedMessage ?: "Could not update name."
                            }
                        }
                    }, enabled = editedName.trim().isNotEmpty() && !loading) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { showNameEditor = false }) { Text("Cancel") } }
            )
        }
        Card(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("About REVISE", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(5.dp))
                Text("REVISE is a Personal Growth & Life Management App designed to help you build better habits, track your goals, and review your daily progress across personal, intellectual, spiritual growth and self-care.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)
                Spacer(Modifier.height(12.dp))
                DeveloperCredit()
            }
        }
    }
}

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

@Composable
private fun ProfileInfoCard(title: String, description: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(5.dp))
            Text(description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
