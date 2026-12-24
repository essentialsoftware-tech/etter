package tech.essentialsoftware.etter.avatar

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class AvatarState {
    Idle,
    Listening,
    Thinking,
    Working,
    Success,
    Error,
    Sleeping,
    Waking,
    Celebrating,
    Confused,
}

@Composable
fun AnimatedAvatar(
    state: AvatarState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val reducedMotion = remember {
        Settings.Global.getInt(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1,
        ) == 0
    }
    var frameNanos by remember { mutableLongStateOf(0L) }
    var lastFrame by remember { mutableLongStateOf(0L) }
    LaunchedEffect(state, reducedMotion) {
        if (reducedMotion) {
            frameNanos = 0L
            return@LaunchedEffect
        }
        while (true) {
            withFrameNanos { now ->
                if (now - lastFrame >= 33_000_000L) {
                    frameNanos = now
                    lastFrame = now
                }
            }
        }
    }
    Canvas(
        modifier.semantics {
            contentDescription = "Avatar de Etter, estado ${state.name}"
        },
    ) {
        val seconds = if (reducedMotion) 0f else frameNanos / 1_000_000_000f
        drawAvatar(state, seconds)
    }
}

private fun DrawScope.drawAvatar(state: AvatarState, t: Float) {
    val radius = minOf(size.width, size.height) / 2f
    val center = Offset(size.width / 2f, size.height / 2f)
    val body = Color(0xFF400080)
    val eye = Color(0xFF9FF3D6)
    var rotation = 0f
    var offsetX = 0f
    var offsetY = 0f
    var scaleX = 1f
    var scaleY = 1f
    var eyeLength = radius * 0.30f
    var eyeWidth = radius * 0.14f
    var leftAngle = 90f
    var rightAngle = 90f
    var leftLength = eyeLength
    var rightLength = eyeLength
    var open = 1f
    var happy = false
    var horizontal = false

    when (state) {
        AvatarState.Idle -> {
            offsetY = sin(t * 1.7f) * radius * 0.008f
            scaleY = 1f + sin(t * 1.7f) * 0.012f
            open = blinkOpen(t)
        }
        AvatarState.Listening -> {
            rotation = 3f + sin(t * 1.3f)
            offsetX = radius * 0.02f
            eyeLength = radius * 0.34f
            leftLength = eyeLength
            rightLength = eyeLength
        }
        AvatarState.Thinking -> {
            rotation = 3f * sin(t * 0.9f)
            leftAngle = 80f
            rightAngle = 105f
            rightLength = radius * 0.20f
        }
        AvatarState.Working -> {
            offsetY = sin(t * 4.2f) * radius * 0.016f
            eyeLength = radius * 0.20f
            leftLength = eyeLength
            rightLength = eyeLength
        }
        AvatarState.Success -> {
            offsetY = -abs(sin(t * 2.6f)) * radius * 0.10f
            happy = true
        }
        AvatarState.Error -> {
            val shake = maxOf(0f, (sin(t * 2.4f) - 0.55f) / 0.45f)
            offsetX = sin(t * 34f) * radius * 0.032f * shake
            rotation = -1.5f * shake
            leftAngle = 74f
            rightAngle = 106f
        }
        AvatarState.Sleeping -> {
            horizontal = true
            open = 0f
            eyeWidth = radius * 0.08f
        }
        AvatarState.Waking -> {
            val phase = (t % 5f) / 5f
            open = smoothStep(0.08f, 0.38f, phase) *
                (1f - smoothStep(0.72f, 0.95f, phase))
            scaleY = 1f + sin(PI.toFloat() * phase) * 0.04f
        }
        AvatarState.Celebrating -> {
            offsetY = -abs(sin(t * 3.4f)) * radius * 0.16f
            rotation = 6f * sin(t * 1.7f)
            happy = true
        }
        AvatarState.Confused -> {
            rotation = 5f * sin(t * 1.6f)
            leftAngle = 84f
            rightAngle = 112f
            rightLength = radius * 0.18f
        }
    }

    val faceCenter = center + Offset(offsetX, offsetY)
    val path = avatarPath(faceCenter, radius)
    val brush = Brush.radialGradient(
        colors = listOf(lerp(body, Color.White, 0.38f), body, lerp(body, Color.Black, 0.32f)),
        center = faceCenter + Offset(-radius * 0.30f, -radius * 0.35f),
        radius = radius * 1.1f,
    )
    withTransform({
        rotate(rotation, pivot = faceCenter)
        scale(scaleX, scaleY, pivot = faceCenter)
    }) {
        drawPath(path, brush = brush)
        val left = faceCenter + Offset(-radius * 0.22f, 0f)
        val right = faceCenter + Offset(radius * 0.22f, 0f)
        if (happy) {
            drawHappyEye(left, radius, eye)
            drawHappyEye(right, radius, eye)
        } else if (horizontal || open < 0.15f) {
            drawEye(left, radius * 0.24f, eyeWidth, 0f, eye, open = 0f)
            drawEye(right, radius * 0.24f, eyeWidth, 0f, eye, open = 0f)
        } else {
            drawEye(left, leftLength, eyeWidth, leftAngle, eye, open)
            drawEye(right, rightLength, eyeWidth, rightAngle, eye, open)
        }
    }
}

private fun DrawScope.drawEye(
    center: Offset,
    length: Float,
    width: Float,
    angle: Float,
    color: Color,
    open: Float,
) {
    if (open < 0.15f) {
        drawLine(
            color = color,
            start = center + Offset(-width / 2f, 0f),
            end = center + Offset(width / 2f, 0f),
            strokeWidth = width,
            cap = StrokeCap.Round,
        )
        return
    }
    val radians = angle * PI.toFloat() / 180f
    val dx = cos(radians) * length / 2f
    val dy = sin(radians) * length / 2f
    drawLine(
        color = color,
        start = center + Offset(-dx, -dy),
        end = center + Offset(dx, dy),
        strokeWidth = width * open.coerceIn(0.15f, 1f),
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawHappyEye(center: Offset, radius: Float, color: Color) {
    drawArc(
        color = color,
        startAngle = 180f,
        sweepAngle = 180f,
        topLeft = Offset(center.x - radius * 0.12f, center.y - radius * 0.02f),
        size = Size(radius * 0.24f, radius * 0.16f),
        useCenter = false,
        style = Stroke(width = radius * 0.09f, cap = StrokeCap.Round),
    )
}

private fun avatarPath(center: Offset, radius: Float): Path {
    val path = Path()
    val samples = 96
    val bodyRadius = radius * 0.66f
    repeat(samples) { index ->
        val theta = index / samples.toFloat() * 2f * PI.toFloat()
        val harmonic = 1f +
            0.025f * sin(3f * theta + 0.7f) +
            0.015f * sin(5f * theta + 1.9f)
        val x = center.x + cos(theta) * bodyRadius * harmonic
        val y = center.y + sin(theta) * bodyRadius * harmonic
        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun blinkOpen(t: Float): Float {
    val phase = t % 4.2f
    if (phase >= 0.2f) return 1f
    return 1f - sin(PI.toFloat() * phase / 0.2f)
}

private fun smoothStep(edge0: Float, edge1: Float, value: Float): Float {
    val t = ((value - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
