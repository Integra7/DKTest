package com.example.dktest.repository

import com.example.dktest.model.Task
import com.example.dktest.model.TaskStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.jdbc.support.GeneratedKeyHolder
import org.springframework.stereotype.Repository
import reactor.core.publisher.Mono
import reactor.core.scheduler.Schedulers
import java.sql.ResultSet
import java.sql.Statement
import java.sql.Timestamp
import java.sql.Types
import java.time.LocalDateTime
import java.util.Optional

@Repository
class TaskRepository(
	private val jdbcClient: JdbcClient,
	private val jdbcTemplate: JdbcTemplate,
) {

	private fun <T> schedule(load: () -> T): Mono<T> =
		Mono.fromCallable(load).subscribeOn(Schedulers.boundedElastic())

	fun save(task: Task): Mono<Task> = schedule {
		val keyHolder = GeneratedKeyHolder()
		jdbcTemplate.update({ connection ->
			val ps = connection.prepareStatement(
				"""
				INSERT INTO tasks (title, description, status, created_at, updated_at)
				VALUES (?, ?, ?, ?, ?)
				""".trimIndent(),
				Statement.RETURN_GENERATED_KEYS,
			)
			ps.setString(1, task.title)
			if (task.description != null) {
				ps.setString(2, task.description)
			} else {
				ps.setNull(2, Types.VARCHAR)
			}
			ps.setString(3, task.status.name)
			ps.setTimestamp(4, Timestamp.valueOf(task.createdAt))
			ps.setTimestamp(5, Timestamp.valueOf(task.updatedAt))
			ps
		}, keyHolder)
		val id = keyHolder.key?.toLong() ?: error("no generated id")
		task.copy(id = id)
	}

	fun findById(id: Long): Mono<Task> = schedule {
		jdbcClient.sql(
			"""
			SELECT id, title, description, status, created_at, updated_at
			FROM tasks WHERE id = ?
			""".trimIndent(),
		)
			.param(id)
			.query { rs, rn -> mapRow(rs, rn) }
			.optional()
	}.flatMap { optional ->
		if (optional.isPresent) Mono.just(optional.get()) else Mono.empty()
	}

	fun findPage(page: Int, size: Int, status: TaskStatus?): Mono<TaskPage> = schedule {
		val offset = page.toLong() * size
		val total = totalCount(status)
		val rows = if (status == null) {
			jdbcClient.sql(
				"""
				SELECT id, title, description, status, created_at, updated_at
				FROM tasks
				ORDER BY created_at DESC
				LIMIT ? OFFSET ?
				""".trimIndent(),
			)
				.param(size)
				.param(offset)
				.query { rs, rn -> mapRow(rs, rn) }
				.list()
		} else {
			jdbcClient.sql(
				"""
				SELECT id, title, description, status, created_at, updated_at
				FROM tasks
				WHERE status = ?
				ORDER BY created_at DESC
				LIMIT ? OFFSET ?
				""".trimIndent(),
			)
				.param(status.name)
				.param(size)
				.param(offset)
				.query { rs, rn -> mapRow(rs, rn) }
				.list()
		}
		TaskPage(rows, total)
	}

	fun updateStatus(id: Long, status: TaskStatus, updatedAt: LocalDateTime): Mono<Task> = schedule {
		val touched = jdbcClient.sql(
			"""
			UPDATE tasks SET status = ?, updated_at = ? WHERE id = ?
			""".trimIndent(),
		)
			.param(status.name)
			.param(updatedAt)
			.param(id)
			.update()
		if (touched == 0) {
			Optional.empty()
		} else {
			Optional.of(
				jdbcClient.sql(
					"""
					SELECT id, title, description, status, created_at, updated_at
					FROM tasks WHERE id = ?
					""".trimIndent(),
				)
					.param(id)
					.query { rs, rn -> mapRow(rs, rn) }
					.single(),
			)
		}
	}.flatMap { optional ->
		if (optional.isPresent) Mono.just(optional.get()) else Mono.empty()
	}

	fun deleteById(id: Long): Mono<Void> = schedule {
		jdbcClient.sql("DELETE FROM tasks WHERE id = ?").param(id).update()
		Unit
	}.then()

	private fun totalCount(status: TaskStatus?): Long =
		if (status == null) {
			jdbcClient.sql("SELECT COUNT(*) FROM tasks")
				.query { rs, _ -> rs.getLong(1) }
				.single()
		} else {
			jdbcClient.sql("SELECT COUNT(*) FROM tasks WHERE status = ?")
				.param(status.name)
				.query { rs, _ -> rs.getLong(1) }
				.single()
		}

	private fun mapRow(rs: ResultSet, @Suppress("UNUSED_PARAMETER") rowNum: Int): Task =
		Task(
			id = rs.getLong("id"),
			title = rs.getString("title"),
			description = rs.getString("description"),
			status = TaskStatus.valueOf(rs.getString("status")),
			createdAt = rs.getTimestamp("created_at").toLocalDateTime(),
			updatedAt = rs.getTimestamp("updated_at").toLocalDateTime(),
		)
}
