package ru.arendago.test.service

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.*
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import reactor.test.StepVerifier
import ru.arendago.test.dto.StatusUpdateRequest
import ru.arendago.test.dto.TaskRequest
import ru.arendago.test.entities.Task
import ru.arendago.test.enums.TaskStatus
import ru.arendago.test.exceptions.TaskNotFoundException
import ru.arendago.test.repository.TaskRepository
import java.time.LocalDateTime

@ExtendWith(MockitoExtension::class)
class TaskServiceTest {

    @Mock
    private lateinit var taskRepository: TaskRepository

    private lateinit var taskService: TaskService

    @BeforeEach
    fun setUp() {
        taskService = TaskService(taskRepository)
    }

    @Test
    fun `createTask should return created task`() {
        // Given
        val request = TaskRequest("Test Task", "Description")
        val task = Task(
            id = 1L,
            title = "Test Task",
            description = "Description",
            status = TaskStatus.NEW,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        whenever(taskRepository.save(any())).thenReturn(task)

        // When
        val result = taskService.createTask(request)

        // Then
        StepVerifier.create(result)
            .assertNext { response ->
                assertEquals(1L, response.id)
                assertEquals("Test Task", response.title)
                assertEquals("Description", response.description)
                assertEquals(TaskStatus.NEW, response.status)
            }
            .verifyComplete()

        verify(taskRepository, times(1)).save(any())
    }

    @Test
    fun `getTaskById should return task when exists`() {
        // Given
        val taskId = 1L
        val task = Task(
            id = taskId,
            title = "Test Task",
            description = "Description",
            status = TaskStatus.NEW,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        whenever(taskRepository.findById(taskId)).thenReturn(task)

        // When
        val result = taskService.getTaskById(taskId)

        // Then
        StepVerifier.create(result)
            .assertNext { response ->
                assertEquals(taskId, response.id)
                assertEquals("Test Task", response.title)
            }
            .verifyComplete()

        verify(taskRepository, times(1)).findById(taskId)
    }

    @Test
    fun `getTaskById should throw exception when task not found`() {
        // Given
        val taskId = 999L
        whenever(taskRepository.findById(taskId)).thenReturn(null)

        // When
        val result = taskService.getTaskById(taskId)

        // Then
        StepVerifier.create(result)
            .expectError(TaskNotFoundException::class.java)
            .verify()

        verify(taskRepository, times(1)).findById(taskId)
    }

    @Test
    fun `updateStatus should update status successfully`() {
        // Given
        val taskId = 1L
        val request = StatusUpdateRequest(TaskStatus.DONE)
        val updatedTask = Task(
            id = taskId,
            title = "Test Task",
            description = "Description",
            status = TaskStatus.DONE,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        whenever(taskRepository.updateStatus(taskId, TaskStatus.DONE)).thenReturn(updatedTask)

        // When
        val result = taskService.updateStatus(taskId, request)

        // Then
        StepVerifier.create(result)
            .assertNext { response ->
                assertEquals(TaskStatus.DONE, response.status)
            }
            .verifyComplete()

        verify(taskRepository, times(1)).updateStatus(taskId, TaskStatus.DONE)
    }

    @Test
    fun `updateStatus should throw exception when task not found`() {
        // Given
        val taskId = 999L
        val request = StatusUpdateRequest(TaskStatus.DONE)

        whenever(taskRepository.updateStatus(taskId, TaskStatus.DONE)).thenReturn(null)

        // When
        val result = taskService.updateStatus(taskId, request)

        // Then
        StepVerifier.create(result)
            .expectError(TaskNotFoundException::class.java)
            .verify()

        verify(taskRepository, times(1)).updateStatus(taskId, TaskStatus.DONE)
    }

    @Test
    fun `deleteTask should delete successfully`() {
        // Given
        val taskId = 1L
        whenever(taskRepository.deleteById(taskId)).thenReturn(1)

        // When
        val result = taskService.deleteTask(taskId)

        // Then
        StepVerifier.create(result)
            .verifyComplete()

        verify(taskRepository, times(1)).deleteById(taskId)
    }

    @Test
    fun `deleteTask should throw exception when task not found`() {
        // Given
        val taskId = 999L
        whenever(taskRepository.deleteById(taskId)).thenReturn(0)

        // When
        val result = taskService.deleteTask(taskId)

        // Then
        StepVerifier.create(result)
            .expectError(TaskNotFoundException::class.java)
            .verify()

        verify(taskRepository, times(1)).deleteById(taskId)
    }

    @Test
    fun `getTasks should return paginated tasks with filter`() {
        // Given
        val page = 0
        val size = 10
        val status = TaskStatus.NEW
        val tasks = listOf(
            Task(
                id = 1L,
                title = "Task 1",
                description = null,
                status = TaskStatus.NEW,
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now()
            )
        )
        val pageImpl = PageImpl(tasks, PageRequest.of(page, size), 10)

        whenever(taskRepository.findAll(page, size, status)).thenReturn(pageImpl)

        // When
        val result = taskService.getTasks(page, size, status)

        // Then
        StepVerifier.create(result)
            .assertNext { response ->
                assertEquals(1, response.content.size)
                assertEquals(page, response.pageable.pageNumber)
                assertEquals(size, response.size)
                assertEquals(10, response.totalElements)
                assertEquals(1, response.totalPages)
                assertEquals(TaskStatus.NEW, response.content[0].status)
            }
            .verifyComplete()

        verify(taskRepository, times(1)).findAll(page, size, status)
    }
}