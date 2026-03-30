package ru.arendago.test.repository

import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.jdbc.support.GeneratedKeyHolder
import org.springframework.stereotype.Repository
import ru.arendago.test.entities.Task
import ru.arendago.test.enums.TaskStatus
import java.time.LocalDateTime

@Repository
class TaskRepository(private val jdbcClient: JdbcClient) {
    val INSERT_TASK = """
        INSERT INTO tasks (title, description, status, created_at, updated_at)
            VALUES (:title, :description, :status, :created_at, :updated_at);
    """.trimIndent()
    val FIND_BY_ID = """
            SELECT id, title, description, status, created_at, updated_at
            FROM tasks
            WHERE id = :id;
    """.trimIndent()

    val UPDATE_TASK_STATUS = """
                    UPDATE tasks
                    SET status = :status, updated_at = :updated_at
                    WHERE id = :id;
    """.trimIndent()

    val DELETE_TASK = """
        DELETE FROM tasks WHERE id = :id;
    """.trimIndent()

    fun save(task: Task): Task {
        val savedTask = task.copy(
            createdAt = task.createdAt,
            updatedAt = LocalDateTime.now()
        )

        val keyHolder = GeneratedKeyHolder()

        jdbcClient.sql(INSERT_TASK)
            .param("title", savedTask.title)
            .param("description", savedTask.description)
            .param("status", savedTask.status.name)
            .param("created_at", savedTask.createdAt)
            .param("updated_at", savedTask.updatedAt)
            .update(keyHolder, "id")

        val id = keyHolder.key?.toLong()
            ?: throw RuntimeException("Failed to retrieve generated ID")

        return savedTask.copy(id = id)
    }

    fun findById(id: Long): Task? {
        return jdbcClient.sql(FIND_BY_ID)
            .param("id", id)
            .query { rs, _ ->
                Task(
                    id = rs.getLong("id"),
                    title = rs.getString("title"),
                    description = rs.getString("description"),
                    status = TaskStatus.valueOf(rs.getString("status")),
                    createdAt = rs.getTimestamp("created_at").toLocalDateTime(),
                    updatedAt = rs.getTimestamp("updated_at").toLocalDateTime()
                )
            }
            .optional()
            .orElse(null);
    }

    fun findAll(page: Int, size: Int, status: TaskStatus?): Page<Task> {
        val offset = page * size

        // Build count query
        val countSql = buildCountQuery(status)
        val countParams = mutableMapOf<String, Any>()
        if (status != null) {
            countParams["status"] = status.name
        }

        val totalElements = jdbcClient.sql(countSql)
            .params(countParams)
            .query { rs, _ -> rs.getLong(1) }
            .single()

        // Build data query
        val dataSql = buildDataQuery(status, size, offset)
        val dataParams = mutableMapOf<String, Any>()
        if (status != null) {
            dataParams["status"] = status.name
        }
        dataParams["size"] = size
        dataParams["offset"] = offset

        val tasks = jdbcClient.sql(dataSql)
            .params(dataParams)
            .query { rs, _ ->
                Task(
                    id = rs.getLong("id"),
                    title = rs.getString("title"),
                    description = rs.getString("description"),
                    status = TaskStatus.valueOf(rs.getString("status")),
                    createdAt = rs.getTimestamp("created_at").toLocalDateTime(),
                    updatedAt = rs.getTimestamp("updated_at").toLocalDateTime()
                )
            }
            .list()

        return PageImpl(tasks, PageRequest.of(page, size), totalElements);
    }

    fun updateStatus(id: Long, status: TaskStatus): Task? {
        val updatedRows = jdbcClient.sql(UPDATE_TASK_STATUS)
            .param("status", status.name)
            .param("updated_at", LocalDateTime.now())
            .param("id", id)
            .update()

        return if (updatedRows > 0) {
            findById(id)
        } else {
            null
        }
    }

    fun deleteById(id: Long): Int {
        return jdbcClient.sql(DELETE_TASK)
            .param("id", id)
            .update()
    }

    private fun buildCountQuery(status: TaskStatus?): String {
        return if (status != null) {
            "SELECT COUNT(*) FROM tasks WHERE status = :status"
        } else {
            "SELECT COUNT(*) FROM tasks"
        }
    }

    private fun buildDataQuery(status: TaskStatus?, size: Int, offset: Int): String {
        val baseQuery = """
            SELECT id, title, description, status, created_at, updated_at
            FROM tasks
        """.trimIndent()

        val whereClause = if (status != null) {
            " WHERE status = :status"
        } else {
            ""
        }

        val orderBy = " ORDER BY created_at DESC"
        val limitOffset = " LIMIT :size OFFSET :offset"

        return baseQuery + whereClause + orderBy + limitOffset
    }
}