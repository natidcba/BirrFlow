package com.birrflow.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val OpsInk = Color(0xFF080D0B)
private val OpsPanel = Color(0xFF111A16)
private val OpsGreen = Color(0xFF00D98B)
private val OpsGold = Color(0xFFFFC857)
private val OpsMuted = Color(0xFF9BAAA2)

@Composable
fun PlatformOperationsPage(session: AdminSession) {
    var section by remember { mutableStateOf("Releases") }
    var platform by remember { mutableStateOf("both") }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val canManage = session.role == "owner" || session.role == "admin"

    var version by remember { mutableStateOf("") }
    var buildNumber by remember { mutableStateOf("") }
    var minimumVersion by remember { mutableStateOf("") }
    var storeUrl by remember { mutableStateOf("") }
    var releaseNotes by remember { mutableStateOf("") }

    var configKey by remember { mutableStateOf("") }
    var configJson by remember { mutableStateOf("{\"enabled\": true}") }
    var configEnabled by remember { mutableStateOf(true) }

    var campaignTitle by remember { mutableStateOf("") }
    var creativeUrl by remember { mutableStateOf("") }
    var destinationUrl by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().background(OpsInk).verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("PLATFORM CONTROL", color = OpsMuted, fontSize = 10.sp)
        Text("Manage both apps", color = Color.White, fontSize = 23.sp)
        Text("Choose Android, iOS or both for supported platform settings.", color = OpsMuted, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Releases", "Feature flags", "Campaigns").forEach {
                FilterChip(
                    selected = section == it,
                    onClick = { section = it; status = null },
                    label = { Text(it, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = OpsGreen.copy(alpha = .16f),
                        selectedLabelColor = OpsGreen
                    )
                )
            }
        }
        when (section) {
            "Releases" -> {
                Text("REGISTER A RELEASE", color = OpsGold, fontSize = 10.sp)
                PlatformSelector(platform) { platform = it }
                OpsField(version, { version = it }, "Version (e.g. 1.2.0)")
                OpsField(buildNumber, { buildNumber = it.filter(Char::isDigit) }, "Build number", numeric = true)
                OpsField(minimumVersion, { minimumVersion = it }, "Minimum supported version (optional)")
                OpsField(storeUrl, { storeUrl = it }, "Store / TestFlight URL (optional)")
                OpsField(releaseNotes, { releaseNotes = it }, "Release notes", multiline = true)
                Button(
                    onClick = {
                        busy = true; status = null
                        SupabaseAdminApi.saveRelease(session, platform, version, buildNumber.toInt(), minimumVersion, releaseNotes, storeUrl) { result ->
                            busy = false
                            result.onSuccess { status = it }.onFailure { status = it.message ?: "Could not save release." }
                        }
                    },
                    enabled = canManage && !busy && version.isNotBlank() && (buildNumber.toIntOrNull() ?: 0) > 0,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = OpsGreen, contentColor = OpsInk)
                ) { Text(if (busy) "Saving…" else "Save release draft") }
                Text("This registers release metadata only. Native app updates still require signed builds and distribution through the official app stores.", color = OpsMuted, fontSize = 11.sp)
            }
            "Feature flags" -> {
                Text("REMOTE CONFIGURATION", color = OpsGold, fontSize = 10.sp)
                PlatformSelector(platform) { platform = it }
                OpsField(configKey, { configKey = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch in "._-" } }, "Config key")
                OpsField(configJson, { configJson = it }, "JSON value", multiline = true)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Config enabled", color = Color.White)
                        Text("Disable to turn off this config entry", color = OpsMuted, fontSize = 10.sp)
                    }
                    Switch(checked = configEnabled, onCheckedChange = { configEnabled = it })
                }
                Button(
                    onClick = {
                        busy = true; status = null
                        SupabaseAdminApi.upsertRemoteConfig(session, configKey, platform, configJson, configEnabled) { result ->
                            busy = false
                            result.onSuccess { status = it }.onFailure { status = it.message ?: "Could not save config." }
                        }
                    },
                    enabled = canManage && !busy && configKey.length >= 2,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = OpsGreen, contentColor = OpsInk)
                ) { Text(if (busy) "Saving…" else "Save remote config") }
                Text("The backend entry is saved now. Consumer apps must fetch and apply remote config before this setting changes their behavior.", color = OpsMuted, fontSize = 11.sp)
            }
            else -> {
                Text("CREATE AN AD CAMPAIGN DRAFT", color = OpsGold, fontSize = 10.sp)
                PlatformSelector(platform) { platform = it }
                OpsField(campaignTitle, { campaignTitle = it }, "Campaign title")
                OpsField(creativeUrl, { creativeUrl = it }, "Creative image URL (HTTPS)")
                OpsField(destinationUrl, { destinationUrl = it }, "Destination URL (HTTPS)")
                Button(
                    onClick = {
                        busy = true; status = null
                        SupabaseAdminApi.saveCampaignDraft(session, campaignTitle, creativeUrl, destinationUrl, platform) { result ->
                            busy = false
                            result.onSuccess { status = it }.onFailure { status = it.message ?: "Could not save campaign." }
                        }
                    },
                    enabled = canManage && !busy && campaignTitle.isNotBlank()
                        && creativeUrl.startsWith("https://") && destinationUrl.startsWith("https://"),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = OpsGreen, contentColor = OpsInk)
                ) { Text(if (busy) "Saving…" else "Save campaign draft") }
                Text("Campaign delivery is intentionally not activated yet. Consent, opt-out, frequency caps and a real ad-serving provider must be completed first.", color = OpsMuted, fontSize = 11.sp)
            }
        }
        if (!canManage) Text("Your staff role is read-only for these operations.", color = OpsGold, fontSize = 12.sp)
        if (status != null) Text(status!!, color = if (status!!.startsWith("Saved")) OpsGreen else OpsGold, fontSize = 12.sp)
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun PlatformSelector(value: String, onChange: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        listOf("both" to "Both apps", "android" to "Android", "ios" to "iOS").forEach { (key, label) ->
            FilterChip(
                selected = value == key, onClick = { onChange(key) }, label = { Text(label, fontSize = 10.sp) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = OpsGreen.copy(alpha = .16f), selectedLabelColor = OpsGreen)
            )
        }
    }
}

@Composable
private fun OpsField(
    value: String, onChange: (String) -> Unit, label: String,
    numeric: Boolean = false, multiline: Boolean = false
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, modifier = Modifier.fillMaxWidth().then(if (multiline) Modifier.heightIn(min = 100.dp) else Modifier),
        label = { Text(label) }, singleLine = !multiline,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = OpsGreen, unfocusedBorderColor = OpsMuted.copy(alpha = .4f),
            focusedTextColor = Color.White, unfocusedTextColor = Color.White,
            focusedLabelColor = OpsGreen, unfocusedLabelColor = OpsMuted
        )
    )
}
