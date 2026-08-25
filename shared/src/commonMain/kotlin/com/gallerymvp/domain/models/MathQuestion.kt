package com.gallerymvp.domain.models

/**
 * Represents a simple math question for parental lock
 */
data class MathQuestion(
    val question: String,
    val correctAnswer: Int,
    val options: List<Int> // 3 options including the correct answer
)
