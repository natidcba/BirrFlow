package com.birrflow.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.birrflow.app.R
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

    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Image(painterResource(R.drawable.negus_lion), "NEGUS lion emblem", Modifier.fillMaxWidth().height(185.dp), contentScale = ContentScale.Fit)
        Text("NEGUS", style = Tx.display, color = c.text)
        Text("BIRRFLOW", style = Tx.label, color = c.income)
        Text("Your money. Your phone. Your control.", style = Tx.body, color = c.textDim)
        Spacer(Modifier.height(22.dp))
        GlassCard(Modifier.fillMaxWidth(), tilt = false, corner = 24.dp) {
            when (mode) {
                "unlock" -> {
                    Text("Welcome back, ${last?.name.orEmpty()}", style = Tx.h1, color = c.text)
                    Text("Enter your 6-digit password to unlock this account.", style = Tx.small, color = c.textDim)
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
                    Text("Create a local account or log in to one on this phone.", style = Tx.small, color = c.textDim)
                    Spacer(Modifier.height(16.dp))
                    PrimaryButton("Get Started", { mode = "register" }, Modifier.fillMaxWidth())
                    GhostButton("Log In", { mode = "login" }, Modifier.fillMaxWidth())
                }
                "login" -> {
                    Text("Log in", style = Tx.h1, color = c.text)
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
        Text("Accounts and financial records stay on this device. SMS features remain unchanged.", style = Tx.small, color = c.textDim)
    }
}