package com.birrflow.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF080D0B)
private val Panel = Color(0xFF111A16)
private val Emerald = Color(0xFF00D98B)
private val Gold = Color(0xFFFFC857)
private val Muted = Color(0xFF9BAAA2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AdminTheme { AdminHome() } }
    }
}

@Composable
private fun AdminTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Panel, primary = Emerald, secondary = Gold,
        onBackground = Color.White, onSurface = Color.White
    ), content = content)
}

@Composable
private fun AdminHome() {
    var selected by remember { mutableStateOf("Overview") }
    Scaffold(containerColor = Ink, bottomBar = {
        NavigationBar(containerColor = Panel, contentColor = Muted) {
            listOf("Overview", "Users", "Activity", "Settings").forEach { item ->
                NavigationBarItem(
                    selected = selected == item,
                    onClick = { selected = item },
                    icon = { Icon(when(item) {
                        "Users" -> Icons.Rounded.People
                        "Activity" -> Icons.Rounded.Analytics
                        "Settings" -> Icons.Rounded.Settings
                        else -> Icons.Rounded.Dashboard
                    }, contentDescription = item) },
                    label = { Text(item) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Emerald, selectedTextColor = Emerald,
                        indicatorColor = Emerald.copy(alpha = .12f),
                        unselectedIconColor = Muted, unselectedTextColor = Muted
                    )
                )
            }
        }
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(Ink).padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text("NEGUS  •  ADMIN", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text("Control center", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        Text("BirrFlow platform overview", color = Muted, fontSize = 13.sp)
                    }
                    Surface(shape = RoundedCornerShape(16.dp), color = Emerald.copy(alpha = .12f)) {
                        Icon(Icons.Rounded.Shield, null, tint = Emerald, modifier = Modifier.padding(13.dp).size(28.dp))
                    }
                }
            }
            item {
                Surface(color = Color(0xFF17251E), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.Lock, null, tint = Gold)
                        Column {
                            Text("Secure admin workspace", color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text("Backend connection required before live account data or admin actions are enabled.", color = Muted, fontSize = 12.sp)
                        }
                    }
                }
            }
            item { Text("PLATFORM SNAPSHOT", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricCard("Registered users", "—", "Awaiting backend", Icons.Rounded.People, Modifier.weight(1f))
                        MetricCard("Active users", "—", "Awaiting backend", Icons.Rounded.PersonCheck, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricCard("Transactions", "—", "Private data protected", Icons.Rounded.ReceiptLong, Modifier.weight(1f))
                        MetricCard("Platform status", "Setup", "Initial foundation", Icons.Rounded.Verified, Modifier.weight(1f))
                    }
                }
            }
            item {
                Text("ADMIN MODULES", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleRow(Icons.Rounded.ManageAccounts, "User management", "Search accounts and manage access")
                    ModuleRow(Icons.Rounded.Campaign, "Announcements", "Prepare platform-wide updates")
                    ModuleRow(Icons.Rounded.Policy, "Audit & security", "Review privileged actions and access")
                }
            }
            item {
                Text("Preview foundation · Live features activate after secure backend setup.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(vertical = 8.dp))
            }
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, note: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Surface(modifier, color = Panel, shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = Emerald, modifier = Modifier.size(21.dp))
            Text(value, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(note, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun ModuleRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, detail: String) {
    Surface(color = Panel, shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            Icon(icon, null, tint = Emerald, modifier = Modifier.size(23.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(detail, color = Muted, fontSize = 11.sp)
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = Muted)
        }
    }
}
