package com.gallerymvp.utils

import com.gallerymvp.domain.models.MathQuestion
import kotlin.random.Random

/**
 * Generates simple math questions for parental lock
 * Questions are addition or subtraction with numbers 1-10
 */
object MathQuestionGenerator {
    
    fun generate(): MathQuestion {
        val useAddition = Random.nextBoolean()
        
        return if (useAddition) {
            generateAddition()
        } else {
            generateSubtraction()
        }
    }
    
    private fun generateAddition(): MathQuestion {
        val num1 = Random.nextInt(1, 20)
        val num2 = Random.nextInt(1, 20)
        val correctAnswer = num1 + num2
        
        val question = "$num1 + $num2 = ?"
        val options = generateOptions(correctAnswer)
        
        return MathQuestion(question, correctAnswer, options)
    }
    
    private fun generateSubtraction(): MathQuestion {
        val num1 = Random.nextInt(3, 20) // Ensure positive result
        val num2 = Random.nextInt(1, num1)
        val correctAnswer = num1 - num2
        
        val question = "$num1 - $num2 = ?"
        val options = generateOptions(correctAnswer)
        
        return MathQuestion(question, correctAnswer, options)
    }
    
    private fun generateOptions(correctAnswer: Int): List<Int> {
        val options = mutableSetOf(correctAnswer)
        
        // Generate 2 wrong answers
        while (options.size < 3) {
            val offset = Random.nextInt(-10, 14)
            if (offset != 0) {
                val wrongAnswer = correctAnswer + offset
                if (wrongAnswer > 0) {
                    options.add(wrongAnswer)
                }
            }
        }
        
        return options.shuffled()
    }
}
