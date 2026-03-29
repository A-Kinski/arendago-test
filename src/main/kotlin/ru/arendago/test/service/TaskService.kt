package ru.arendago.test.service

import org.springframework.data.domain.Page
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono
import ru.arendago.test.dto.StatusUpdateRequest
import ru.arendago.test.dto.TaskRequest
import ru.arendago.test.dto.TaskResponse
import ru.arendago.test.entities.Task
import ru.arendago.test.enums.TaskStatus
import ru.arendago.test.exceptions.TaskNotFoundException
import ru.arendago.test.repository.TaskRepository
import java.time.LocalDateTime

@Service
class TaskService(private val taskRepository: TaskRepository) {

    fun createTask(request: TaskRequest): Mono<TaskResponse> {
        return Mono.fromCallable {
            val task = Task(
                title = request.title,
                description = request.description,
                status = TaskStatus.NEW,
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now()
            )
            val savedTask = taskRepository.save(task)
            mapToResponse(savedTask)
        }
    }

    fun getTaskById(id: Long): Mono<TaskResponse> {
        return Mono.fromCallable {
            taskRepository.findById(id)
                ?.let { mapToResponse(it) }
                ?: throw TaskNotFoundException(id)
        }
    }

    fun getTasks(page: Int, size: Int, status: TaskStatus?): Mono<Page<TaskResponse>> {
        return Mono.fromCallable {
            taskRepository.findAll(page, size, status)
                .map { mapToResponse(it) }

        }
    }

    fun updateStatus(id: Long, request: StatusUpdateRequest): Mono<TaskResponse> {
        return Mono.fromCallable {
            val updatedTask = taskRepository.updateStatus(id, request.status)
                ?: throw TaskNotFoundException(id)
            mapToResponse(updatedTask)
        }
    }

    fun deleteTask(id: Long): Mono<Void> {
        return Mono.fromCallable {
            val deletedRows = taskRepository.deleteById(id)
            if (deletedRows == 0) {
                throw TaskNotFoundException(id)
            }
        }.then()
    }

    private fun mapToResponse(task: Task): TaskResponse {
        return TaskResponse(
            id = task.id!!,
            title = task.title,
            description = task.description,
            status = task.status,
            createdAt = task.createdAt,
            updatedAt = task.updatedAt
        )
    }
}