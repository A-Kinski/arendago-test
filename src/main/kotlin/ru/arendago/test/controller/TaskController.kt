package ru.arendago.test.controller

import jakarta.validation.Valid
import org.springframework.data.domain.Page
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import reactor.core.publisher.Mono
import ru.arendago.test.dto.StatusUpdateRequest
import ru.arendago.test.dto.TaskRequest
import ru.arendago.test.dto.TaskResponse
import ru.arendago.test.enums.TaskStatus
import ru.arendago.test.service.TaskService

@RestController
@RequestMapping("/api/tasks")
class TaskController(private val taskService: TaskService) {

    @PostMapping
    fun createTask(@Valid @RequestBody request: TaskRequest): Mono<ResponseEntity<TaskResponse>> {
        return taskService.createTask(request)
            .map { ResponseEntity.status(HttpStatus.CREATED).body(it) }
    }

    @GetMapping("/{id}")
    fun getTaskById(@PathVariable id: Long): Mono<ResponseEntity<TaskResponse>> {
        return taskService.getTaskById(id)
            .map { ResponseEntity.ok(it) }
    }

    @GetMapping
    fun getTasks(
        @RequestParam page: Int,
        @RequestParam size: Int,
        @RequestParam(required = false) status: TaskStatus?
    ): Mono<ResponseEntity<Page<TaskResponse>>> {
        return taskService.getTasks(page, size, status)
            .map { ResponseEntity.ok(it) }
    }

    @PatchMapping("/{id}/status")
    fun updateStatus(
        @PathVariable id: Long,
        @Valid @RequestBody request: StatusUpdateRequest
    ): Mono<ResponseEntity<TaskResponse>> {
        return taskService.updateStatus(id, request)
            .map { ResponseEntity.ok(it) }
    }

    @DeleteMapping("/{id}")
    fun deleteTask(@PathVariable id: Long): Mono<ResponseEntity<Void>> {
        return taskService.deleteTask(id)
            .then(Mono.just(ResponseEntity.noContent().build()))
    }
}