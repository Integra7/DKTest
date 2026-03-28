package com.example.dktest.exception

class TaskNotFoundException(id: Long) : RuntimeException("Task not found: $id")
