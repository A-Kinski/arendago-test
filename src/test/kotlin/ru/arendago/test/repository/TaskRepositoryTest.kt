package ru.arendago.test.repository

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.test.context.ActiveProfiles
import ru.arendago.test.configuration.DatabaseTestConfig
import ru.arendago.test.entities.Task
import ru.arendago.test.enums.TaskStatus
import java.time.LocalDateTime

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(DatabaseTestConfig::class)
@ActiveProfiles("test")
class TaskRepositoryTest {

    @Autowired
    private lateinit var jdbcClient: JdbcClient

    private lateinit var taskRepository: TaskRepository

    @BeforeEach
    fun setUp() {
        taskRepository = TaskRepository(jdbcClient)
        // Clean up before each test
        jdbcClient.sql("DELETE FROM tasks").update()
    }

    @Test
    fun `save should insert task and return with id`() {
        // Given
        val task = Task(
            title = "Test Task",
            description = "Description",
            status = TaskStatus.NEW,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        // When
        val savedTask = taskRepository.save(task)

        // Then
        assertNotNull(savedTask.id)
        assertEquals("Test Task", savedTask.title)
        assertEquals(TaskStatus.NEW, savedTask.status)
    }

    @Test
    fun `findById should return task when exists`() {
        // Given
        val task = Task(
            title = "Test Task",
            description = "Description",
            status = TaskStatus.NEW,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )
        val savedTask = taskRepository.save(task)

        // When
        val foundTask = taskRepository.findById(savedTask.id!!)

        // Then
        assertNotNull(foundTask)
        assertEquals(savedTask.id, foundTask?.id)
        assertEquals("Test Task", foundTask?.title)
    }

    @Test
    fun `findById should return null when task not exists`() {
        // When
        val foundTask = taskRepository.findById(999L)

        // Then
        assertNull(foundTask)
    }

    @Test
    fun `findAll should return paginated tasks`() {
        // Given
        for (i in 1..15) {
            val task = Task(
                title = "Task $i",
                description = "Description $i",
                status = if (i <= 5) TaskStatus.NEW else TaskStatus.IN_PROGRESS,
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now()
            )
            taskRepository.save(task)
        }

        // When
        val pageResponse = taskRepository.findAll(0, 10, null)

        // Then
        assertEquals(10, pageResponse.content.size)
        assertEquals(15, pageResponse.totalElements)
        assertEquals(2, pageResponse.totalPages)
        assertEquals(0, pageResponse.pageable.pageNumber)
    }

    @Test
    fun `findAll should filter by status`() {
        // Given
        for (i in 1..10) {
            val task = Task(
                title = "Task $i",
                description = "Description $i",
                status = if (i <= 3) TaskStatus.NEW else TaskStatus.DONE,
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now()
            )
            taskRepository.save(task)
        }

        // When
        val pageResponse = taskRepository.findAll(0, 10, TaskStatus.NEW)

        // Then
        assertEquals(3, pageResponse.content.size)
        assertEquals(3, pageResponse.totalElements)
        assertEquals(1, pageResponse.totalPages)
        assertTrue(pageResponse.content.all { it.status == TaskStatus.NEW })
    }

    @Test
    fun `updateStatus should update task status and updatedAt`() {
        // Given
        val task = Task(
            title = "Test Task",
            description = "Description",
            status = TaskStatus.NEW,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )
        val savedTask = taskRepository.save(task)
        val originalUpdatedAt = savedTask.updatedAt

        Thread.sleep(100) // Ensure time difference

        // When
        val updatedTask = taskRepository.updateStatus(savedTask.id!!, TaskStatus.DONE)

        // Then
        assertNotNull(updatedTask)
        assertEquals(TaskStatus.DONE, updatedTask?.status)
        assertTrue(updatedTask?.updatedAt?.isAfter(originalUpdatedAt) == true)
    }

    @Test
    fun `deleteById should remove task`() {
        // Given
        val task = Task(
            title = "Test Task",
            description = "Description",
            status = TaskStatus.NEW,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )
        val savedTask = taskRepository.save(task)

        // When
        val deletedRows = taskRepository.deleteById(savedTask.id!!)

        // Then
        assertEquals(1, deletedRows)
        assertNull(taskRepository.findById(savedTask.id!!))
    }

    @Test
    fun `deleteById should return 0 when task not exists`() {
        // When
        val deletedRows = taskRepository.deleteById(999L)

        // Then
        assertEquals(0, deletedRows)
    }
}