package com.gallerymvp.android.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.sin

/**
 * Fun loading animation for toddlers
 */
@Composable
fun LoadingAnimation(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "loading")
    
    val animatedProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "progress"
    )
    
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(100.dp)) {
            val colors = listOf(
                Color(0xFF6366F1), // Indigo
                Color(0xFFA855F7), // Purple
                Color(0xFFEC4899), // Pink
                Color(0xFFF59E0B)  // Amber
            )
            
            colors.forEachIndexed { index, color ->
                val angle = (animatedProgress * 360f + index * 90f) % 360f
                val radius = 30.dp.toPx()
                val centerX = size.width / 2
                val centerY = size.height / 2
                
                val x = centerX + radius * kotlin.math.cos(Math.toRadians(angle.toDouble())).toFloat()
                val y = centerY + radius * kotlin.math.sin(Math.toRadians(angle.toDouble())).toFloat()
                
                val scale = 0.5f + 0.5f * sin((animatedProgress * 2 * Math.PI + index * Math.PI / 2).toFloat())
                
                drawCircle(
                    color = color,
                    radius = 8.dp.toPx() * scale,
                    center = androidx.compose.ui.geometry.Offset(x, y)
                )
            }
        }
    }
}
