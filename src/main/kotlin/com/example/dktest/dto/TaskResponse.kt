package com.example.dktest.dto

import com.example.dktest.model.Task
import com.example.dktest.model.TaskStatus
import java.time.LocalDateTime

data class TaskResponse(
	val id: Long,
	val title: String,
	val description: String?,
	val status: TaskStatus,
	val createdAt: LocalDateTime,
	val updatedAt: LocalDateTime,
) {
	companion object {
		fun from(task: Task) = TaskResponse(
			id = task.id,
			title = task.title,
			description = task.description,
			status = task.status,
			createdAt = task.createdAt,
			updatedAt = task.updatedAt,
		)
	}
}
