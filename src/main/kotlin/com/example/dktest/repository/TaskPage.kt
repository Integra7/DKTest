package com.example.dktest.repository

import com.example.dktest.model.Task

data class TaskPage(
	val content: List<Task>,
	val totalElements: Long,
)
