package com.example.engine

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLSurfaceView
import android.view.InputDevice
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.abs

@SuppressLint("ClickableViewAccessibility")
@Composable
fun StudioGLView(
    sceneState: StudioSceneState,
    moveX: Float = 0f,
    moveZ: Float = 0f,
    sprint: Boolean = false,
    jumpTrigger: Int = 0,
    onStationChanged: (StudioStation) -> Unit = {},
    modifier: Modifier = Modifier,
    onStudioTapped: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnTap by rememberUpdatedState(onStudioTapped)
    val currentOnStation by rememberUpdatedState(onStationChanged)
    val renderer = remember {
        StudioRenderer().also { r ->
            r.onStationChanged = { station -> currentOnStation(station) }
        }
    }
    val glView = remember {
        StudioSurfaceView(context, renderer) { currentOnTap() }
    }

    LaunchedEffect(sceneState) {
        renderer.updateState(sceneState)
    }

    LaunchedEffect(moveX, moveZ, sprint) {
        renderer.setMoveInput(moveX, moveZ, sprint)
    }

    LaunchedEffect(jumpTrigger) {
        if (jumpTrigger > 0) {
            renderer.triggerJump()
        }
    }

    DisposableEffect(lifecycleOwner, glView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glView.onPause()
        }
    }

    AndroidView(
        factory = { glView },
        modifier = modifier
    )
}

@SuppressLint("ViewConstructor")
private class StudioSurfaceView(
    context: Context,
    private val studioRenderer: StudioRenderer,
    private val onTap: () -> Unit
) : GLSurfaceView(context) {

    private var lastX = 0f
    private var lastY = 0f
    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val zoomChange = (1f - detector.scaleFactor) * 4.5f
                studioRenderer.addZoomDelta(zoomChange)
                return true
            }
        }
    )

    init {
        setEGLContextClientVersion(2)
        setRenderer(studioRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
        preserveEGLContextOnPause = true
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_SCROLL &&
            (event.source and InputDevice.SOURCE_CLASS_POINTER) != 0
        ) {
            val vScroll = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
            if (vScroll != 0f) {
                studioRenderer.addZoomDelta(-vScroll * 0.65f)
                return true
            }
        }
        return super.onGenericMotionEvent(event)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x
                lastY = event.y
                downX = event.x
                downY = event.y
                downTime = System.currentTimeMillis()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress) {
                    val dx = event.x - lastX
                    val dy = event.y - lastY
                    studioRenderer.addOrbitDelta(dx, dy)
                }
                lastX = event.x
                lastY = event.y
                return true
            }
            MotionEvent.ACTION_UP -> {
                val moved = abs(event.x - downX) + abs(event.y - downY)
                val duration = System.currentTimeMillis() - downTime
                if (moved < 24f && duration < 300L) {
                    studioRenderer.triggerLocalPulse()
                    onTap()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
