package com.example.dktest.service

import com.example.dktest.dto.CreateTaskRequest
import com.example.dktest.dto.TaskResponse
import com.example.dktest.dto.UpdateStatusRequest
import com.example.dktest.exception.TaskNotFoundException
import com.example.dktest.model.Task
import com.example.dktest.model.TaskStatus
import com.example.dktest.repository.TaskPage
import com.example.dktest.repository.TaskRepository
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import reactor.core.publisher.Mono
import reactor.test.StepVerifier
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

class TaskServiceTest {

	private val taskRepository: TaskRepository = mockk()
	private val clock: Clock = Clock.fixed(Instant.parse("2026-03-26T12:00:00Z"), ZoneOffset.UTC)
	private val fixedNow: LocalDateTime = LocalDateTime.now(clock)
	private val service = TaskService(taskRepository, clock)

	@BeforeEach
	fun resetMocks() {
		clearMocks(taskRepository)
	}

	@Test
	fun createTaskPersistsNewTask() {
		every { taskRepository.save(any()) } answers {
			Mono.just(firstArg<Task>().copy(id = 1L))
		}

		val request = CreateTaskRequest(title = "Prepare report", description = "Monthly financial report")

		StepVerifier.create(service.createTask(request))
			.assertNext { response ->
				assertThat(response.id).isEqualTo(1L)
				assertThat(response.title).isEqualTo("Prepare report")
				assertThat(response.description).isEqualTo("Monthly financial report")
				assertThat(response.status).isEqualTo(TaskStatus.NEW)
				assertThat(response.createdAt).isEqualTo(fixedNow)
				assertThat(response.updatedAt).isEqualTo(fixedNow)
			}
			.verifyComplete()

		verify(exactly = 1) {
			taskRepository.save(
				withArg {
					assertThat(it.id).isEqualTo(0L)
					assertThat(it.title).isEqualTo("Prepare report")
					assertThat(it.description).isEqualTo("Monthly financial report")
					assertThat(it.status).isEqualTo(TaskStatus.NEW)
					assertThat(it.createdAt).isEqualTo(fixedNow)
					assertThat(it.updatedAt).isEqualTo(fixedNow)
				},
			)
		}
	}

	@Test
	fun getTaskByIdReturnsResponseWhenPresent() {
		val id = 42L
		val task = task(id, TaskStatus.NEW)
		every { taskRepository.findById(id) } returns Mono.just(task)

		StepVerifier.create(service.getTaskById(id))
			.expectNext(TaskResponse.from(task))
			.verifyComplete()
	}

	@Test
	fun getTaskByIdFailsWhenMissing() {
		val id = 99L
		every { taskRepository.findById(id) } returns Mono.empty()

		StepVerifier.create(service.getTaskById(id))
			.expectError(TaskNotFoundException::class.java)
			.verify()
	}

	@Test
	fun updateTaskStatusChangesStatus() {
		val id = 7L
		val updated = task(id, TaskStatus.DONE)
		every { taskRepository.updateStatus(id, TaskStatus.DONE, fixedNow) } returns Mono.just(updated)

		StepVerifier.create(service.updateTaskStatus(id, UpdateStatusRequest(TaskStatus.DONE)))
			.expectNext(TaskResponse.from(updated))
			.verifyComplete()
	}

	@Test
	fun updateTaskStatusFailsWhenRowMissing() {
		val id = 8L
		every { taskRepository.updateStatus(id, any(), any()) } returns Mono.empty()

		StepVerifier.create(service.updateTaskStatus(id, UpdateStatusRequest(TaskStatus.DONE)))
			.expectError(TaskNotFoundException::class.java)
			.verify()
	}

	@Test
	fun deleteTaskCompletes() {
		val id = 3L
		every { taskRepository.deleteById(id) } returns Mono.empty()

		StepVerifier.create(service.deleteTask(id)).verifyComplete()
		verify { taskRepository.deleteById(id) }
	}

	@Test
	fun getTasksAppliesFilterAndPagination() {
		val t1 = task(11L, TaskStatus.NEW)
		every { taskRepository.findPage(0, 10, TaskStatus.NEW) } returns Mono.just(
			TaskPage(listOf(t1), 1L),
		)

		StepVerifier.create(service.getTasks(0, 10, TaskStatus.NEW))
			.assertNext { page ->
				assertThat(page.page).isEqualTo(0)
				assertThat(page.size).isEqualTo(10)
				assertThat(page.totalElements).isEqualTo(1)
				assertThat(page.totalPages).isEqualTo(1)
				assertThat(page.content.single().id).isEqualTo(t1.id)
			}
			.verifyComplete()
	}

	private fun task(id: Long, status: TaskStatus) = Task(
		id = id,
		title = "Prepare report",
		description = "Monthly financial report",
		status = status,
		createdAt = fixedNow,
		updatedAt = fixedNow,
	)
}
