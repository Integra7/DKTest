package com.example.dktest.service

import com.example.dktest.dto.CreateTaskRequest
import com.example.dktest.dto.PageResponse
import com.example.dktest.dto.TaskResponse
import com.example.dktest.dto.UpdateStatusRequest
import com.example.dktest.exception.TaskNotFoundException
import com.example.dktest.model.Task
import com.example.dktest.model.TaskStatus
import com.example.dktest.repository.TaskRepository
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono
import java.time.Clock
import java.time.LocalDateTime

@Service
class TaskService(
	private val taskRepository: TaskRepository,
	private val clock: Clock,
) {

	fun createTask(request: CreateTaskRequest): Mono<TaskResponse> {
		val now = LocalDateTime.now(clock)
		val task = Task(
			id = 0L,
			title = request.title.trim(),
			description = request.description?.trim()?.takeIf { it.isNotEmpty() },
			status = TaskStatus.NEW,
			createdAt = now,
			updatedAt = now,
		)
		return taskRepository.save(task).map(TaskResponse::from)
	}

	fun getTaskById(id: Long): Mono<TaskResponse> =
		taskRepository.findById(id)
			.map(TaskResponse::from)
			.switchIfEmpty(Mono.error(TaskNotFoundException(id)))

	fun getTasks(page: Int, size: Int, status: TaskStatus?): Mono<PageResponse<TaskResponse>> =
		taskRepository.findPage(page, size, status)
			.map { pageResult ->
				PageResponse.of(
					content = pageResult.content.map(TaskResponse::from),
					page = page,
					size = size,
					totalElements = pageResult.totalElements,
				)
			}

	fun updateTaskStatus(id: Long, request: UpdateStatusRequest): Mono<TaskResponse> {
		val now = LocalDateTime.now(clock)
		return taskRepository.updateStatus(id, request.status, now)
			.map(TaskResponse::from)
			.switchIfEmpty(Mono.error(TaskNotFoundException(id)))
	}

	fun deleteTask(id: Long): Mono<Void> = taskRepository.deleteById(id)
}
