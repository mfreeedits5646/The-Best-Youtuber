package com.example.engine

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight procedural low-poly mesh builder with per-vertex position (3),
 * normal (3), color (4), and emissive strength (1) => 11 floats per vertex.
 * Optimized for crisp faceted Roblox-style lighting on budget Android GPUs.
 */
class StudioMeshBuilder(initialFloats: Int = 16384) {
    private var data = FloatArray(initialFloats)
    private var count = 0

    private fun ensureCapacity(extra: Int) {
        if (count + extra > data.size) {
            var newSize = data.size * 2
            while (newSize < count + extra) newSize *= 2
            data = data.copyOf(newSize)
        }
    }

    private fun pushVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float, a: Float = 1f,
        emissive: Float = 0f
    ) {
        ensureCapacity(STRIDE_FLOATS)
        data[count++] = x
        data[count++] = y
        data[count++] = z
        data[count++] = nx
        data[count++] = ny
        data[count++] = nz
        data[count++] = r
        data[count++] = g
        data[count++] = b
        data[count++] = a
        data[count++] = emissive
    }

    fun addQuad(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        color: Int,
        emissive: Float = 0f
    ) {
        val r = ((color ushr 16) and 0xFF) / 255f
        val g = ((color ushr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        pushVertex(x0, y0, z0, nx, ny, nz, r, g, b, 1f, emissive)
        pushVertex(x1, y1, z1, nx, ny, nz, r, g, b, 1f, emissive)
        pushVertex(x2, y2, z2, nx, ny, nz, r, g, b, 1f, emissive)

        pushVertex(x0, y0, z0, nx, ny, nz, r, g, b, 1f, emissive)
        pushVertex(x2, y2, z2, nx, ny, nz, r, g, b, 1f, emissive)
        pushVertex(x3, y3, z3, nx, ny, nz, r, g, b, 1f, emissive)
    }

    fun addTri(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        nx: Float, ny: Float, nz: Float,
        color: Int,
        emissive: Float = 0f
    ) {
        val r = ((color ushr 16) and 0xFF) / 255f
        val g = ((color ushr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        pushVertex(x0, y0, z0, nx, ny, nz, r, g, b, 1f, emissive)
        pushVertex(x1, y1, z1, nx, ny, nz, r, g, b, 1f, emissive)
        pushVertex(x2, y2, z2, nx, ny, nz, r, g, b, 1f, emissive)
    }

    /**
     * Adds an axis-aligned solid box centered at (cx, cy, cz) with full size (sx, sy, sz).
     */
    fun addBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        color: Int,
        emissive: Float = 0f
    ) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz

        // Front (+Z)
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f, color, emissive)
        // Back (-Z)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f, color, emissive)
        // Right (+X)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f, color, emissive)
        // Left (-X)
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f, color, emissive)
        // Top (+Y)
        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 0f, color, emissive)
        // Bottom (-Y)
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, -1f, 0f, color, emissive)
    }

    /**
     * Adds a low-poly vertical cylinder centered at (cx, cy, cz).
     */
    fun addCylinder(
        cx: Float, cy: Float, cz: Float,
        radius: Float, height: Float,
        segments: Int,
        color: Int,
        emissive: Float = 0f
    ) {
        val hy = height * 0.5f
        val step = (2.0 * Math.PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val x0 = cx + c0 * radius; val z0 = cz + s0 * radius
            val x1 = cx + c1 * radius; val z1 = cz + s1 * radius
            val nx = (c0 + c1) * 0.5f
            val nz = (s0 + s1) * 0.5f
            addQuad(x0, cy - hy, z0, x1, cy - hy, z1, x1, cy + hy, z1, x0, cy + hy, z0, nx, 0f, nz, color, emissive)
            addTri(cx, cy + hy, cz, x0, cy + hy, z0, x1, cy + hy, z1, 0f, 1f, 0f, color, emissive)
        }
    }

    /**
     * Adds a luminous hollow ring facing +Z (studio ring light!).
     */
    fun addRingZ(
        cx: Float, cy: Float, cz: Float,
        innerR: Float, outerR: Float, depth: Float,
        segments: Int,
        color: Int,
        emissive: Float = 0.85f
    ) {
        val hz = depth * 0.5f
        val step = (2.0 * Math.PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val ix0 = cx + c0 * innerR; val iy0 = cy + s0 * innerR
            val ox0 = cx + c0 * outerR; val oy0 = cy + s0 * outerR
            val ix1 = cx + c1 * innerR; val iy1 = cy + s1 * innerR
            val ox1 = cx + c1 * outerR; val oy1 = cy + s1 * outerR
            // Front face
            addQuad(ix0, iy0, cz + hz, ox0, oy0, cz + hz, ox1, oy1, cz + hz, ix1, iy1, cz + hz, 0f, 0f, 1f, color, emissive)
            // Back face
            addQuad(ox0, oy0, cz - hz, ix0, iy0, cz - hz, ix1, iy1, cz - hz, ox1, oy1, cz - hz, 0f, 0f, -1f, color, emissive)
            // Outer rim
            addQuad(ox0, oy0, cz + hz, ox0, oy0, cz - hz, ox1, oy1, cz - hz, ox1, oy1, cz + hz, c0, s0, 0f, color, emissive)
        }
    }

    /**
     * Adds a Play Button trophy plaque mounted flat against the back wall facing +Z.
     */
    fun addPlayButtonPlaque(
        cx: Float, cy: Float, cz: Float,
        width: Float, height: Float,
        frameColor: Int,
        innerColor: Int,
        emissive: Float
    ) {
        // Outer metallic/gem bezel
        addBox(cx, cy, cz, width, height, 0.08f, frameColor, emissive * 0.6f)
        // Inner face panel slightly forward
        addBox(cx, cy, cz + 0.03f, width * 0.84f, height * 0.78f, 0.05f, innerColor, emissive)
        // Iconic right-pointing Play Triangle extruded slightly forward
        val tw = width * 0.24f
        val th = height * 0.26f
        val tz = cz + 0.072f
        addTri(
            cx - tw * 0.55f, cy - th * 0.6f, tz,
            cx + tw * 0.75f, cy, tz,
            cx - tw * 0.55f, cy + th * 0.6f, tz,
            0f, 0f, 1f,
            0xFFFFFF,
            emissive = 0.85f
        )
    }

    /**
     * Adds a luminous flat ring on the studio floor (y-up) to mark interactive stations.
     */
    fun addFloorRingY(
        cx: Float, cy: Float, cz: Float,
        innerR: Float, outerR: Float,
        segments: Int,
        color: Int,
        emissive: Float = 0.9f
    ) {
        val step = (2.0 * Math.PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            addQuad(
                cx + c0 * innerR, cy, cz + s0 * innerR,
                cx + c0 * outerR, cy, cz + s0 * outerR,
                cx + c1 * outerR, cy, cz + s1 * outerR,
                cx + c1 * innerR, cy, cz + s1 * innerR,
                0f, 1f, 0f,
                color, emissive
            )
        }
    }

    /**
     * Adds a chunky low-poly Roblox-style creator character standing/walking near (x, y, z)
     * with swing animations for legs & arms when moving.
     */
    fun addCreatorAvatar(
        x: Float, y: Float, z: Float,
        shirtColor: Int,
        hasCrown: Boolean,
        isWaving: Boolean,
        headBob: Float = 0f,
        walkSwing: Float = 0f
    ) {
        val pantsColor = 0x22263A
        val skinColor = 0xF5C99D
        val hairColor = 0x2D1B14
        val shoeColor = 0x161926

        val legSwing = walkSwing * 0.22f
        val armSwing = -walkSwing * 0.20f

        // Legs (swing opposite each other while walking!)
        addBox(x - 0.14f, y + 0.22f, z + legSwing, 0.22f, 0.44f, 0.24f, pantsColor)
        addBox(x + 0.14f, y + 0.22f, z - legSwing, 0.22f, 0.44f, 0.24f, pantsColor)
        addBox(x - 0.14f, y + 0.05f, z + 0.04f + legSwing, 0.23f, 0.1f, 0.30f, shoeColor)
        addBox(x + 0.14f, y + 0.05f, z + 0.04f - legSwing, 0.23f, 0.1f, 0.30f, shoeColor)

        // Torso
        addBox(x, y + 0.72f, z, 0.54f, 0.58f, 0.30f, shirtColor, emissive = 0.16f)
        // Hoodie stripe
        addBox(x, y + 0.72f, z + 0.155f, 0.16f, 0.34f, 0.03f, 0xFFFFFF, emissive = 0.25f)

        // Arms
        addBox(x - 0.38f, y + 0.74f, z + 0.06f + armSwing, 0.20f, 0.50f, 0.22f, shirtColor, emissive = 0.10f)
        addBox(x - 0.38f, y + 0.46f, z + 0.10f + armSwing, 0.18f, 0.16f, 0.20f, skinColor)
        if (isWaving) {
            addBox(x + 0.39f, y + 0.96f, z + 0.08f, 0.20f, 0.52f, 0.22f, shirtColor, emissive = 0.10f)
            addBox(x + 0.39f, y + 1.24f, z + 0.10f, 0.19f, 0.16f, 0.20f, skinColor)
        } else {
            addBox(x + 0.38f, y + 0.74f, z + 0.06f - armSwing, 0.20f, 0.50f, 0.22f, shirtColor, emissive = 0.10f)
            addBox(x + 0.38f, y + 0.46f, z + 0.10f - armSwing, 0.18f, 0.16f, 0.20f, skinColor)
        }

        // Head
        val hy = y + 1.26f + headBob
        addBox(x, hy, z, 0.46f, 0.44f, 0.42f, skinColor)
        // Eyes (facing local +Z)
        addBox(x - 0.10f, hy + 0.03f, z + 0.215f, 0.07f, 0.09f, 0.02f, 0x111118)
        addBox(x + 0.10f, hy + 0.03f, z + 0.215f, 0.07f, 0.09f, 0.02f, 0x111118)
        // Smile
        addBox(x, hy - 0.09f, z + 0.215f, 0.15f, 0.04f, 0.02f, 0x3A1F24)
        // Stylish blocky hair cap
        addBox(x, hy + 0.23f, z - 0.02f, 0.50f, 0.14f, 0.46f, hairColor)
        addBox(x, hy + 0.10f, z - 0.18f, 0.48f, 0.28f, 0.12f, hairColor)
        // Creator headphones
        addBox(x - 0.25f, hy + 0.02f, z, 0.08f, 0.18f, 0.18f, 0x00E5FF, emissive = 0.65f)
        addBox(x + 0.25f, hy + 0.02f, z, 0.08f, 0.18f, 0.18f, 0x00E5FF, emissive = 0.65f)
        addBox(x, hy + 0.30f, z, 0.52f, 0.06f, 0.10f, 0x22263A)

        // 1B Diamond Crown!
        if (hasCrown) {
            val cy = hy + 0.40f
            addBox(x, cy, z, 0.42f, 0.12f, 0.40f, 0xFFD600, emissive = 0.75f)
            addBox(x, cy + 0.12f, z + 0.15f, 0.11f, 0.18f, 0.11f, 0x00E5FF, emissive = 1.0f)
            addBox(x - 0.14f, cy + 0.09f, z + 0.13f, 0.09f, 0.12f, 0.09f, 0xFFFFFF, emissive = 0.9f)
            addBox(x + 0.14f, cy + 0.09f, z + 0.13f, 0.09f, 0.12f, 0.09f, 0xFFFFFF, emissive = 0.9f)
            addBox(x, cy + 0.09f, z - 0.15f, 0.10f, 0.12f, 0.10f, 0xFF2E93, emissive = 0.9f)
        }
    }

    /**
     * Adds an AI Video Editor Bot NPC (cute hovering neon robot).
     */
    fun addEditorBot(x: Float, y: Float, z: Float, bob: Float) {
        val by = y + bob
        addBox(x, by, z, 0.36f, 0.32f, 0.30f, 0x283254)
        addBox(x, by + 0.02f, z + 0.155f, 0.28f, 0.18f, 0.02f, 0x0B1020)
        // Glowing cyan visor eyes
        addBox(x - 0.07f, by + 0.03f, z + 0.17f, 0.07f, 0.06f, 0.02f, 0x00E5FF, emissive = 1.0f)
        addBox(x + 0.07f, by + 0.03f, z + 0.17f, 0.07f, 0.06f, 0.02f, 0x00E5FF, emissive = 1.0f)
        // Antenna
        addBox(x, by + 0.22f, z, 0.04f, 0.14f, 0.04f, 0x8F9BBF)
        addBox(x, by + 0.31f, z, 0.09f, 0.09f, 0.09f, 0x00E676, emissive = 1.0f)
        // Side thruster pads
        addBox(x - 0.22f, by - 0.02f, z, 0.08f, 0.14f, 0.14f, 0x00E5FF, emissive = 0.6f)
        addBox(x + 0.22f, by - 0.02f, z, 0.08f, 0.14f, 0.14f, 0x00E5FF, emissive = 0.6f)
    }

    fun build(): BuiltMesh {
        val bb = ByteBuffer.allocateDirect(count * 4)
        bb.order(ByteOrder.nativeOrder())
        val fb = bb.asFloatBuffer()
        fb.put(data, 0, count)
        fb.position(0)
        return BuiltMesh(fb, count / STRIDE_FLOATS)
    }

    companion object {
        const val STRIDE_FLOATS = 11
        const val STRIDE_BYTES = STRIDE_FLOATS * 4
    }
}

class BuiltMesh(
    val buffer: FloatBuffer,
    val vertexCount: Int
)
