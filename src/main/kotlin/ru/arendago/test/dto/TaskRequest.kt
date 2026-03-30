package ru.arendago.test.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class TaskRequest(
    @NotBlank(message = "Title is required")
    @field:Size(min = 3, max = 100, message = "Title must be between 3 and 100 characters")
    val title: String,

    @field:Size(max = 500, message = "Description must not exceed 500 characters")
    val description: String? = null
)