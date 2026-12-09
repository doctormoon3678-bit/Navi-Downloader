package com.navidownloader.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.navidownloader.ui.theme.*

@Composable
fun AnimatedProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp,
    trackColor: Color = Color(0x1AFFFFFF),
    gradientColors: List<Color> = listOf(AccentBlue, AccentCyan, AccentPurple),
    glowColor: Color = NeonGlow,
    showPercentage: Boolean = true,
    label: String? = null
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "progress"
    )

    val pulseAnim = rememberInfiniteTransition(label = "pulse")
    val glowAlpha by pulseAnim.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    val shimmerOffset by pulseAnim.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer"
    )

    Column(modifier = modifier) {
        if (label != null || showPercentage) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (label != null) {
                    Text(
                        text = label,
                        fontSize = 13.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (showPercentage) {
                    Text(
                        text = "${(animatedProgress * 100).toInt()}%",
                        fontSize = 13.sp,
                        color = if (animatedProgress >= 1f) SuccessGreen else AccentCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(height / 2))
        ) {
            val cornerRad = CornerRadius(size.height / 2)

            drawRoundRect(
                color = trackColor,
                cornerRadius = cornerRad
            )

            val progressWidth = size.width * animatedProgress
            if (progressWidth > 0f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(gradientColors),
                    size = Size(progressWidth, size.height),
                    cornerRadius = cornerRad
                )

                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.3f), Color.Transparent),
                        startX = progressWidth * shimmerOffset - progressWidth * 0.2f,
                        endX = progressWidth * shimmerOffset + progressWidth * 0.2f
                    ),
                    size = Size(progressWidth, size.height),
                    cornerRadius = cornerRad
                )

                if (animatedProgress < 1f) {
                    drawCircle(
                        color = glowColor.copy(alpha = glowAlpha * 0.5f),
                        radius = size.height * 1.5f,
                        center = Offset(progressWidth, size.height / 2)
                    )
                }
            }
        }
    }
}

@Composable
fun MiniProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = AccentBlue
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(400),
        label = "miniProgress"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
    ) {
        drawRoundRect(color = Color(0x1AFFFFFF), cornerRadius = CornerRadius(4f))
        if (animatedProgress > 0f) {
            drawRoundRect(
                color = color,
                size = Size(size.width * animatedProgress, size.height),
                cornerRadius = CornerRadius(4f)
            )
        }
    }
}
