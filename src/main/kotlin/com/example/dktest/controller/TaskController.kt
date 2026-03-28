package com.example.dktest.controller

import com.example.dktest.dto.CreateTaskRequest
import com.example.dktest.dto.PageResponse
import com.example.dktest.dto.TaskResponse
import com.example.dktest.dto.UpdateStatusRequest
import com.example.dktest.model.TaskStatus
import com.example.dktest.service.TaskService
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Mono

@RestController
@RequestMapping("/api/tasks")
@Validated
class TaskController(
	private val taskService: TaskService,
) {

	@PostMapping
	fun createTask(@Valid @RequestBody body: Mono<CreateTaskRequest>): Mono<ResponseEntity<TaskResponse>> =
		body.flatMap(taskService::createTask)
			.map { ResponseEntity.status(HttpStatus.CREATED).body(it) }

	@GetMapping
	fun listTasks(
		@RequestParam @Min(0) page: Int,
		@RequestParam @Min(1) @Max(500) size: Int,
		@RequestParam(required = false) status: TaskStatus?,
	): Mono<PageResponse<TaskResponse>> =
		taskService.getTasks(page, size, status)

	@GetMapping("/{id}")
	fun getTask(@PathVariable id: Long): Mono<TaskResponse> =
		taskService.getTaskById(id)

	@PatchMapping("/{id}/status")
	fun patchStatus(
		@PathVariable id: Long,
		@Valid @RequestBody body: Mono<UpdateStatusRequest>,
	): Mono<TaskResponse> =
		body.flatMap { taskService.updateTaskStatus(id, it) }

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun deleteTask(@PathVariable id: Long): Mono<Void> =
		taskService.deleteTask(id)
}
