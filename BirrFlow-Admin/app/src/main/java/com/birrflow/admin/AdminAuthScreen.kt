package com.birrflow.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AdminAuthScreen(onSignedIn: (AdminSession) -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var success by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFF080D0B)).padding(26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.AdminPanelSettings, null, tint = Color(0xFF00D98B), modifier = Modifier.size(58.dp))
        Spacer(Modifier.height(18.dp))
        Text("BIRRFLOW  •  ADMIN", color = Color(0xFFFFC857), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Text(if (creating) "Create your account" else "Admin sign in", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Secure access to the BirrFlow control center", color = Color(0xFF9BAAA2), fontSize = 12.sp)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = email, onValueChange = { email = it.trim() }, modifier = Modifier.fillMaxWidth(),
            label = { Text("Email address") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text("Password") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
        if (message != null) {
            Text(message!!, color = if (success) Color(0xFF00D98B) else Color(0xFFFFC857), fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp))
        }
        Button(
            onClick = {
                busy = true
                message = null
                if (creating) {
                    SupabaseAdminApi.signUp(email, password) { result ->
                        busy = false
                        result.onSuccess {
                            success = true
                            message = "$it Your account still needs an owner/admin role before it can open the control center."
                            creating = false
                        }.onFailure {
                            success = false
                            message = it.message ?: "Account creation failed."
                        }
                    }
                } else {
                    SupabaseAdminApi.signIn(email, password) { result ->
                        busy = false
                        result.onSuccess(onSignedIn).onFailure {
                            success = false
                            message = it.message ?: "Sign-in failed."
                        }
                    }
                }
            },
            enabled = !busy && email.contains("@") && password.length >= 8,
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00D98B), contentColor = Color(0xFF080D0B))
        ) {
            if (busy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            else Text(if (creating) "Create account" else "Sign in")
        }
        TextButton(onClick = { creating = !creating; message = null; success = false }) {
            Text(if (creating) "Already registered? Sign in" else "Create a new account", color = Color(0xFFFFC857))
        }
        Text(
            "New accounts do not automatically receive admin privileges. Owner access is assigned separately and securely.",
            color = Color(0xFF9BAAA2), fontSize = 10.sp
        )
    }
}
