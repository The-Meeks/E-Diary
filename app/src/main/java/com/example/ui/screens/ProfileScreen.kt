package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.DiaryViewModel
import com.example.ui.components.AVATARS
import com.example.ui.components.AvatarView
import com.example.ui.components.StylizedTextField
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    viewModel: DiaryViewModel,
    modifier: Modifier = Modifier
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val userPin by viewModel.userPin.collectAsState()

    var fullName by remember { mutableStateOf(currentUser?.fullName ?: "") }
    var email by remember { mutableStateOf(currentUser?.email ?: "") }
    var avatar by remember { mutableStateOf(currentUser?.profilePicture ?: "🌿") }

    var isEditingPin by remember { mutableStateOf(false) }
    var newPinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    // Backup & Sync simulation state
    val coroutineScope = rememberCoroutineScope()
    var isSyncing by remember { mutableStateOf(false) }
    var syncMessage by remember { mutableStateOf<String?>(null) }
    var isBackingUp by remember { mutableStateOf(false) }
    var backupMessage by remember { mutableStateOf<String?>(null) }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = "Profile & Settings",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        // --- AVATAR CHOSEN PREVIEW & SELECTION ---
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AvatarView(avatar = avatar, size = 80)
                Text("Tap avatar below to change", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AVATARS.forEach { (emoji, label) ->
                        val selected = avatar == emoji
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer 
                                    else Color.Transparent
                                )
                                .border(
                                    1.5.dp,
                                    if (selected) MaterialTheme.colorScheme.primary 
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    CircleShape
                                )
                                .clickable { 
                                    avatar = emoji 
                                    viewModel.updateProfile(fullName, email, emoji)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(emoji, fontSize = 20.sp)
                        }
                    }
                }
            }
        }

        // --- PROFILE DETAIL FORM ---
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Personal Details",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                StylizedTextField(
                    value = fullName,
                    onValueChange = { 
                        fullName = it 
                        viewModel.updateProfile(it, email, avatar)
                    },
                    label = "Full Name",
                    testTag = "profile_fullname_input"
                )

                StylizedTextField(
                    value = email,
                    onValueChange = { 
                        email = it 
                        viewModel.updateProfile(fullName, it, avatar)
                    },
                    label = "Email Address",
                    testTag = "profile_email_input"
                )
            }
        }

        // --- SECURITY & PIN LOCK SETTINGS ---
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Security & PIN Lock",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("4-Digit PIN Security", fontWeight = FontWeight.Bold)
                        Text(
                            text = if (userPin.isNullOrEmpty()) "Inactive (Unsecured startup)" else "Active (Secured app startup)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }

                    Switch(
                        checked = !userPin.isNullOrEmpty(),
                        onCheckedChange = { enable ->
                            if (enable) {
                                isEditingPin = true
                            } else {
                                viewModel.setPin(null)
                            }
                        },
                        modifier = Modifier.testTag("pin_security_toggle")
                    )
                }

                if (isEditingPin) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = newPinInput,
                            onValueChange = { input ->
                                if (input.all { it.isDigit() } && input.length <= 4) {
                                    newPinInput = input
                                    pinError = null
                                }
                            },
                            placeholder = { Text("Enter 4-Digit Numeric PIN") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("setup_pin_field")
                        )

                        if (pinError != null) {
                            Text(
                                text = pinError!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    if (newPinInput.length != 4) {
                                        pinError = "PIN must be exactly 4 digits"
                                        return@Button
                                    }
                                    viewModel.setPin(newPinInput)
                                    newPinInput = ""
                                    isEditingPin = false
                                },
                                modifier = Modifier.weight(1f).testTag("save_pin_button")
                            ) {
                                Text("Save PIN")
                            }

                            TextButton(
                                onClick = {
                                    newPinInput = ""
                                    isEditingPin = false
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cancel")
                            }
                        }
                    }
                }
            }
        }

        // --- BACKUP & SYNCHRONIZATION ---
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Backup & Sync",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                // Simulated sync
                Column {
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                isSyncing = true
                                syncMessage = null
                                delay(2000)
                                isSyncing = false
                                syncMessage = "Successfully synchronized with Cloud Backup!"
                            }
                        },
                        enabled = !isSyncing,
                        modifier = Modifier.fillMaxWidth().testTag("sync_cloud_button")
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Syncing with cloud...")
                        } else {
                            Icon(Icons.Filled.Sync, null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Synchronize across devices")
                        }
                    }

                    AnimatedVisibility(visible = syncMessage != null) {
                        syncMessage?.let {
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }

                Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // Simulated backup & restore exports
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                isBackingUp = true
                                backupMessage = null
                                delay(1500)
                                isBackingUp = false
                                backupMessage = "Local backup exported: EDiary_Backup.json"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary
                        ),
                        modifier = Modifier.weight(1f).testTag("export_backup_button")
                    ) {
                        Icon(Icons.Filled.Backup, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Export Backup", fontSize = 11.sp)
                    }

                    Button(
                        onClick = {
                            coroutineScope.launch {
                                isBackingUp = true
                                backupMessage = null
                                delay(1200)
                                isBackingUp = false
                                backupMessage = "Successfully restored diary entries from backup!"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary
                        ),
                        modifier = Modifier.weight(1f).testTag("restore_backup_button")
                    ) {
                        Icon(Icons.Filled.Restore, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Restore Backup", fontSize = 11.sp)
                    }
                }

                AnimatedVisibility(visible = backupMessage != null) {
                    backupMessage?.let {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
        }

        // --- APP LOGOUT BUTTON ---
        Button(
            onClick = { viewModel.logout() },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .testTag("logout_button")
        ) {
            Icon(Icons.Filled.Logout, null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Secure Logout", fontWeight = FontWeight.Bold)
        }
    }
}
