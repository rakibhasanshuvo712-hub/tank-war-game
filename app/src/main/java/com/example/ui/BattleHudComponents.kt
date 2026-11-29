package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.HudTelemetrySnapshot
import com.example.engine.Math3D
import com.example.engine.OpticsMode
import com.example.engine.PenVerdict
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.FlirEmerald
import com.example.ui.theme.TacticalAmber
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Floating 3D-to-2D projected target brackets over live enemies and destructible objective targets.
 */
@Composable
fun ProjectedTargetMarkersLayer(
    hud: HudTelemetrySnapshot,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()

        hud.screenMarkers.forEach { m ->
            val px = (m.screenX * wPx).roundToInt()
            val py = (m.screenY * hPx).roundToInt()
            val accent = if (m.isEnemy) AlertCrimson else TacticalAmber

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset { IntOffset(px - 62, py - 56) }
                    .width(124.dp)
            ) {
                Surface(
                    color = Color(0xAA0B0E12),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${m.label} ${m.distanceMeters}m",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = accent,
                                maxLines = 1
                            )
                            if (m.hasApsReady) {
                                Spacer(Modifier.width(3.dp))
                                Text("APS", style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = FlirEmerald)
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .width(54.dp)
                                .height(3.dp)
                                .background(Color(0x55FFFFFF))
                        ) {
                            Box(
                                modifier = Modifier
                                    .width((54f * m.hpRatio.coerceIn(0f, 1f)).dp)
                                    .height(3.dp)
                                    .background(accent)
                            )
                        }
                    }
                }
                // Tactical diamond pip pointing at 3D target
                Canvas(modifier = Modifier.size(10.dp)) {
                    val path = Path().apply {
                        moveTo(size.width / 2f, 0f)
                        lineTo(size.width, size.height / 2f)
                        lineTo(size.width / 2f, size.height)
                        lineTo(0f, size.height / 2f)
                        close()
                    }
                    drawPath(path, color = accent, style = Stroke(width = 1.8f))
                }
            }
        }
    }
}

/**
 * Top Tactical Heading Compass Tape showing cardinal bearings + hostile & objective pips.
 */
@Composable
fun TacticalCompassTape(
    hud: HudTelemetrySnapshot,
    modifier: Modifier = Modifier
) {
    val headingDeg = ((hud.turretYawDeg % 360f) + 360f) % 360f
    Surface(
        modifier = modifier
            .width(210.dp)
            .height(28.dp),
        color = Color(0xAA0B0E12),
        shape = RoundedCornerShape(6.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val fovSpanDeg = 90f
                val pxPerDeg = size.width / fovSpanDeg

                // Center heading caret
                drawLine(TacticalAmber, Offset(cx, 0f), Offset(cx, 7f), 2.2f)

                // Tick marks every 15 degrees
                for (deg in 0 until 360 step 15) {
                    val rel = Math3D.normalizeAngleDeg(deg.toFloat() - hud.turretYawDeg)
                    if (abs(rel) <= fovSpanDeg * 0.52f) {
                        // Positive world yaw delta is LEFT in right-handed +Y up coords
                        val x = cx - rel * pxPerDeg
                        val major = deg % 45 == 0
                        drawLine(
                            color = if (major) Color(0xCCFFFFFF) else Color(0x55FFFFFF),
                            start = Offset(x, if (major) 8f else 13f),
                            end = Offset(x, size.height - 4f),
                            strokeWidth = if (major) 2f else 1f
                        )
                    }
                }

                // Enemy & Objective Bearing Pips
                for (pip in hud.compassPips) {
                    val rel = Math3D.normalizeAngleDeg(pip.bearingDeg - hud.turretYawDeg)
                    val clampedRel = rel.coerceIn(-fovSpanDeg * 0.48f, fovSpanDeg * 0.48f)
                    val x = cx - clampedRel * pxPerDeg
                    drawCircle(
                        color = if (pip.isEnemy) AlertCrimson else TacticalAmber,
                        radius = 3.5.dp.toPx(),
                        center = Offset(x, size.height * 0.52f)
                    )
                }
            }
            Text(
                text = "${headingDeg.toInt().toString().padStart(3, '0')}°",
                style = MaterialTheme.typography.labelSmall,
                color = TacticalAmber,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 1.dp)
            )
        }
    }
}

/**
 * Tactile dual-axis virtual tracked-vehicle drive joystick (Throttle + Neutral-Steer Hull Rotation).
 */
@Composable
fun VirtualDriveJoystick(
    onInputChanged: (throttle: Float, steer: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val maxRadiusPx = 115f

    Box(
        modifier = modifier
            .size(132.dp)
            .clip(CircleShape)
            .background(Color(0x660B0E12))
            .border(1.5.dp, Color(0x88E6A23C), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onInputChanged(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onInputChanged(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knobOffset + dragAmount
                        val len = sqrt(raw.x * raw.x + raw.y * raw.y)
                        val clamped = if (len > maxRadiusPx) {
                            Offset(raw.x / len * maxRadiusPx, raw.y / len * maxRadiusPx)
                        } else {
                            raw
                        }
                        knobOffset = clamped
                        val steer = (clamped.x / maxRadiusPx).coerceIn(-1f, 1f)
                        val throttle = (-clamped.y / maxRadiusPx).coerceIn(-1f, 1f)
                        onInputChanged(throttle, steer)
                    }
                )
            }
            .testTag("drive_joystick"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(color = Color(0x33FFFFFF), radius = size.minDimension * 0.34f, center = c, style = Stroke(1.5f))
            val tick = 10f
            drawLine(Color(0x88E6A23C), Offset(c.x, 8f), Offset(c.x, 8f + tick), 2f)
            drawLine(Color(0x88E6A23C), Offset(c.x, size.height - 8f), Offset(c.x, size.height - 8f - tick), 2f)
            drawLine(Color(0x88E6A23C), Offset(8f, c.y), Offset(8f + tick, c.y), 2f)
            drawLine(Color(0x88E6A23C), Offset(size.width - 8f, c.y), Offset(size.width - 8f - tick, c.y), 2f)

            val knobCenter = Offset(c.x + knobOffset.x * 0.42f, c.y + knobOffset.y * 0.42f)
            drawCircle(color = Color(0xDDE6A23C), radius = 24.dp.toPx(), center = knobCenter)
            drawCircle(color = Color(0xFF0B0E12), radius = 14.dp.toPx(), center = knobCenter)
            drawCircle(color = FlirEmerald, radius = 4.dp.toPx(), center = knobCenter)
        }
    }
}

/**
 * Center Ballistic Gunner Crosshair with Penetration Verdict Color, Directional Hit Arc, & Laser Rangefinder.
 */
@Composable
fun BallisticReticleOverlay(
    hud: HudTelemetrySnapshot,
    modifier: Modifier = Modifier
) {
    val reticleColor = when (hud.penVerdict) {
        PenVerdict.PENETRATE -> FlirEmerald
        PenVerdict.MARGINAL -> TacticalAmber
        PenVerdict.RICOCHET -> AlertCrimson
        PenVerdict.NONE -> if (hud.opticsMode == OpticsMode.FLIR_THERMAL) FlirEmerald else Color(0xDDFFFFFF)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f

            if (hud.opticsMode != OpticsMode.THIRD_PERSON) {
                val frameColor = if (hud.opticsMode == OpticsMode.FLIR_THERMAL) FlirEmerald.copy(alpha = 0.65f) else TacticalAmber.copy(alpha = 0.55f)
                val r = min(size.width, size.height) * 0.40f
                drawCircle(color = frameColor, radius = r, center = Offset(cx, cy), style = Stroke(width = 2.5f))
                drawLine(frameColor, Offset(cx - r, cy), Offset(cx - 26f, cy), 1.8f)
                drawLine(frameColor, Offset(cx + 26f, cy), Offset(cx + r, cy), 1.8f)
                drawLine(frameColor, Offset(cx, cy - r * 0.7f), Offset(cx, cy - 26f), 1.8f)
                drawLine(frameColor, Offset(cx, cy + 26f), Offset(cx, cy + r * 0.75f), 1.8f)
                for (i in 1..3) {
                    val yOff = cy + i * 28f
                    val halfW = 16f - i * 3f
                    drawLine(frameColor, Offset(cx - halfW, yOff), Offset(cx + halfW, yOff), 1.6f)
                }
            }

            // Directional Incoming Hit Indicator Arc around Reticle
            if (hud.lastHitIndicatorAlpha > 0.04f) {
                val arcRadius = 56.dp.toPx()
                val startAngle = -90f - hud.lastHitRelAngleDeg - 26f
                drawArc(
                    color = AlertCrimson.copy(alpha = hud.lastHitIndicatorAlpha),
                    startAngle = startAngle,
                    sweepAngle = 52f,
                    useCenter = false,
                    topLeft = Offset(cx - arcRadius, cy - arcRadius),
                    size = Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            drawCircle(
                color = reticleColor.copy(alpha = 0.35f),
                radius = 22.dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(width = 2f)
            )
            drawArc(
                color = if (hud.reloadProgress >= 0.99f) FlirEmerald else TacticalAmber,
                startAngle = -90f,
                sweepAngle = 360f * hud.reloadProgress,
                useCenter = false,
                topLeft = Offset(cx - 22.dp.toPx(), cy - 22.dp.toPx()),
                size = Size(44.dp.toPx(), 44.dp.toPx()),
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )
            drawCircle(color = reticleColor, radius = 3.dp.toPx(), center = Offset(cx, cy))
            drawLine(reticleColor, Offset(cx - 34f, cy), Offset(cx - 12f, cy), 2.2f)
            drawLine(reticleColor, Offset(cx + 12f, cy), Offset(cx + 34f, cy), 2.2f)
            drawLine(reticleColor, Offset(cx, cy + 12f), Offset(cx, cy + 28f), 2.2f)
        }

        Column(
            modifier = Modifier.padding(top = 98.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "LRF ${hud.rangeMeters}M",
                    style = MaterialTheme.typography.labelSmall,
                    color = reticleColor
                )
                if (hud.penVerdict != PenVerdict.NONE) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = hud.penVerdict.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = reticleColor
                    )
                }
            }
            hud.aimTargetName?.let { name ->
                Spacer(Modifier.height(3.dp))
                Surface(
                    color = Color(0xBB0B0E12),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(name, style = MaterialTheme.typography.labelSmall, color = AlertCrimson)
                        Box(
                            modifier = Modifier
                                .width(76.dp)
                                .height(4.dp)
                                .background(Color(0x44FFFFFF))
                        ) {
                            Box(
                                modifier = Modifier
                                    .width((76f * hud.aimTargetHpRatio).dp)
                                    .height(4.dp)
                                    .background(AlertCrimson)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Top-Right Tactical Minimap Radar using exact world-to-turret basis projection.
 */
@Composable
fun TacticalMinimapRadar(
    hud: HudTelemetrySnapshot,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(104.dp)
            .clip(CircleShape)
            .background(Color(0xAA0B0E12))
            .border(1.5.dp, FlirEmerald.copy(alpha = 0.65f), CircleShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val rad = size.minDimension * 0.45f

            drawCircle(FlirEmerald.copy(alpha = 0.25f), rad * 0.5f, c, style = Stroke(1f))
            drawCircle(FlirEmerald.copy(alpha = 0.25f), rad, c, style = Stroke(1f))
            drawLine(FlirEmerald.copy(alpha = 0.18f), Offset(c.x - rad, c.y), Offset(c.x + rad, c.y), 1f)
            drawLine(FlirEmerald.copy(alpha = 0.18f), Offset(c.x, c.y - rad), Offset(c.x, c.y + rad), 1f)

            // Exact right-handed basis: forward = (sin(yaw), cos(yaw)), right = (-cos(yaw), sin(yaw))
            val yawRad = hud.turretYawDeg * Math3D.DEG_TO_RAD
            val fwdX = sin(yawRad)
            val fwdZ = cos(yawRad)
            val rightX = -cos(yawRad)
            val rightZ = sin(yawRad)

            fun toRadar(rx: Float, rz: Float): Offset {
                val forwardAmt = rx * fwdX + rz * fwdZ
                val rightAmt = rx * rightX + rz * rightZ
                return Offset(
                    x = (c.x + rightAmt * rad).coerceIn(c.x - rad, c.x + rad),
                    y = (c.y - forwardAmt * rad).coerceIn(c.y - rad, c.y + rad)
                )
            }

            // FOV cone pointing UP (turret direction)
            val conePath = Path().apply {
                moveTo(c.x, c.y)
                lineTo(c.x - rad * 0.38f, c.y - rad * 0.88f)
                lineTo(c.x + rad * 0.38f, c.y - rad * 0.88f)
                close()
            }
            drawPath(conePath, color = FlirEmerald.copy(alpha = 0.10f))

            for (st in hud.minimapStructures) {
                val p = toRadar(st.relX, st.relZ)
                drawRect(
                    color = if (st.isObjective) TacticalAmber else Color(0x887A8896),
                    topLeft = Offset(p.x - 2.5f, p.y - 2.5f),
                    size = Size(5f, 5f)
                )
            }

            for (h in hud.minimapHideouts) {
                val p = toRadar(h.relX, h.relZ)
                drawRect(
                    color = FlirEmerald.copy(alpha = 0.85f),
                    topLeft = Offset(p.x - 4f, p.y - 4f),
                    size = Size(8f, 8f),
                    style = Stroke(width = 1.6f)
                )
            }

            for (e in hud.minimapEnemies) {
                if (!e.isAlive) continue
                val p = toRadar(e.relX, e.relZ)
                drawCircle(color = AlertCrimson, radius = 4.dp.toPx(), center = p)
            }

            val hullRelDeg = Math3D.normalizeAngleDeg(hud.hullYawDeg - hud.turretYawDeg)
            rotate(degrees = -hullRelDeg, pivot = c) {
                val path = Path().apply {
                    moveTo(c.x, c.y - 7.dp.toPx())
                    lineTo(c.x - 5.dp.toPx(), c.y + 6.dp.toPx())
                    lineTo(c.x + 5.dp.toPx(), c.y + 6.dp.toPx())
                    close()
                }
                drawPath(path, color = FlirEmerald)
            }
        }
    }
}

/**
 * Hull Orientation & 4-Zone Directional Armor Integrity Schematic.
 */
@Composable
fun ArmorSchematicWidget(
    hud: HudTelemetrySnapshot,
    modifier: Modifier = Modifier
) {
    fun zoneColor(integrity: Float): Color = when {
        integrity > 0.72f -> FlirEmerald
        integrity > 0.45f -> TacticalAmber
        else -> AlertCrimson
    }

    Surface(
        modifier = modifier,
        color = Color(0xAA0B0E12),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(modifier = Modifier.size(44.dp)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val relHull = Math3D.normalizeAngleDeg(hud.hullYawDeg - hud.turretYawDeg)
                rotate(degrees = -relHull, pivot = c) {
                    val hw = 10.dp.toPx()
                    val hh = 15.dp.toPx()
                    drawLine(zoneColor(hud.frontArmorIntegrity), Offset(c.x - hw, c.y - hh), Offset(c.x + hw, c.y - hh), 4f)
                    drawLine(zoneColor(hud.rearArmorIntegrity), Offset(c.x - hw, c.y + hh), Offset(c.x + hw, c.y + hh), 4f)
                    drawLine(zoneColor(hud.leftArmorIntegrity), Offset(c.x - hw, c.y - hh), Offset(c.x - hw, c.y + hh), 4f)
                    drawLine(zoneColor(hud.rightArmorIntegrity), Offset(c.x + hw, c.y - hh), Offset(c.x + hw, c.y + hh), 4f)
                }
                drawCircle(Color.White, radius = 4.dp.toPx(), center = c)
                drawLine(Color.White, c, Offset(c.x, c.y - 16.dp.toPx()), 2.5f)
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = "HP ${hud.hp}/${hud.maxHp}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (hud.hp > hud.maxHp * 0.35f) FlirEmerald else AlertCrimson
                )
                Text(
                    text = "${hud.speedKph} KPH",
                    style = MaterialTheme.typography.labelSmall,
                    color = TacticalAmber
                )
            }
        }
    }
}
