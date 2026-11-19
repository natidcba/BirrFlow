package com.birrflow.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.birrflow.app.data.AccountStore
import com.birrflow.app.data.LocalAccount
import com.birrflow.app.ui.components.BfChip
import com.birrflow.app.ui.components.GhostButton
import com.birrflow.app.ui.components.GlassCard
import com.birrflow.app.ui.components.PrimaryButton
import com.birrflow.app.ui.theme.Bf
import com.birrflow.app.ui.theme.Tx

@Composable
fun AccountAccessScreen(store: AccountStore, onAuthenticated: (LocalAccount) -> Unit) {
    val c = Bf.c
    val last = store.lastAccount
    var mode by remember(last?.id) { mutableStateOf(if (last != null) "unlock" else "welcome") }
    var name by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("Personal User") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF06130F), Color(0xFF080B0D), Color(0xFF030506))))
            .statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(10.dp))
        // Compact NEGUS / BirrFlow brand lockup
        Box(
            Modifier.size(76.dp)
                .background(Brush.linearGradient(listOf(Color(0xFF00E58A), Color(0xFF087B50))), RoundedCornerShape(24.dp))
                .border(1.dp, Color(0xFF72FFC0), RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("ብር", color = Color(0xFF04100B), fontSize = 34.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(10.dp))
        Text("BirrFlow", style = Tx.display, color = Color.White)
        Text("NEGUS  •  ንጉስ", style = Tx.label, color = Color(0xFFFFC247))
        Spacer(Modifier.height(12.dp))
        Text(
            "Your money, clearly in your hands.",
            style = Tx.body, color = Color(0xFFD5E8DF), textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        // Short product explanation in all three requested languages
        Column(
            Modifier.fillMaxWidth()
                .background(Color(0xFF101A17), RoundedCornerShape(18.dp))
                .border(1.dp, Color(0xFF244B3B), RoundedCornerShape(18.dp))
                .padding(horizontal = 15.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text("EN  •  Track income and expenses. Manage your money with confidence.", color = Color(0xFFE5F2EC), fontSize = 12.sp, textAlign = TextAlign.Center)
            Text("አማ  •  ገቢና ወጪዎን ይከታተሉ፤ ገንዘብዎን በቀላሉ ያስተዳድሩ።", color = Color(0xFFE5F2EC), fontSize = 12.sp, textAlign = TextAlign.Center)
            Text("ORM  •  Galii fi baasii kee hordofi; maallaqa kee salphaatti bulchi.", color = Color(0xFFE5F2EC), fontSize = 12.sp, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(22.dp))
        GlassCard(Modifier.fillMaxWidth(), tilt = false, corner = 26.dp) {
            when (mode) {
                "unlock" -> {
                    Text("Welcome back, ${last?.name.orEmpty()}", style = Tx.h1, color = c.text)
                    Text("Enter your 6-digit password to unlock this account.", style = Tx.small, color = c.textDim)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(password, { password = it.filter(Char::isDigit).take(6); error = null },
                        Modifier.fillMaxWidth(), label = { Text("6-digit password") }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
                    error?.let { Text(it, color = c.expense, style = Tx.small) }
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton("Unlock BirrFlow", { store.unlockLast(password).onSuccess(onAuthenticated).onFailure { error = it.message } },
                        Modifier.fillMaxWidth(), enabled = password.length == 6)
                    GhostButton("Use another account", { mode = "login"; password = ""; error = null }, Modifier.fillMaxWidth())
                    GhostButton("Create a new account", { mode = "register"; password = ""; error = null }, Modifier.fillMaxWidth())
                }
                "welcome" -> {
                    Text("Welcome to BirrFlow", style = Tx.h1, color = c.text)
                    Text("A simple way to understand where your money goes.", style = Tx.small, color = c.textDim)
                    Spacer(Modifier.height(16.dp))
                    PrimaryButton("Get Started", { mode = "register" }, Modifier.fillMaxWidth())
                    GhostButton("Log In", { mode = "login" }, Modifier.fillMaxWidth())
                }
                "login" -> {
                    Text("Welcome back", style = Tx.h1, color = c.text)
                    Text("Log in to continue to your money dashboard.", style = Tx.small, color = c.textDim)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(contact, { contact = it; error = null }, Modifier.fillMaxWidth(), label = { Text("Email or phone") }, singleLine = true)
                    OutlinedTextField(password, { password = it.filter(Char::isDigit).take(6); error = null }, Modifier.fillMaxWidth(),
                        label = { Text("6-digit password") }, singleLine = true, visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
                    error?.let { Text(it, color = c.expense, style = Tx.small) }
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton("Log In", { store.login(contact, password).onSuccess(onAuthenticated).onFailure { error = it.message } },
                        Modifier.fillMaxWidth(), enabled = contact.isNotBlank() && password.length == 6)
                    GhostButton("Back", { mode = if (last != null) "unlock" else "welcome" }, Modifier.fillMaxWidth())
                }
                else -> {
                    Text("Create your account", style = Tx.h1, color = c.text)
                    Text("Set up your BirrFlow profile in a few steps.", style = Tx.small, color = c.textDim)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(name, { name = it; error = null }, Modifier.fillMaxWidth(), label = { Text("Full name") }, singleLine = true)
                    OutlinedTextField(contact, { contact = it; error = null }, Modifier.fillMaxWidth(), label = { Text("Email or phone") }, singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    Text("Choose account type", style = Tx.label, color = c.textDim)
                    AccountStore.ROLES.forEach { item -> BfChip(item, role == item, { role = item }, Modifier.padding(vertical = 3.dp)) }
                    OutlinedTextField(password, { password = it.filter(Char::isDigit).take(6); error = null }, Modifier.fillMaxWidth(),
                        label = { Text("Create 6-digit password") }, singleLine = true, visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
                    Text("This same 6-digit password unlocks your account next time.", style = Tx.small, color = c.textDim)
                    error?.let { Text(it, color = c.expense, style = Tx.small) }
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton("Create Account", {
                        store.register(name, contact, role, password).onSuccess(onAuthenticated).onFailure { error = it.message }
                    }, Modifier.fillMaxWidth(), enabled = name.isNotBlank() && contact.isNotBlank() && password.length == 6)
                    GhostButton("Back", { mode = if (last != null) "unlock" else "welcome" }, Modifier.fillMaxWidth())
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("Your accounts and financial records stay on this device. SMS features remain unchanged.",
            style = Tx.small, color = Color(0xFF91A99C), textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
    }
}
