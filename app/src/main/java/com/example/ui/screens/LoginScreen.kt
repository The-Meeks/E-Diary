package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.DiaryViewModel
import com.example.ui.components.AVATARS
import com.example.ui.components.AvatarView
import com.example.ui.components.StylizedTextField

@Composable
fun LoginScreen(
    viewModel: DiaryViewModel,
    onLoginSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isRegistering by remember { mutableStateOf(false) }
    var isResetting by remember { mutableStateOf(false) }
    var resetStep by remember { mutableStateOf(1) } // 1: Verify Account, 2: Choose New Password

    // Login Form State
    var loginUsernameOrEmail by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }

    // Register Form State
    var regFullName by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regUsername by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regAvatar by remember { mutableStateOf("🌿") }

    // Reset Form State
    var resetUsernameOrEmail by remember { mutableStateOf("") }
    var resetFullName by remember { mutableStateOf("") }
    var resetNewPassword by remember { mutableStateOf("") }
    var resetConfirmPassword by remember { mutableStateOf("") }

    var localError by remember { mutableStateOf<String?>(null) }
    var localSuccessMessage by remember { mutableStateOf<String?>(null) }
    val serverError by viewModel.authError.collectAsState()

    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 450.dp)
                .verticalScroll(scrollState)
        ) {
            // Hero Header
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.tertiary
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isResetting) Icons.Filled.Lock else Icons.Filled.Book,
                    contentDescription = "App Logo",
                    tint = Color.White,
                    modifier = Modifier.size(45.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = when {
                    isResetting -> "Reset Password"
                    isRegistering -> "Create E-Diary Account"
                    else -> "Welcome to E-Diary"
                },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = when {
                    isResetting -> "Verify identity and set a new password"
                    isRegistering -> "Securely store your daily reflections offline"
                    else -> "Your secure private digital journal"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Display success banner if any
            AnimatedVisibility(visible = localSuccessMessage != null) {
                if (localSuccessMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Text(
                            text = localSuccessMessage!!,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Display error banner if any
            val activeError = localError ?: serverError
            AnimatedVisibility(visible = activeError != null) {
                if (activeError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Text(
                            text = activeError,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            when {
                isResetting -> {
                    // --- PASSWORD RESET VIEW ---
                    if (resetStep == 1) {
                        StylizedTextField(
                            value = resetUsernameOrEmail,
                            onValueChange = { resetUsernameOrEmail = it; localError = null; localSuccessMessage = null },
                            label = "Registered Username or Email",
                            testTag = "reset_username_email_field"
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        StylizedTextField(
                            value = resetFullName,
                            onValueChange = { resetFullName = it; localError = null; localSuccessMessage = null },
                            label = "Registered Full Name",
                            testTag = "reset_fullname_field"
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Button(
                            onClick = {
                                if (resetUsernameOrEmail.isBlank() || resetFullName.isBlank()) {
                                    localError = "Please enter both fields to verify"
                                    return@Button
                                }
                                viewModel.verifyUserForReset(resetUsernameOrEmail, resetFullName) { user ->
                                    resetStep = 2
                                    localError = null
                                    localSuccessMessage = "Identity Verified! Hello ${user.fullName}, please set your new password below."
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("verify_reset_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Verify Identity", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        StylizedTextField(
                            value = resetNewPassword,
                            onValueChange = { resetNewPassword = it; localError = null; localSuccessMessage = null },
                            label = "New Password",
                            isPassword = true,
                            testTag = "reset_new_password_field"
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        StylizedTextField(
                            value = resetConfirmPassword,
                            onValueChange = { resetConfirmPassword = it; localError = null; localSuccessMessage = null },
                            label = "Confirm New Password",
                            isPassword = true,
                            testTag = "reset_confirm_password_field"
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Button(
                            onClick = {
                                if (resetNewPassword.isBlank() || resetConfirmPassword.isBlank()) {
                                    localError = "Please fill in all fields"
                                    return@Button
                                }
                                if (resetNewPassword.length < 4) {
                                    localError = "Password must be at least 4 characters"
                                    return@Button
                                }
                                if (resetNewPassword != resetConfirmPassword) {
                                    localError = "Passwords do not match"
                                    return@Button
                                }
                                viewModel.resetPassword(resetUsernameOrEmail, resetNewPassword) {
                                    isResetting = false
                                    resetStep = 1
                                    localError = null
                                    loginUsernameOrEmail = resetUsernameOrEmail
                                    localSuccessMessage = "Password reset successfully! Please login with your new password."
                                    resetUsernameOrEmail = ""
                                    resetFullName = ""
                                    resetNewPassword = ""
                                    resetConfirmPassword = ""
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("update_password_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Update Password", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    TextButton(
                        onClick = {
                            isResetting = false
                            resetStep = 1
                            localError = null
                            localSuccessMessage = null
                            viewModel.clearAuthError()
                        },
                        modifier = Modifier.testTag("back_to_login_button")
                    ) {
                        Text("Back to Login", fontWeight = FontWeight.SemiBold)
                    }
                }
                !isRegistering -> {
                    // --- LOGIN VIEW ---
                    StylizedTextField(
                        value = loginUsernameOrEmail,
                        onValueChange = { loginUsernameOrEmail = it; localError = null; localSuccessMessage = null },
                        label = "Username or Email",
                        testTag = "login_username_field"
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    StylizedTextField(
                        value = loginPassword,
                        onValueChange = { loginPassword = it; localError = null; localSuccessMessage = null },
                        label = "Password",
                        isPassword = true,
                        testTag = "login_password_field"
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                isResetting = true
                                resetStep = 1
                                localError = null
                                localSuccessMessage = null
                                viewModel.clearAuthError()
                            },
                            modifier = Modifier.testTag("forgot_password_button")
                        ) {
                            Text("Forgot Password?", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            if (loginUsernameOrEmail.isBlank() || loginPassword.isBlank()) {
                                localError = "All fields are required"
                                return@Button
                            }
                            viewModel.login(loginUsernameOrEmail, loginPassword) {
                                onLoginSuccess()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("login_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Filled.LockOpen, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Secure Login", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    TextButton(
                        onClick = {
                            isRegistering = true
                            localError = null
                            localSuccessMessage = null
                            viewModel.clearAuthError()
                        },
                        modifier = Modifier.testTag("go_to_register_button")
                    ) {
                        Text("Don't have an account? Register here", fontWeight = FontWeight.SemiBold)
                    }
                }
                else -> {
                    // --- REGISTRATION VIEW ---
                    StylizedTextField(
                        value = regFullName,
                        onValueChange = { regFullName = it; localError = null; localSuccessMessage = null },
                        label = "Full Name",
                        testTag = "register_fullname_field"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    StylizedTextField(
                        value = regEmail,
                        onValueChange = { regEmail = it; localError = null; localSuccessMessage = null },
                        label = "Email Address",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        testTag = "register_email_field"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    StylizedTextField(
                        value = regUsername,
                        onValueChange = { regUsername = it; localError = null; localSuccessMessage = null },
                        label = "Username",
                        testTag = "register_username_field"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    StylizedTextField(
                        value = regPassword,
                        onValueChange = { regPassword = it; localError = null; localSuccessMessage = null },
                        label = "Password",
                        isPassword = true,
                        testTag = "register_password_field"
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Avatar selection section
                    Text(
                        text = "Select Profile Avatar",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 24.dp)
                    ) {
                        AVATARS.forEach { (emoji, label) ->
                            val selected = regAvatar == emoji
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer 
                                        else Color.Transparent
                                    )
                                    .border(
                                        2.dp,
                                        if (selected) MaterialTheme.colorScheme.primary 
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        CircleShape
                                    )
                                    .clickable { regAvatar = emoji },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(emoji, fontSize = 24.sp)
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (regFullName.isBlank() || regEmail.isBlank() || regUsername.isBlank() || regPassword.isBlank()) {
                                localError = "All fields are required"
                                return@Button
                            }
                            if (!regEmail.contains("@")) {
                                localError = "Please enter a valid email"
                                return@Button
                            }
                            if (regPassword.length < 4) {
                                localError = "Password must be at least 4 characters"
                                return@Button
                            }
                            viewModel.register(
                                fullName = regFullName,
                                email = regEmail,
                                username = regUsername,
                                password = regPassword,
                                avatar = regAvatar
                            ) {
                                onLoginSuccess()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("register_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Register & Initialize", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    TextButton(
                        onClick = {
                            isRegistering = false
                            localError = null
                            localSuccessMessage = null
                            viewModel.clearAuthError()
                        },
                        modifier = Modifier.testTag("go_to_login_button")
                    ) {
                        Text("Already have an account? Login here", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            Text(
                text = "Powered by Pasbest Ventures",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.5.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier
                    .padding(bottom = 16.dp)
                    .testTag("powered_by_footer")
            )
        }
    }
}
