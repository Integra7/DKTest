package com.example.dktest.exception

data class ErrorResponse(
	val message: String,
	val details: Map<String, String> = emptyMap(),
)
