package com.example.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.model.GameConfig
import com.example.model.PlayButtonTier
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

data class StudioSceneState(
    val studioTier: Int = 0,
    val cameraLevel: Int = 1,
    val micLevel: Int = 0,
    val pcLevel: Int = 1,
    val lightingLevel: Int = 0,
    val aiEditors: Int = 0,
    val subscribers: Long = 0L,
    val avatarColorHex: Int = 0x00E5FF,
    val diamondCrownUnlocked: Boolean = false,
    val isVisiting: Boolean = false,
    val visitorAvatarColorHex: Int = 0xFF2E93,
    val trendingActive: Boolean = false,
    val pulseTimestampMs: Long = 0L
)

enum class StudioStation { NONE, CAMERA, DESK, TROPHIES }

class StudioRenderer : GLSurfaceView.Renderer {

    private var program = 0
    private var aPositionLoc = 0
    private var aNormalLoc = 0
    private var aColorLoc = 0
    private var aEmissiveLoc = 0
    private var uMvpLoc = 0
    private var uModelLoc = 0
    private var uLightDirLoc = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)

    @Volatile
    private var targetState = StudioSceneState()
    private var lastBuiltState: StudioSceneState? = null
    private var staticMesh: BuiltMesh? = null

    @Volatile
    private var userOrbitYaw = 0f

    @Volatile
    private var userOrbitPitch = 0f

    @Volatile
    private var userZoomOffset = 0f

    @Volatile
    private var pulseBoost = 0f

    @Volatile
    private var lastPulseSeenMs = 0L

    // Walkable 3D player state!
    @Volatile
    private var moveX = 0f

    @Volatile
    private var moveZ = 0f

    @Volatile
    private var isSprinting = false

    @Volatile
    private var pendingJump = false

    private var playerX = -0.35f
    private var playerY = 0f
    private var playerZ = 0.95f
    private var playerVelY = 0f
    private var playerYawDeg = 0f
    private var walkPhase = 0f
    private var lastReportedStation = StudioStation.NONE

    var onStationChanged: ((StudioStation) -> Unit)? = null

    private var startTimeMs = System.currentTimeMillis()
    private var lastFrameMs = startTimeMs

    fun updateState(state: StudioSceneState) {
        if (state.pulseTimestampMs != lastPulseSeenMs && state.pulseTimestampMs > 0L) {
            lastPulseSeenMs = state.pulseTimestampMs
            pulseBoost = 1f
        }
        targetState = state
    }

    fun setMoveInput(x: Float, z: Float, sprint: Boolean = false) {
        moveX = x.coerceIn(-1f, 1f)
        moveZ = z.coerceIn(-1f, 1f)
        isSprinting = sprint
    }

    fun triggerJump() {
        pendingJump = true
    }

    fun addOrbitDelta(dx: Float, dy: Float) {
        userOrbitYaw = (userOrbitYaw + dx * 0.22f).coerceIn(-48f, 48f)
        userOrbitPitch = (userOrbitPitch + dy * 0.14f).coerceIn(-10f, 22f)
    }

    fun addZoomDelta(delta: Float) {
        userZoomOffset = (userZoomOffset + delta).coerceIn(-2.8f, 3.6f)
    }

    fun triggerLocalPulse() {
        pulseBoost = 1f
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glClearColor(0.055f, 0.042f, 0.125f, 1f)

        val vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vertexShader)
        GLES20.glAttachShader(program, fragmentShader)
        GLES20.glLinkProgram(program)

        aPositionLoc = GLES20.glGetAttribLocation(program, "aPosition")
        aNormalLoc = GLES20.glGetAttribLocation(program, "aNormal")
        aColorLoc = GLES20.glGetAttribLocation(program, "aColor")
        aEmissiveLoc = GLES20.glGetAttribLocation(program, "aEmissive")
        uMvpLoc = GLES20.glGetUniformLocation(program, "uMvpMatrix")
        uModelLoc = GLES20.glGetUniformLocation(program, "uModelMatrix")
        uLightDirLoc = GLES20.glGetUniformLocation(program, "uLightDir")

        startTimeMs = System.currentTimeMillis()
        lastFrameMs = startTimeMs
        lastBuiltState = null
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val ratio = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 44f, ratio, 0.5f, 45f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.currentTimeMillis()
        val dt = ((now - lastFrameMs).coerceIn(1L, 80L)) / 1000f
        lastFrameMs = now
        val elapsed = (now - startTimeMs) / 1000f

        pulseBoost = (pulseBoost - dt * 3.4f).coerceAtLeast(0f)

        val state = targetState
        val tier = state.studioTier.coerceIn(0, 3)
        val halfW = (when (tier) { 0 -> 5.4f; 1 -> 6.4f; 2 -> 7.4f; else -> 8.6f }) * 0.5f
        val halfD = (when (tier) { 0 -> 4.6f; 1 -> 5.4f; 2 -> 6.2f; else -> 7.0f }) * 0.5f

        // --- Update playable 3D character movement & jump physics ---
        val speed = if (isSprinting) 4.4f else 2.8f
        val inputLenSq = moveX * moveX + moveZ * moveZ
        val moving = inputLenSq > 0.01f
        if (moving) {
            val invLen = 1f / kotlin.math.sqrt(inputLenSq.toDouble()).toFloat().coerceAtLeast(1f)
            val vx = moveX * invLen * speed
            val vz = moveZ * invLen * speed
            playerX = (playerX + vx * dt).coerceIn(-halfW + 0.72f, halfW - 0.65f)
            playerZ = (playerZ + vz * dt).coerceIn(-halfD + 0.95f, halfD - 0.55f)
            playerYawDeg = Math.toDegrees(kotlin.math.atan2(vx.toDouble(), vz.toDouble())).toFloat()
            walkPhase += dt * (if (isSprinting) 15f else 10.5f)
        }

        if (pendingJump && playerY <= 0.01f) {
            playerVelY = 5.4f
            pendingJump = false
        } else {
            pendingJump = false
        }
        if (playerY > 0f || playerVelY > 0f) {
            playerY += playerVelY * dt
            playerVelY -= 14.5f * dt
            if (playerY <= 0f) {
                playerY = 0f
                playerVelY = 0f
            }
        }

        // Check nearest interactive station pad
        val distCam = kotlin.math.hypot((playerX - 1.38f).toDouble(), (playerZ - 1.35f).toDouble())
        val distDesk = kotlin.math.hypot((playerX + 0.25f).toDouble(), (playerZ - 0.45f).toDouble())
        val distWall = kotlin.math.hypot(playerX.toDouble(), (playerZ + halfD - 1.05f).toDouble())
        val nearest = when {
            distCam < 1.05 -> StudioStation.CAMERA
            distDesk < 1.05 -> StudioStation.DESK
            distWall < 1.25 -> StudioStation.TROPHIES
            else -> StudioStation.NONE
        }
        if (nearest != lastReportedStation) {
            lastReportedStation = nearest
            onStationChanged?.invoke(nearest)
        }

        when (tier) {
            0 -> GLES20.glClearColor(0.055f, 0.045f, 0.135f, 1f)
            1 -> GLES20.glClearColor(0.045f, 0.065f, 0.145f, 1f)
            2 -> GLES20.glClearColor(0.065f, 0.038f, 0.165f, 1f)
            else -> GLES20.glClearColor(0.095f, 0.052f, 0.195f, 1f)
        }
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val stateKey = state.copy(pulseTimestampMs = 0L)
        if (staticMesh == null || lastBuiltState != stateKey) {
            staticMesh = buildStaticStudioMesh(stateKey)
            lastBuiltState = stateKey
        }

        // Smooth camera orbit gently tracks the walkable player + mouse zoom!
        val idleYaw = if (moving) 0f else sin(elapsed * 0.45f) * 3.0f
        val yawRad = Math.toRadians((userOrbitYaw + idleYaw + 20f).toDouble())
        val pitchRad = Math.toRadians((userOrbitPitch + 24f).toDouble())
        val baseDist = if (tier >= 3) 8.6f else if (tier >= 2) 7.7f else 6.8f
        val dist = (baseDist + userZoomOffset - pulseBoost * 0.42f).coerceIn(3.6f, 13.0f)
        val lookX = playerX * 0.35f
        val lookZ = playerZ * 0.35f - 0.25f
        val camX = (lookX + sin(yawRad) * cos(pitchRad) * dist).toFloat()
        val camY = (sin(pitchRad) * dist + 1.5f).toFloat()
        val camZ = (lookZ + cos(yawRad) * cos(pitchRad) * dist).toFloat()

        Matrix.setLookAtM(
            viewMatrix, 0,
            camX, camY, camZ,
            lookX, 1.25f, lookZ,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glUseProgram(program)
        GLES20.glUniform3f(uLightDirLoc, 0.45f, 0.85f, 0.65f)

        // Draw static studio room + gear + Play Button Wall
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        staticMesh?.let { drawMesh(it) }

        // Draw glowing floor interaction pads + AI bots + floating sparkles
        val dynamicBuilder = StudioMeshBuilder(6144)
        val ringPulse = 0.03f + sin(elapsed * 4.5f) * 0.025f
        dynamicBuilder.addFloorRingY(1.38f, 0.045f, 1.35f, 0.38f, 0.48f + ringPulse, 14, 0x00E5FF, emissive = if (nearest == StudioStation.CAMERA) 1.0f else 0.7f)
        dynamicBuilder.addFloorRingY(-0.25f, 0.045f, 0.45f, 0.38f, 0.48f + ringPulse, 14, 0x00E676, emissive = if (nearest == StudioStation.DESK) 1.0f else 0.7f)

        // Spawn visiting host avatar when visiting another creator's studio
        if (state.isVisiting) {
            dynamicBuilder.addCreatorAvatar(
                x = 0.85f,
                y = 0.0f,
                z = 0.65f,
                shirtColor = state.avatarColorHex and 0xFFFFFF,
                hasCrown = state.diamondCrownUnlocked || state.subscribers >= GameConfig.ONE_BILLION,
                isWaving = true,
                headBob = sin(elapsed * 4.5f + 1.1f) * 0.035f
            )
        }

        // Spawn up to 3 floating AI Video Editor Bots
        val visibleBots = state.aiEditors.coerceIn(0, 3)
        for (i in 0 until visibleBots) {
            val angle = elapsed * 0.75f + i * 2.09f
            val bx = when (i) {
                0 -> 1.55f
                1 -> -1.85f
                else -> 0.55f
            } + cos(angle) * 0.16f
            val bz = when (i) {
                0 -> -0.25f
                1 -> -0.15f
                else -> 1.15f
            } + sin(angle) * 0.16f
            val by = 1.65f + i * 0.18f
            dynamicBuilder.addEditorBot(bx, by, bz, sin(elapsed * 3.5f + i * 1.4f) * 0.12f)
        }

        // Animated floating neon sparkles / particles
        val hasCrown = state.diamondCrownUnlocked || state.subscribers >= GameConfig.ONE_BILLION
        val particleCount = when {
            hasCrown || state.trendingActive -> 14
            pulseBoost > 0.1f -> 10
            tier >= 2 -> 6
            else -> 3
        }
        val colors = intArrayOf(0x00E5FF, 0xFFD600, 0xFF2E93, 0x00E676, 0xB388FF)
        for (p in 0 until particleCount) {
            val seed = p * 1.73f
            val px = sin(elapsed * 0.8f + seed * 2.1f) * 2.3f
            val py = ((elapsed * (0.65f + (p % 3) * 0.25f) + seed) % 3.6f) + 0.5f
            val pz = cos(elapsed * 0.65f + seed * 1.7f) * 1.9f
            val sz = 0.065f + pulseBoost * 0.045f
            dynamicBuilder.addBox(px, py, pz, sz, sz, sz, colors[p % colors.size], emissive = 1.0f)
        }
        drawMesh(dynamicBuilder.build())

        // Draw our articulated, walkable 3D PLAYER with its own rotated model matrix!
        val playerBuilder = StudioMeshBuilder(2048)
        val walkSwing = if (moving && playerY <= 0.05f) sin(walkPhase) else 0f
        val avatarBob = (if (moving) kotlin.math.abs(sin(walkPhase)) * 0.05f else sin(elapsed * 3.8f) * 0.03f) + pulseBoost * 0.12f
        val myShirt = if (state.isVisiting) state.visitorAvatarColorHex else state.avatarColorHex
        playerBuilder.addCreatorAvatar(
            x = 0f,
            y = 0f,
            z = 0f,
            shirtColor = myShirt and 0xFFFFFF,
            hasCrown = hasCrown && !state.isVisiting,
            isWaving = pulseBoost > 0.25f || playerY > 0.1f,
            headBob = avatarBob,
            walkSwing = walkSwing
        )
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, playerX, playerY, playerZ)
        Matrix.rotateM(modelMatrix, 0, playerYawDeg, 0f, 1f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        drawMesh(playerBuilder.build())
    }

    private fun drawMesh(mesh: BuiltMesh) {
        if (mesh.vertexCount <= 0) return
        val buf = mesh.buffer
        buf.position(0)
        GLES20.glEnableVertexAttribArray(aPositionLoc)
        GLES20.glVertexAttribPointer(aPositionLoc, 3, GLES20.GL_FLOAT, false, StudioMeshBuilder.STRIDE_BYTES, buf)

        buf.position(3)
        GLES20.glEnableVertexAttribArray(aNormalLoc)
        GLES20.glVertexAttribPointer(aNormalLoc, 3, GLES20.GL_FLOAT, false, StudioMeshBuilder.STRIDE_BYTES, buf)

        buf.position(6)
        GLES20.glEnableVertexAttribArray(aColorLoc)
        GLES20.glVertexAttribPointer(aColorLoc, 4, GLES20.GL_FLOAT, false, StudioMeshBuilder.STRIDE_BYTES, buf)

        buf.position(10)
        GLES20.glEnableVertexAttribArray(aEmissiveLoc)
        GLES20.glVertexAttribPointer(aEmissiveLoc, 1, GLES20.GL_FLOAT, false, StudioMeshBuilder.STRIDE_BYTES, buf)

        GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)

        GLES20.glDisableVertexAttribArray(aPositionLoc)
        GLES20.glDisableVertexAttribArray(aNormalLoc)
        GLES20.glDisableVertexAttribArray(aColorLoc)
        GLES20.glDisableVertexAttribArray(aEmissiveLoc)
    }

    private fun buildStaticStudioMesh(state: StudioSceneState): BuiltMesh {
        val m = StudioMeshBuilder(24576)
        val tier = state.studioTier.coerceIn(0, 3)

        // Room base dimensions grow with each studio tier
        val roomW = when (tier) { 0 -> 5.4f; 1 -> 6.4f; 2 -> 7.4f; else -> 8.6f }
        val roomD = when (tier) { 0 -> 4.6f; 1 -> 5.4f; 2 -> 6.2f; else -> 7.0f }
        val wallH = when (tier) { 0 -> 3.2f; 1 -> 3.5f; 2 -> 3.9f; else -> 4.3f }

        val floorColor = when (tier) {
            0 -> 0x6D4C41 // Warm wood bedroom
            1 -> 0x3E4658 // Garage concrete
            2 -> 0x262044 // Dark sleek loft
            else -> 0xE8EAF6 // Glossy marble mansion
        }
        val trimColor = when (tier) {
            0 -> 0x3E2E52
            1 -> 0x00E5FF
            2 -> 0xFF2E93
            else -> 0xFFD600
        }
        val wallBackColor = when (tier) {
            0 -> 0x2A2350
            1 -> 0x273046
            2 -> 0x1D163C
            else -> 0x251D4A
        }
        val wallSideColor = when (tier) {
            0 -> 0x211B40
            1 -> 0x1F273B
            2 -> 0x171130
            else -> 0x1E173D
        }

        val halfW = roomW * 0.5f
        val halfD = roomD * 0.5f

        // Floor slab + outer base rim
        m.addBox(0f, -0.18f, 0f, roomW, 0.36f, roomD, floorColor)
        m.addBox(0f, -0.28f, 0f, roomW + 0.24f, 0.16f, roomD + 0.24f, trimColor, emissive = if (tier >= 1) 0.5f else 0f)

        // Back wall (-Z) & Left wall (-X) so diorama stays open on front/right!
        m.addBox(0f, wallH * 0.5f, -halfD + 0.12f, roomW, wallH, 0.24f, wallBackColor)
        m.addBox(-halfW + 0.12f, wallH * 0.5f, 0f, 0.24f, wallH, roomD, wallSideColor)

        // Rug under desk
        val rugColor = when (tier) {
            0 -> 0x4C3D8F
            1 -> 0x194D61
            2 -> 0x3A1956
            else -> 0x3F2B70
        }
        m.addBox(0f, 0.02f, 0.2f, 3.6f, 0.04f, 2.6f, rugColor)
        if (tier >= 2 || state.lightingLevel >= 2) {
            m.addBox(0f, 0.03f, 1.48f, 3.6f, 0.04f, 0.07f, 0x00E5FF, emissive = 0.85f)
            m.addBox(0f, 0.03f, -1.08f, 3.6f, 0.04f, 0.07f, 0xFF2E93, emissive = 0.85f)
        }

        // Tier-specific set dressing
        when (tier) {
            0 -> {
                // Cozy Tiny Bedroom: Bed on far left
                m.addBox(-1.95f, 0.28f, 0.55f, 1.15f, 0.38f, 2.0f, 0x4E342E)
                m.addBox(-1.95f, 0.50f, 0.55f, 1.05f, 0.20f, 1.88f, 0xEDE7F6)
                m.addBox(-1.95f, 0.53f, 0.88f, 1.06f, 0.18f, 1.15f, 0xFF2E93)
                m.addBox(-1.95f, 0.64f, -0.15f, 0.72f, 0.16f, 0.42f, 0x00E5FF)
                // Night window on left wall
                m.addBox(-halfW + 0.26f, 1.85f, -0.35f, 0.08f, 1.15f, 1.35f, 0x10183B, emissive = 0.25f)
                m.addBox(-halfW + 0.30f, 1.85f, -0.35f, 0.05f, 1.24f, 0.07f, 0x4E342E)
            }
            1 -> {
                // Garage Studio: garage door slats on left wall + acoustic foam panels
                for (i in 0..4) {
                    m.addBox(-halfW + 0.26f, 0.55f + i * 0.48f, 0.2f, 0.08f, 0.38f, 2.5f, 0x52607D)
                }
                for (ix in 0..2) {
                    m.addBox(-2.2f + ix * 0.55f, 2.3f, -halfD + 0.27f, 0.40f, 0.40f, 0.06f, 0x1C2133)
                }
                m.addBox(0f, wallH - 0.12f, -halfD + 0.28f, roomW - 0.4f, 0.10f, 0.10f, 0x00E5FF, emissive = 1.0f)
            }
            2 -> {
                // Pro Creator Loft: Skyline window, LED hexagons, plush couch
                m.addBox(-halfW + 0.26f, 2.0f, 0.1f, 0.10f, 2.1f, 3.6f, 0x142A5E, emissive = 0.4f)
                m.addBox(-halfW + 0.30f, 1.45f, -0.9f, 0.05f, 0.7f, 0.35f, 0xFFD600, emissive = 0.8f)
                m.addBox(-halfW + 0.30f, 1.60f, 0.0f, 0.05f, 1.0f, 0.45f, 0x00E5FF, emissive = 0.7f)
                m.addBox(-halfW + 0.30f, 1.38f, 1.0f, 0.05f, 0.6f, 0.32f, 0xFF2E93, emissive = 0.8f)
                // Creator lounge couch
                m.addBox(-2.45f, 0.34f, 0.9f, 1.0f, 0.45f, 1.9f, 0x311B92)
                m.addBox(-2.82f, 0.68f, 0.9f, 0.28f, 0.62f, 1.9f, 0x4527A0)
                // Neon strips
                m.addBox(0f, wallH - 0.14f, -halfD + 0.28f, roomW - 0.4f, 0.11f, 0.11f, 0xFF2E93, emissive = 1.0f)
                m.addBox(-halfW + 0.28f, wallH - 0.14f, 0f, 0.11f, 0.11f, roomD - 0.4f, 0x00E5FF, emissive = 1.0f)
            }
            else -> {
                // Mega Mansion & Private Jet Studio!
                // Gold-trimmed marble pillars
                m.addBox(-halfW + 0.4f, wallH * 0.5f, -halfD + 0.4f, 0.34f, wallH, 0.34f, 0xFFD600, emissive = 0.45f)
                m.addBox(halfW - 0.4f, wallH * 0.5f, -halfD + 0.4f, 0.34f, wallH, 0.34f, 0xFFD600, emissive = 0.45f)
                // Huge sky window framing a sleek stylized Private Jet wing!
                m.addBox(-halfW + 0.26f, 2.2f, 0f, 0.08f, 2.4f, 4.4f, 0x1A2B6D, emissive = 0.35f)
                // Private Jet fuselage & gold stripe outside the left window
                m.addBox(-halfW - 0.85f, 2.15f, -0.3f, 0.85f, 0.72f, 2.8f, 0xF5F7FF, emissive = 0.25f)
                m.addBox(-halfW - 0.85f, 2.15f, -0.3f, 0.88f, 0.12f, 2.8f, 0xFFD600, emissive = 0.7f)
                m.addBox(-halfW - 0.85f, 2.65f, -1.45f, 0.12f, 0.82f, 0.65f, 0xF5F7FF, emissive = 0.2f)
                m.addBox(-halfW - 1.55f, 2.0f, -0.1f, 1.8f, 0.10f, 0.85f, 0xDCE4F5, emissive = 0.15f)
                // Trophy Pedestal for the Golden Play Button & 1B Diamond Crown room
                m.addCylinder(2.55f, 0.55f, -1.35f, 0.52f, 1.1f, 10, 0xFFFFFF, emissive = 0.15f)
                m.addCylinder(2.55f, 1.14f, -1.35f, 0.58f, 0.08f, 10, 0xFFD600, emissive = 0.8f)
                m.addPlayButtonPlaque(2.55f, 1.62f, -1.35f, 0.74f, 0.54f, 0xFFD600, 0xFFC400, emissive = 0.75f)
                // Gold ceiling trim glow
                m.addBox(0f, wallH - 0.14f, -halfD + 0.28f, roomW - 0.4f, 0.12f, 0.12f, 0xFFD600, emissive = 1.0f)
                m.addBox(-halfW + 0.28f, wallH - 0.14f, 0f, 0.12f, 0.12f, roomD - 0.4f, 0x00E5FF, emissive = 1.0f)
            }
        }

        // --- Studio Desk & Editing Station ---
        val deskColor = when (state.pcLevel) {
            1 -> 0x795548
            2 -> 0x2F354B
            3 -> 0x1E2236
            4 -> 0x1A1E32
            else -> 0x121526
        }
        val deskW = if (state.pcLevel >= 3) 2.75f else 2.25f
        m.addBox(0f, 0.78f, -0.55f, deskW, 0.11f, 1.05f, deskColor)
        m.addBox(-deskW * 0.44f, 0.39f, -0.55f, 0.14f, 0.78f, 0.92f, 0x1A1F33)
        m.addBox(deskW * 0.44f, 0.39f, -0.55f, 0.14f, 0.78f, 0.92f, 0x1A1F33)
        if (state.pcLevel >= 3) {
            // RGB desk edge
            m.addBox(0f, 0.79f, -0.02f, deskW, 0.05f, 0.04f, 0x00E5FF, emissive = 1.0f)
        }

        // --- Gaming Chair ---
        m.addBox(-0.35f, 0.42f, 0.55f, 0.68f, 0.12f, 0.66f, 0x262B45)
        m.addBox(-0.35f, 0.18f, 0.55f, 0.14f, 0.40f, 0.14f, 0x141724)
        m.addBox(-0.35f, 0.88f, 0.82f, 0.66f, 0.86f, 0.14f, state.avatarColorHex and 0xFFFFFF, emissive = 0.25f)

        // --- PC Monitors (scales up from Laptop -> Dual -> Triple RGB Rig -> Quantum Tower) ---
        when {
            state.pcLevel == 1 -> {
                m.addBox(-0.25f, 0.86f, -0.45f, 0.52f, 0.04f, 0.36f, 0x3D455C)
                m.addBox(-0.25f, 1.05f, -0.62f, 0.52f, 0.34f, 0.04f, 0x00E5FF, emissive = 0.65f)
            }
            state.pcLevel == 2 -> {
                m.addBox(-0.52f, 1.18f, -0.72f, 0.74f, 0.44f, 0.06f, 0x171A29)
                m.addBox(-0.52f, 1.18f, -0.68f, 0.66f, 0.36f, 0.02f, 0x00E5FF, emissive = 0.85f)
                m.addBox(0.28f, 1.18f, -0.72f, 0.74f, 0.44f, 0.06f, 0x171A29)
                m.addBox(0.28f, 1.18f, -0.68f, 0.66f, 0.36f, 0.02f, 0xFF2E93, emissive = 0.85f)
            }
            else -> {
                // Triple glowing creator monitors + RGB PC Tower!
                m.addBox(-0.88f, 1.24f, -0.68f, 0.68f, 0.44f, 0.06f, 0x121526)
                m.addBox(-0.88f, 1.24f, -0.64f, 0.60f, 0.36f, 0.02f, 0x00E5FF, emissive = 0.9f)
                m.addBox(-0.12f, 1.26f, -0.78f, 0.82f, 0.50f, 0.06f, 0x121526)
                m.addBox(-0.12f, 1.26f, -0.74f, 0.74f, 0.42f, 0.02f, 0x00E676, emissive = 0.95f)
                m.addBox(0.64f, 1.24f, -0.68f, 0.68f, 0.44f, 0.06f, 0x121526)
                m.addBox(0.64f, 1.24f, -0.64f, 0.60f, 0.36f, 0.02f, 0xFF2E93, emissive = 0.9f)
                // RGB Gaming Tower
                m.addBox(1.06f, 1.15f, -0.52f, 0.38f, 0.62f, 0.52f, 0x16192B)
                m.addBox(1.06f, 1.15f, -0.25f, 0.26f, 0.48f, 0.03f, if (state.pcLevel >= 5) 0xFFD600 else 0x00E5FF, emissive = 1.0f)
            }
        }

        // Keyboard
        m.addBox(-0.25f, 0.86f, -0.26f, 0.62f, 0.03f, 0.22f, 0x22263A)
        if (state.pcLevel >= 2) {
            m.addBox(-0.25f, 0.88f, -0.26f, 0.56f, 0.02f, 0.16f, 0xFF2E93, emissive = 0.65f)
        }

        // --- Microphone Upgrade ---
        if (state.micLevel >= 1) {
            val micColor = when (state.micLevel) {
                1 -> 0xB0BEC5
                2 -> 0x455A64
                3 -> 0x00E5FF
                4 -> 0xFF2E93
                else -> 0xFFD600
            }
            m.addBox(-0.92f, 1.05f, -0.18f, 0.06f, 0.48f, 0.06f, 0x283044)
            m.addBox(-0.78f, 1.25f, -0.12f, 0.34f, 0.05f, 0.05f, 0x283044)
            m.addCylinder(-0.62f, 1.18f, -0.08f, 0.09f, 0.22f, 8, micColor, emissive = if (state.micLevel >= 3) 0.7f else 0.15f)
        }

        // --- Camera Tripod ---
        val camX = 1.38f
        val camZ = 0.92f
        m.addCylinder(camX, 0.58f, camZ, 0.045f, 1.15f, 6, 0x262C42)
        m.addBox(camX, 0.06f, camZ, 0.42f, 0.06f, 0.42f, 0x1A1E2E)
        val camSize = 0.16f + state.cameraLevel * 0.05f
        val camColor = when (state.cameraLevel) {
            1 -> 0x78909C
            2 -> 0x263238
            3 -> 0x00E5FF
            4 -> 0xB388FF
            else -> 0xFFD600
        }
        m.addBox(camX, 1.22f, camZ, camSize, camSize * 0.78f, camSize * 1.1f, camColor, emissive = if (state.cameraLevel >= 3) 0.45f else 0.1f)
        // Blinking red REC tally light
        m.addBox(camX - camSize * 0.3f, 1.22f + camSize * 0.45f, camZ - camSize * 0.2f, 0.07f, 0.07f, 0.07f, 0xFF3D57, emissive = 1.0f)

        // --- Lighting Upgrades (Ring Light + Softboxes + Cyber Wall Panels) ---
        if (state.lightingLevel >= 1) {
            m.addCylinder(-1.32f, 0.75f, 0.55f, 0.04f, 1.5f, 6, 0x2A3248)
            m.addRingZ(-1.32f, 1.66f, 0.55f, 0.22f, 0.32f, 0.06f, 14, 0xFFFDE7, emissive = 1.0f)
        }
        if (state.lightingLevel >= 2) {
            m.addBox(-halfW + 0.27f, 1.4f, -1.6f, 0.06f, 1.8f, 0.09f, 0x00E5FF, emissive = 1.0f)
            m.addBox(1.8f, 1.5f, -halfD + 0.27f, 0.09f, 1.8f, 0.06f, 0xFF2E93, emissive = 1.0f)
        }
        if (state.lightingLevel >= 3) {
            // Softbox studio light
            m.addCylinder(1.85f, 0.85f, -0.85f, 0.04f, 1.7f, 6, 0x283044)
            m.addBox(1.85f, 1.72f, -0.85f, 0.55f, 0.55f, 0.22f, 0xFFFFFF, emissive = 0.95f)
        }
        if (state.lightingLevel >= 4) {
            // Cyber glowing wall panels
            for (i in 0..2) {
                val pColor = if (i % 2 == 0) 0x00E5FF else 0xB388FF
                m.addBox(-2.1f + i * 0.65f, 2.75f, -halfD + 0.27f, 0.42f, 0.36f, 0.05f, pColor, emissive = 0.95f)
            }
        }

        // --- PLAY BUTTON WALL (physically spawns as subs cross each milestone!) ---
        val wallZ = -halfD + 0.28f
        val plaques = listOf(
            Triple(PlayButtonTier.SILVER, 0xCFD8DC, 0xECEFF1),
            Triple(PlayButtonTier.GOLD, 0xFFB300, 0xFFD600),
            Triple(PlayButtonTier.DIAMOND, 0x00B8D4, 0x84FFFF),
            Triple(PlayButtonTier.RED_DIAMOND, 0xD50000, 0xFF1744),
            Triple(PlayButtonTier.GALAXY, 0x6200EA, 0xD500F9)
        )
        val plaqueY = if (tier >= 2) 2.55f else 2.25f
        val startX = -1.48f
        val gap = 0.74f
        plaques.forEachIndexed { idx, (btn, frameCol, innerCol) ->
            val unlocked = state.subscribers >= btn.requiredSubs
            val px = startX + idx * gap
            if (unlocked) {
                m.addPlayButtonPlaque(px, plaqueY, wallZ, 0.58f, 0.42f, frameCol, innerCol, emissive = 0.75f)
            } else {
                // Subtle empty wall mount silhouette showing players what they're grinding for!
                m.addBox(px, plaqueY, wallZ, 0.50f, 0.35f, 0.03f, 0x16122E, emissive = 0.05f)
            }
        }

        return m.build()
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec4 aColor;
            attribute float aEmissive;
            varying vec3 vNormal;
            varying vec4 vColor;
            varying float vEmissive;
            void main() {
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
                vNormal = mat3(uModelMatrix) * aNormal;
                vColor = aColor;
                vEmissive = aEmissive;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uLightDir;
            varying vec3 vNormal;
            varying vec4 vColor;
            varying float vEmissive;
            void main() {
                vec3 n = normalize(vNormal);
                vec3 l = normalize(uLightDir);
                float diff = max(dot(n, l), 0.0);
                float hemi = n.y * 0.16 + 0.18;
                float shade = mix(0.46 + diff * 0.54 + hemi * 0.45, 1.15, vEmissive);
                gl_FragColor = vec4(clamp(vColor.rgb * shade, 0.0, 1.0), vColor.a);
            }
        """
    }
}
