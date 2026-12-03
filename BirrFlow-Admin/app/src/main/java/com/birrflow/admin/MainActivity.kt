package com.birrflow.admin

import android.os.Bundle
import android.os.Build
import android.app.KeyguardManager
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

private val Ink = Color(0xFF080D0B)
private val Panel = Color(0xFF111A16)
private val Panel2 = Color(0xFF17251E)
private val Emerald = Color(0xFF00D98B)
private val Gold = Color(0xFFFFC857)
private val Muted = Color(0xFF9BAAA2)
private val Danger = Color(0xFFFF7777)

class MainActivity : ComponentActivity() {
    private var unlocked by mutableStateOf(false)
    private var authMessage by mutableStateOf<String?>(null)
    private var adminSession by mutableStateOf<AdminSession?>(null)
    private lateinit var biometricPrompt: BiometricPrompt
    private lateinit var promptInfo: BiometricPrompt.PromptInfo

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        biometricPrompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    unlocked = true
                    authMessage = null
                }
                override fun onAuthenticationError(code: Int, message: CharSequence) {
                    if (code == BiometricPrompt.ERROR_NEGATIVE_BUTTON && Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                        requestDeviceCredential()
                    } else {
                        authMessage = message.toString()
                    }
                }
                override fun onAuthenticationFailed() {
                    authMessage = "Fingerprint not recognized. Try again."
                }
            })
        val promptBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock BirrFlow Admin")
            .setSubtitle("Verify your identity to access the control center")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            promptBuilder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
        } else {
            promptBuilder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .setNegativeButtonText("Use device PIN")
        }
        promptInfo = promptBuilder.build()
        setContent {
            AdminTheme {
                when {
                    !unlocked -> LockScreen(authMessage, ::authenticate)
                    adminSession == null -> AdminAuthScreen(onSignedIn = { adminSession = it })
                    else -> AdminHome(
                        session = adminSession!!,
                        onLock = { unlocked = false; authenticate() },
                        onSignOut = { adminSession = null }
                    )
                }
            }
        }
        authenticate()
    }

    private fun requestDeviceCredential() {
        val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        if (!keyguard.isDeviceSecure) {
            authMessage = "Set a secure screen lock in Android Settings before using the admin app."
            return
        }
        @Suppress("DEPRECATION")
        val intent = keyguard.createConfirmDeviceCredentialIntent("Unlock BirrFlow Admin", "Confirm your device PIN or password")
        if (intent != null) {
            @Suppress("DEPRECATION")
            startActivityForResult(intent, 4102)
        } else {
            authMessage = "Device credential verification is unavailable."
        }
    }

    @Deprecated("Handled for Android versions below 11")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 4102) {
            if (resultCode == RESULT_OK) {
                unlocked = true
                authMessage = null
            } else {
                unlocked = false
                authMessage = "Device verification was cancelled."
            }
        }
    }

    private fun authenticate() {
        val manager = BiometricManager.from(this)
        val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        else BiometricManager.Authenticators.BIOMETRIC_STRONG
        val available = manager.canAuthenticate(authenticators)
        if (available == BiometricManager.BIOMETRIC_SUCCESS) {
            biometricPrompt.authenticate(promptInfo)
        } else {
            authMessage = when (available) {
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "Set up a fingerprint or device screen lock in Android Settings first."
                BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "This device has no supported biometric hardware. Set a secure screen lock."
                BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> "Biometric hardware is temporarily unavailable."
                else -> "Device authentication is not available. Check your Android security settings."
            }
        }
    }
}

@Composable
private fun AdminTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(background = Ink, surface = Panel, primary = Emerald, secondary = Gold), content = content)
}

@Composable
private fun LockScreen(message: String?, onUnlock: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Ink).padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Rounded.Shield, null, tint = Emerald, modifier = Modifier.size(66.dp))
        Spacer(Modifier.height(22.dp))
        Text("BIRRFLOW  •  ADMIN", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Text("BirrFlow Control", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Your admin workspace is protected.", color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(28.dp))
        Surface(color = Panel, shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.Fingerprint, null, tint = Emerald, modifier = Modifier.size(58.dp))
                Text("Verify it's you", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
                Text("Use your fingerprint or device PIN", color = Muted, fontSize = 12.sp)
            }
        }
        if (message != null) Text(message, color = Gold, fontSize = 12.sp, modifier = Modifier.padding(top = 18.dp))
        Button(onClick = onUnlock, modifier = Modifier.fillMaxWidth().padding(top = 22.dp), colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Ink)) {
            Icon(Icons.Rounded.Fingerprint, null); Spacer(Modifier.width(8.dp)); Text("Unlock admin")
        }
    }
}

private val tabs = listOf("Overview", "Users", "Activity", "Settings")

@Composable
private fun AdminHome(session: AdminSession, onLock: () -> Unit, onSignOut: () -> Unit) {
    var selected by remember { mutableStateOf("Overview") }
    var announcementTitle by remember { mutableStateOf("") }
    var announcementBody by remember { mutableStateOf("") }
    var savedDraft by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var activityFilter by remember { mutableStateOf("All") }
    var showAbout by remember { mutableStateOf(false) }
    var metrics by remember { mutableStateOf<Map<String, String>?>(null) }
    var metricsError by remember { mutableStateOf<String?>(null) }
    var platformTarget by remember { mutableStateOf("both") }
    var publishing by remember { mutableStateOf(false) }
    var publishStatus by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(session.accessToken) {
        SupabaseAdminApi.fetchOverview(session) { result ->
            result.onSuccess { metrics = it; metricsError = null }
                .onFailure { metricsError = it.message ?: "Could not load platform metrics." }
        }
    }

    Scaffold(containerColor = Ink, bottomBar = {
        NavigationBar(containerColor = Panel) {
            tabs.forEach { item ->
                NavigationBarItem(selected = selected == item, onClick = { selected = item },
                    icon = { Icon(when(item) { "Users" -> Icons.Rounded.People; "Activity" -> Icons.Rounded.Analytics; "Settings" -> Icons.Rounded.Settings; else -> Icons.Rounded.Dashboard }, item) },
                    label = { Text(item) },
                    colors = NavigationBarItemDefaults.colors(selectedIconColor = Emerald, selectedTextColor = Emerald, indicatorColor = Emerald.copy(alpha = .12f), unselectedIconColor = Muted, unselectedTextColor = Muted))
            }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().background(Ink).padding(padding)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("BIRRFLOW  •  ADMIN", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text(selected, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text("${session.role.uppercase()} ACCESS", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
                }
                IconButton(onClick = onLock) { Icon(Icons.Rounded.Lock, "Lock app", tint = Emerald) }
            }
            when (selected) {
                "Overview" -> OverviewPage(metrics, metricsError, onNavigate = { selected = it })
                "Users" -> UsersPage(session, search, { search = it })
                "Activity" -> ActivityPage(activityFilter, { activityFilter = it })
                "Operations" -> PlatformOperationsPage(session)
                "Announcements" -> AnnouncementsPage(
                    title = announcementTitle,
                    onTitleChange = { announcementTitle = it },
                    body = announcementBody,
                    onBodyChange = { announcementBody = it },
                    saved = savedDraft,
                    onSave = { savedDraft = true },
                    platformTarget = platformTarget,
                    onPlatformTarget = { platformTarget = it; publishStatus = null },
                    publishing = publishing,
                    publishStatus = publishStatus,
                    canPublish = session.role == "owner" || session.role == "admin",
                    onPublish = {
                        publishing = true
                        publishStatus = null
                        SupabaseAdminApi.publishAnnouncement(session, announcementTitle, announcementBody, platformTarget) { result ->
                            publishing = false
                            result.onSuccess { publishStatus = it; announcementTitle = ""; announcementBody = ""; savedDraft = false }
                                .onFailure { publishStatus = it.message ?: "Publishing failed." }
                        }
                    }
                )
                else -> SettingsPage(onLock, { showAbout = true })
            }
        }
    }
    if (showAbout) AlertDialog(onDismissRequest = { showAbout = false }, confirmButton = { TextButton(onClick = { showAbout = false }) { Text("Close") } },
        title = { Text("BirrFlow Admin") }, text = { Text("BirrFlow Admin workspace. This is the private control app for the BirrFlow Android and iOS clients.") }, containerColor = Panel)
}

@Composable
private fun PageColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
}

@Composable
private fun OverviewPage(metrics: Map<String, String>?, error: String?, onNavigate: (String) -> Unit) {
    PageColumn {
        Text("PLATFORM SNAPSHOT", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Registered users", metrics?.get("registered_users") ?: "—", metrics?.let { "Live cloud accounts" } ?: (error ?: "Loading backend…"), Icons.Rounded.People, Modifier.weight(1f))
            MetricCard("Active users", metrics?.get("active_users") ?: "—", "Accounts not restricted", Icons.Rounded.Person, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Android devices", metrics?.get("android_installations") ?: "—", "Registered installations", Icons.Rounded.Android, Modifier.weight(1f))
            MetricCard("iOS devices", metrics?.get("ios_installations") ?: "—", "Registered installations", Icons.Rounded.PhoneIphone, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Transactions", metrics?.get("transactions_total") ?: "—", "Cloud ledger records", Icons.Rounded.ReceiptLong, Modifier.weight(1f))
            MetricCard("Announcements", metrics?.get("published_announcements") ?: "—", "Published notices", Icons.Rounded.Campaign, Modifier.weight(1f))
        }
        SectionTitle("SYSTEM STATUS")
        StatusRow("Admin authentication", "Device biometrics", Emerald)
        StatusRow("Shared database", if (metrics != null) "Connected" else "Unavailable", if (metrics != null) Emerald else Gold)
        StatusRow("Consumer app sync", "Awaiting Android/iOS clients", Gold)
        StatusRow("Audit logging", "Enabled", Emerald)
        if (metricsError != null) Text(metricsError, color = Gold, fontSize = 11.sp)
        SectionTitle("ADMIN SHORTCUTS")
        ModuleRow(Icons.Rounded.People, "User management", "Browse and manage registered accounts")
        ModuleRow(Icons.Rounded.Campaign, "Announcements", "Publish notices to Android, iOS or both", onClick = { onNavigate("Announcements") })
        ModuleRow(Icons.Rounded.SystemUpdate, "Platform operations", "Release records, remote settings and campaign drafts", onClick = { onNavigate("Operations") })
        ModuleRow(Icons.Rounded.Policy, "Security & audit", "Review privileged access")
        Text("Metrics are fetched from the BirrFlow Supabase project. Financial totals remain unavailable until the consumer ledger is migrated and verified.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(vertical = 10.dp))
    }
}

@Composable
private fun UsersPage(session: AdminSession, search: String, onSearch: (String) -> Unit) {
    var users by remember { mutableStateOf<List<AdminUser>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var actionMessage by remember { mutableStateOf<String?>(null) }
    val canManage = session.role == "owner" || session.role == "admin"

    fun loadUsers() {
        loading = true
        SupabaseAdminApi.fetchUsers(session, search) { result ->
            loading = false
            result.onSuccess { users = it; error = null }
                .onFailure { error = it.message ?: "Could not load the user directory." }
        }
    }

    LaunchedEffect(session.accessToken, search) { loadUsers() }

    PageColumn {
        OutlinedTextField(value = search, onValueChange = onSearch, modifier = Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Search by display name") }, leadingIcon = { Icon(Icons.Rounded.Search, null) },
            colors = fieldColors())
        if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Emerald)
        if (error != null) Text(error!!, color = Gold, fontSize = 12.sp)
        if (actionMessage != null) Text(actionMessage!!, color = Emerald, fontSize = 12.sp)
        if (!loading && users.isEmpty() && error == null) {
            Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.People, null, tint = Muted, modifier = Modifier.size(38.dp))
                    Text("No matching accounts", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
                    Text("Only accounts registered through BirrFlow cloud authentication appear here.", color = Muted, fontSize = 12.sp)
                }
            }
        }
        users.forEach { user ->
            Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(user.displayName, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text("Created ${user.createdAt.take(10)}", color = Muted, fontSize = 10.sp)
                        }
                        Text(user.accountStatus.uppercase(), color = when(user.accountStatus) {
                            "active" -> Emerald
                            "suspended" -> Danger
                            else -> Gold
                        }, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("Account ID: ${user.id}", color = Muted, fontSize = 9.sp)
                    if (canManage) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = {
                                SupabaseAdminApi.setUserStatus(session, user.id, "active") { result ->
                                    result.onSuccess { actionMessage = "Account reactivated."; loadUsers() }
                                        .onFailure { actionMessage = it.message ?: "Action failed." }
                                }
                            }) { Text("Activate") }
                            TextButton(onClick = {
                                SupabaseAdminApi.setUserStatus(session, user.id, "restricted") { result ->
                                    result.onSuccess { actionMessage = "Account restricted."; loadUsers() }
                                        .onFailure { actionMessage = it.message ?: "Action failed." }
                                }
                            }) { Text("Restrict", color = Gold) }
                            TextButton(onClick = {
                                SupabaseAdminApi.setUserStatus(session, user.id, "suspended") { result ->
                                    result.onSuccess { actionMessage = "Account suspended."; loadUsers() }
                                        .onFailure { actionMessage = it.message ?: "Action failed." }
                                }
                            }) { Text("Suspend", color = Danger) }
                        }
                    }
                }
            }
        }
        Text("Actions are checked by the backend and written to the audit log. Private transaction descriptions are not shown here.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun ActivityPage(filter: String, onFilter: (String) -> Unit) {
    PageColumn {
        Text("PLATFORM EVENT LOG", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("All", "Security", "Accounts", "System").forEach {
                FilterChip(selected = filter == it, onClick = { onFilter(it) }, label = { Text(it) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Emerald.copy(alpha = .16f), selectedLabelColor = Emerald))
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Icon(Icons.Rounded.History, null, tint = Emerald, modifier = Modifier.size(30.dp))
                Text("No activity records yet", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
                Text("The audit table is defined in the backend migration. Events will show here after the backend is deployed and the app begins recording them.", color = Muted, fontSize = 12.sp)
            }
        }
        SectionTitle("EVENT CATEGORIES")
        StatusRow("Admin sign-ins", "Audit-ready", Emerald)
        StatusRow("Account changes", "Awaiting backend", Gold)
        StatusRow("Announcements", "Awaiting backend", Gold)
        StatusRow("Security events", "Audit-ready", Emerald)
    }
}

@Composable
private fun AnnouncementsPage(title: String, onTitleChange: (String) -> Unit, body: String, onBodyChange: (String) -> Unit, saved: Boolean, onSave: () -> Unit, platformTarget: String, onPlatformTarget: (String) -> Unit, publishing: Boolean, publishStatus: String?, canPublish: Boolean, onPublish: () -> Unit) {
    PageColumn {
        Text("PLATFORM COMMUNICATION", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        OutlinedTextField(value = title, onValueChange = onTitleChange, modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("Announcement title") }, colors = fieldColors())
        OutlinedTextField(value = body, onValueChange = onBodyChange, modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp),
            label = { Text("Message") }, placeholder = { Text("Write an update for BirrFlow users…") }, colors = fieldColors())
        Button(onClick = onSave, enabled = title.isNotBlank() && body.isNotBlank(), modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Ink)) {
            Icon(Icons.Rounded.Save, null); Spacer(Modifier.width(8.dp)); Text("Save draft for this session")
        }
        if (saved) Text("Draft saved in this app session. It is not uploaded or published.", color = Emerald, fontSize = 12.sp)
        SectionTitle("TARGET PLATFORMS")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("both" to "Both", "android" to "Android", "ios" to "iOS").forEach { (value, label) ->
                FilterChip(selected = platformTarget == value, onClick = { onPlatformTarget(value) }, label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Emerald.copy(alpha = .16f), selectedLabelColor = Emerald))
            }
        }
        SectionTitle("PUBLISHING")
        StatusRow("Backend connection", "Supabase connected", Emerald)
        Text("Publishing is restricted to owner/admin accounts. The server checks permissions and records an audit event.", color = Muted, fontSize = 12.sp)
        Button(onClick = onPublish, enabled = canPublish && !publishing && title.isNotBlank() && body.isNotBlank(), modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Ink)) {
            if (publishing) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            else { Icon(Icons.Rounded.CloudUpload, null); Spacer(Modifier.width(8.dp)); Text("Publish announcement") }
        }
        if (publishStatus != null) Text(publishStatus, color = if (publishStatus.startsWith("Published")) Emerald else Gold, fontSize = 12.sp)
    }
}

@Composable
private fun SettingsPage(onLock: () -> Unit, onAbout: () -> Unit, onSignOut: () -> Unit) {
    PageColumn {
        SectionTitle("SECURITY")
        StatusRow("Biometric lock", "Always enabled", Emerald)
        StatusRow("Screen-lock fallback", "Device PIN / password", Emerald)
        ModuleRow(Icons.Rounded.Key, "Admin access", "Roles are enforced by the backend")
        ModuleRow(Icons.Rounded.Policy, "Privacy & permissions", "Financial records are not exposed to the admin client")
        SectionTitle("PREFERENCES & SUPPORT")
        ModuleRow(Icons.Rounded.Info, "About BirrFlow Admin", "Version 1.2 · BirrFlow Control Center", onClick = onAbout)
        Button(onClick = onLock, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Panel2, contentColor = Emerald)) {
            Icon(Icons.Rounded.Lock, null); Spacer(Modifier.width(8.dp)); Text("Lock admin app")
        }
        OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.Logout, null); Spacer(Modifier.width(8.dp)); Text("Sign out of admin account")
        }
        Text("The biometric gate is mandatory. Persistent account preferences and notification delivery will be added with the connected backend.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun MetricCard(title: String, value: String, note: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Surface(modifier, color = Panel, shape = RoundedCornerShape(17.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icon, null, tint = Emerald, modifier = Modifier.size(20.dp))
            Text(value, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(note, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun SectionTitle(value: String) {
    Text(value, color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, modifier = Modifier.padding(top = 5.dp))
}

@Composable
private fun StatusRow(title: String, status: String, color: Color) {
    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(13.dp)).padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color.White, fontSize = 13.sp)
        Text(status, color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ModuleRow(icon: ImageVector, title: String, detail: String, onClick: (() -> Unit)? = null) {
    Surface(onClick = { onClick?.invoke() }, color = Panel, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, tint = Emerald, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(detail, color = Muted, fontSize = 11.sp)
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = Muted)
        }
    }
}

@Composable
private fun SettingSwitch(title: String, detail: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, color = Muted, fontSize = 11.sp)
        }
        Switch(checked, onCheckedChange = onChecked, colors = SwitchDefaults.colors(checkedThumbColor = Ink, checkedTrackColor = Emerald))
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Emerald, unfocusedBorderColor = Muted.copy(alpha = .4f),
    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
    focusedPlaceholderColor = Muted, unfocusedPlaceholderColor = Muted
)
