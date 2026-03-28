package ru.arendago.test.exceptions

class TaskNotFoundException(id: Long) : RuntimeException("Task not found with id: $id")