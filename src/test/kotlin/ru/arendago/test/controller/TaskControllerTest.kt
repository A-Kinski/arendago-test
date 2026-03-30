package ru.arendago.test.controller

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.KotlinModule
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.context.annotation.Import
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient
import reactor.core.publisher.Mono
import ru.arendago.test.dto.StatusUpdateRequest
import ru.arendago.test.dto.TaskRequest
import ru.arendago.test.dto.TaskResponse
import ru.arendago.test.enums.TaskStatus
import ru.arendago.test.exceptions.GlobalExceptionHandler
import ru.arendago.test.exceptions.TaskNotFoundException
import ru.arendago.test.service.TaskService
import java.time.LocalDateTime

@ExtendWith(MockitoExtension::class)
@WebFluxTest(TaskController::class)
@Import(GlobalExceptionHandler::class)
class TaskControllerTest {

    @Autowired
    private lateinit var webTestClient: WebTestClient

    @MockBean
    private lateinit var taskService: TaskService

    private lateinit var objectMapper: ObjectMapper

    @BeforeEach
    fun setUp() {
        objectMapper = ObjectMapper().apply {
            registerModule(KotlinModule.Builder().build())
            registerModule(JavaTimeModule())
        }
    }

    @Test
    fun `createTask should return 201 when task is created`() {
        // Given
        val request = TaskRequest("Test Task", "Description")
        val response = TaskResponse(
            id = 1L,
            title = "Test Task",
            description = "Description",
            status = TaskStatus.NEW,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        whenever(taskService.createTask(any())).thenReturn(Mono.just(response))

        // When & Then
        webTestClient.post()
            .uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(request)
            .exchange()
            .expectStatus().isCreated
            .expectBody()
            .jsonPath("$.id").isEqualTo(1)
            .jsonPath("$.title").isEqualTo("Test Task")
            .jsonPath("$.status").isEqualTo("NEW")

        verify(taskService, times(1)).createTask(any())
    }

    @Test
    fun `createTask should return 400 when title is blank`() {
        // Given
        val request = TaskRequest("", "Description")

        // When & Then
        webTestClient.post()
            .uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(request)
            .exchange()
            .expectStatus().isBadRequest

        verify(taskService, never()).createTask(any())
    }

    @Test
    fun `createTask should return 400 when title is too short`() {
        // Given
        val request = TaskRequest("ab", "Description")

        // When & Then
        webTestClient.post()
            .uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(request)
            .exchange()
            .expectStatus().isBadRequest

        verify(taskService, never()).createTask(any())
    }

    @Test
    fun `getTaskById should return 200 when task exists`() {
        // Given
        val taskId = 1L
        val response = TaskResponse(
            id = taskId,
            title = "Test Task",
            description = "Description",
            status = TaskStatus.NEW,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        whenever(taskService.getTaskById(taskId)).thenReturn(Mono.just(response))

        // When & Then
        webTestClient.get()
            .uri("/api/tasks/$taskId")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.id").isEqualTo(taskId)
            .jsonPath("$.title").isEqualTo("Test Task")

        verify(taskService, times(1)).getTaskById(taskId)
    }

    @Test
    fun `getTaskById should return 404 when task not found`() {
        // Given
        val taskId = 999L

        whenever(taskService.getTaskById(taskId)).thenReturn(Mono.error(TaskNotFoundException(taskId)))

        // When & Then
        webTestClient.get()
            .uri("/api/tasks/$taskId")
            .exchange()
            .expectStatus().isNotFound

        verify(taskService, times(1)).getTaskById(taskId)
    }

    @Test
    fun `getTasks should return 200 with paginated results`() {
        // Given
        val page = 0
        val size = 10
        val status = TaskStatus.NEW
        val tasks = listOf(
            TaskResponse(
                id = 1L,
                title = "Task 1",
                description = null,
                status = TaskStatus.NEW,
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now()
            )
        )
        val pageImpl = PageImpl(tasks, PageRequest.of(page, size), 1)

        whenever(taskService.getTasks(page, size, status)).thenReturn(Mono.just(pageImpl))

        // When & Then
        webTestClient.get()
            .uri("/api/tasks?page=0&size=10&status=NEW")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.content.length()").isEqualTo(1)
            .jsonPath("$.pageable.pageNumber").isEqualTo(0)
            .jsonPath("$.size").isEqualTo(10)
            .jsonPath("$.totalElements").isEqualTo(1)

        verify(taskService, times(1)).getTasks(page, size, status)
    }

    @Test
    fun `updateStatus should return 200 when status updated`() {
        // Given
        val taskId = 1L
        val request = StatusUpdateRequest(TaskStatus.DONE)
        val response = TaskResponse(
            id = taskId,
            title = "Test Task",
            description = "Description",
            status = TaskStatus.DONE,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        whenever(taskService.updateStatus(eq(taskId), any())).thenReturn(Mono.just(response))

        // When & Then
        webTestClient.patch()
            .uri("/api/tasks/$taskId/status")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(request)
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.status").isEqualTo("DONE")

        verify(taskService, times(1)).updateStatus(eq(taskId), any())
    }

    @Test
    fun `updateStatus should return 404 when task not found`() {
        // Given
        val taskId = 999L
        val request = StatusUpdateRequest(TaskStatus.DONE)

        whenever(taskService.updateStatus(eq(taskId), any())).thenReturn(Mono.error(TaskNotFoundException(taskId)))

        // When & Then
        webTestClient.patch()
            .uri("/api/tasks/$taskId/status")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(request)
            .exchange()
            .expectStatus().isNotFound

        verify(taskService, times(1)).updateStatus(eq(taskId), any())
    }

    @Test
    fun `deleteTask should return 204 when task deleted`() {
        // Given
        val taskId = 1L

        whenever(taskService.deleteTask(taskId)).thenReturn(Mono.empty())

        // When & Then
        webTestClient.delete()
            .uri("/api/tasks/$taskId")
            .exchange()
            .expectStatus().isNoContent

        verify(taskService, times(1)).deleteTask(taskId)
    }

    @Test
    fun `deleteTask should return 404 when task not found`() {
        // Given
        val taskId = 999L

        whenever(taskService.deleteTask(taskId)).thenReturn(Mono.error(TaskNotFoundException(taskId)))

        // When & Then
        webTestClient.delete()
            .uri("/api/tasks/$taskId")
            .exchange()
            .expectStatus().isNotFound

        verify(taskService, times(1)).deleteTask(taskId)
    }
}