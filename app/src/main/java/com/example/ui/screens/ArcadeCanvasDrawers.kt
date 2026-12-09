package com.example.ui.screens

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import com.example.model.ArcadeGameType
import com.example.model.BusStopZone
import com.example.model.ObstacleStyle
import com.example.model.PickupStyle
import com.example.model.RoadObstacle
import com.example.model.RoadPickup
import kotlin.math.sin

internal fun DrawScope.drawArcadeRoadWorld(
    gameType: ArcadeGameType,
    roadScroll: Float,
    boostActive: Boolean
) {
    val w = size.width
    val h = size.height
    val shoulderW = w * 0.13f
    val roadLeft = shoulderW
    val roadW = w - shoulderW * 2f
    val laneW = roadW / 3f

    // 1. Roadside / Scenery Background
    val shoulderBrush = when (gameType) {
        ArcadeGameType.CAR_RACE -> Brush.verticalGradient(
            listOf(Color(0xFF090D1E), Color(0xFF141B38))
        )
        ArcadeGameType.BUS_SIM -> Brush.verticalGradient(
            listOf(Color(0xFF2D6A4F), Color(0xFF1B4332))
        )
        ArcadeGameType.BIKE_STUNT -> Brush.verticalGradient(
            listOf(Color(0xFF2B1331), Color(0xFF4A1D2F), Color(0xFF1E1B2E))
        )
    }
    drawRect(brush = shoulderBrush, size = size)

    // Roadside trees / neon poles scrolling
    val propSpacing = h / 5f
    val propOffset = (roadScroll * h * 1.4f) % propSpacing
    for (i in -1..6) {
        val py = i * propSpacing + propOffset
        when (gameType) {
            ArcadeGameType.CAR_RACE -> {
                // Neon street light glows
                drawCircle(
                    color = Color(0x5538BDF8),
                    radius = shoulderW * 0.42f,
                    center = Offset(shoulderW * 0.45f, py)
                )
                drawCircle(
                    color = Color(0xFF38BDF8),
                    radius = 5f,
                    center = Offset(shoulderW * 0.45f, py)
                )
                drawCircle(
                    color = Color(0x55F43F5E),
                    radius = shoulderW * 0.42f,
                    center = Offset(w - shoulderW * 0.45f, py)
                )
                drawCircle(
                    color = Color(0xFFF43F5E),
                    radius = 5f,
                    center = Offset(w - shoulderW * 0.45f, py)
                )
            }
            ArcadeGameType.BUS_SIM -> {
                // Lush roadside trees
                drawCircle(
                    color = Color(0xFF40916C),
                    radius = shoulderW * 0.36f,
                    center = Offset(shoulderW * 0.45f, py)
                )
                drawCircle(
                    color = Color(0xFF52B788),
                    radius = shoulderW * 0.22f,
                    center = Offset(shoulderW * 0.38f, py - 4f)
                )
                drawCircle(
                    color = Color(0xFF40916C),
                    radius = shoulderW * 0.36f,
                    center = Offset(w - shoulderW * 0.45f, py + propSpacing * 0.4f)
                )
            }
            ArcadeGameType.BIKE_STUNT -> {
                // Sunset amber highway beacons
                drawCircle(
                    color = Color(0x55FB923C),
                    radius = shoulderW * 0.36f,
                    center = Offset(shoulderW * 0.45f, py)
                )
                drawCircle(
                    color = Color(0xFFFBBF24),
                    radius = 4.5f,
                    center = Offset(shoulderW * 0.45f, py)
                )
                drawCircle(
                    color = Color(0x5506B6D4),
                    radius = shoulderW * 0.36f,
                    center = Offset(w - shoulderW * 0.45f, py)
                )
            }
        }
    }

    // 2. Asphalt Highway Surface
    val asphaltColor = when (gameType) {
        ArcadeGameType.CAR_RACE -> Color(0xFF1A1D29)
        ArcadeGameType.BUS_SIM -> Color(0xFF2B2E36)
        ArcadeGameType.BIKE_STUNT -> Color(0xFF211C28)
    }
    drawRect(
        color = asphaltColor,
        topLeft = Offset(roadLeft, 0f),
        size = Size(roadW, h)
    )

    // 3. Alternating Red/White or Neon Road Curbs
    val curbH = 38f
    val curbOffset = (roadScroll * h * 1.4f) % (curbH * 2f)
    val curbColorA = when (gameType) {
        ArcadeGameType.CAR_RACE -> Color(0xFFEF4444)
        ArcadeGameType.BUS_SIM -> Color(0xFFF59E0B)
        ArcadeGameType.BIKE_STUNT -> Color(0xFF06B6D4)
    }
    val curbColorB = Color(0xFFE5E7EB)
    var cy = -curbH * 2f + curbOffset
    var toggle = false
    while (cy < h + curbH) {
        val c = if (toggle) curbColorA else curbColorB
        drawRect(color = c, topLeft = Offset(roadLeft - 7f, cy), size = Size(7f, curbH))
        drawRect(color = c, topLeft = Offset(roadLeft + roadW, cy), size = Size(7f, curbH))
        cy += curbH
        toggle = !toggle
    }

    // 4. Dashed Lane Dividers (2 dividers separating 3 lanes)
    val dashH = 44f
    val dashGap = 42f
    val period = dashH + dashGap
    val dashOffset = (roadScroll * h * 1.4f) % period
    val dividerColor = if (gameType == ArcadeGameType.BUS_SIM) Color(0xCCFDE047) else Color(0xBBFFFFFF)
    for (divIdx in 1..2) {
        val lx = roadLeft + laneW * divIdx
        var y = -period + dashOffset
        while (y < h + period) {
            drawRoundRect(
                color = dividerColor,
                topLeft = Offset(lx - 3f, y),
                size = Size(6f, dashH),
                cornerRadius = CornerRadius(3f, 3f)
            )
            y += period
        }
    }

    // 5. Speed lines during Boost/Nitro
    if (boostActive) {
        for (i in 0..7) {
            val sx = roadLeft + (roadW * ((i * 37 % 100) / 100f))
            val sy = ((roadScroll * h * 3.1f) + i * 140f) % (h + 100f) - 50f
            drawLine(
                color = Color(0x5538BDF8),
                start = Offset(sx, sy),
                end = Offset(sx, sy + 68f),
                strokeWidth = 3f
            )
        }
    }
}

internal fun DrawScope.drawBusStopZone(stop: BusStopZone) {
    val w = size.width
    val h = size.height
    val shoulderW = w * 0.13f
    val roadW = w - shoulderW * 2f
    val laneW = roadW / 3f
    val rightLaneLeft = shoulderW + laneW * 2f
    val cy = stop.yNorm * h
    val zoneH = h * 0.14f

    // Glowing bus-stop lane box on Lane 2 (right lane)
    val boxColor = if (stop.served) Color(0x5522C55E) else Color(0x55FACC15)
    val borderColor = if (stop.served) Color(0xFF4ADE80) else Color(0xFFFDE047)
    drawRoundRect(
        color = boxColor,
        topLeft = Offset(rightLaneLeft + 6f, cy - zoneH / 2f),
        size = Size(laneW - 12f, zoneH),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = borderColor,
        topLeft = Offset(rightLaneLeft + 6f, cy - zoneH / 2f),
        size = Size(laneW - 12f, zoneH),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(width = 3f)
    )

    // Bus Stop shelter + waiting passengers on right shoulder
    val shelterX = w - shoulderW + 4f
    drawRoundRect(
        color = if (stop.served) Color(0xFF16A34A) else Color(0xFFEAB308),
        topLeft = Offset(shelterX, cy - 28f),
        size = Size(shoulderW - 8f, 56f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    if (!stop.served) {
        // Draw tiny passenger head dots waiting at stop
        for (p in 0 until stop.passengerCount.coerceIn(1, 3)) {
            drawCircle(
                color = Color.White,
                radius = 4.5f,
                center = Offset(shelterX + 8f + p * 8f, cy)
            )
        }
    }
}

internal fun DrawScope.drawRoadPickup(pickup: RoadPickup, pulsePhase: Float) {
    val w = size.width
    val h = size.height
    val shoulderW = w * 0.13f
    val laneW = (w - shoulderW * 2f) / 3f
    val cx = shoulderW + laneW * pickup.lane + laneW / 2f
    val cy = pickup.yNorm * h
    val r = (laneW * 0.19f) * (1f + 0.08f * sin(pulsePhase))

    when (pickup.style) {
        PickupStyle.COIN -> {
            drawCircle(color = Color(0x44FACC15), radius = r * 1.45f, center = Offset(cx, cy))
            drawCircle(color = Color(0xFFFACC15), radius = r, center = Offset(cx, cy))
            drawCircle(color = Color(0xFFCA8A04), radius = r * 0.62f, center = Offset(cx, cy), style = Stroke(2.5f))
        }
        PickupStyle.NITRO -> {
            drawCircle(color = Color(0x4438BDF8), radius = r * 1.55f, center = Offset(cx, cy))
            drawRoundRect(
                color = Color(0xFF0284C7),
                topLeft = Offset(cx - r * 0.72f, cy - r),
                size = Size(r * 1.44f, r * 2f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = Color(0xFF7DD3FC),
                topLeft = Offset(cx - r * 0.45f, cy - r * 0.4f),
                size = Size(r * 0.9f, r * 0.8f),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }
        PickupStyle.FUEL -> {
            drawCircle(color = Color(0x4422C55E), radius = r * 1.5f, center = Offset(cx, cy))
            drawRoundRect(
                color = Color(0xFF16A34A),
                topLeft = Offset(cx - r * 0.8f, cy - r * 0.9f),
                size = Size(r * 1.6f, r * 1.8f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRect(
                color = Color(0xFFDCFCE7),
                topLeft = Offset(cx - r * 0.35f, cy - r * 0.35f),
                size = Size(r * 0.7f, r * 0.7f)
            )
        }
        PickupStyle.STAR -> {
            drawCircle(color = Color(0x55F472B6), radius = r * 1.6f, center = Offset(cx, cy))
            drawCircle(color = Color(0xFFF43F5E), radius = r, center = Offset(cx, cy))
            drawCircle(color = Color.White, radius = r * 0.45f, center = Offset(cx, cy))
        }
    }
}

internal fun DrawScope.drawRoadObstacle(obstacle: RoadObstacle) {
    val w = size.width
    val h = size.height
    val shoulderW = w * 0.13f
    val laneW = (w - shoulderW * 2f) / 3f
    val cx = shoulderW + laneW * obstacle.lane + laneW / 2f
    val cy = obstacle.yNorm * h

    when (obstacle.style) {
        ObstacleStyle.ROAD_BARRIER -> {
            val bw = laneW * 0.72f
            val bh = 22f
            drawRoundRect(
                color = Color(0xFFEF4444),
                topLeft = Offset(cx - bw / 2f, cy - bh / 2f),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(6f, 6f)
            )
            // White hazard stripes
            for (s in -1..1) {
                drawRect(
                    color = Color.White,
                    topLeft = Offset(cx + s * (bw * 0.25f) - 5f, cy - bh / 2f),
                    size = Size(10f, bh)
                )
            }
        }
        ObstacleStyle.TRUCK_ORANGE -> {
            val vw = laneW * 0.56f
            val vh = h * 0.145f
            drawRoundRect(
                color = Color(0xFF0F172A).copy(alpha = 0.45f),
                topLeft = Offset(cx - vw / 2f + 5f, cy - vh / 2f + 6f),
                size = Size(vw, vh),
                cornerRadius = CornerRadius(12f, 12f)
            )
            // Cargo trailer
            drawRoundRect(
                color = Color(0xFFEA580C),
                topLeft = Offset(cx - vw / 2f, cy - vh / 2f),
                size = Size(vw, vh * 0.72f),
                cornerRadius = CornerRadius(9f, 9f)
            )
            // Cab
            drawRoundRect(
                color = Color(0xFFFDBA74),
                topLeft = Offset(cx - vw * 0.44f, cy + vh * 0.2f),
                size = Size(vw * 0.88f, vh * 0.3f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            // Rear red lights
            drawCircle(color = Color(0xFFEF4444), radius = 4f, center = Offset(cx - vw * 0.34f, cy + vh * 0.45f))
            drawCircle(color = Color(0xFFEF4444), radius = 4f, center = Offset(cx + vw * 0.34f, cy + vh * 0.45f))
        }
        ObstacleStyle.AUTO_YELLOW -> {
            val vw = laneW * 0.44f
            val vh = h * 0.085f
            drawRoundRect(
                color = Color(0xFFFACC15),
                topLeft = Offset(cx - vw / 2f, cy - vh / 2f),
                size = Size(vw, vh),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(cx - vw * 0.42f, cy - vh * 0.44f),
                size = Size(vw * 0.84f, vh * 0.52f),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }
        ObstacleStyle.SEDAN_BLUE, ObstacleStyle.SEDAN_WHITE -> {
            val vw = laneW * 0.48f
            val vh = h * 0.10f
            val bodyColor = if (obstacle.style == ObstacleStyle.SEDAN_BLUE) Color(0xFF3B82F6) else Color(0xFFE2E8F0)
            // Shadow
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.4f),
                topLeft = Offset(cx - vw / 2f + 4f, cy - vh / 2f + 5f),
                size = Size(vw, vh),
                cornerRadius = CornerRadius(14f, 14f)
            )
            // Car body
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(cx - vw / 2f, cy - vh / 2f),
                size = Size(vw, vh),
                cornerRadius = CornerRadius(14f, 14f)
            )
            // Windshield
            drawRoundRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(cx - vw * 0.36f, cy - vh * 0.25f),
                size = Size(vw * 0.72f, vh * 0.42f),
                cornerRadius = CornerRadius(7f, 7f)
            )
            // Taillights
            drawCircle(color = Color(0xFFEF4444), radius = 3.5f, center = Offset(cx - vw * 0.32f, cy + vh * 0.44f))
            drawCircle(color = Color(0xFFEF4444), radius = 3.5f, center = Offset(cx + vw * 0.32f, cy + vh * 0.44f))
        }
    }
}

internal fun DrawScope.drawPlayerVehicle(
    gameType: ArcadeGameType,
    lanePosFloat: Float, // 0f..2f smoothly interpolated
    leanDegrees: Float,
    boostActive: Boolean,
    jumpProgress: Float, // 0f on ground, >0f in air
    flamePhase: Float
) {
    val w = size.width
    val h = size.height
    val shoulderW = w * 0.13f
    val laneW = (w - shoulderW * 2f) / 3f
    val cx = shoulderW + laneW * lanePosFloat + laneW / 2f
    val cy = h * 0.78f
    val jumpScale = 1f + sin(jumpProgress * Math.PI).toFloat() * 0.34f

    scale(scale = jumpScale, pivot = Offset(cx, cy)) {
        rotate(degrees = leanDegrees, pivot = Offset(cx, cy)) {
            when (gameType) {
                ArcadeGameType.CAR_RACE -> {
                    val vw = laneW * 0.52f
                    val vh = h * 0.115f

                    // Headlight cones
                    val beamPath = Path().apply {
                        moveTo(cx - vw * 0.3f, cy - vh * 0.46f)
                        lineTo(cx - vw * 0.75f, cy - vh * 1.45f)
                        lineTo(cx + vw * 0.75f, cy - vh * 1.45f)
                        lineTo(cx + vw * 0.3f, cy - vh * 0.46f)
                        close()
                    }
                    drawPath(
                        path = beamPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0x00FEF08A), Color(0x38FEF08A)),
                            startY = cy - vh * 1.45f,
                            endY = cy - vh * 0.45f
                        )
                    )

                    // Nitro exhaust flame
                    if (boostActive) {
                        val flameH = 26f + 12f * sin(flamePhase * 12f)
                        drawOval(
                            color = Color(0xFF38BDF8),
                            topLeft = Offset(cx - 12f, cy + vh * 0.46f),
                            size = Size(24f, flameH)
                        )
                        drawOval(
                            color = Color(0xFFFDE047),
                            topLeft = Offset(cx - 6f, cy + vh * 0.46f),
                            size = Size(12f, flameH * 0.65f)
                        )
                    }

                    // Drop shadow
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.5f),
                        topLeft = Offset(cx - vw / 2f + 5f, cy - vh / 2f + 7f),
                        size = Size(vw, vh),
                        cornerRadius = CornerRadius(18f, 18f)
                    )
                    // Wheels
                    val wheelColor = Color(0xFF09090B)
                    drawRoundRect(wheelColor, Offset(cx - vw * 0.56f, cy - vh * 0.34f), Size(7f, 18f), CornerRadius(3f, 3f))
                    drawRoundRect(wheelColor, Offset(cx + vw * 0.56f - 7f, cy - vh * 0.34f), Size(7f, 18f), CornerRadius(3f, 3f))
                    drawRoundRect(wheelColor, Offset(cx - vw * 0.56f, cy + vh * 0.16f), Size(7f, 18f), CornerRadius(3f, 3f))
                    drawRoundRect(wheelColor, Offset(cx + vw * 0.56f - 7f, cy + vh * 0.16f), Size(7f, 18f), CornerRadius(3f, 3f))

                    // Crimson Sports Car Body
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFF43F5E), Color(0xFFB91C1C)),
                            startY = cy - vh / 2f,
                            endY = cy + vh / 2f
                        ),
                        topLeft = Offset(cx - vw / 2f, cy - vh / 2f),
                        size = Size(vw, vh),
                        cornerRadius = CornerRadius(18f, 18f)
                    )
                    // White Racing Stripes
                    drawRect(
                        color = Color.White.copy(alpha = 0.85f),
                        topLeft = Offset(cx - 5f, cy - vh * 0.48f),
                        size = Size(4f, vh * 0.96f)
                    )
                    drawRect(
                        color = Color.White.copy(alpha = 0.85f),
                        topLeft = Offset(cx + 2f, cy - vh * 0.48f),
                        size = Size(4f, vh * 0.96f)
                    )
                    // Cockpit windshield
                    drawRoundRect(
                        color = Color(0xFF0F172A),
                        topLeft = Offset(cx - vw * 0.35f, cy - vh * 0.18f),
                        size = Size(vw * 0.7f, vh * 0.4f),
                        cornerRadius = CornerRadius(9f, 9f)
                    )
                    // Spoiler
                    drawRoundRect(
                        color = Color(0xFF18181B),
                        topLeft = Offset(cx - vw * 0.46f, cy + vh * 0.37f),
                        size = Size(vw * 0.92f, 7f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }

                ArcadeGameType.BUS_SIM -> {
                    val vw = laneW * 0.60f
                    val vh = h * 0.175f

                    // Drop shadow
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.45f),
                        topLeft = Offset(cx - vw / 2f + 6f, cy - vh / 2f + 8f),
                        size = Size(vw, vh),
                        cornerRadius = CornerRadius(14f, 14f)
                    )

                    // Express Bus Body (Classic Red & Gold City / Lal Pari Express)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFDC2626), Color(0xFF991B1B)),
                            startY = cy - vh / 2f,
                            endY = cy + vh / 2f
                        ),
                        topLeft = Offset(cx - vw / 2f, cy - vh / 2f),
                        size = Size(vw, vh),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                    // Roof panel
                    drawRoundRect(
                        color = Color(0xFFFEF3C7),
                        topLeft = Offset(cx - vw * 0.42f, cy - vh * 0.38f),
                        size = Size(vw * 0.84f, vh * 0.78f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    // Roof AC unit
                    drawRoundRect(
                        color = Color(0xFFCBD5E1),
                        topLeft = Offset(cx - vw * 0.26f, cy - vh * 0.12f),
                        size = Size(vw * 0.52f, vh * 0.24f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    // Panoramic Front Windshield
                    drawRoundRect(
                        color = Color(0xFF0F172A),
                        topLeft = Offset(cx - vw * 0.4f, cy - vh * 0.46f),
                        size = Size(vw * 0.8f, vh * 0.13f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    // Headlights
                    drawCircle(color = Color(0xFFFEF08A), radius = 4.5f, center = Offset(cx - vw * 0.32f, cy - vh * 0.48f))
                    drawCircle(color = Color(0xFFFEF08A), radius = 4.5f, center = Offset(cx + vw * 0.32f, cy - vh * 0.48f))
                    // Rear brake lights
                    drawCircle(color = Color(0xFFFCA5A5), radius = 4f, center = Offset(cx - vw * 0.32f, cy + vh * 0.46f))
                    drawCircle(color = Color(0xFFFCA5A5), radius = 4f, center = Offset(cx + vw * 0.32f, cy + vh * 0.46f))
                }

                ArcadeGameType.BIKE_STUNT -> {
                    val bw = laneW * 0.28f
                    val bh = h * 0.105f

                    // Shadow (shifts down slightly during Jump)
                    val shadowOffset = 6f + jumpProgress * 22f
                    drawOval(
                        color = Color.Black.copy(alpha = 0.42f),
                        topLeft = Offset(cx - bw * 0.55f, cy - bh * 0.4f + shadowOffset),
                        size = Size(bw * 1.1f, bh * 0.9f)
                    )

                    // Front & Rear Tires
                    drawRoundRect(
                        color = Color(0xFF09090B),
                        topLeft = Offset(cx - 5.5f, cy - bh * 0.52f),
                        size = Size(11f, bh * 0.32f),
                        cornerRadius = CornerRadius(5f, 5f)
                    )
                    drawRoundRect(
                        color = Color(0xFF09090B),
                        topLeft = Offset(cx - 6.5f, cy + bh * 0.22f),
                        size = Size(13f, bh * 0.32f),
                        cornerRadius = CornerRadius(5f, 5f)
                    )

                    // Superbike Fairing (Electric Cyan)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF22D3EE), Color(0xFF0284C7)),
                            startY = cy - bh * 0.4f,
                            endY = cy + bh * 0.35f
                        ),
                        topLeft = Offset(cx - bw / 2f, cy - bh * 0.36f),
                        size = Size(bw, bh * 0.68f),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    // Handlebars
                    drawLine(
                        color = Color(0xFFE2E8F0),
                        start = Offset(cx - bw * 0.85f, cy - bh * 0.22f),
                        end = Offset(cx + bw * 0.85f, cy - bh * 0.22f),
                        strokeWidth = 4.5f
                    )
                    // Rider Helmet
                    drawCircle(
                        color = Color(0xFFF8FAFC),
                        radius = bw * 0.42f,
                        center = Offset(cx, cy + bh * 0.02f)
                    )
                    drawArc(
                        color = Color(0xFF0F172A),
                        startAngle = 210f,
                        sweepAngle = 120f,
                        useCenter = false,
                        topLeft = Offset(cx - bw * 0.32f, cy - bh * 0.08f),
                        size = Size(bw * 0.64f, bw * 0.64f),
                        style = Stroke(width = 3.5f)
                    )
                    // LED Headlight glow
                    drawCircle(
                        color = Color(0xAA67E8F9),
                        radius = 8f,
                        center = Offset(cx, cy - bh * 0.44f)
                    )
                }
            }
        }
    }
}
