package com.example.engine

import android.opengl.GLES30
import com.example.model.TheaterBiome
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * VAO-backed GPU mesh for OpenGL ES 3.0.
 * Attribute locations (0=aPos, 1=aNorm, 2=aTint) are bound once at upload time
 * so every draw call is a single glBindVertexArray + glDrawArrays.
 */
class GpuMesh(
    val vaoId: Int,
    val vboId: Int,
    val vertexCount: Int,
    val drawMode: Int = GLES30.GL_TRIANGLES
) {
    fun bindAndDraw(posLoc: Int, normLoc: Int, tintLoc: Int) {
        GLES30.glBindVertexArray(vaoId)
        GLES30.glDrawArrays(drawMode, 0, vertexCount)
        GLES30.glBindVertexArray(0)
    }

    fun release() {
        GLES30.glDeleteVertexArrays(1, intArrayOf(vaoId), 0)
        GLES30.glDeleteBuffers(1, intArrayOf(vboId), 0)
    }
}

class MeshLibrary {
    val cube: GpuMesh = uploadVertices(buildCubeVertices())
    val bevelCube: GpuMesh = uploadVertices(buildBevelCubeVertices())
    val wedge: GpuMesh = uploadVertices(buildWedgeVertices())
    val cylinder: GpuMesh = uploadVertices(buildCylinderVertices(16))
    val cone: GpuMesh = uploadVertices(buildConeVertices(12))
    val sphere: GpuMesh = uploadVertices(buildSphereVertices(10, 12))
    val disc: GpuMesh = uploadVertices(buildDiscVertices(16))
    val skyDome: GpuMesh = uploadVertices(buildSkyDomeVertices(8, 20))
    val hangarFloor: GpuMesh = uploadVertices(buildHangarFloorVertices())

    var terrain: GpuMesh? = null
        private set

    fun rebuildTerrain(biome: TheaterBiome, seed: Int) {
        terrain?.release()
        terrain = uploadVertices(buildTerrainVertices(biome, seed))
    }

    fun releaseAll() {
        cube.release()
        bevelCube.release()
        wedge.release()
        cylinder.release()
        cone.release()
        sphere.release()
        disc.release()
        skyDome.release()
        hangarFloor.release()
        terrain?.release()
        terrain = null
    }

    private fun uploadVertices(data: FloatArray): GpuMesh {
        val vaos = IntArray(1)
        val vbos = IntArray(1)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(1, vbos, 0)
        val vao = vaos[0]
        val vbo = vbos[0]

        val fb = ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        fb.put(data).position(0)

        GLES30.glBindVertexArray(vao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, data.size * 4, fb, GLES30.GL_STATIC_DRAW)

        val stride = 9 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 3, GLES30.GL_FLOAT, false, stride, 6 * 4)

        GLES30.glBindVertexArray(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        return GpuMesh(vao, vbo, data.size / 9)
    }

    private fun MutableList<Float>.pushVert(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float = 1f, g: Float = 1f, b: Float = 1f
    ) {
        add(x); add(y); add(z)
        add(nx); add(ny); add(nz)
        add(r); add(g); add(b)
    }

    private fun MutableList<Float>.pushTri(
        a: Vec3, b: Vec3, c: Vec3,
        tr: Float = 1f, tg: Float = 1f, tb: Float = 1f
    ) {
        val n = (b - a).cross(c - a).normalized()
        pushVert(a.x, a.y, a.z, n.x, n.y, n.z, tr, tg, tb)
        pushVert(b.x, b.y, b.z, n.x, n.y, n.z, tr, tg, tb)
        pushVert(c.x, c.y, c.z, n.x, n.y, n.z, tr, tg, tb)
    }

    private fun MutableList<Float>.pushQuad(
        a: Vec3, b: Vec3, c: Vec3, d: Vec3,
        tr: Float = 1f, tg: Float = 1f, tb: Float = 1f
    ) {
        pushTri(a, b, c, tr, tg, tb)
        pushTri(a, c, d, tr, tg, tb)
    }

    private fun buildCubeVertices(): FloatArray {
        val out = ArrayList<Float>(36 * 9)
        val h = 0.5f
        val p000 = Vec3(-h, -h, -h)
        val p001 = Vec3(-h, -h, h)
        val p010 = Vec3(-h, h, -h)
        val p011 = Vec3(-h, h, h)
        val p100 = Vec3(h, -h, -h)
        val p101 = Vec3(h, -h, h)
        val p110 = Vec3(h, h, -h)
        val p111 = Vec3(h, h, h)

        out.pushQuad(p001, p101, p111, p011, 1.0f, 1.0f, 1.0f)
        out.pushQuad(p100, p000, p010, p110, 0.92f, 0.92f, 0.92f)
        out.pushQuad(p000, p001, p011, p010, 0.95f, 0.95f, 0.95f)
        out.pushQuad(p101, p100, p110, p111, 0.95f, 0.95f, 0.95f)
        out.pushQuad(p011, p111, p110, p010, 1.05f, 1.05f, 1.05f)
        out.pushQuad(p000, p100, p101, p001, 0.72f, 0.72f, 0.72f)
        return out.toFloatArray()
    }

    /**
     * Sloped/tapered armored turret & hull block with angled upper sidewalls for realistic MBT silhouettes.
     */
    private fun buildBevelCubeVertices(): FloatArray {
        val out = ArrayList<Float>(36 * 9)
        val hb = 0.5f
        val ht = 0.39f
        val b00 = Vec3(-hb, -hb, -hb)
        val b01 = Vec3(-hb, -hb, hb)
        val b10 = Vec3(hb, -hb, -hb)
        val b11 = Vec3(hb, -hb, hb)
        val t00 = Vec3(-ht, hb, -ht)
        val t01 = Vec3(-ht, hb, ht)
        val t10 = Vec3(ht, hb, -ht)
        val t11 = Vec3(ht, hb, ht)

        out.pushQuad(b01, b11, t11, t01, 1.02f, 1.02f, 1.02f)
        out.pushQuad(b10, b00, t00, t10, 0.90f, 0.90f, 0.90f)
        out.pushQuad(b00, b01, t01, t00, 0.96f, 0.96f, 0.96f)
        out.pushQuad(b11, b10, t10, t11, 0.96f, 0.96f, 0.96f)
        out.pushQuad(t01, t11, t10, t00, 1.06f, 1.06f, 1.06f)
        out.pushQuad(b00, b10, b11, b01, 0.72f, 0.72f, 0.72f)
        return out.toFloatArray()
    }

    private fun buildWedgeVertices(): FloatArray {
        val out = ArrayList<Float>(24 * 9)
        val h = 0.5f
        val bL = Vec3(-h, -h, -h)
        val bR = Vec3(h, -h, -h)
        val tL = Vec3(-h, h, -h)
        val tR = Vec3(h, h, -h)
        val fL = Vec3(-h, -h, h)
        val fR = Vec3(h, -h, h)

        out.pushQuad(fL, fR, tR, tL, 1.04f, 1.04f, 1.04f)
        out.pushQuad(bR, bL, tL, tR, 0.9f, 0.9f, 0.9f)
        out.pushQuad(bL, bR, fR, fL, 0.75f, 0.75f, 0.75f)
        out.pushTri(bL, fL, tL, 0.95f, 0.95f, 0.95f)
        out.pushTri(fR, bR, tR, 0.95f, 0.95f, 0.95f)
        return out.toFloatArray()
    }

    private fun buildCylinderVertices(segments: Int): FloatArray {
        val out = ArrayList<Float>(segments * 12 * 9)
        val r = 0.5f
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)

            val b0 = Vec3(c0 * r, -0.5f, s0 * r)
            val b1 = Vec3(c1 * r, -0.5f, s1 * r)
            val t0 = Vec3(c0 * r, 0.5f, s0 * r)
            val t1 = Vec3(c1 * r, 0.5f, s1 * r)

            out.pushVert(b0.x, b0.y, b0.z, c0, 0f, s0)
            out.pushVert(b1.x, b1.y, b1.z, c1, 0f, s1)
            out.pushVert(t1.x, t1.y, t1.z, c1, 0f, s1)

            out.pushVert(b0.x, b0.y, b0.z, c0, 0f, s0)
            out.pushVert(t1.x, t1.y, t1.z, c1, 0f, s1)
            out.pushVert(t0.x, t0.y, t0.z, c0, 0f, s0)

            out.pushVert(0f, 0.5f, 0f, 0f, 1f, 0f, 1.04f, 1.04f, 1.04f)
            out.pushVert(t1.x, t1.y, t1.z, 0f, 1f, 0f, 1.04f, 1.04f, 1.04f)
            out.pushVert(t0.x, t0.y, t0.z, 0f, 1f, 0f, 1.04f, 1.04f, 1.04f)

            out.pushVert(0f, -0.5f, 0f, 0f, -1f, 0f, 0.78f, 0.78f, 0.78f)
            out.pushVert(b0.x, b0.y, b0.z, 0f, -1f, 0f, 0.78f, 0.78f, 0.78f)
            out.pushVert(b1.x, b1.y, b1.z, 0f, -1f, 0f, 0.78f, 0.78f, 0.78f)
        }
        return out.toFloatArray()
    }

    private fun buildConeVertices(segments: Int): FloatArray {
        val out = ArrayList<Float>(segments * 6 * 9)
        val r = 0.5f
        val tip = Vec3(0f, 0.5f, 0f)
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            val b0 = Vec3(cos(a0) * r, -0.5f, sin(a0) * r)
            val b1 = Vec3(cos(a1) * r, -0.5f, sin(a1) * r)
            out.pushTri(b0, b1, tip)
            out.pushTri(Vec3(0f, -0.5f, 0f), b0, b1, 0.75f, 0.75f, 0.75f)
        }
        return out.toFloatArray()
    }

    private fun buildSphereVertices(stacks: Int, slices: Int): FloatArray {
        val out = ArrayList<Float>(stacks * slices * 6 * 9)
        val r = 0.5f
        for (i in 0 until stacks) {
            val phi0 = -PI.toFloat() / 2f + (i.toFloat() / stacks) * PI.toFloat()
            val phi1 = -PI.toFloat() / 2f + ((i + 1).toFloat() / stacks) * PI.toFloat()
            for (j in 0 until slices) {
                val th0 = (j.toFloat() / slices) * 2f * PI.toFloat()
                val th1 = ((j + 1).toFloat() / slices) * 2f * PI.toFloat()

                val v00 = Vec3(cos(phi0) * cos(th0), sin(phi0), cos(phi0) * sin(th0))
                val v10 = Vec3(cos(phi1) * cos(th0), sin(phi1), cos(phi1) * sin(th0))
                val v11 = Vec3(cos(phi1) * cos(th1), sin(phi1), cos(phi1) * sin(th1))
                val v01 = Vec3(cos(phi0) * cos(th1), sin(phi0), cos(phi0) * sin(th1))

                out.pushVert(v00.x * r, v00.y * r, v00.z * r, v00.x, v00.y, v00.z)
                out.pushVert(v10.x * r, v10.y * r, v10.z * r, v10.x, v10.y, v10.z)
                out.pushVert(v11.x * r, v11.y * r, v11.z * r, v11.x, v11.y, v11.z)

                out.pushVert(v00.x * r, v00.y * r, v00.z * r, v00.x, v00.y, v00.z)
                out.pushVert(v11.x * r, v11.y * r, v11.z * r, v11.x, v11.y, v11.z)
                out.pushVert(v01.x * r, v01.y * r, v01.z * r, v01.x, v01.y, v01.z)
            }
        }
        return out.toFloatArray()
    }

    /**
     * Inverted hemisphere sky dome with zenith-to-horizon brightness gradient.
     */
    private fun buildSkyDomeVertices(stacks: Int, slices: Int): FloatArray {
        val out = ArrayList<Float>(stacks * slices * 6 * 9)
        for (i in 0 until stacks) {
            val phi0 = (i.toFloat() / stacks) * (PI.toFloat() * 0.5f)
            val phi1 = ((i + 1).toFloat() / stacks) * (PI.toFloat() * 0.5f)
            val tint0 = 1.15f - (i.toFloat() / stacks) * 0.45f
            val tint1 = 1.15f - ((i + 1).toFloat() / stacks) * 0.45f
            for (j in 0 until slices) {
                val th0 = (j.toFloat() / slices) * 2f * PI.toFloat()
                val th1 = ((j + 1).toFloat() / slices) * 2f * PI.toFloat()

                val v00 = Vec3(cos(phi0) * cos(th0), sin(phi0), cos(phi0) * sin(th0))
                val v10 = Vec3(cos(phi1) * cos(th0), sin(phi1), cos(phi1) * sin(th0))
                val v11 = Vec3(cos(phi1) * cos(th1), sin(phi1), cos(phi1) * sin(th1))
                val v01 = Vec3(cos(phi0) * cos(th1), sin(phi0), cos(phi0) * sin(th1))

                // Inside winding so front faces point inward
                out.pushVert(v00.x, v00.y, v00.z, 0f, 1f, 0f, tint0, tint0, tint0)
                out.pushVert(v11.x, v11.y, v11.z, 0f, 1f, 0f, tint1, tint1, tint1)
                out.pushVert(v10.x, v10.y, v10.z, 0f, 1f, 0f, tint1, tint1, tint1)

                out.pushVert(v00.x, v00.y, v00.z, 0f, 1f, 0f, tint0, tint0, tint0)
                out.pushVert(v01.x, v01.y, v01.z, 0f, 1f, 0f, tint0, tint0, tint0)
                out.pushVert(v11.x, v11.y, v11.z, 0f, 1f, 0f, tint1, tint1, tint1)
            }
        }
        return out.toFloatArray()
    }

    private fun buildDiscVertices(segments: Int): FloatArray {
        val out = ArrayList<Float>(segments * 3 * 9)
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            out.pushVert(0f, 0f, 0f, 0f, 1f, 0f, 0.25f, 0.24f, 0.23f)
            out.pushVert(cos(a1) * 0.5f, 0f, sin(a1) * 0.5f, 0f, 1f, 0f, 0.55f, 0.52f, 0.48f)
            out.pushVert(cos(a0) * 0.5f, 0f, sin(a0) * 0.5f, 0f, 1f, 0f, 0.55f, 0.52f, 0.48f)
        }
        return out.toFloatArray()
    }

    private fun buildTerrainVertices(biome: TheaterBiome, seed: Int): FloatArray {
        val grid = 64
        val halfSize = 136f
        val step = (halfSize * 2f) / grid
        val out = FloatArray(grid * grid * 6 * 9)
        var idx = 0

        fun putVert(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, r: Float, g: Float, b: Float) {
            out[idx++] = x; out[idx++] = y; out[idx++] = z
            out[idx++] = nx; out[idx++] = ny; out[idx++] = nz
            out[idx++] = r; out[idx++] = g; out[idx++] = b
        }

        fun colorR(x: Float, z: Float, h: Float, ny: Float): Float {
            val slope = (1f - ny).coerceIn(0f, 1f)
            val elevMix = ((h + 4f) / 14f).coerceIn(0f, 1f)
            val blend = (elevMix * 0.55f + slope * 1.4f).coerceIn(0f, 1f)
            var r = biome.groundLowRgb[0] * (1f - blend) + biome.groundHighRgb[0] * blend
            if ((biome == TheaterBiome.URBAN_RUINS || biome == TheaterBiome.NIGHT_AIRBASE) && (abs(x) < 6.5f || abs(z) < 6.5f)) r *= 0.62f
            val grain = (sin(x * 0.35f) * cos(z * 0.35f)) * 0.04f
            return (r + grain).coerceIn(0.05f, 1f)
        }

        fun colorG(x: Float, z: Float, h: Float, ny: Float): Float {
            val slope = (1f - ny).coerceIn(0f, 1f)
            val elevMix = ((h + 4f) / 14f).coerceIn(0f, 1f)
            val blend = (elevMix * 0.55f + slope * 1.4f).coerceIn(0f, 1f)
            var g = biome.groundLowRgb[1] * (1f - blend) + biome.groundHighRgb[1] * blend
            if ((biome == TheaterBiome.URBAN_RUINS || biome == TheaterBiome.NIGHT_AIRBASE) && (abs(x) < 6.5f || abs(z) < 6.5f)) g *= 0.64f
            val grain = (sin(x * 0.35f) * cos(z * 0.35f)) * 0.04f
            return (g + grain).coerceIn(0.05f, 1f)
        }

        fun colorB(x: Float, z: Float, h: Float, ny: Float): Float {
            val slope = (1f - ny).coerceIn(0f, 1f)
            val elevMix = ((h + 4f) / 14f).coerceIn(0f, 1f)
            val blend = (elevMix * 0.55f + slope * 1.4f).coerceIn(0f, 1f)
            var b = biome.groundLowRgb[2] * (1f - blend) + biome.groundHighRgb[2] * blend
            if ((biome == TheaterBiome.URBAN_RUINS || biome == TheaterBiome.NIGHT_AIRBASE) && (abs(x) < 6.5f || abs(z) < 6.5f)) b *= 0.68f
            val grain = (sin(x * 0.35f) * cos(z * 0.35f)) * 0.04f
            return (b + grain).coerceIn(0.05f, 1f)
        }

        for (ix in 0 until grid) {
            val x0 = -halfSize + ix * step
            val x1 = x0 + step
            for (iz in 0 until grid) {
                val z0 = -halfSize + iz * step
                val z1 = z0 + step

                val h00 = Math3D.sampleTerrainHeight(x0, z0, biome.terrainAmplitude, seed)
                val h10 = Math3D.sampleTerrainHeight(x1, z0, biome.terrainAmplitude, seed)
                val h01 = Math3D.sampleTerrainHeight(x0, z1, biome.terrainAmplitude, seed)
                val h11 = Math3D.sampleTerrainHeight(x1, z1, biome.terrainAmplitude, seed)

                val n00 = Math3D.sampleTerrainNormal(x0, z0, biome.terrainAmplitude, seed)
                val n10 = Math3D.sampleTerrainNormal(x1, z0, biome.terrainAmplitude, seed)
                val n01 = Math3D.sampleTerrainNormal(x0, z1, biome.terrainAmplitude, seed)
                val n11 = Math3D.sampleTerrainNormal(x1, z1, biome.terrainAmplitude, seed)

                val r00 = colorR(x0, z0, h00, n00.y); val g00 = colorG(x0, z0, h00, n00.y); val b00 = colorB(x0, z0, h00, n00.y)
                val r10 = colorR(x1, z0, h10, n10.y); val g10 = colorG(x1, z0, h10, n10.y); val b10 = colorB(x1, z0, h10, n10.y)
                val r01 = colorR(x0, z1, h01, n01.y); val g01 = colorG(x0, z1, h01, n01.y); val b01 = colorB(x0, z1, h01, n01.y)
                val r11 = colorR(x1, z1, h11, n11.y); val g11 = colorG(x1, z1, h11, n11.y); val b11 = colorB(x1, z1, h11, n11.y)

                putVert(x0, h00, z0, n00.x, n00.y, n00.z, r00, g00, b00)
                putVert(x0, h01, z1, n01.x, n01.y, n01.z, r01, g01, b01)
                putVert(x1, h11, z1, n11.x, n11.y, n11.z, r11, g11, b11)

                putVert(x0, h00, z0, n00.x, n00.y, n00.z, r00, g00, b00)
                putVert(x1, h11, z1, n11.x, n11.y, n11.z, r11, g11, b11)
                putVert(x1, h10, z0, n10.x, n10.y, n10.z, r10, g10, b10)
            }
        }
        return out
    }

    private fun buildHangarFloorVertices(): FloatArray {
        val grid = 22
        val half = 22f
        val step = (half * 2f) / grid
        val out = ArrayList<Float>(grid * grid * 6 * 9)
        for (ix in 0 until grid) {
            val x0 = -half + ix * step
            val x1 = x0 + step
            for (iz in 0 until grid) {
                val z0 = -half + iz * step
                val z1 = z0 + step
                val cx = (x0 + x1) * 0.5f
                val cz = (z0 + z1) * 0.5f
                val d = sqrt(cx * cx + cz * cz)
                val isRing = abs(d - 6.8f) < 0.7f
                val checker = ((ix + iz) % 2 == 0)
                val r = if (isRing) 0.55f else if (checker) 0.14f else 0.11f
                val g = if (isRing) 0.40f else if (checker) 0.16f else 0.13f
                val b = if (isRing) 0.18f else if (checker) 0.19f else 0.16f

                out.pushVert(x0, 0f, z0, 0f, 1f, 0f, r, g, b)
                out.pushVert(x0, 0f, z1, 0f, 1f, 0f, r, g, b)
                out.pushVert(x1, 0f, z1, 0f, 1f, 0f, r, g, b)
                out.pushVert(x0, 0f, z0, 0f, 1f, 0f, r, g, b)
                out.pushVert(x1, 0f, z1, 0f, 1f, 0f, r, g, b)
                out.pushVert(x1, 0f, z0, 0f, 1f, 0f, r, g, b)
            }
        }
        return out.toFloatArray()
    }
}
