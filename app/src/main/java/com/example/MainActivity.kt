package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.example.ui.DiaryViewModel
import com.example.ui.components.PinLockGate
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val viewModel: DiaryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val currentUser by viewModel.currentUser.collectAsState()
                val isLocked by viewModel.isLocked.collectAsState()
                val userPin by viewModel.userPin.collectAsState()

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (currentUser == null) {
                        // User needs to register or log in first
                        LoginScreen(
                            viewModel = viewModel,
                            onLoginSuccess = {
                                // Handled reactively by ViewModel StateFlow
                            }
                        )
                    } else if (isLocked && !userPin.isNullOrEmpty()) {
                        // Secure PIN Unlock Screen
                        PinLockGate(
                            correctPin = userPin!!,
                            onUnlocked = { viewModel.unlock(userPin!!) }
                        )
                    } else {
                        // Responsive Main Layout: Detects folding, tablets, and mobile screens
                        val configuration = LocalConfiguration.current
                        val useNavRail = configuration.screenWidthDp >= 600

                        MainLayout(
                            viewModel = viewModel,
                            useNavRail = useNavRail
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MainLayout(
    viewModel: DiaryViewModel,
    useNavRail: Boolean
) {
    // Local Navigation state
    var currentTab by remember { mutableStateOf("dashboard") } // "dashboard", "entries", "calendar", "goals", "reminders", "profile"
    
    // Editor active ID: -1 means not editing. 0 means new entry. >0 means editing existing ID.
    var editorActiveId by remember { mutableStateOf(-1) }

    if (editorActiveId >= 0) {
        // Render Full-Screen Reflection Editor
        DiaryEditorScreen(
            viewModel = viewModel,
            entryId = editorActiveId,
            onBack = { editorActiveId = -1 }
        )
    } else {
        Scaffold(
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = Color(0xFFF7EEEB),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .testTag("app_bottom_nav_bar")
                    ) {
                        val itemColors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF31111D),
                            selectedTextColor = Color(0xFF1D1B1E),
                            indicatorColor = Color(0xFFFFD8E4),
                            unselectedIconColor = Color(0xFF49454F).copy(alpha = 0.6f),
                            unselectedTextColor = Color(0xFF49454F).copy(alpha = 0.6f)
                        )
                        NavigationBarItem(
                            selected = currentTab == "dashboard",
                            onClick = { currentTab = "dashboard" },
                            icon = { Icon(Icons.Filled.Dashboard, contentDescription = "Dashboard") },
                            label = { Text("Home", fontSize = 11.sp) },
                            colors = itemColors,
                            modifier = Modifier.testTag("nav_dashboard_tab")
                        )
                        NavigationBarItem(
                            selected = currentTab == "entries",
                            onClick = { currentTab = "entries" },
                            icon = { Icon(Icons.Filled.Book, contentDescription = "Journal") },
                            label = { Text("Entries", fontSize = 11.sp) },
                            colors = itemColors,
                            modifier = Modifier.testTag("nav_entries_tab")
                        )
                        NavigationBarItem(
                            selected = currentTab == "calendar",
                            onClick = { currentTab = "calendar" },
                            icon = { Icon(Icons.Filled.CalendarMonth, contentDescription = "Calendar") },
                            label = { Text("Calendar", fontSize = 11.sp) },
                            colors = itemColors,
                            modifier = Modifier.testTag("nav_calendar_tab")
                        )
                        NavigationBarItem(
                            selected = currentTab == "goals",
                            onClick = { currentTab = "goals" },
                            icon = { Icon(Icons.Filled.AssignmentTurnedIn, contentDescription = "Goals & Tasks") },
                            label = { Text("Tasks", fontSize = 11.sp) },
                            colors = itemColors,
                            modifier = Modifier.testTag("nav_goals_tab")
                        )
                        NavigationBarItem(
                            selected = currentTab == "reminders",
                            onClick = { currentTab = "reminders" },
                            icon = { Icon(Icons.Filled.Notifications, contentDescription = "Reminders") },
                            label = { Text("Alerts", fontSize = 11.sp) },
                            colors = itemColors,
                            modifier = Modifier.testTag("nav_reminders_tab")
                        )
                        NavigationBarItem(
                            selected = currentTab == "profile",
                            onClick = { currentTab = "profile" },
                            icon = { Icon(Icons.Filled.Person, contentDescription = "Profile") },
                            label = { Text("Profile", fontSize = 11.sp) },
                            colors = itemColors,
                            modifier = Modifier.testTag("nav_profile_tab")
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = Color(0xFFF7EEEB),
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .testTag("app_nav_rail")
                    ) {
                        val railItemColors = NavigationRailItemDefaults.colors(
                            selectedIconColor = Color(0xFF31111D),
                            selectedTextColor = Color(0xFF1D1B1E),
                            indicatorColor = Color(0xFFFFD8E4),
                            unselectedIconColor = Color(0xFF49454F).copy(alpha = 0.6f),
                            unselectedTextColor = Color(0xFF49454F).copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        NavigationRailItem(
                            selected = currentTab == "dashboard",
                            onClick = { currentTab = "dashboard" },
                            icon = { Icon(Icons.Filled.Dashboard, contentDescription = "Dashboard") },
                            label = { Text("Home") },
                            colors = railItemColors,
                            modifier = Modifier.testTag("nav_dashboard_rail")
                        )
                        NavigationRailItem(
                            selected = currentTab == "entries",
                            onClick = { currentTab = "entries" },
                            icon = { Icon(Icons.Filled.Book, contentDescription = "Journal") },
                            label = { Text("Entries") },
                            colors = railItemColors,
                            modifier = Modifier.testTag("nav_entries_rail")
                        )
                        NavigationRailItem(
                            selected = currentTab == "calendar",
                            onClick = { currentTab = "calendar" },
                            icon = { Icon(Icons.Filled.CalendarMonth, contentDescription = "Calendar") },
                            label = { Text("Calendar") },
                            colors = railItemColors,
                            modifier = Modifier.testTag("nav_calendar_rail")
                        )
                        NavigationRailItem(
                            selected = currentTab == "goals",
                            onClick = { currentTab = "goals" },
                            icon = { Icon(Icons.Filled.AssignmentTurnedIn, contentDescription = "Goals & Tasks") },
                            label = { Text("Tasks") },
                            colors = railItemColors,
                            modifier = Modifier.testTag("nav_goals_rail")
                        )
                        NavigationRailItem(
                            selected = currentTab == "reminders",
                            onClick = { currentTab = "reminders" },
                            icon = { Icon(Icons.Filled.Notifications, contentDescription = "Reminders") },
                            label = { Text("Alerts") },
                            colors = railItemColors,
                            modifier = Modifier.testTag("nav_reminders_rail")
                        )
                        NavigationRailItem(
                            selected = currentTab == "profile",
                            onClick = { currentTab = "profile" },
                            icon = { Icon(Icons.Filled.Person, contentDescription = "Profile") },
                            label = { Text("Profile") },
                            colors = railItemColors,
                            modifier = Modifier.testTag("nav_profile_rail")
                        )
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                ) {
                    when (currentTab) {
                        "dashboard" -> {
                            DashboardScreen(
                                viewModel = viewModel,
                                onNavigateToEditor = { id -> editorActiveId = id },
                                onNavigateToEntries = { currentTab = "entries" }
                            )
                        }
                        "entries" -> {
                            DiaryListScreen(
                                viewModel = viewModel,
                                onNavigateToEditor = { id -> editorActiveId = id }
                            )
                        }
                        "calendar" -> {
                            CalendarScreen(
                                viewModel = viewModel,
                                onNavigateToEditor = { id -> editorActiveId = id }
                            )
                        }
                        "goals" -> {
                            GoalsTodoListScreen(
                                viewModel = viewModel
                            )
                        }
                        "reminders" -> {
                            RemindersScreen(
                                viewModel = viewModel
                            )
                        }
                        "profile" -> {
                            ProfileScreen(
                                viewModel = viewModel
                            )
                        }
                    }
                }
            }
        }
    }
}
