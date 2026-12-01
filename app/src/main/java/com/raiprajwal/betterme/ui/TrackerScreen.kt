package com.raiprajwal.betterme.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Accent = Color(0xFFB7C7A7)
private val Muted = Color(0xFFA0A79F)
private val Line = Color(0xFF343B34)
private val Surface = Color(0xFF1A1E1A)

@Composable
fun TrackerScreen(vm: TrackerViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var backupMessage by remember { mutableStateOf("") }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching { (context.contentResolver.openOutputStream(uri) ?: error("Could not create file")).bufferedWriter().use { it.write(vm.createBackup()) } }
                .onSuccess { backupMessage = "Backup saved." }
                .onFailure { backupMessage = "Could not save backup: ${it.message}" }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("Could not open file") }
                .onSuccess { json -> pendingRestoreJson = json }
                .onFailure { backupMessage = "Could not read backup: ${it.message}" }
        }
    }
    var showSettings by remember { mutableStateOf(false) }
    var newHabit by remember { mutableStateOf("") }
    var activityName by remember { mutableStateOf("") }
    var activityMinutes by remember { mutableStateOf("15") }
    var noteDraft by remember(state.selectedDate, state.note) { mutableStateOf(state.note) }
    var startDateDraft by remember(state.startDate) { mutableStateOf(state.startDate) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Color(0xFF121512)).padding(horizontal = 18.dp),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        Modifier.fillMaxSize().background(Color(0xFF121512)).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("365D", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Accent)
                    Text("THE BETTER ME PROJECT", style = MaterialTheme.typography.labelSmall, color = Muted)
                }
                IconButton(onClick = { showSettings = !showSettings }) { Icon(Icons.Default.Settings, "Settings", tint = Muted) }
            }
    
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ONE YEAR. SMALL STEPS.", color = Accent, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(8.dp))
                    Text("Build a life that\nfeels better.", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold, color = Color(0xFFE7E9E5))
                    Spacer(Modifier.height(8.dp))
                    Text("Record movement, rest, and the small things that make your days better.", color = Muted, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.width(88.dp).background(Surface, RoundedCornerShape(6.dp)).border(1.dp, Line, RoundedCornerShape(6.dp)).padding(12.dp)) {
                    Text("${state.yearProgress}%", color = Accent, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("YEAR\nELAPSED", color = Muted, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(progress = { state.yearProgress / 100f }, color = Accent, trackColor = Line)
                }
            }
    
        }
        item {
            Spacer(Modifier.height(22.dp))
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Stat("DAYS", state.checkedDays.toString())
                Stat("ACTIVITIES", state.activityCount.toString())
                Stat("MINUTES", state.totalMinutes.toString())
                Stat("DAY", "${state.dayNumber}/365")
            }
    
        }
        item {
            Spacer(Modifier.height(26.dp))
        }
        item {
            SectionTitle("YOUR DAILY LOG", "Show up for today.")
        }
        item {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("DAY ${state.dayNumber} OF 365", color = Muted, style = MaterialTheme.typography.labelSmall)
                        Text(runCatching { LocalDate.parse(state.selectedDate).format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault())) }.getOrDefault(state.selectedDate), color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                    TextButton(onClick = { vm.selectDate(LocalDate.now().toString()) }) { Text("Today", color = Accent) }
                    IconButton(onClick = { vm.moveDate(-1) }) { Icon(Icons.Default.ArrowBack, "Previous day", tint = Muted) }
                    IconButton(onClick = { vm.moveDate(1) }) { Icon(Icons.Default.ArrowForward, "Next day", tint = Muted) }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("DAILY CHECK-IN", color = Muted, style = MaterialTheme.typography.labelSmall)
                    Text("${state.completedIds.size}/${state.habits.size}", color = Accent, style = MaterialTheme.typography.labelSmall)
                }
                state.habits.forEach { habit ->
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.toggleHabit(habit.id) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = habit.id in state.completedIds, onCheckedChange = { vm.toggleHabit(habit.id) }, colors = CheckboxDefaults.colors(checkedColor = Accent))
                        Column(Modifier.weight(1f)) {
                            Text(habit.label, color = Color(0xFFE7E9E5), style = MaterialTheme.typography.bodyMedium)
                            Text(habit.detail, color = Muted, style = MaterialTheme.typography.labelSmall)
                        }
                        if (!habit.isDefault) TextButton(onClick = { vm.removeHabit(habit.id) }) { Text("×", color = Muted) }
                    }
                    HorizontalDivider(color = Line)
                }
                if (state.habits.size < 8) {
                    OutlinedTextField(value = newHabit, onValueChange = { newHabit = it }, label = { Text("Add a custom habit") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = { vm.addHabit(newHabit); newHabit = "" }, enabled = newHabit.isNotBlank()) { Text("Add habit", color = Accent) }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = vm::toggleRestDay, modifier = Modifier.fillMaxWidth()) {
                    Text(if (state.restDay) "Rest day selected" else "Mark this as a rest day")
                }
                Text("Rest is part of progress. You do not need to earn it.", color = Muted, style = MaterialTheme.typography.labelSmall)
            }
    
        }
        item {
            Spacer(Modifier.height(14.dp))
        }
        item {
            SectionTitle("MOVEMENT & FUN", "What did you do?")
        }
        item {
            Panel {
                OutlinedTextField(value = activityName, onValueChange = { activityName = it }, label = { Text("Activity name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = activityMinutes, onValueChange = { activityMinutes = it.filter(Char::isDigit).take(3) }, label = { Text("Minutes (1–600)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = { vm.addActivity(activityName, activityMinutes.toIntOrNull() ?: 0); activityName = ""; activityMinutes = "15" },
                    enabled = activityName.isNotBlank() && (activityMinutes.toIntOrNull() ?: 0) in 1..600,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color(0xFF172016))
                ) { Text("Log activity +") }
                if (state.selectedActivities.isEmpty()) Text("Your activities will appear here. Keep it comfortable and enjoyable.", color = Muted, style = MaterialTheme.typography.bodySmall)
                state.selectedActivities.forEach { item ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(item.name, Modifier.weight(1f), color = Color.White)
                        Text("${item.minutes}m", color = Accent)
                        TextButton(onClick = { vm.removeActivity(item.id) }) { Text("×", color = Muted) }
                    }
                }
            }
    
        }
        item {
            Spacer(Modifier.height(14.dp))
        }
        item {
            SectionTitle("A QUICK REFLECTION", "How was your day?")
        }
        item {
            Panel {
                OutlinedTextField(value = noteDraft, onValueChange = { noteDraft = it }, label = { Text("Something to remember…") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                Button(onClick = { vm.saveNote(noteDraft) }, colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color(0xFF172016))) { Text("Save note") }
                Text("Stored privately on this device.", color = Muted, style = MaterialTheme.typography.labelSmall)
            }
    
        }
        item {
            Spacer(Modifier.height(22.dp))
        }
        item {
            SectionTitle("LOOK BACK", "Your calendar.")
        }
        item {
            Panel {
                CalendarView(state = state, onSelect = vm::selectDate)
            }
    
        }
        item {
            if (showSettings) {
                Spacer(Modifier.height(14.dp))
                SectionTitle("PROJECT SETTINGS", "Your 365 days")
                Panel {
                    OutlinedTextField(
                        value = startDateDraft,
                        onValueChange = { startDateDraft = it },
                        label = { Text("Start date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { runCatching { LocalDate.parse(startDateDraft); vm.setStartDate(startDateDraft) } },
                        enabled = runCatching { LocalDate.parse(startDateDraft); true }.getOrDefault(false),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color(0xFF172016))
                    ) { Text("Save start date") }
                    Text("Entries are stored in the app's private on-device database.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { exportLauncher.launch("365d-backup.json") }, modifier = Modifier.weight(1f)) { Text("Export backup") }
                        OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/json", "text/plain")) }, modifier = Modifier.weight(1f)) { Text("Restore backup") }
                    }
                    if (backupMessage.isNotBlank()) Text(backupMessage, color = Accent, style = MaterialTheme.typography.bodySmall)
                    Text("Restore replaces the current app data. Export a backup before restoring another file.", color = Muted, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        item {
            Spacer(Modifier.height(34.dp))
        }
        item {
            Text("365D  ·  SMALL STEPS, REAL LIFE", Modifier.padding(bottom = 20.dp), color = Muted, style = MaterialTheme.typography.labelSmall)
        }
    }
    if (pendingRestoreJson != null) {
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            title = { Text("Replace current data?") },
            text = { Text("Restoring this backup replaces all habits, check-ins, activities, rest days, notes, and the project start date currently stored in this app.") },
            confirmButton = {
                TextButton(onClick = {
                    val json = pendingRestoreJson
                    pendingRestoreJson = null
                    if (json != null) vm.restoreBackup(json) { _, message -> backupMessage = message }
                }) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { pendingRestoreJson = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(Modifier.widthIn(min = 65.dp)) {
        Text(value, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(label, color = Muted, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun SectionTitle(kicker: String, title: String) {
    Column(Modifier.padding(bottom = 10.dp)) {
        Text(kicker, color = Accent, style = MaterialTheme.typography.labelSmall)
        Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(Surface, RoundedCornerShape(6.dp)).border(1.dp, Line, RoundedCornerShape(6.dp)).padding(16.dp), content = content)
}

@Composable
private fun CalendarView(state: TrackerState, onSelect: (String) -> Unit) {
    var month by remember(state.selectedDate) { mutableStateOf(YearMonth.from(LocalDate.parse(state.selectedDate))) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy")), color = Color.White, style = MaterialTheme.typography.titleMedium)
        Row {
            IconButton(onClick = { month = month.minusMonths(1) }) { Icon(Icons.Default.ArrowBack, "Previous month", tint = Muted) }
            IconButton(onClick = { month = month.plusMonths(1) }) { Icon(Icons.Default.ArrowForward, "Next month", tint = Muted) }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        listOf("M", "T", "W", "T", "F", "S", "S").forEach {
            Text(it, Modifier.weight(1f), color = Muted, style = MaterialTheme.typography.labelSmall)
        }
    }
    val markedDates = remember(state.checks, state.activities, state.days) {
        buildSet {
            state.checks.filter { it.completed }.forEach { add(it.date) }
            state.activities.forEach { add(it.date) }
            state.days.filter { it.restDay || it.note.isNotBlank() }.forEach { add(it.date) }
        }
    }
    val dates = remember(month) {
        buildList<String?> {
            repeat(month.atDay(1).dayOfWeek.value - 1) { add(null) }
            for (day in 1..month.lengthOfMonth()) add(month.atDay(day).toString())
        }
    }
    // The calendar is fixed and non-scrollable; avoid nesting a LazyVerticalGrid
    // inside the page's vertical scroller.
    dates.chunked(7).forEach { week ->
        Row(Modifier.fillMaxWidth()) {
            week.forEach { date ->
                if (date == null) {
                    Spacer(Modifier.weight(1f).aspectRatio(1f).padding(2.dp))
                } else {
                    Box(
                        Modifier.weight(1f).padding(2.dp).aspectRatio(1f)
                            .background(if (date == state.selectedDate) Color(0xFF303B2C) else Color.Transparent, RoundedCornerShape(4.dp))
                            .border(if (date == state.selectedDate) 1.dp else 0.dp, Accent, RoundedCornerShape(4.dp))
                            .clickable { onSelect(date) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(LocalDate.parse(date).dayOfMonth.toString(), color = if (date == state.selectedDate) Accent else Color.White, style = MaterialTheme.typography.labelSmall)
                        if (date in markedDates) {
                            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp).size(4.dp).background(Color(0xFFC59A78), RoundedCornerShape(50)))
                        }
                    }
                }
            }
            repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}
