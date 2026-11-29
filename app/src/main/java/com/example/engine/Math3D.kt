package com.example.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f
) {
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun lengthSq(): Float = x * x + y * y + z * z
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }

    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3): Vec3 = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )
}

object Math3D {
    const val DEG_TO_RAD = (PI / 180.0).toFloat()
    const val RAD_TO_DEG = (180.0 / PI).toFloat()

    fun normalizeAngleDeg(angle: Float): Float {
        var a = angle % 360f
        if (a > 180f) a -= 360f
        if (a < -180f) a += 360f
        return a
    }

    fun moveAngleTowards(currentDeg: Float, targetDeg: Float, maxDeltaDeg: Float): Float {
        val diff = normalizeAngleDeg(targetDeg - currentDeg)
        return when {
            abs(diff) <= maxDeltaDeg -> normalizeAngleDeg(targetDeg)
            diff > 0f -> normalizeAngleDeg(currentDeg + maxDeltaDeg)
            else -> normalizeAngleDeg(currentDeg - maxDeltaDeg)
        }
    }

    fun forwardFromYawPitch(yawDeg: Float, pitchDeg: Float): Vec3 {
        val yaw = yawDeg * DEG_TO_RAD
        val pitch = pitchDeg * DEG_TO_RAD
        val cosP = cos(pitch)
        return Vec3(
            x = sin(yaw) * cosP,
            y = sin(pitch),
            z = cos(yaw) * cosP
        ).normalized()
    }

    fun yawDegFromDir(dx: Float, dz: Float): Float = atan2(dx, dz) * RAD_TO_DEG

    /**
     * Continuous deterministic terrain heightfield for each theater biome.
     * Flattens gently near central roads/combat corridors while raising natural ridges & perimeter walls.
     */
    fun sampleTerrainHeight(x: Float, z: Float, amplitude: Float, seed: Int): Float {
        val s = seed * 0.73f
        val wave1 = sin(x * 0.032f + s) * cos(z * 0.028f - s * 0.5f)
        val wave2 = sin((x * 0.068f - z * 0.055f) + s * 1.4f) * 0.42f
        val ridge = cos(x * 0.018f + z * 0.021f + s) * 0.65f
        val raw = (wave1 + wave2 + ridge) * amplitude * 0.52f

        // Smooth valley flattening near spawn corridor
        val distFromCenter = sqrt(x * x + z * z)
        val perimeterWall = if (distFromCenter > 106f) {
            val edge = (distFromCenter - 106f).coerceAtMost(28f)
            edge * edge * 0.045f
        } else {
            0f
        }
        return raw + perimeterWall
    }

    fun sampleTerrainNormal(x: Float, z: Float, amplitude: Float, seed: Int): Vec3 {
        val eps = 0.8f
        val hL = sampleTerrainHeight(x - eps, z, amplitude, seed)
        val hR = sampleTerrainHeight(x + eps, z, amplitude, seed)
        val hD = sampleTerrainHeight(x, z - eps, amplitude, seed)
        val hU = sampleTerrainHeight(x, z + eps, amplitude, seed)
        return Vec3(hL - hR, 2f * eps, hD - hU).normalized()
    }

    fun clamp(v: Float, minVal: Float, maxVal: Float): Float = v.coerceIn(minVal, maxVal)
}
