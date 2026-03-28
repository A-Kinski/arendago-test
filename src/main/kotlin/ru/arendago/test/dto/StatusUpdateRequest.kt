package ru.arendago.test.dto

import jakarta.validation.constraints.NotNull
import ru.arendago.test.enums.TaskStatus

data class StatusUpdateRequest(
    @NotNull(message = "Status is required")
    val status: TaskStatus
)