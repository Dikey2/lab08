package com.example.lab08

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface TaskDao {

    @Query("SELECT * FROM tasks ORDER BY created_at DESC")
    suspend fun getAllTasks(): List<Task>

    @Query("SELECT * FROM tasks WHERE is_completed = 1 ORDER BY created_at DESC")
    suspend fun getCompletedTasks(): List<Task>

    @Query("SELECT * FROM tasks WHERE is_completed = 0 ORDER BY created_at DESC")
    suspend fun getPendingTasks(): List<Task>

    @Query("""
        SELECT * FROM tasks 
        WHERE title LIKE '%' || :text || '%' 
        OR description LIKE '%' || :text || '%' 
        OR category LIKE '%' || :text || '%'
        ORDER BY created_at DESC
    """)
    suspend fun searchTasks(text: String): List<Task>

    @Query("SELECT * FROM tasks ORDER BY title ASC")
    suspend fun getTasksOrderByName(): List<Task>

    @Query("SELECT * FROM tasks ORDER BY created_at DESC")
    suspend fun getTasksOrderByDate(): List<Task>

    @Query("SELECT * FROM tasks ORDER BY is_completed ASC")
    suspend fun getTasksOrderByStatus(): List<Task>

    @Query("""
        SELECT * FROM tasks 
        ORDER BY 
        CASE priority
            WHEN 'Alta' THEN 1
            WHEN 'Media' THEN 2
            WHEN 'Baja' THEN 3
            ELSE 4
        END
    """)
    suspend fun getTasksOrderByPriority(): List<Task>

    @Query("SELECT * FROM tasks WHERE category = :category ORDER BY created_at DESC")
    suspend fun getTasksByCategory(category: String): List<Task>

    @Insert
    suspend fun insertTask(task: Task)

    @Update
    suspend fun updateTask(task: Task)

    @Delete
    suspend fun deleteTask(task: Task)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()
}