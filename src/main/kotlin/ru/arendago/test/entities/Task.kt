package ru.arendago.test.entities

import ru.arendago.test.enums.TaskStatus
import java.time.LocalDateTime

data class Task(
    val id: Long? = null,
    val title: String,
    val description: String? = null,
    val status: TaskStatus,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
)