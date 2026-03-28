package com.example.dktest.exception

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.bind.support.WebExchangeBindException
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.server.ServerWebInputException
import reactor.core.publisher.Mono
import jakarta.validation.ConstraintViolationException

@RestControllerAdvice
class GlobalExceptionHandler {

	@ExceptionHandler(TaskNotFoundException::class)
	fun handleNotFound(ex: TaskNotFoundException): Mono<ResponseEntity<ErrorResponse>> =
		Mono.just(
			ResponseEntity
				.status(HttpStatus.NOT_FOUND)
				.body(ErrorResponse(ex.message ?: "Not found")),
		)

	@ExceptionHandler(WebExchangeBindException::class)
	fun handleBinding(ex: WebExchangeBindException): Mono<ResponseEntity<ErrorResponse>> {
		val details = ex.bindingResult.fieldErrors.associate { fe ->
			fe.field to (fe.defaultMessage ?: "invalid")
		}
		return Mono.just(
			ResponseEntity
				.status(HttpStatus.BAD_REQUEST)
				.body(ErrorResponse("Validation failed", details)),
		)
	}

	@ExceptionHandler(ServerWebInputException::class)
	fun handleBadInput(ex: ServerWebInputException): Mono<ResponseEntity<ErrorResponse>> =
		Mono.just(
			ResponseEntity
				.status(HttpStatus.BAD_REQUEST)
				.body(ErrorResponse(ex.reason ?: "Bad request")),
		)

	@ExceptionHandler(ResponseStatusException::class)
	fun handleResponseStatus(ex: ResponseStatusException): Mono<ResponseEntity<ErrorResponse>> =
		Mono.just(
			ResponseEntity
				.status(ex.statusCode)
				.body(ErrorResponse(ex.reason ?: "Error")),
		)

	@ExceptionHandler(ConstraintViolationException::class)
	fun handleConstraintViolation(ex: ConstraintViolationException): Mono<ResponseEntity<ErrorResponse>> {
		val details = ex.constraintViolations.associate { v ->
			v.propertyPath.toString() to (v.message ?: v.propertyPath.toString())
		}
		return Mono.just(
			ResponseEntity
				.status(HttpStatus.BAD_REQUEST)
				.body(ErrorResponse("Validation failed", details)),
		)
	}
}
