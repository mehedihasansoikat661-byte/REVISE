package com.revise.app.ui.profile

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
fun ProfileScreen() {
    val context = LocalContext.current
    val activity = context.findActivity()
    val auth = remember { FirebaseAuth.getInstance() }
    val credentialManager = remember { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()
    var user by remember { mutableStateOf(auth.currentUser) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().background(Background).padding(20.dp)
    ) {
        Text("My Profile", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Navy)
        Spacer(Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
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
                Text(user?.displayName ?: "REVISE User", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Navy)
                Text(user?.email ?: "Not signed in", fontSize = 13.sp, color = Color.Gray)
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
                        colors = ButtonDefaults.buttonColors(containerColor = Navy)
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
                        Text("Sign Out", color = Navy)
                    }
                }
                message?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(it, fontSize = 12.sp, color = if (user != null) Color(0xFF287A45) else Color.Gray)
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        ProfileInfoCard(
            title = "Account Information",
            description = if (user == null) "Sign in with Google to connect your account." else "Your Google account is connected to REVISE."
        )
        Card(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("About REVISE", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Navy)
                Spacer(Modifier.height(5.dp))
                Text("Personal Growth & Life Management App", fontSize = 12.sp, color = Color.Gray)
                Spacer(Modifier.height(12.dp))
                Text("Developed by", fontSize = 12.sp, color = Color.Gray)
                Text(
                    "MD. Mehedi Hasan Ibna Mahbub",
                    modifier = Modifier.clickable {
                        val facebookIntent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://www.facebook.com/mehedihasan.297")
                        )
                        context.startActivity(facebookIntent)
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1877F2)
                )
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
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Navy)
            Spacer(Modifier.height(5.dp))
            Text(description, fontSize = 12.sp, color = Color.Gray)
        }
    }
}
