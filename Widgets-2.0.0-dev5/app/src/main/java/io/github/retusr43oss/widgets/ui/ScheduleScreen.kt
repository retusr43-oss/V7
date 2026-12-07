package io.github.retusr43oss.widgets.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.os.Build
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import io.github.retusr43oss.widgets.widget.ReminderManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.stringArrayResource
import io.github.retusr43oss.widgets.R
import io.github.retusr43oss.widgets.data.LessonEntity
import io.github.retusr43oss.widgets.data.ProfileEntity
import io.github.retusr43oss.widgets.data.ScheduleBackup
import io.github.retusr43oss.widgets.schedule.ScheduleViewModel
import java.time.LocalTime


@Composable
fun ScheduleScreen(viewModel: ScheduleViewModel) {
    val dayNames = stringArrayResource(R.array.week_days).toList()
    val allLessons by viewModel.lessons.collectAsState()
    val profile by viewModel.profile.collectAsState()
    val profileReady by viewModel.profileReady.collectAsState()
    val subjects by viewModel.subjects.collectAsState()
    val error by viewModel.errors.collectAsState()
    var selectedDay by remember { mutableIntStateOf(java.time.LocalDate.now().dayOfWeek.value) }
    var editing by remember { mutableStateOf<LessonEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showProfile by remember { mutableStateOf(false) }
    var showSubjects by remember { mutableStateOf(false) }
    var showCopyDialog by remember { mutableStateOf(false) }
    var showTemplateDialog by remember { mutableStateOf(false) }
    val schoolMode = profile?.role != "STUDENT"
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var backupMessage by remember { mutableStateOf<String?>(null) }
    var pendingImportJson by remember { mutableStateOf<String?>(null) }
    var pendingImportCount by remember { mutableIntStateOf(0) }
    var remindersEnabled by remember { mutableStateOf(ReminderManager.enabled(context)) }
    var reminderMinutes by remember { mutableIntStateOf(ReminderManager.minutesBefore(context)) }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) { remindersEnabled = true; ReminderManager.setEnabled(context, true) }
        else backupMessage = context.getString(R.string.permission_denied)
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val json = withContext(Dispatchers.IO) { viewModel.exportBackup() }
                withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) } ?: error("Не удалось открыть файл для записи") }
            }.onSuccess { backupMessage = context.getString(R.string.backup_saved) }.onFailure { backupMessage = context.getString(R.string.backup_export_error, it.message ?: "") }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)?.use { input -> readLimited(input, 1_000_000) } ?: error("Не удалось открыть файл") }
            }.onSuccess { json ->
                runCatching { withContext(Dispatchers.IO) { ScheduleBackup.decode(json) } }.onSuccess { payload -> pendingImportJson = json; pendingImportCount = payload.lessons.size }.onFailure { backupMessage = context.getString(R.string.backup_import_error, it.message ?: "") }
            }.onFailure { backupMessage = context.getString(R.string.backup_import_error, it.message ?: "") }
        }
    }
    val dayLessons = allLessons.filter { it.dayOfWeek == selectedDay }.sortedBy { it.position }

    LaunchedEffect(profileReady, profile) { if (profileReady && profile == null) showProfile = true }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = null; showEditor = true }) { Text("+") }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.schedule_title), style = MaterialTheme.typography.headlineMedium)
            profile?.let { Text("${it.name} · ${if (it.role == "SCHOOL") "${it.grade}${it.classLetter}" else "${it.course} · ${it.groupName}"}", style = MaterialTheme.typography.bodyMedium) }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..7).forEach { day ->
                    FilterChip(selected = selectedDay == day, onClick = { selectedDay = day }, label = { Text(dayNames[day - 1].take(2)) })
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(dayNames[selectedDay - 1], style = MaterialTheme.typography.titleLarge)
                Row {
                    TextButton(onClick = { showSubjects = true }) { Text(stringResource(R.string.subject_catalog)) }
                    TextButton(onClick = { showCopyDialog = true }) { Text(stringResource(R.string.copy_day)) }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.reminders_title), style = MaterialTheme.typography.titleSmall)
                        Switch(checked = remindersEnabled, onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else { remindersEnabled = enabled; ReminderManager.setEnabled(context, enabled) }
                        })
                    }
                    if (remindersEnabled) {
                        Text(stringResource(R.string.reminders_lead))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(5, 10, 15, 30).forEach { value -> FilterChip(selected = reminderMinutes == value, onClick = { reminderMinutes = value; ReminderManager.setMinutesBefore(context, value) }, label = { Text("$value ${stringResource(R.string.minutes_short)}") }) } }
                    }
                    Text(stringResource(R.string.reminders_approx), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showTemplateDialog = true }) { Text(stringResource(R.string.time_template)) }
                OutlinedButton(onClick = { exportLauncher.launch("widgets-backup.json") }) { Text(stringResource(R.string.backup_export)) }
                OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) }) { Text(stringResource(R.string.backup_import)) }
                TextButton(onClick = { showProfile = true }) { Text(stringResource(R.string.profile)) }
            }
            backupMessage?.let { message -> Text(message, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium); LaunchedEffect(message) { kotlinx.coroutines.delay(3500); backupMessage = null } }
            if (dayLessons.isEmpty()) {
                Text(stringResource(R.string.no_lessons_day), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 24.dp))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
                    items(dayLessons, key = { it.id }) { lesson ->
                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth(), onClick = { editing = lesson; showEditor = true }) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(lesson.title, style = MaterialTheme.typography.titleMedium)
                                    Text("${lesson.start}–${lesson.end} · ${lesson.room.ifBlank { stringResource(R.string.room_missing) }}", style = MaterialTheme.typography.bodyMedium)
                                    if (dayLessons.lastOrNull()?.id != lesson.id) Text(stringResource(R.string.break_display, lesson.breakAfter), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Row {
                                        TextButton(enabled = dayLessons.indexOf(lesson) > 0, onClick = { viewModel.reorder(lesson, -1) }) { Text("↑") }
                                        TextButton(enabled = dayLessons.indexOf(lesson) < dayLessons.lastIndex, onClick = { viewModel.reorder(lesson, 1) }) { Text("↓") }
                                    }
                                    TextButton(onClick = { viewModel.delete(lesson) }) { Text(stringResource(R.string.delete)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    pendingImportJson?.let { json ->
        AlertDialog(
            onDismissRequest = { pendingImportJson = null },
            title = { Text(stringResource(R.string.backup_confirm_title)) },
            text = { Text(stringResource(R.string.backup_confirm_text, pendingImportCount)) },
            confirmButton = { TextButton(onClick = {
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { viewModel.importBackup(json) } }
                        .onSuccess { backupMessage = context.getString(R.string.backup_imported) }
                        .onFailure { backupMessage = context.getString(R.string.backup_import_error, it.message ?: "") }
                    pendingImportJson = null
                }
            }) { Text(stringResource(R.string.backup_confirm_action)) } },
            dismissButton = { TextButton(onClick = { pendingImportJson = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (showEditor) LessonEditorDialog(editing, selectedDay, dayLessons.size, (dayLessons.maxOfOrNull { it.position } ?: 0) + 1, schoolMode, subjects, onDismiss = { showEditor = false }, onSave = { viewModel.save(it, schoolMode) { showEditor = false } })
    if (showProfile) ProfileDialog(profile, onSave = { viewModel.saveProfile(it); showProfile = false }, onDismiss = { if (profile != null) showProfile = false })
    if (showSubjects) SubjectCatalogDialog(subjects, onAdd = viewModel::addSubject, onRename = viewModel::renameSubject, onDelete = viewModel::deleteSubject, onDismiss = { showSubjects = false })
    if (showCopyDialog) CopyDayDialog(dayNames, selectedDay, onCopy = { target -> viewModel.copyDay(selectedDay, target); showCopyDialog = false }, onDismiss = { showCopyDialog = false })
    if (showTemplateDialog) TimeTemplateDialog(schoolMode, onApply = { count, start, duration, breakMinutes -> viewModel.applyTimeTemplate(selectedDay, count, start, duration, breakMinutes, schoolMode); showTemplateDialog = false }, onDismiss = { showTemplateDialog = false })
    error?.let { message -> AlertDialog(onDismissRequest = { viewModel.clearError() }, confirmButton = { TextButton(onClick = { viewModel.clearError() }) { Text(stringResource(R.string.ok)) } }, title = { Text(stringResource(R.string.error_action_title)) }, text = { Text(stringResource(friendlyErrorRes(message), message)) }) }
}



@Composable
private fun CopyDayDialog(dayNames: List<String>, sourceDay: Int, onCopy: (Int) -> Unit, onDismiss: () -> Unit) {
    var target by remember(sourceDay) { mutableIntStateOf(if (sourceDay == 7) 1 else sourceDay + 1) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.copy_day)) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            dayNames.forEachIndexed { index, name ->
                if (index + 1 != sourceDay) Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = target == index + 1, onClick = { target = index + 1 })
                    Text(name, modifier = Modifier.weight(1f))
                }
            }
            Text(stringResource(R.string.copy_day_warning), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }, confirmButton = { TextButton(onClick = { onCopy(target) }) { Text(stringResource(R.string.copy_action)) } }, dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } })
}

private data class SavedTimeTemplate(val name: String, val count: Int, val start: String, val duration: Int, val breakMinutes: Int, val schoolMode: Boolean)

@Composable
private fun TimeTemplateDialog(schoolMode: Boolean, onApply: (Int, String, Int, Int) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("time_templates", android.content.Context.MODE_PRIVATE) }
    val savedTemplates = remember(schoolMode) {
        mutableStateListOf<SavedTimeTemplate>().apply {
            runCatching {
                val array = org.json.JSONArray(prefs.getString("saved", "[]"))
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    val preset = SavedTimeTemplate(item.getString("name"), item.getInt("count"), item.getString("start"), item.getInt("duration"), item.getInt("break"), item.getBoolean("school"))
                    if (preset.schoolMode == schoolMode) add(preset)
                }
            }
        }
    }
    var count by remember { mutableIntStateOf(6) }
    var start by remember { mutableStateOf("08:00") }
    var duration by remember { mutableIntStateOf(45) }
    var breakMinutes by remember { mutableIntStateOf(10) }
    var templateName by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }
    fun persistTemplates() {
        val all = org.json.JSONArray()
        savedTemplates.forEach { item ->
            all.put(org.json.JSONObject().put("name", item.name).put("count", item.count).put("start", item.start).put("duration", item.duration).put("break", item.breakMinutes).put("school", item.schoolMode))
        }
        // Preserve templates for the other role when this dialog is open.
        runCatching {
            val old = org.json.JSONArray(prefs.getString("saved", "[]"))
            for (i in 0 until old.length()) {
                val item = old.getJSONObject(i)
                if (item.optBoolean("school") != schoolMode) all.put(item)
            }
        }
        prefs.edit().putString("saved", all.toString()).apply()
    }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.time_template)) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 520.dp)) {
            Text(stringResource(R.string.template_empty_day_only), style = MaterialTheme.typography.bodySmall)
            if (savedTemplates.isNotEmpty()) {
                Text(stringResource(R.string.saved_templates), style = MaterialTheme.typography.labelLarge)
                savedTemplates.forEach { preset ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { count = preset.count; start = preset.start; duration = preset.duration; breakMinutes = preset.breakMinutes }) { Text(preset.name) }
                        Text("${preset.count} · ${preset.start} · ${preset.duration}/${preset.breakMinutes}", style = MaterialTheme.typography.labelSmall)
                        TextButton(onClick = { savedTemplates.remove(preset); persistTemplates() }) { Text("×") }
                    }
                }
            }
            Text(stringResource(R.string.template_count, count))
            Slider(value = count.toFloat(), onValueChange = { count = it.toInt().coerceIn(1, 10) }, valueRange = 1f..10f, steps = 8)
            OutlinedTextField(start, { start = it.take(5) }, label = { Text(stringResource(R.string.start_label)) }, singleLine = true)
            Text(stringResource(R.string.template_duration))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(40, 45, 50, 80).forEach { v -> FilterChip(selected = duration == v, onClick = { duration = v }, label = { Text("$v ${stringResource(R.string.minutes_short)}") }) } }
            Text(stringResource(R.string.break_after_label))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(5, 10, 15).forEach { v -> FilterChip(selected = breakMinutes == v, onClick = { breakMinutes = v }, label = { Text("$v ${stringResource(R.string.minutes_short)}") }) } }
            OutlinedTextField(templateName, { templateName = it.take(40) }, label = { Text(stringResource(R.string.template_name)) }, singleLine = true)
            TextButton(enabled = templateName.isNotBlank() && runCatching { LocalTime.parse(start) }.isSuccess, onClick = {
                val item = SavedTimeTemplate(templateName.trim(), count, start, duration, breakMinutes, schoolMode)
                val old = savedTemplates.indexOfFirst { it.name.equals(item.name, ignoreCase = true) }
                if (old >= 0) savedTemplates[old] = item else if (savedTemplates.size < 20) savedTemplates.add(item)
                persistTemplates(); templateName = ""
            }) { Text(stringResource(R.string.template_save)) }
            if (invalid) Text(stringResource(R.string.time_invalid), color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = { TextButton(onClick = { if (runCatching { LocalTime.parse(start) }.isSuccess) onApply(count, start, duration, breakMinutes) else invalid = true }) { Text(stringResource(R.string.template_create)) } }, dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } })
}

@Composable
private fun SubjectCatalogDialog(subjects: List<String>, onAdd: (String) -> Unit, onRename: (String, String) -> Unit, onDelete: (String) -> Unit, onDismiss: () -> Unit) {
    var newName by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<String?>(null) }
    var editedName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.subject_catalog)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(newName, { newName = it.take(100) }, modifier = Modifier.weight(1f), label = { Text(stringResource(R.string.subject_new)) }, singleLine = true)
                    TextButton(enabled = newName.isNotBlank(), onClick = { onAdd(newName); newName = "" }) { Text(stringResource(R.string.add)) }
                }
                if (subjects.isEmpty()) Text(stringResource(R.string.subjects_empty))
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(subjects, key = { it }) { subject ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(subject, modifier = Modifier.weight(1f))
                            TextButton(onClick = { editing = subject; editedName = subject }) { Text(stringResource(R.string.rename)) }
                            TextButton(onClick = { onDelete(subject) }) { Text(stringResource(R.string.delete)) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) } }
    )
    editing?.let { old ->
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(stringResource(R.string.subject_rename_title)) },
            text = { OutlinedTextField(editedName, { editedName = it.take(100) }, label = { Text(stringResource(R.string.subject_new)) }, singleLine = true) },
            confirmButton = { TextButton(enabled = editedName.isNotBlank(), onClick = { onRename(old, editedName); editing = null }) { Text(stringResource(R.string.save)) } },
            dismissButton = { TextButton(onClick = { editing = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

@Composable
private fun LessonEditorDialog(existing: LessonEntity?, day: Int, count: Int, nextPosition: Int, schoolMode: Boolean, subjects: List<String>, onDismiss: () -> Unit, onSave: (LessonEntity) -> Unit) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var room by remember(existing) { mutableStateOf(existing?.room.orEmpty()) }
    var start by remember(existing) { mutableStateOf(existing?.start ?: "08:00") }
    var end by remember(existing) { mutableStateOf(existing?.end ?: "08:45") }
    var breakAfter by remember(existing) { mutableIntStateOf(existing?.breakAfter ?: 10) }
    var error by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(when { schoolMode && existing == null -> R.string.lesson_new; schoolMode -> R.string.lesson_edit; existing == null -> R.string.pair_new; else -> R.string.pair_edit })) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it.take(100) }, label = { Text(stringResource(if (schoolMode) R.string.subject_label else R.string.discipline_label)) }, singleLine = true)
                val suggestions = subjects.filter { it.contains(title, ignoreCase = true) && !it.equals(title, ignoreCase = true) }.take(5)
                if (suggestions.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { suggestions.forEach { subject -> FilterChip(selected = false, onClick = { title = subject }, label = { Text(subject) }) } }
                OutlinedTextField(room, { room = it.take(40) }, label = { Text(stringResource(if (schoolMode) R.string.room_label else R.string.auditorium_label)) }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(start, { start = it.take(5) }, label = { Text(stringResource(R.string.start_label)) }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(end, { end = it.take(5) }, label = { Text(stringResource(R.string.end_label)) }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Text(stringResource(R.string.break_after_label))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(5, 10, 15).forEach { v -> FilterChip(selected = breakAfter == v, onClick = { breakAfter = v }, label = { Text("$v ${stringResource(R.string.minutes_short)}") }) } }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = {
            val valid = runCatching { LocalTime.parse(start); LocalTime.parse(end); LocalTime.parse(start).isBefore(LocalTime.parse(end)) }.getOrDefault(false)
            when {
                title.isBlank() -> error = context.getString(R.string.title_required)
                !valid -> error = context.getString(R.string.time_invalid)
                schoolMode && existing == null && count >= 10 -> error = context.getString(R.string.school_limit)
                else -> onSave(LessonEntity(id = existing?.id ?: 0, dayOfWeek = day, position = existing?.position ?: nextPosition, title = title.trim(), room = room.trim(), start = start, end = end, breakAfter = breakAfter, kind = if (schoolMode) "LESSON" else "CLASS"))
            }
        }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun ProfileDialog(existing: ProfileEntity?, onSave: (ProfileEntity) -> Unit, onDismiss: () -> Unit) {
    var role by remember(existing) { mutableStateOf(existing?.role ?: "SCHOOL") }
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var grade by remember(existing) { mutableStateOf(existing?.grade ?: "7") }
    var letter by remember(existing) { mutableStateOf(existing?.classLetter ?: "А") }
    var course by remember(existing) { mutableStateOf(existing?.course ?: "1") }
    var group by remember(existing) { mutableStateOf(existing?.groupName.orEmpty()) }
    var school by remember(existing) { mutableStateOf(existing?.school.orEmpty()) }
    var validationError by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.profile)) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row { FilterChip(selected = role == "SCHOOL", onClick = { role = "SCHOOL" }, label = { Text(stringResource(R.string.role_school)) }); Spacer(Modifier.width(8.dp)); FilterChip(selected = role == "STUDENT", onClick = { role = "STUDENT" }, label = { Text(stringResource(R.string.role_student)) }) }
            OutlinedTextField(name, { name = it.take(60) }, label = { Text(stringResource(R.string.name_label)) }, singleLine = true)
            if (role == "SCHOOL") { OutlinedTextField(grade, { grade = it.take(2) }, label = { Text(stringResource(R.string.grade_label)) }, singleLine = true); OutlinedTextField(letter, { letter = it.take(8) }, label = { Text(stringResource(R.string.letter_label)) }, singleLine = true) }
            else { OutlinedTextField(course, { course = it.take(10) }, label = { Text(stringResource(R.string.course_label)) }, singleLine = true); OutlinedTextField(group, { group = it.take(40) }, label = { Text(stringResource(R.string.group_label)) }, singleLine = true) }
            OutlinedTextField(school, { school = it.take(120) }, label = { Text(stringResource(R.string.school_label)) }, singleLine = true)
            if (validationError) Text(stringResource(R.string.profile_invalid), color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = { TextButton(onClick = {
        val valid = name.isNotBlank() && if (role == "SCHOOL") (grade.toIntOrNull() ?: 0) in 1..11 && letter.isNotBlank() else course.isNotBlank()
        if (valid) onSave(ProfileEntity(role = role, name = name.trim(), grade = grade, classLetter = letter, course = course, groupName = group, school = school.trim())) else validationError = true
    }) { Text(stringResource(R.string.save)) } }, dismissButton = { if (existing != null) TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } })
}

private fun friendlyErrorRes(value: String): Int = when {
    value.contains("TIME_OVERLAP") -> R.string.error_time_overlap
    value.contains("DAILY_LIMIT") -> R.string.error_daily_limit
    value.contains("TARGET_DAY_NOT_EMPTY") -> R.string.error_target_filled
    value.contains("SOURCE_DAY_EMPTY") -> R.string.error_source_empty
    value.contains("BACKUP_TOO_LARGE") -> R.string.error_backup_too_large
    else -> R.string.error_generic
}

private fun readLimited(input: java.io.InputStream, maxBytes: Int): String {
    val output = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    var total = 0
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        total += count
        require(total <= maxBytes) { "BACKUP_TOO_LARGE" }
        output.write(buffer, 0, count)
    }
    return output.toString(Charsets.UTF_8.name())
}
