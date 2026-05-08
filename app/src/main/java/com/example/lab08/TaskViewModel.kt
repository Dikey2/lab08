package com.example.lab08

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

enum class TaskFilter {
    ALL,
    COMPLETED,
    PENDING
}

enum class TaskSort {
    DATE,
    NAME,
    STATUS,
    PRIORITY
}

class TaskViewModel(private val dao: TaskDao) : ViewModel() {

    private val _allTasks = MutableStateFlow<List<Task>>(emptyList())

    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks: StateFlow<List<Task>> = _tasks

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _currentFilter = MutableStateFlow(TaskFilter.ALL)
    val currentFilter: StateFlow<TaskFilter> = _currentFilter

    private val _currentSort = MutableStateFlow(TaskSort.DATE)
    val currentSort: StateFlow<TaskSort> = _currentSort

    init {
        loadTasks()
    }

    private fun loadTasks() {
        viewModelScope.launch {
            reloadTasks()
        }
    }

    private suspend fun reloadTasks() {
        _allTasks.value = dao.getAllTasks()
        applyFiltersAndSort()
    }

    private fun applyFiltersAndSort() {
        var result = _allTasks.value

        result = when (_currentFilter.value) {
            TaskFilter.ALL -> result
            TaskFilter.COMPLETED -> result.filter { it.isCompleted }
            TaskFilter.PENDING -> result.filter { !it.isCompleted }
        }

        val query = _searchQuery.value.trim()

        if (query.isNotEmpty()) {
            result = result.filter {
                it.title.contains(query, ignoreCase = true) ||
                        it.description.contains(query, ignoreCase = true) ||
                        it.category.contains(query, ignoreCase = true) ||
                        it.priority.contains(query, ignoreCase = true)
            }
        }

        result = when (_currentSort.value) {
            TaskSort.DATE -> result.sortedByDescending { it.createdAt }
            TaskSort.NAME -> result.sortedBy { it.title.lowercase() }
            TaskSort.STATUS -> result.sortedBy { it.isCompleted }
            TaskSort.PRIORITY -> result.sortedBy {
                when (it.priority) {
                    "Alta" -> 1
                    "Media" -> 2
                    "Baja" -> 3
                    else -> 4
                }
            }
        }

        _tasks.value = result
    }

    fun addTask(description: String) {
        addTask(
            title = description,
            description = description,
            priority = "Media",
            category = "General",
            isRecurring = false,
            recurrenceDays = 0,
            reminderAt = null,
            reminderEnabled = false
        )
    }

    fun addTask(
        title: String,
        description: String,
        priority: String,
        category: String,
        isRecurring: Boolean,
        recurrenceDays: Int,
        reminderAt: Long?,
        reminderEnabled: Boolean
    ) {
        viewModelScope.launch {
            val newTask = Task(
                title = title,
                description = description,
                priority = priority,
                category = category,
                isRecurring = isRecurring,
                recurrenceDays = recurrenceDays,
                reminderAt = reminderAt,
                reminderEnabled = reminderEnabled,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                isSynced = false
            )

            dao.insertTask(newTask)
            reloadTasks()
        }
    }

    fun toggleTaskCompletion(task: Task) {
        viewModelScope.launch {
            val updatedTask = task.copy(
                isCompleted = !task.isCompleted,
                updatedAt = System.currentTimeMillis(),
                isSynced = false
            )

            dao.updateTask(updatedTask)

            if (updatedTask.isCompleted && task.isRecurring && task.recurrenceDays > 0) {
                val intervalMillis = task.recurrenceDays * 24L * 60L * 60L * 1000L

                val newRecurringTask = task.copy(
                    id = 0,
                    isCompleted = false,
                    createdAt = System.currentTimeMillis() + intervalMillis,
                    updatedAt = System.currentTimeMillis(),
                    reminderAt = task.reminderAt?.plus(intervalMillis),
                    isSynced = false
                )

                dao.insertTask(newRecurringTask)
            }

            reloadTasks()
        }
    }

    fun editTask(task: Task, newDescription: String) {
        editTask(
            task = task,
            newTitle = newDescription,
            newDescription = newDescription,
            newPriority = task.priority,
            newCategory = task.category,
            isRecurring = task.isRecurring,
            recurrenceDays = task.recurrenceDays,
            reminderAt = task.reminderAt,
            reminderEnabled = task.reminderEnabled
        )
    }

    fun editTask(
        task: Task,
        newTitle: String,
        newDescription: String,
        newPriority: String,
        newCategory: String,
        isRecurring: Boolean,
        recurrenceDays: Int,
        reminderAt: Long?,
        reminderEnabled: Boolean
    ) {
        viewModelScope.launch {
            val updatedTask = task.copy(
                title = newTitle,
                description = newDescription,
                priority = newPriority,
                category = newCategory,
                isRecurring = isRecurring,
                recurrenceDays = recurrenceDays,
                reminderAt = reminderAt,
                reminderEnabled = reminderEnabled,
                updatedAt = System.currentTimeMillis(),
                isSynced = false
            )

            dao.updateTask(updatedTask)
            reloadTasks()
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            dao.deleteTask(task)
            reloadTasks()
        }
    }

    fun deleteAllTasks() {
        viewModelScope.launch {
            dao.deleteAllTasks()
            _allTasks.value = emptyList()
            _tasks.value = emptyList()
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        applyFiltersAndSort()
    }

    fun setFilter(filter: TaskFilter) {
        _currentFilter.value = filter
        applyFiltersAndSort()
    }

    fun setSort(sort: TaskSort) {
        _currentSort.value = sort
        applyFiltersAndSort()
    }

    fun markTaskAsSynced(task: Task, cloudId: String?) {
        viewModelScope.launch {
            val updatedTask = task.copy(
                cloudId = cloudId,
                isSynced = true,
                updatedAt = System.currentTimeMillis()
            )

            dao.updateTask(updatedTask)
            reloadTasks()
        }
    }
}