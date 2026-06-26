package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.TextView
import android.text.Html
import android.text.method.LinkMovementMethod
import com.example.data.DiaryEntry
import com.example.ui.DiaryViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

val TAGS_LIST = listOf(
    "Vacation", "Birthday", "Graduation", "Meeting", "Exercise", "Reading"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryEditorScreen(
    viewModel: DiaryViewModel,
    entryId: Int, // 0 for new entry, >0 for edit
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allEntries by viewModel.allEntries.collectAsState()
    val draftSaving by viewModel.draftSaving.collectAsState()
    val draftSavedTime by viewModel.draftSavedTime.collectAsState()

    var activeId by remember { mutableStateOf(entryId) }

    // Find entry if editing
    val existingEntry = remember(allEntries, activeId) {
        if (activeId > 0) allEntries.find { it.id == activeId } else null
    }

    var title by remember { mutableStateOf("") }
    var contentValue by remember { mutableStateOf(TextFieldValue("")) }
    val content = contentValue.text
    var category by remember { mutableStateOf("Personal") }
    var favorite by remember { mutableStateOf(false) }
    var entryDate by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
    }

    // Populate form if entry exists
    LaunchedEffect(existingEntry) {
        if (existingEntry != null && title.isEmpty() && contentValue.text.isEmpty()) {
            title = existingEntry.title
            contentValue = TextFieldValue(existingEntry.content)
            category = existingEntry.category
            favorite = existingEntry.favorite
            entryDate = existingEntry.entryDate
        }
    }

    // --- AUTO-SAVE LOGIC ---
    // Detects typing changes and triggers save after 1.5 seconds of inactivity
    LaunchedEffect(title, contentValue.text, category, favorite, entryDate) {
        // Skip initial load
        if (title.isBlank() && contentValue.text.isBlank()) return@LaunchedEffect

        // Check if there are real changes compared to existing entry
        if (existingEntry != null &&
            title == existingEntry.title &&
            contentValue.text == existingEntry.content &&
            category == existingEntry.category &&
            favorite == existingEntry.favorite &&
            entryDate == existingEntry.entryDate
        ) {
            return@LaunchedEffect
        }

        // Wait for 1.5 seconds of typing silence
        delay(1500)

        viewModel.saveEntry(
            id = activeId,
            title = title,
            content = contentValue.text,
            category = category,
            date = entryDate,
            favorite = favorite
        ) { newId ->
            if (activeId == 0) {
                activeId = newId
            }
        }
    }

    // DatePicker setup
    val calendar = Calendar.getInstance()
    val datePickerDialog = remember {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val selectedCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }
                entryDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(selectedCal.time)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (activeId > 0) "Edit Reflection" else "New Reflection",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        // Dynamic Draft Saving Indicator
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (draftSaving) {
                                CircularProgressIndicator(
                                    strokeWidth = 1.5.dp,
                                    modifier = Modifier.size(10.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Saving draft...", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                            } else if (draftSavedTime != null) {
                                Icon(
                                    Icons.Filled.CloudDone,
                                    contentDescription = "Saved",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Saved at $draftSavedTime", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                            } else {
                                Text("Local auto-save active", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Favorite star toggle
                    IconButton(onClick = { favorite = !favorite }) {
                        Icon(
                            imageVector = if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Toggle Favorite",
                            tint = if (favorite) Color.Red else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Manual save button to finalize immediately
                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                title = "Untitled Entry"
                            }
                            viewModel.saveEntry(
                                id = activeId,
                                title = title,
                                content = content,
                                category = category,
                                date = entryDate,
                                favorite = favorite
                            ) {
                                onBack()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("editor_save_button")
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Category chooser dropdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Category,
                        contentDescription = "Category",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Category:",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                var expanded by remember { mutableStateOf(false) }
                Box {
                    AssistChip(
                        onClick = { expanded = true },
                        label = { Text(category) },
                        trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("editor_category_chip")
                    )
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        CATEGORIES.filter { it != "All" }.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    category = cat
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Entry Date Picker Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = "Date",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Reflection Date:",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                AssistChip(
                    onClick = { datePickerDialog.show() },
                    label = { Text(entryDate) },
                    trailingIcon = { Icon(Icons.Filled.Edit, null, modifier = Modifier.size(14.dp)) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("editor_date_chip")
                )
            }

            // Preset tags row
            Column {
                Text(
                    text = "Quick Tags (tap to append):",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(TAGS_LIST) { tag ->
                        SuggestionChip(
                            onClick = {
                                val tagString = " #$tag"
                                if (!contentValue.text.contains(tagString)) {
                                    contentValue = TextFieldValue(
                                        text = contentValue.text + tagString,
                                        selection = TextRange(contentValue.text.length + tagString.length)
                                    )
                                }
                            },
                            label = { Text("#$tag") },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }

            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            var activeTab by remember { mutableStateOf("Write") }

            // Tab selection for Write vs. Preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Write", "Preview").forEach { tab ->
                    val isSelected = activeTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { activeTab = tab }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (activeTab == "Write") {
                // Formatting toolbar
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp)
                ) {
                    val toolbarButtons = listOf(
                        Triple(Icons.Filled.FormatBold, "<b>", "</b>") to "Bold",
                        Triple(Icons.Filled.FormatItalic, "<i>", "</i>") to "Italic",
                        Triple(Icons.Filled.FormatUnderlined, "<u>", "</u>") to "Underline",
                        Triple(Icons.Filled.FormatListBulleted, "<ul><li>", "</li></ul>") to "Bullets",
                        Triple(Icons.Filled.FormatListNumbered, "<ol><li>", "</li></ol>") to "Numbered",
                        Triple(Icons.Filled.FormatAlignLeft, "<p align=\"left\">", "</p>") to "Align Left",
                        Triple(Icons.Filled.FormatAlignCenter, "<p align=\"center\">", "</p>") to "Align Center",
                        Triple(Icons.Filled.FormatAlignRight, "<p align=\"right\">", "</p>") to "Align Right"
                    )

                    toolbarButtons.forEach { (triple, label) ->
                        val (icon, tagStart, tagEnd) = triple
                        IconButton(
                            onClick = {
                                contentValue = applyFormatting(contentValue, tagStart, tagEnd)
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                // Title input field (Borderless/Stylized)
                TextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("Reflection Title...", fontSize = 22.sp, fontWeight = FontWeight.Bold) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_title_field")
                )

                // Content input field (Tall/Multi-line)
                TextField(
                    value = contentValue,
                    onValueChange = { contentValue = it },
                    placeholder = { Text("How was your day? Pour your thoughts here...", style = MaterialTheme.typography.bodyLarge) },
                    textStyle = MaterialTheme.typography.bodyLarge,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 350.dp)
                        .testTag("editor_content_field")
                )
            } else {
                // Preview tab layout
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Title
                        Text(
                            text = if (title.isBlank()) "Untitled Entry" else title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // Date & Category badge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = "Date",
                                    tint = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = entryDate,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        // HTML Content
                        if (content.isBlank()) {
                            Text(
                                text = "No content written yet.",
                                style = MaterialTheme.typography.bodyLarge,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.outline
                            )
                        } else {
                            HtmlTextView(
                                html = content,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

fun applyFormatting(
    value: TextFieldValue,
    tagStart: String,
    tagEnd: String
): TextFieldValue {
    val text = value.text
    val selection = value.selection
    val selectedText = text.substring(selection.start, selection.end)
    
    val newText = text.substring(0, selection.start) + tagStart + selectedText + tagEnd + text.substring(selection.end)
    val newSelectionStart = selection.start + tagStart.length
    val newSelectionEnd = newSelectionStart + selectedText.length
    
    return TextFieldValue(
        text = newText,
        selection = TextRange(newSelectionStart, newSelectionEnd)
    )
}

@Composable
fun HtmlTextView(
    html: String,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    textSizeSp: Float = 16f
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            TextView(context).apply {
                setTextColor(textColor.toArgb())
                textSize = textSizeSp
                movementMethod = LinkMovementMethod.getInstance()
                setLineSpacing(4f, 1.1f)
            }
        },
        update = { textView ->
            textView.setTextColor(textColor.toArgb())
            textView.text = Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY)
        }
    )
}
