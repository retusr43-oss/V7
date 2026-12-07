package io.github.retusr43oss.widgets.schedule

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.retusr43oss.widgets.data.LessonEntity
import io.github.retusr43oss.widgets.data.ProfileEntity
import io.github.retusr43oss.widgets.data.WidgetsRepository
import io.github.retusr43oss.widgets.widget.WidgetRefresh
import io.github.retusr43oss.widgets.widget.ReminderManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect

class ScheduleViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = WidgetsRepository(app)
    val lessons = repository.lessons.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val profile = repository.profile.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val subjects = repository.subjects.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val profileReady = kotlinx.coroutines.flow.MutableStateFlow(false)
    val errors = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    init { viewModelScope.launch { repository.profile.collect { profileReady.value = true } } }

    fun save(item: LessonEntity, schoolMode: Boolean, onSuccess: () -> Unit = {}) = viewModelScope.launch {
        runCatching { repository.saveLesson(item, schoolMode) }
            .onSuccess { WidgetRefresh.refresh(getApplication()); ReminderManager.refresh(getApplication()); onSuccess() }
            .onFailure { errors.value = it.message ?: "SAVE_FAILED" }
    }
    fun delete(item: LessonEntity) = viewModelScope.launch {
        runCatching { repository.removeLesson(item) }
            .onSuccess { WidgetRefresh.refresh(getApplication()); ReminderManager.refresh(getApplication()) }
            .onFailure { errors.value = it.message ?: "DELETE_FAILED" }
    }
    fun applyTimeTemplate(day: Int, count: Int, start: String, duration: Int, breakMinutes: Int, schoolMode: Boolean) = viewModelScope.launch {
        runCatching { repository.applyTimeTemplate(day, count, start, duration, breakMinutes, schoolMode) }
            .onSuccess { WidgetRefresh.refresh(getApplication()); ReminderManager.refresh(getApplication()) }
            .onFailure { errors.value = it.message ?: "TEMPLATE_FAILED" }
    }
    fun copyDay(from: Int, to: Int) = viewModelScope.launch {
        runCatching { repository.copyDay(from, to) }
            .onSuccess { WidgetRefresh.refresh(getApplication()); ReminderManager.refresh(getApplication()) }
            .onFailure { errors.value = it.message ?: "COPY_FAILED" }
    }
    fun addSubject(name: String) = viewModelScope.launch { runCatching { repository.addSubject(name) }.onFailure { errors.value = it.message ?: "SUBJECT_FAILED" } }
    fun renameSubject(oldName: String, newName: String) = viewModelScope.launch { runCatching { repository.renameSubject(oldName, newName) }.onFailure { errors.value = it.message ?: "SUBJECT_FAILED" } }
    fun deleteSubject(name: String) = viewModelScope.launch { repository.deleteSubject(name) }
    fun reorder(lesson: LessonEntity, direction: Int) = viewModelScope.launch { runCatching { repository.reorderLesson(lesson.id, direction) }.onFailure { errors.value = it.message ?: "REORDER_FAILED" } }

    fun saveProfile(profile: ProfileEntity) = viewModelScope.launch {
        runCatching { repository.saveProfile(profile) }
            .onFailure { errors.value = it.message ?: "PROFILE_FAILED" }
    }
    suspend fun exportBackup(): String = repository.exportBackup()
    suspend fun importBackup(json: String) { repository.importBackup(json); WidgetRefresh.refresh(getApplication()); ReminderManager.refresh(getApplication()) }
    fun clearError() { errors.value = null }
}
