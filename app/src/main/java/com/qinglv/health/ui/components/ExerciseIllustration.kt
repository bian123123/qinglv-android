package com.qinglv.health.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Minimalist single-color vector posture icons for guided exercises.
 * Designed on a normalized 24x24 coordinate grid with rounded stroke caps.
 */
@Composable
fun ExercisePoseBadge(
    exerciseId: String,
    tint: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cornerRadius: Dp = 14.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.62f)) {
            val s = this.size.minDimension / 24f
            val stroke = Stroke(
                width = 1.9f * s,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            when (exerciseId) {
                "g1" -> drawAnkleCircles(s, tint, stroke)
                "g2" -> drawCatCow(s, tint, stroke)
                "g3" -> drawGluteBridge(s, tint, stroke)
                "g4" -> drawPlank(s, tint, stroke)
                "g5" -> drawDeadBug(s, tint, stroke)
                "g6" -> drawChildsPose(s, tint, stroke)
                "g7" -> drawJumpingJack(s, tint, stroke)
                "g8" -> drawSquat(s, tint, stroke)
                "g9" -> drawHighKnees(s, tint, stroke)
                "g10" -> drawShoulderRoll(s, tint, stroke)
                else -> drawGenericMove(s, tint, stroke)
            }
        }
    }
}

private fun DrawScope.p(x: Float, y: Float, s: Float) = Offset(x * s, y * s)

private fun DrawScope.drawAnkleCircles(s: Float, c: Color, stroke: Stroke) {
    // Grounded lower leg + rotating circular arrow around ankle
    drawLine(c, p(5f, 4f, s), p(10f, 13f, s), stroke.width, StrokeCap.Round)
    drawLine(c, p(10f, 13f, s), p(15f, 15.5f, s), stroke.width, StrokeCap.Round)
    drawCircle(c, radius = 2.0f * s, center = p(10f, 13f, s), style = stroke)
    val arc = Path().apply {
        moveTo(14f * s, 9f * s)
        cubicTo(19f * s, 9f * s, 21f * s, 14f * s, 17.5f * s, 18.5f * s)
        cubicTo(14.5f * s, 21f * s, 9.5f * s, 20.5f * s, 8f * s, 17.5f * s)
    }
    drawPath(arc, c, style = stroke)
    // Arrow head
    drawLine(c, p(14f, 9f, s), p(16.2f, 6.8f, s), stroke.width * 0.9f, StrokeCap.Round)
    drawLine(c, p(14f, 9f, s), p(16.4f, 11.2f, s), stroke.width * 0.9f, StrokeCap.Round)
}

private fun DrawScope.drawCatCow(s: Float, c: Color, stroke: Stroke) {
    // Four-point quadruped with arched spine
    drawCircle(c, radius = 2.1f * s, center = p(4.5f, 11.5f, s), style = stroke)
    val spine = Path().apply {
        moveTo(7f * s, 12.2f * s)
        cubicTo(10.5f * s, 6.5f * s, 15.5f * s, 6.5f * s, 18.5f * s, 12.5f * s)
    }
    drawPath(spine, c, style = stroke)
    // Arms & legs
    drawLine(c, p(8.5f, 12f, s), p(7.5f, 19.5f, s), stroke.width, StrokeCap.Round)
    drawLine(c, p(18f, 12.5f, s), p(17f, 19.5f, s), stroke.width, StrokeCap.Round)
    drawLine(c, p(17f, 19.5f, s), p(21f, 19.5f, s), stroke.width, StrokeCap.Round)
    // Subtle mat line
    drawLine(c.copy(alpha = 0.35f), p(3f, 20.5f, s), p(21.5f, 20.5f, s), 1.2f * s, StrokeCap.Round)
}

private fun DrawScope.drawGluteBridge(s: Float, c: Color, stroke: Stroke) {
    // Supine shoulders -> elevated hips -> bent knees -> feet on floor
    drawCircle(c, radius = 2.0f * s, center = p(4f, 16.5f, s), style = stroke)
    val body = Path().apply {
        moveTo(6.2f * s, 18.5f * s)
        lineTo(13.5f * s, 9.5f * s)
        lineTo(18f * s, 13.5f * s)
        lineTo(20f * s, 19.5f * s)
    }
    drawPath(body, c, style = stroke)
    // Supporting arm
    drawLine(c, p(8.5f, 18.5f, s), p(15f, 19.5f, s), stroke.width * 0.85f, StrokeCap.Round)
    drawLine(c.copy(alpha = 0.35f), p(2.5f, 20.5f, s), p(21.5f, 20.5f, s), 1.2f * s, StrokeCap.Round)
}

private fun DrawScope.drawPlank(s: Float, c: Color, stroke: Stroke) {
    // Straight horizontal body resting on forearms and toes
    drawCircle(c, radius = 2.0f * s, center = p(4.5f, 11.2f, s), style = stroke)
    drawLine(c, p(6.5f, 12.2f, s), p(20.5f, 16.2f, s), stroke.width, StrokeCap.Round)
    drawLine(c, p(8.2f, 13f, s), p(8.2f, 18.5f, s), stroke.width, StrokeCap.Round)
    drawLine(c, p(8.2f, 18.5f, s), p(11.5f, 18.5f, s), stroke.width, StrokeCap.Round)
    drawLine(c, p(20.5f, 16.2f, s), p(20.5f, 18.8f, s), stroke.width, StrokeCap.Round)
    drawLine(c.copy(alpha = 0.35f), p(2.5f, 20.2f, s), p(21.5f, 20.2f, s), 1.2f * s, StrokeCap.Round)
}

private fun DrawScope.drawDeadBug(s: Float, c: Color, stroke: Stroke) {
    // Supine torso with opposite arm & leg raised vertically
    drawCircle(c, radius = 2.0f * s, center = p(4.8f, 15.8f, s), style = stroke)
    drawLine(c, p(7f, 17.5f, s), p(15.5f, 17.5f, s), stroke.width, StrokeCap.Round)
    // Raised arm & bent knee
    drawLine(c, p(8.5f, 17.5f, s), p(7f, 8.5f, s), stroke.width, StrokeCap.Round)
    drawLine(c, p(15.5f, 17.5f, s), p(15.5f, 10.5f, s), stroke.width, StrokeCap.Round)
    drawLine(c, p(15.5f, 10.5f, s), p(20.5f, 10.5f, s), stroke.width, StrokeCap.Round)
    // Extended opposite arm
    drawLine(c, p(8.5f, 17.5f, s), p(3.5f, 9.5f, s), stroke.width * 0.78f, StrokeCap.Round)
    drawLine(c.copy(alpha = 0.35f), p(2.5f, 20.2f, s), p(21.5f, 20.2f, s), 1.2f * s, StrokeCap.Round)
}

private fun DrawScope.drawChildsPose(s: Float, c: Color, stroke: Stroke) {
    // Kneeling hips folded back, arms reaching forward on mat
    drawCircle(c, radius = 1.9f * s, center = p(8.8f, 14.5f, s), style = stroke)
    val pose = Path().apply {
        moveTo(19f * s, 19f * s)
        lineTo(13.5f * s, 19f * s)
        cubicTo(15f * s, 14f * s, 12.5f * s, 12f * s, 10.5f * s, 13.5f * s)
    }
    drawPath(pose, c, style = stroke)
    // Forward reaching arms
    drawLine(c, p(10.5f, 15.5f, s), p(3.8f, 18.8f, s), stroke.width, StrokeCap.Round)
    drawLine(c.copy(alpha = 0.35f), p(2.5f, 20.4f, s), p(21.5f, 20.4f, s), 1.2f * s, StrokeCap.Round)
}

private fun DrawScope.drawJumpingJack(s: Float, c: Color, stroke: Stroke) {
    // Star shape with arms raised and legs spread
    drawCircle(c, radius = 2.0f * s, center = p(12f, 4.8f, s), style = stroke)
    drawLine(c, p(12f, 7.2f, s), p(12f, 13.5f, s), stroke.width, StrokeCap.Round)
    // Raised arms
    drawLine(c, p(12f, 9f, s), p(5.5f, 5.2f, s), stroke.width, StrokeCap.Round)
    drawLine(c, p(12f, 9f, s), p(18.5f, 5.2f, s), stroke.width, StrokeCap.Round)
    // Spread legs
    drawLine(c, p(12f, 13.5f, s), p(6.8f, 20.2f, s), stroke.width, StrokeCap.Round)
    drawLine(c, p(12f, 13.5f, s), p(17.2f, 20.2f, s), stroke.width, StrokeCap.Round)
}

private fun DrawScope.drawSquat(s: Float, c: Color, stroke: Stroke) {
    // Side-profile bodyweight squat with arms extended forward
    drawCircle(c, radius = 2.0f * s, center = p(11.5f, 5.2f, s), style = stroke)
    // Torso angled forward
    drawLine(c, p(11.8f, 7.6f, s), p(16.2f, 13.5f, s), stroke.width, StrokeCap.Round)
    // Arms forward for balance
    drawLine(c, p(13.2f, 9.6f, s), p(5.8f, 10.6f, s), stroke.width, StrokeCap.Round)
    // Thigh + shin
    drawLine(c, p(16.2f, 13.5f, s), p(9.2f, 14.5f, s), stroke.width, StrokeCap.Round)
    drawLine(c, p(9.2f, 14.5f, s), p(10.8f, 20.4f, s), stroke.width, StrokeCap.Round)
}

private fun DrawScope.drawHighKnees(s: Float, c: Color, stroke: Stroke) {
    // Running upright with one knee lifted high
    drawCircle(c, radius = 2.0f * s, center = p(12.2f, 4.6f, s), style = stroke)
    drawLine(c, p(12f, 7f, s), p(11.2f, 13.2f, s), stroke.width, StrokeCap.Round)
    // Standing leg
    drawLine(c, p(11.2f, 13.2f, s), p(9.8f, 20.5f, s), stroke.width, StrokeCap.Round)
    // Raised knee
    drawLine(c, p(11.2f, 13.2f, s), p(17.5f, 12.2f, s), stroke.width, StrokeCap.Round)
    drawLine(c, p(17.5f, 12.2f, s), p(16.8f, 18.2f, s), stroke.width, StrokeCap.Round)
    // Swinging arms
    drawLine(c, p(11.8f, 8.8f, s), p(6.5f, 11.2f, s), stroke.width * 0.9f, StrokeCap.Round)
    drawLine(c, p(11.8f, 8.8f, s), p(16.5f, 7.6f, s), stroke.width * 0.9f, StrokeCap.Round)
}

private fun DrawScope.drawShoulderRoll(s: Float, c: Color, stroke: Stroke) {
    // Head + shoulders with circular roll indicator arrow
    drawCircle(c, radius = 2.1f * s, center = p(12f, 6.2f, s), style = stroke)
    val shoulders = Path().apply {
        moveTo(5.8f * s, 19.5f * s)
        lineTo(6.6f * s, 12.8f * s)
        cubicTo(8.5f * s, 10.5f * s, 15.5f * s, 10.5f * s, 17.4f * s, 12.8f * s)
        lineTo(18.2f * s, 19.5f * s)
    }
    drawPath(shoulders, c, style = stroke)
    // Left roll arc
    val leftArc = Path().apply {
        moveTo(3.2f * s, 11f * s)
        cubicTo(2.4f * s, 7.8f * s, 5.8f * s, 6.8f * s, 7.2f * s, 8.8f * s)
    }
    drawPath(leftArc, c, style = Stroke(width = 1.5f * s, cap = StrokeCap.Round))
    // Right roll arc
    val rightArc = Path().apply {
        moveTo(20.8f * s, 11f * s)
        cubicTo(21.6f * s, 7.8f * s, 18.2f * s, 6.8f * s, 16.8f * s, 8.8f * s)
    }
    drawPath(rightArc, c, style = Stroke(width = 1.5f * s, cap = StrokeCap.Round))
}

private fun DrawScope.drawGenericMove(s: Float, c: Color, stroke: Stroke) {
    drawCircle(c, radius = 2.2f * s, center = p(12f, 5.5f, s), style = stroke)
    drawLine(c, p(12f, 8f, s), p(12f, 14.5f, s), stroke.width, StrokeCap.Round)
    drawLine(c, p(7f, 11f, s), p(17f, 11f, s), stroke.width, StrokeCap.Round)
    drawLine(c, p(12f, 14.5f, s), p(8f, 20f, s), stroke.width, StrokeCap.Round)
    drawLine(c, p(12f, 14.5f, s), p(16f, 20f, s), stroke.width, StrokeCap.Round)
}
