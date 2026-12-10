package com.example.core

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.PointF
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.FaceDetector
import android.util.Log
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

private const val MOTION_TAG = "AvatarMotionCapture"

enum class MotionCaptureSource(val badge: String) {
    CAMERA_FACE("CAM FACE LOCK"),
    GYRO_TILT("GYRO + HOLO"),
    TOUCH_AND_AMBIENT("TOUCH + AMBIENT"),
}

@Stable
data class AvatarMotionState(
    val pitchDeg: Float = 0f,
    val yawDeg: Float = 0f,
    val highlightX: Float = 0.5f,
    val highlightY: Float = 0.35f,
    val voicePulse: Float = 0f,
    val source: MotionCaptureSource = MotionCaptureSource.TOUCH_AND_AMBIENT,
    val faceLocked: Boolean = false,
    val cameraEnabled: Boolean = false,
    val hasHardwareSensor: Boolean = false,
    val cameraStatusNote: String? = null,
)

object MotionMath {
    fun clampTilt(deg: Float, maxAbs: Float = 18f): Float = deg.coerceIn(-maxAbs, maxAbs)

    fun lowPass(previous: Float, target: Float, alpha: Float = 0.22f): Float =
        previous + (target - previous) * alpha.coerceIn(0.01f, 1f)

    fun normalizeFaceCenter(
        faceMidX: Float,
        faceMidY: Float,
        frameWidth: Int,
        frameHeight: Int,
        mirrored: Boolean = true,
        maxDeg: Float = 18f,
    ): Pair<Float, Float> {
        if (frameWidth <= 0 || frameHeight <= 0) return 0f to 0f
        val normX = ((faceMidX / frameWidth.toFloat()) - 0.5f) * 2f
        val normY = ((faceMidY / frameHeight.toFloat()) - 0.5f) * 2f
        val yaw = clampTilt((if (mirrored) -normX else normX) * maxDeg, maxDeg)
        val pitch = clampTilt(-normY * (maxDeg * 0.85f), maxDeg)
        return yaw to pitch
    }

    fun isHolographicMode(visualMode: String?): Boolean =
        visualMode != "2D Portrait Frame"
}

@Stable
class AvatarMotionController internal constructor(
    private val onToggleCamera: (Boolean) -> Unit,
    private val onRecenter: () -> Unit,
    private val onTouchOffset: (Float, Float) -> Unit,
    private val onReleaseTouch: () -> Unit,
) {
    fun setCameraTrackingEnabled(enabled: Boolean) = onToggleCamera(enabled)
    fun recenter() = onRecenter()
    fun updateTouchDrag(yawDegDelta: Float, pitchDegDelta: Float) = onTouchOffset(yawDegDelta, pitchDegDelta)
    fun releaseTouchDrag() = onReleaseTouch()
}

val LocalAvatarMotionState = compositionLocalOf { AvatarMotionState() }
val LocalAvatarMotionStateHolder = compositionLocalOf<State<AvatarMotionState>?> { null }
val LocalAvatarMotionController = compositionLocalOf<AvatarMotionController?> { null }

private class GyroTiltMonitor(context: Context) : SensorEventListener {
    private val appContext = context.applicationContext
    @Volatile
    private var sensorManager: SensorManager? = null
    @Volatile
    private var rotationSensor: Sensor? = null
    @Volatile
    private var accelSensor: Sensor? = null
    @Volatile
    private var gyroSensor: Sensor? = null
    @Volatile
    private var sensorsInitialized = false
    @Volatile
    private var registered = false

    private val _hasMotionHardware = MutableStateFlow(false)
    val hasMotionHardwareFlow: StateFlow<Boolean> = _hasMotionHardware.asStateFlow()
    val hasMotionHardware: Boolean get() = _hasMotionHardware.value

    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private var baselinePitchRad: Float? = null
    private var baselineRollRad: Float? = null
    private var gyroYawDeg = 0f
    private var gyroPitchDeg = 0f
    private var lastGyroTimestampNs = 0L
    private var lastEmitMs = 0L

    private val _tilt = MutableStateFlow(0f to 0f)
    val tilt: StateFlow<Pair<Float, Float>> = _tilt.asStateFlow()

    fun ensureInitializedOnWorker() {
        if (sensorsInitialized) return
        val mgr = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rot = mgr?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: mgr?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
        val acc = if (rot == null) mgr?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) else null
        val gyr = if (rot == null && acc == null) mgr?.getDefaultSensor(Sensor.TYPE_GYROSCOPE) else null
        sensorManager = mgr
        rotationSensor = rot
        accelSensor = acc
        gyroSensor = gyr
        sensorsInitialized = true
        _hasMotionHardware.value = rot != null || acc != null || gyr != null
    }

    fun start() {
        if (!sensorsInitialized || registered) return
        val activeSensor = rotationSensor ?: accelSensor ?: gyroSensor ?: return
        registered = sensorManager?.registerListener(this, activeSensor, SensorManager.SENSOR_DELAY_UI) == true
    }

    fun stop() {
        if (registered) {
            sensorManager?.unregisterListener(this)
            registered = false
        }
    }

    private fun emitIfChanged(newYaw: Float, newPitch: Float) {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastEmitMs < 32L) return
        val prev = _tilt.value
        if (abs(newYaw - prev.first) >= 0.35f || abs(newPitch - prev.second) >= 0.35f) {
            lastEmitMs = now
            _tilt.value = newYaw to newPitch
        }
    }

    fun recenter() {
        baselinePitchRad = null
        baselineRollRad = null
        gyroYawDeg = 0f
        gyroPitchDeg = 0f
        _tilt.value = 0f to 0f
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR, Sensor.TYPE_GAME_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                val pitchRad = orientationAngles[1]
                val rollRad = orientationAngles[2]
                if (baselinePitchRad == null || baselineRollRad == null) {
                    baselinePitchRad = pitchRad
                    baselineRollRad = rollRad
                }
                val relPitchDeg = Math.toDegrees((pitchRad - (baselinePitchRad ?: pitchRad)).toDouble()).toFloat()
                val relRollDeg = Math.toDegrees((rollRad - (baselineRollRad ?: rollRad)).toDouble()).toFloat()
                val yaw = MotionMath.clampTilt(relRollDeg * 0.9f)
                val pitch = MotionMath.clampTilt(-relPitchDeg * 0.9f)
                emitIfChanged(
                    MotionMath.lowPass(_tilt.value.first, yaw, 0.28f),
                    MotionMath.lowPass(_tilt.value.second, pitch, 0.28f),
                )
            }
            Sensor.TYPE_ACCELEROMETER -> {
                val ax = event.values[0]
                val ay = event.values[1]
                val az = event.values[2]
                val norm = sqrt(ax * ax + ay * ay + az * az).coerceAtLeast(0.01f)
                val pitchRad = atan2(-ay.toDouble(), az.toDouble()).toFloat()
                val rollRad = atan2(ax.toDouble(), norm.toDouble()).toFloat()
                if (baselinePitchRad == null || baselineRollRad == null) {
                    baselinePitchRad = pitchRad
                    baselineRollRad = rollRad
                }
                val yaw = MotionMath.clampTilt(Math.toDegrees((rollRad - (baselineRollRad ?: rollRad)).toDouble()).toFloat() * 0.8f)
                val pitch = MotionMath.clampTilt(Math.toDegrees((pitchRad - (baselinePitchRad ?: pitchRad)).toDouble()).toFloat() * 0.8f)
                emitIfChanged(
                    MotionMath.lowPass(_tilt.value.first, yaw, 0.22f),
                    MotionMath.lowPass(_tilt.value.second, pitch, 0.22f),
                )
            }
            Sensor.TYPE_GYROSCOPE -> {
                if (lastGyroTimestampNs != 0L) {
                    val dt = (event.timestamp - lastGyroTimestampNs) / 1_000_000_000f
                    if (dt in 0f..0.25f) {
                        gyroPitchDeg = MotionMath.clampTilt(gyroPitchDeg * 0.97f + Math.toDegrees((event.values[0] * dt).toDouble()).toFloat())
                        gyroYawDeg = MotionMath.clampTilt(gyroYawDeg * 0.97f + Math.toDegrees((event.values[1] * dt).toDouble()).toFloat())
                        emitIfChanged(gyroYawDeg, gyroPitchDeg)
                    }
                }
                lastGyroTimestampNs = event.timestamp
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}

private class FrontCameraFaceTracker(private val context: Context) {
    private val appContext = context.applicationContext
    private var executor: ExecutorService? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var lastAnalyzedAtMs = 0L
    private var reusableRgbaBitmap: Bitmap? = null
    private var reusableRgb565Bitmap: Bitmap? = null
    private var faceDetector: FaceDetector? = null
    private var detectorWidth = 0
    private var detectorHeight = 0

    data class FaceTrackingSample(
        val yawDeg: Float = 0f,
        val pitchDeg: Float = 0f,
        val faceLocked: Boolean = false,
        val statusNote: String? = null,
    )

    private val _sample = MutableStateFlow(FaceTrackingSample())
    val sample: StateFlow<FaceTrackingSample> = _sample.asStateFlow()

    fun start(lifecycleOwner: androidx.lifecycle.LifecycleOwner) {
        if (ContextCompat.checkSelfPermission(appContext, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            _sample.value = FaceTrackingSample(statusNote = "Camera permission needed")
            return
        }
        val activeExecutor = executor ?: Executors.newSingleThreadExecutor().also { executor = it }
        val providerFuture = runCatching { ProcessCameraProvider.getInstance(appContext) }.getOrNull() ?: return
        providerFuture.addListener(
            {
                runCatching {
                    val provider = providerFuture.get()
                    cameraProvider = provider
                    if (!provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                        _sample.value = FaceTrackingSample(statusNote = "No front camera detected; using Gyro")
                        return@runCatching
                    }
                    val resolutionSelector = ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(320, 240),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                            )
                        )
                        .build()
                    val analysis = ImageAnalysis.Builder()
                        .setResolutionSelector(resolutionSelector)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        .build()
                    analysis.setAnalyzer(activeExecutor) { imageProxy ->
                        analyzeFrame(imageProxy)
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_FRONT_CAMERA,
                        analysis,
                    )
                    _sample.update { it.copy(statusNote = "Front camera active") }
                }.onFailure { err ->
                    Log.w(MOTION_TAG, "Front camera motion setup failed; using sensor fallback", err)
                    _sample.value = FaceTrackingSample(statusNote = "Camera unavailable; using Gyro")
                }
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    private fun analyzeFrame(imageProxy: ImageProxy) {
        try {
            val now = System.currentTimeMillis()
            if (now - lastAnalyzedAtMs < 75L) return
            lastAnalyzedAtMs = now

            val width = imageProxy.width
            val height = imageProxy.height
            if (width <= 2 || height <= 2) return

            val plane = imageProxy.planes.firstOrNull() ?: return
            val buffer = plane.buffer
            buffer.rewind()
            val rgbaBmp = reusableRgbaBitmap?.takeIf { it.width == width && it.height == height }
                ?: Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
                    reusableRgbaBitmap?.recycle()
                    reusableRgbaBitmap = it
                }
            rgbaBmp.copyPixelsFromBuffer(buffer)

            val rotation = imageProxy.imageInfo.rotationDegrees
            val targetW = if (rotation == 90 || rotation == 270) 120 else 160
            val targetH = if (rotation == 90 || rotation == 270) 160 else 120
            val evenW = targetW and 1.inv()

            val rgb565 = reusableRgb565Bitmap?.takeIf { it.width == evenW && it.height == targetH }
                ?: Bitmap.createBitmap(evenW, targetH, Bitmap.Config.RGB_565).also {
                    reusableRgb565Bitmap?.recycle()
                    reusableRgb565Bitmap = it
                }

            val canvas = Canvas(rgb565)
            val matrix = Matrix().apply {
                postTranslate(-width / 2f, -height / 2f)
                postRotate(rotation.toFloat())
                val scaleX = evenW.toFloat() / if (rotation == 90 || rotation == 270) height.toFloat() else width.toFloat()
                val scaleY = targetH.toFloat() / if (rotation == 90 || rotation == 270) width.toFloat() else height.toFloat()
                postScale(scaleX, scaleY)
                postTranslate(evenW / 2f, targetH / 2f)
            }
            canvas.drawBitmap(rgbaBmp, matrix, null)

            if (faceDetector == null || detectorWidth != evenW || detectorHeight != targetH) {
                faceDetector = FaceDetector(evenW, targetH, 1)
                detectorWidth = evenW
                detectorHeight = targetH
            }

            val faces = arrayOfNulls<FaceDetector.Face>(1)
            val found = faceDetector?.findFaces(rgb565, faces) ?: 0
            val face = faces.firstOrNull()
            if (found > 0 && face != null && face.confidence() >= 0.35f) {
                val mid = PointF()
                face.getMidPoint(mid)
                val (yaw, pitch) = MotionMath.normalizeFaceCenter(
                    faceMidX = mid.x,
                    faceMidY = mid.y,
                    frameWidth = evenW,
                    frameHeight = targetH,
                    mirrored = true,
                )
                val prev = _sample.value
                _sample.value = FaceTrackingSample(
                    yawDeg = MotionMath.lowPass(prev.yawDeg, yaw, 0.30f),
                    pitchDeg = MotionMath.lowPass(prev.pitchDeg, pitch, 0.30f),
                    faceLocked = true,
                    statusNote = "Face locked",
                )
            } else {
                _sample.update { prev ->
                    prev.copy(
                        yawDeg = prev.yawDeg * 0.9f,
                        pitchDeg = prev.pitchDeg * 0.9f,
                        faceLocked = false,
                        statusNote = "Searching for face...",
                    )
                }
            }
        } catch (t: Throwable) {
            Log.w(MOTION_TAG, "Frame analysis skipped", t)
        } finally {
            imageProxy.close()
        }
    }

    fun stop() {
        runCatching { cameraProvider?.unbindAll() }
        _sample.value = FaceTrackingSample()
    }

    fun release() {
        stop()
        reusableRgbaBitmap?.recycle()
        reusableRgbaBitmap = null
        reusableRgb565Bitmap?.recycle()
        reusableRgb565Bitmap = null
        executor?.shutdown()
        executor = null
    }
}

@Composable
fun ProvideAvatarMotionCapture(
    cameraRequested: Boolean,
    onCameraRequestedChange: (Boolean) -> Unit,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val gyroMonitor = remember(context) { GyroTiltMonitor(context) }
    val faceTracker = remember(context) { FrontCameraFaceTracker(context) }

    var touchYaw by remember { mutableFloatStateOf(0f) }
    var touchPitch by remember { mutableFloatStateOf(0f) }
    var touchActive by remember { mutableStateOf(false) }
    var gyroResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    val motionStateHolder = remember(gyroMonitor) {
        mutableStateOf(
            AvatarMotionState(
                source = MotionCaptureSource.TOUCH_AND_AMBIENT,
                hasHardwareSensor = false,
            )
        )
    }

    val controller = remember(gyroMonitor, onCameraRequestedChange) {
        AvatarMotionController(
            onToggleCamera = { enabled -> onCameraRequestedChange(enabled) },
            onRecenter = {
                gyroMonitor.recenter()
                touchYaw = 0f
                touchPitch = 0f
            },
            onTouchOffset = { dyaw, dpitch ->
                touchActive = true
                touchYaw = MotionMath.clampTilt(touchYaw + dyaw)
                touchPitch = MotionMath.clampTilt(touchPitch + dpitch)
            },
            onReleaseTouch = { touchActive = false },
        )
    }

    LaunchedEffect(touchActive) {
        if (!touchActive && (touchYaw != 0f || touchPitch != 0f)) {
            while (!touchActive && (abs(touchYaw) > 0.1f || abs(touchPitch) > 0.1f)) {
                touchYaw *= 0.82f
                touchPitch *= 0.82f
                delay(16L)
            }
            if (!touchActive) {
                touchYaw = 0f
                touchPitch = 0f
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> gyroResumed = true
                Lifecycle.Event.ON_PAUSE -> gyroResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            gyroMonitor.stop()
        }
    }

    LaunchedEffect(gyroMonitor, gyroResumed) {
        if (gyroResumed) {
            withFrameNanos { }
            withFrameNanos { }
            delay(450L)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                gyroMonitor.ensureInitializedOnWorker()
            }
            gyroMonitor.start()
        } else {
            gyroMonitor.stop()
        }
    }

    DisposableEffect(lifecycleOwner, faceTracker, cameraRequested) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (cameraRequested) faceTracker.start(lifecycleOwner)
                Lifecycle.Event.ON_PAUSE -> faceTracker.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (cameraRequested && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            faceTracker.start(lifecycleOwner)
        } else {
            faceTracker.stop()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            faceTracker.release()
        }
    }

    LaunchedEffect(gyroMonitor, faceTracker, cameraRequested) {
        val touchFlow = snapshotFlow { touchYaw to touchPitch }
        combine(
            gyroMonitor.tilt,
            faceTracker.sample,
            VoicePulseBus.amplitude,
            touchFlow,
            gyroMonitor.hasMotionHardwareFlow,
        ) { gyro, face, voice, touch, hasHardware ->
            val combinedYaw = MotionMath.clampTilt(
                (if (cameraRequested && face.faceLocked) face.yawDeg else gyro.first) + touch.first
            )
            val combinedPitch = MotionMath.clampTilt(
                (if (cameraRequested && face.faceLocked) face.pitchDeg else gyro.second) + touch.second
            )
            val source = when {
                cameraRequested && face.faceLocked -> MotionCaptureSource.CAMERA_FACE
                hasHardware -> MotionCaptureSource.GYRO_TILT
                else -> MotionCaptureSource.TOUCH_AND_AMBIENT
            }
            AvatarMotionState(
                pitchDeg = combinedPitch,
                yawDeg = combinedYaw,
                highlightX = (0.5f + combinedYaw / 36f).coerceIn(0.1f, 0.9f),
                highlightY = (0.35f - combinedPitch / 36f).coerceIn(0.1f, 0.9f),
                voicePulse = voice,
                source = source,
                faceLocked = cameraRequested && face.faceLocked,
                cameraEnabled = cameraRequested,
                hasHardwareSensor = hasHardware,
                cameraStatusNote = if (cameraRequested) face.statusNote else null,
            )
        }.collect { next ->
            motionStateHolder.value = next
        }
    }

    CompositionLocalProvider(
        LocalAvatarMotionStateHolder provides motionStateHolder,
        LocalAvatarMotionController provides controller,
    ) {
        content()
    }
}
