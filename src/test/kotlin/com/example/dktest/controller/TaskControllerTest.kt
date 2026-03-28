package com.example.dktest.controller

import com.example.dktest.dto.CreateTaskRequest
import com.example.dktest.dto.PageResponse
import com.example.dktest.dto.TaskResponse
import com.example.dktest.dto.UpdateStatusRequest
import com.example.dktest.exception.GlobalExceptionHandler
import com.example.dktest.exception.TaskNotFoundException
import com.example.dktest.model.TaskStatus
import com.example.dktest.service.TaskService
import com.ninjasquad.springmockk.MockkBean
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient
import reactor.core.publisher.Mono
import java.time.LocalDateTime

@WebFluxTest(controllers = [TaskController::class])
@Import(GlobalExceptionHandler::class)
class TaskControllerTest {

	@Autowired
	private lateinit var webClient: WebTestClient

	@MockkBean
	private lateinit var taskService: TaskService

	private val sampleId = 1L
	private val sampleResponse = TaskResponse(
		id = sampleId,
		title = "Prepare report",
		description = "Monthly financial report",
		status = TaskStatus.NEW,
		createdAt = LocalDateTime.parse("2026-03-26T12:00:00"),
		updatedAt = LocalDateTime.parse("2026-03-26T12:00:00"),
	)

	@BeforeEach
	fun reset() {
		clearMocks(taskService)
	}

	@Test
	fun postCreatesTaskWith201() {
		every { taskService.createTask(any()) } returns Mono.just(sampleResponse)

		webClient.post().uri("/api/tasks")
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue(CreateTaskRequest(title = "Prepare report", description = "Monthly financial report"))
			.exchange()
			.expectStatus().isCreated
			.expectBody()
			.jsonPath("$.id").isEqualTo(1)
			.jsonPath("$.status").isEqualTo("NEW")

		verify {
			taskService.createTask(withArg { assertThat(it.title).isEqualTo("Prepare report") })
		}
	}

	@Test
	fun postRejectsShortTitle() {
		webClient.post().uri("/api/tasks")
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue(CreateTaskRequest(title = "ab", description = null))
			.exchange()
			.expectStatus().isBadRequest

		verify(exactly = 0) { taskService.createTask(any()) }
	}

	@Test
	fun postRejectsEmptyTitle() {
		webClient.post().uri("/api/tasks")
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue(CreateTaskRequest(title = "", description = null))
			.exchange()
			.expectStatus().isBadRequest

		verify(exactly = 0) { taskService.createTask(any()) }
	}

	@Test
	fun postRejectsBlankTitle() {
		webClient.post().uri("/api/tasks")
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue(CreateTaskRequest(title = "   ", description = null))
			.exchange()
			.expectStatus().isBadRequest

		verify(exactly = 0) { taskService.createTask(any()) }
	}

	@Test
	fun postRejectsTitleOverMaxLength() {
		val tooLong = "a".repeat(101)
		webClient.post().uri("/api/tasks")
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue(CreateTaskRequest(title = tooLong, description = null))
			.exchange()
			.expectStatus().isBadRequest

		verify(exactly = 0) { taskService.createTask(any()) }
	}

	@Test
	fun getListRequiresPaginationParams() {
		webClient.get().uri("/api/tasks?size=10")
			.exchange()
			.expectStatus().isBadRequest

		verify(exactly = 0) { taskService.getTasks(any(), any(), any()) }
	}

	@Test
	fun getListRejectsNegativePage() {
		webClient.get().uri("/api/tasks?page=-1&size=10")
			.exchange()
			.expectStatus().isBadRequest

		verify(exactly = 0) { taskService.getTasks(any(), any(), any()) }
	}

	@Test
	fun getListRejectsZeroSize() {
		webClient.get().uri("/api/tasks?page=0&size=0")
			.exchange()
			.expectStatus().isBadRequest

		verify(exactly = 0) { taskService.getTasks(any(), any(), any()) }
	}

	@Test
	fun getListRejectsSizeAboveCap() {
		webClient.get().uri("/api/tasks?page=0&size=501")
			.exchange()
			.expectStatus().isBadRequest

		verify(exactly = 0) { taskService.getTasks(any(), any(), any()) }
	}

	@Test
	fun getListReturnsPage() {
		val page = PageResponse.of(listOf(sampleResponse), 0, 10, 1L)
		every { taskService.getTasks(0, 10, TaskStatus.NEW) } returns Mono.just(page)

		webClient.get().uri("/api/tasks?page=0&size=10&status=NEW")
			.exchange()
			.expectStatus().isOk
			.expectBody()
			.jsonPath("$.content[0].id").isEqualTo(1)
			.jsonPath("$.totalElements").isEqualTo(1)
	}

	@Test
	fun getByIdReturns404WhenMissing() {
		every { taskService.getTaskById(sampleId) } returns Mono.error(TaskNotFoundException(sampleId))

		webClient.get().uri("/api/tasks/{id}", sampleId)
			.exchange()
			.expectStatus().isNotFound
	}

	@Test
	fun getByIdReturns200WhenFound() {
		every { taskService.getTaskById(sampleId) } returns Mono.just(sampleResponse)

		webClient.get().uri("/api/tasks/{id}", sampleId)
			.exchange()
			.expectStatus().isOk
	}

	@Test
	fun getByIdRejectsMalformedNumericId() {
		webClient.get().uri("/api/tasks/not-a-number")
			.exchange()
			.expectStatus().isBadRequest

		verify(exactly = 0) { taskService.getTaskById(any()) }
	}

	@Test
	fun patchStatusUpdates() {
		val done = sampleResponse.copy(status = TaskStatus.DONE, updatedAt = LocalDateTime.parse("2026-03-27T15:00:00"))
		val req = UpdateStatusRequest(status = TaskStatus.DONE)
		every { taskService.updateTaskStatus(sampleId, req) } returns Mono.just(done)

		webClient.patch().uri("/api/tasks/{id}/status", sampleId)
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue(req)
			.exchange()
			.expectStatus().isOk
			.expectBody(TaskResponse::class.java)
			.consumeWith { r -> assertThat(r.responseBody!!.status).isEqualTo(TaskStatus.DONE) }
	}

	@Test
	fun patchStatusRejectsMissingStatusField() {
		webClient.patch().uri("/api/tasks/{id}/status", sampleId)
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue("{}")
			.exchange()
			.expectStatus().isBadRequest

		verify(exactly = 0) { taskService.updateTaskStatus(any(), any()) }
	}

	@Test
	fun patchStatusRejectsInvalidStatusValue() {
		webClient.patch().uri("/api/tasks/{id}/status", sampleId)
			.contentType(MediaType.APPLICATION_JSON)
			.bodyValue("""{"status":"NOT_A_STATUS"}""")
			.exchange()
			.expectStatus().isBadRequest

		verify(exactly = 0) { taskService.updateTaskStatus(any(), any()) }
	}

	@Test
	fun deleteReturns204() {
		every { taskService.deleteTask(sampleId) } returns Mono.empty()

		webClient.delete().uri("/api/tasks/{id}", sampleId)
			.exchange()
			.expectStatus().isNoContent
	}
}
