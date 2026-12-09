package com.navidownloader.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.navidownloader.data.model.DownloadStatus
import com.navidownloader.ui.theme.*

@Composable
fun AnimatedStatusIndicator(
    status: DownloadStatus,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        when (status) {
            DownloadStatus.PENDING -> {
                StatusDot(color = TextMuted, animated = false)
                Text("대기", color = TextMuted, fontSize = 12.sp)
            }
            DownloadStatus.DOWNLOADING -> {
                PulsingDots(color = AccentBlue)
                Text("다운로드 중", color = AccentBlue, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            DownloadStatus.EXTRACTING -> {
                PulsingDots(color = AccentPurple)
                Text("설치 중", color = AccentPurple, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            DownloadStatus.COMPLETED -> {
                Icon(Icons.Default.Check, null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                Text("완료", color = SuccessGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            DownloadStatus.FAILED -> {
                Icon(Icons.Default.Close, null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                Text("실패", color = ErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            DownloadStatus.STOPPED -> {
                Icon(Icons.Default.Pause, null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                Text("중지됨", color = WarningAmber, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun PulsingDots(
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "dots")
    val dot1 by transition.animateFloat(
        initialValue = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "d1"
    )
    val dot2 by transition.animateFloat(
        initialValue = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600, delayMillis = 150), RepeatMode.Reverse),
        label = "d2"
    )
    val dot3 by transition.animateFloat(
        initialValue = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600, delayMillis = 300), RepeatMode.Reverse),
        label = "d3"
    )

    Canvas(modifier = modifier.size(24.dp, 12.dp)) {
        val r = 3.dp.toPx()
        val y = size.height / 2
        drawCircle(color.copy(alpha = dot1), r, Offset(r + 1, y))
        drawCircle(color.copy(alpha = dot2), r, Offset(size.width / 2, y))
        drawCircle(color.copy(alpha = dot3), r, Offset(size.width - r - 1, y))
    }
}

@Composable
fun StatusDot(
    color: Color,
    animated: Boolean = false,
    modifier: Modifier = Modifier
) {
    val alpha = if (animated) {
        val anim = rememberInfiniteTransition(label = "statusDot")
        val a by anim.animateFloat(
            0.4f, 1f,
            infiniteRepeatable(tween(800), RepeatMode.Reverse),
            label = "dotAlpha"
        )
        a
    } else 1f

    Canvas(modifier = modifier.size(8.dp)) {
        drawCircle(color.copy(alpha = alpha))
    }
}
