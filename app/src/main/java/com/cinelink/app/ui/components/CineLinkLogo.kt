package com.cinelink.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinelink.app.ui.theme.CinemaGold
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CineLinkLogo(
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    showText: Boolean = true,
    accentColor: Color = CinemaGold
) {
    // Standard Navy for the bars to contrast with Gold
    val navy = Color(0xFF1A237E)
    // Dark background for cutouts
    val darkBackground = Color(0xFF121212)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val center = Offset(size.toPx() / 2f, size.toPx() / 2f)
            val canvasSize = size.toPx()
            val radius = canvasSize * 0.46f
            val strokeWidth = canvasSize * 0.14f

            // === 1. FILM STRIP ARC (C shape) ===
            val filmStartAngle = 45f
            val filmSweepAngle = 270f
            // val filmEndAngle = filmStartAngle + filmSweepAngle // Unused, calculated below

            drawArc(
                color = accentColor,
                startAngle = filmStartAngle,
                sweepAngle = filmSweepAngle,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2)
            )

            // === 2. PERFORATIONS (Sprocket Holes) ===
            val perfSize = canvasSize * 0.05f
            val perfCount = 10
            val perfStartAngle = 58f
            val perfEndAngle = 302f
            val perfStep = (perfEndAngle - perfStartAngle) / (perfCount - 1)

            for (i in 0 until perfCount) {
                val angle = perfStartAngle + i * perfStep
                val rad = Math.toRadians(angle.toDouble())
                val perfX = center.x + (radius * cos(rad)).toFloat()
                val perfY = center.y + (radius * sin(rad)).toFloat()

                rotate(degrees = angle, pivot = Offset(perfX, perfY)) {
                    drawRect(
                        color = darkBackground,
                        topLeft = Offset(perfX - perfSize / 2, perfY - perfSize / 2),
                        size = Size(perfSize, perfSize)
                    )
                }
            }

            // === 3. BALL CHAIN (Connecting the C) ===
            val ballRadius = canvasSize * 0.035f
            val connectorWidth = canvasSize * 0.014f
            val ballAngles = listOf(-36f, -24f, -12f, 0f, 12f, 24f, 36f)

            val ballPositions = ballAngles.map { angle ->
                val rad = Math.toRadians(angle.toDouble())
                Offset(
                    center.x + (radius * cos(rad)).toFloat(),
                    center.y + (radius * sin(rad)).toFloat()
                )
            }

            // Positions of the C tips
            val topEndRad = Math.toRadians(filmStartAngle.toDouble())
            val topEndPosition = Offset(
                center.x + (radius * cos(topEndRad)).toFloat(),
                center.y + (radius * sin(topEndRad)).toFloat()
            )

            val bottomEndRad = Math.toRadians((filmStartAngle + filmSweepAngle).toDouble())
            val bottomEndPosition = Offset(
                center.x + (radius * cos(bottomEndRad)).toFloat(),
                center.y + (radius * sin(bottomEndRad)).toFloat()
            )

            // Connect TOP C tip to first ball
            drawLine(
                color = accentColor,
                start = topEndPosition,
                end = ballPositions.last(),
                strokeWidth = connectorWidth,
                cap = StrokeCap.Round
            )

            // Connect BOTTOM C tip to last ball
            drawLine(
                color = accentColor,
                start = bottomEndPosition,
                end = ballPositions.first(),
                strokeWidth = connectorWidth,
                cap = StrokeCap.Round
            )

            // Connect balls together
            for (i in 0 until ballPositions.size - 1) {
                drawLine(
                    color = accentColor,
                    start = ballPositions[i],
                    end = ballPositions[i + 1],
                    strokeWidth = connectorWidth,
                    cap = StrokeCap.Round
                )
            }

            // Draw the balls
            ballPositions.forEach { position ->
                drawCircle(
                    color = accentColor,
                    radius = ballRadius,
                    center = position
                )
                // Shine effect
                drawCircle(
                    color = accentColor.copy(alpha = 0.5f),
                    radius = ballRadius * 0.35f,
                    center = Offset(position.x - ballRadius * 0.25f, position.y - ballRadius * 0.25f)
                )
            }

            // === 4. CENTER CIRCLE ===
            val centerRadius = canvasSize * 0.26f
            val centerStroke = canvasSize * 0.035f
            val gapAngle = 12f
            val arcAngle = (360f - (3 * gapAngle)) / 3

            // Background fill
            drawCircle(
                color = darkBackground,
                radius = centerRadius,
                center = center
            )

            // 3 Arcs
            for (i in 0 until 3) {
                val startAngle = i * (arcAngle + gapAngle) - 90f
                drawArc(
                    color = accentColor,
                    startAngle = startAngle,
                    sweepAngle = arcAngle,
                    useCenter = false,
                    style = Stroke(width = centerStroke, cap = StrokeCap.Round),
                    topLeft = Offset(center.x - centerRadius, center.y - centerRadius),
                    size = Size(centerRadius * 2, centerRadius * 2)
                )
            }

            // === 5. EQUALIZER BARS ===
            val barWidth = canvasSize * 0.042f
            val barSpacing = canvasSize * 0.046f
            val maxBarHeight = canvasSize * 0.28f
            val barHeights = listOf(0.30f, 0.50f, 0.70f, 0.85f, 1.0f, 1.0f, 0.85f, 0.70f, 0.50f, 0.30f)

            val totalBars = 10
            val totalWidth = (totalBars - 1) * barSpacing
            val startX = center.x - totalWidth / 2

            for (i in 0 until totalBars) {
                val barHeight = maxBarHeight * barHeights[i]
                val barX = startX + i * barSpacing
                val barTop = center.y - barHeight / 2

                drawRoundRect(
                    color = navy,
                    topLeft = Offset(barX - barWidth / 2, barTop),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2, barWidth / 2)
                )
            }

            // === 6. PLAY BUTTON OVERLAY ===
            val triangleWidth = canvasSize * 0.18f
            val triangleHeight = canvasSize * 0.22f

            val playPath = Path().apply {
                moveTo(center.x - triangleWidth * 0.4f, center.y - triangleHeight * 0.5f)
                lineTo(center.x + triangleWidth * 0.6f, center.y)
                lineTo(center.x - triangleWidth * 0.4f, center.y + triangleHeight * 0.5f)
                close()
            }

            drawPath(
                path = playPath,
                color = accentColor,
                style = Stroke(width = canvasSize * 0.032f, cap = StrokeCap.Round)
            )
        }

        if (showText) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "CINELINK",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 24.sp
                ),
                fontWeight = FontWeight.Bold,
                color = accentColor,
                letterSpacing = 2.5.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TaglineItem("WATCH", accentColor)
                TaglineDot(accentColor)
                TaglineItem("CONNECT", accentColor)
                TaglineDot(accentColor)
                TaglineItem("EARN", accentColor)
            }
        }
    }
}

@Composable
private fun TaglineItem(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color.copy(alpha = 0.8f),
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp
    )
}

@Composable
private fun TaglineDot(color: Color) {
    Canvas(modifier = Modifier.size(4.dp)) {
        drawCircle(
            color = color.copy(alpha = 0.6f),
            radius = size.minDimension / 2
        )
    }
}