package com.example.dktest.dto

import com.example.dktest.model.TaskStatus
import jakarta.validation.constraints.NotNull

data class UpdateStatusRequest(
	@field:NotNull
	val status: TaskStatus,
)
