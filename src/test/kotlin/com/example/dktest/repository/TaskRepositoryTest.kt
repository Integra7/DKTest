package com.example.dktest.repository

import com.example.dktest.DkTestApplication
import com.example.dktest.model.Task
import com.example.dktest.model.TaskStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.simple.JdbcClient
import reactor.test.StepVerifier
import java.time.LocalDateTime

@SpringBootTest(
	classes = [DkTestApplication::class],
	webEnvironment = SpringBootTest.WebEnvironment.NONE,
)
class TaskRepositoryTest {

	@Autowired
	private lateinit var taskRepository: TaskRepository

	@Autowired
	private lateinit var jdbcClient: JdbcClient

	@BeforeEach
	fun clean() {
		jdbcClient.sql("DELETE FROM tasks").update()
	}

	@Test
	fun saveFindUpdateDeleteAndPage() {
		val createdAt = LocalDateTime.parse("2026-03-26T12:00:00")
		val task = Task(0L, "Rpt one", "Desc", TaskStatus.NEW, createdAt, createdAt)

		var savedId = 0L
		StepVerifier.create(taskRepository.save(task))
			.assertNext { saved ->
				assertThat(saved.id).isPositive()
				assertThat(saved.title).isEqualTo("Rpt one")
				assertThat(saved.status).isEqualTo(TaskStatus.NEW)
				savedId = saved.id
			}
			.verifyComplete()

		StepVerifier.create(taskRepository.findById(savedId))
			.assertNext { found ->
				assertThat(found.title).isEqualTo("Rpt one")
				assertThat(found.status).isEqualTo(TaskStatus.NEW)
			}
			.verifyComplete()

		val updatedAt = LocalDateTime.parse("2026-03-27T09:00:00")
		StepVerifier.create(taskRepository.updateStatus(savedId, TaskStatus.IN_PROGRESS, updatedAt))
			.assertNext { updated ->
				assertThat(updated.status).isEqualTo(TaskStatus.IN_PROGRESS)
				assertThat(updated.updatedAt).isEqualTo(updatedAt)
			}
			.verifyComplete()

		var otherId = 0L
		val other = Task(0L, "Second title here", null, TaskStatus.DONE, createdAt, createdAt)
		StepVerifier.create(taskRepository.save(other))
			.assertNext { saved ->
				otherId = saved.id
			}
			.verifyComplete()

		StepVerifier.create(taskRepository.findPage(0, 10, TaskStatus.IN_PROGRESS))
			.assertNext { page ->
				assertThat(page.totalElements).isEqualTo(1L)
				assertThat(page.content.single().id).isEqualTo(savedId)
			}
			.verifyComplete()

		StepVerifier.create(taskRepository.deleteById(savedId).thenMany(taskRepository.findById(savedId)))
			.verifyComplete()

		assertThat(otherId).isNotEqualTo(savedId)
	}
}
