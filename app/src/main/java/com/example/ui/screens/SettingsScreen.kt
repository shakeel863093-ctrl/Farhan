package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.cloud.onGoogleSignInClicked
import com.example.data.cloud.signOutGoogle
import com.example.data.local.UserPreferences
import com.example.data.remote.ExternalMusicService
import com.example.data.remote.ExternalServiceLauncher
import com.example.model.AccentPreset
import com.example.model.SUPPORTED_LANGUAGES
import com.example.model.ThemeMode
import com.example.ui.components.GlassChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalMuseColors
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusLocalBadge
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.google.firebase.auth.FirebaseUser

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    currentUser: FirebaseUser?,
    isCloudSyncing: Boolean,
    cloudSyncStatus: String?,
    sleepTimerRemainingSec: Int?,
    contentPadding: PaddingValues,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccent: (AccentPreset) -> Unit,
    onSetAutoPlayNext: (Boolean) -> Unit,
    onSetSaveHistory: (Boolean) -> Unit,
    onSetHighContrastGlass: (Boolean) -> Unit,
    onSetShowPreviewNotice: (Boolean) -> Unit,
    onToggleLanguage: (String) -> Unit,
    onSetListenerName: (String) -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onSyncCloudNow: () -> Unit,
    onAuthChanged: () -> Unit,
    onClearHistory: () -> Unit
) {
    val accent = LocalMuseColors.current.accent
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var showApkGuide by remember { mutableStateOf(false) }
    var nameInput by remember(preferences.listenerName) { mutableStateOf(preferences.listenerName) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("Settings", style = MaterialTheme.typography.displayMedium, color = TextPrimary)
                Text("Guest Mode works everywhere • optional cloud sync", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        // Account & Optional Cloud Sync
        item {
            LiquidGlassCard(
                tintColor = if (currentUser != null) StatusLocalBadge else null,
                modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (currentUser != null) Icons.Filled.CloudDone else Icons.Filled.Person,
                            contentDescription = null,
                            tint = if (currentUser != null) StatusLocalBadge else accent,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentUser?.displayName ?: "Guest Mode",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = currentUser?.email ?: "Local music, playlists & insights work without an account.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    if (!authError.isNullOrBlank()) {
                        Text(authError!!, style = MaterialTheme.typography.bodySmall, color = StatusError)
                    }
                    if (!cloudSyncStatus.isNullOrBlank()) {
                        Text(cloudSyncStatus, style = MaterialTheme.typography.bodySmall, color = accent)
                    }

                    if (currentUser == null) {
                        Button(
                            onClick = {
                                isSigningIn = true
                                authError = null
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = {
                                        isSigningIn = false
                                        onAuthChanged()
                                    },
                                    onAuthError = { msg ->
                                        isSigningIn = false
                                        authError = msg
                                    },
                                    onAuthCancelled = { isSigningIn = false }
                                )
                            },
                            enabled = !isSigningIn,
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianBase),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_google_signin_button")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(color = ObsidianBase, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Text("Sign in with Google for Cloud Sync")
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onSyncCloudNow,
                                enabled = !isCloudSyncing,
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianBase),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                if (isCloudSyncing) {
                                    CircularProgressIndicator(color = ObsidianBase, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                } else {
                                    Icon(Icons.Filled.CloudSync, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Sync Now")
                                }
                            }
                            TextButton(
                                onClick = {
                                    signOutGoogle(credentialManager, scope) {
                                        onAuthChanged()
                                    }
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Sign Out", color = StatusError)
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it.take(32) },
                            label = { Text("Greeting name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { onSetListenerName(nameInput) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Save", color = accent)
                        }
                    }
                }
            }
        }

        // Theme Settings
        item {
            LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Theme & Liquid Glass", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ThemeMode.entries) { mode ->
                            GlassChip(mode.label, preferences.themeMode == mode, { onSetThemeMode(mode) })
                        }
                    }
                    Text("Accent Color (when fixed)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AccentPreset.entries) { preset ->
                            Surface(
                                onClick = { onSetAccent(preset) },
                                shape = CircleShape,
                                color = preset.primary.copy(alpha = if (preferences.accentPreset == preset) 0.3f else 0.14f),
                                border = BorderStroke(
                                    if (preferences.accentPreset == preset) 2.dp else 1.dp,
                                    preset.primary
                                ),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                    Text(preset.label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                }
                            }
                        }
                    }
                    SettingsToggleRow(
                        title = "High-contrast glass cards",
                        subtitle = "Slightly brighter frosted borders for daylight readability",
                        checked = preferences.highContrastGlass,
                        onCheckedChange = onSetHighContrastGlass
                    )
                }
            }
        }

        // Audio Preferences
        item {
            LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Audio Preferences", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    SettingsToggleRow(
                        title = "Auto-play next song",
                        subtitle = "Automatically advance through the queue",
                        checked = preferences.autoPlayNext,
                        onCheckedChange = onSetAutoPlayNext
                    )
                    SettingsToggleRow(
                        title = "Show source honesty badges",
                        subtitle = "Always distinguish full local songs from 30s previews",
                        checked = preferences.showPreviewNotice,
                        onCheckedChange = onSetShowPreviewNotice
                    )
                    Text(
                        text = if (sleepTimerRemainingSec != null) {
                            "Sleep timer active: ${sleepTimerRemainingSec / 60}m ${sleepTimerRemainingSec % 60}s left"
                        } else "Sleep timer",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (sleepTimerRemainingSec != null) accent else TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(null to "Off", 15 to "15m", 30 to "30m", 60 to "60m").forEach { (min, label) ->
                            GlassChip(label, sleepTimerRemainingSec != null && min != null && sleepTimerRemainingSec <= min * 60 && sleepTimerRemainingSec > (min - 15) * 60, { onSetSleepTimer(min) }, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Preferred Languages
        item {
            LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Language Preferences", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text("Used for Home discovery & Muse AI recommendations", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SUPPORTED_LANGUAGES) { lang ->
                            GlassChip(lang, lang in preferences.preferredLanguages, { onToggleLanguage(lang) })
                        }
                    }
                }
            }
        }

        // Connected Music Services (Honest Official Support)
        item {
            LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Connected Music Services", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    ExternalMusicService.entries.forEach { service ->
                        val installed = remember(context, service) {
                            ExternalServiceLauncher.isInstalled(context, service)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { ExternalServiceLauncher.openServiceHome(context, service) }
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(service.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        if (installed) "App installed" else "Opens Web",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (installed) StatusLocalBadge else TextTertiary
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = accent, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(service.honestyNote, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Privacy Settings
        item {
            LiquidGlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Privacy", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    SettingsToggleRow(
                        title = "Save listening history",
                        subtitle = "Powers Listening Insights & Muse AI recommendations",
                        checked = preferences.saveListeningHistory,
                        onCheckedChange = onSetSaveHistory
                    )
                    TextButton(
                        onClick = onClearHistory,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Filled.DeleteForever, null, tint = StatusError, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Clear Listening History", color = StatusError)
                    }
                }
            }
        }

        // About & GitHub APK Guide
        item {
            LiquidGlassCard(
                onClick = { showApkGuide = true },
                modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Info, null, tint = accent, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("About SevenMuse", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("Version v1.0.0 • Native Kotlin & Compose • Tap for APK & GitHub Guide", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }
    }

    if (showApkGuide) {
        AlertDialog(
            onDismissRequest = { showApkGuide = false },
            containerColor = ObsidianElevated,
            title = { Text("SevenMuse v1.0.0 — APK & GitHub Guide", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "1. Build APK: Open this project in AI Studio Settings → Build APK, or run './gradlew assembleRelease' on a PC / GitHub Actions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        "2. Sign securely: Create a keystore once, keep passwords in GitHub Secrets (never commit them into code!).",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        "3. Publish: Upload the signed APK to your repo's GitHub Releases page so anyone can download it safely.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        "4. Honest Sources: Local MP3/FLAC/M4A files play completely offline. Online catalog uses legal iTunes 30s previews; lyrics come from LRCLIB; Muse AI runs on Firebase AI Logic with zero API keys inside client code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showApkGuide = false }) { Text("Got it", color = accent) }
            }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBase,
                checkedTrackColor = LocalMuseColors.current.accent
            )
        )
    }
}
