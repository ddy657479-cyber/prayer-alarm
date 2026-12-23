package com.example.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.prayer.QiblaCalculator
import com.example.viewmodel.PrayerAlarmUiState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen(
    uiState: PrayerAlarmUiState,
    onRequestGps: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val qiblaBearing = remember(uiState.latitude, uiState.longitude) {
        QiblaCalculator.bearingDegrees(uiState.latitude, uiState.longitude).toFloat()
    }
    val distanceKm = remember(uiState.latitude, uiState.longitude) {
        QiblaCalculator.distanceKm(uiState.latitude, uiState.longitude).roundToInt()
    }

    var deviceAzimuth by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }
    var wasAligned by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (accelSensor == null || magSensor == null)) {
            hasSensor = false
            return@DisposableEffect onDispose { }
        }

        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        val rotationMatrix = FloatArray(9)
        val remappedMatrix = FloatArray(9)
        val orientation = FloatArray(3)

        fun applyRotationRemap(src: FloatArray): Float {
            val displayManager = context.getSystemService(DisplayManager::class.java)
            val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
            when (rotation) {
                Surface.ROTATION_90 -> SensorManager.remapCoordinateSystem(
                    src, SensorManager.AXIS_Y, SensorManager.AXIS_MINUS_X, remappedMatrix
                )
                Surface.ROTATION_180 -> SensorManager.remapCoordinateSystem(
                    src, SensorManager.AXIS_MINUS_X, SensorManager.AXIS_MINUS_Y, remappedMatrix
                )
                Surface.ROTATION_270 -> SensorManager.remapCoordinateSystem(
                    src, SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X, remappedMatrix
                )
                else -> System.arraycopy(src, 0, remappedMatrix, 0, 9)
            }
            SensorManager.getOrientation(remappedMatrix, orientation)
            val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
            return (deg + 360f) % 360f
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        deviceAzimuth = applyRotationRemap(rotationMatrix)
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        if (SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                            deviceAzimuth = applyRotationRemap(rotationMatrix)
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        if (SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                            deviceAzimuth = applyRotationRemap(rotationMatrix)
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            accelSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
            magSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    val diffRaw = ((qiblaBearing - deviceAzimuth) + 540f) % 360f - 180f
    val isAligned = hasSensor && abs(diffRaw) <= 6f
    if (isAligned && !wasAligned) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    wasAligned = isAligned

    val animatedDialRotation by animateFloatAsState(
        targetValue = -deviceAzimuth,
        animationSpec = tween(durationMillis = 150),
        label = "compass_dial"
    )
    val animatedNeedleRotation by animateFloatAsState(
        targetValue = qiblaBearing - deviceAzimuth,
        animationSpec = tween(durationMillis = 150),
        label = "qibla_needle"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val ringColor = if (isAligned) primaryColor else MaterialTheme.colorScheme.outlineVariant
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val northColor = MaterialTheme.colorScheme.error

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .widthIn(max = 520.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // City + Distance pill
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = secondaryColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = uiState.cityName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "تبعد عن الكعبة $distanceKm كم",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = onRequestGps,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("qibla_gps_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("GPS", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Angle + Alignment status
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = String.format(Locale.US, "%.0f°", qiblaBearing),
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = if (isAligned) primaryColor else MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = when {
                    !hasSensor -> "زاوية القبلة من الشمال (البوصلة غير متوفرة في هذا الجهاز)"
                    isAligned -> "أنت تتجه نحو القبلة"
                    else -> "أدر الهاتف حتى يتطابق السهم مع اتجاه القبلة"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (isAligned) secondaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        // Compass Canvas
        Box(
            modifier = Modifier
                .size(260.dp)
                .testTag("qibla_compass_canvas"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f - 10.dp.toPx()
                val center = Offset(size.width / 2f, size.height / 2f)

                // Outer glow when aligned
                if (isAligned) {
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.16f),
                        radius = radius + 10.dp.toPx(),
                        center = center
                    )
                }

                // Dial ring
                drawCircle(
                    color = ringColor,
                    radius = radius,
                    center = center,
                    style = Stroke(width = if (isAligned) 3.dp.toPx() else 1.5.dp.toPx())
                )
                drawCircle(
                    color = primaryColor.copy(alpha = 0.08f),
                    radius = radius * 0.72f,
                    center = center
                )

                // Rotating dial ticks
                rotate(degrees = animatedDialRotation, pivot = center) {
                    for (deg in 0 until 360 step 10) {
                        val isMajor = deg % 90 == 0
                        val isMid = deg % 30 == 0
                        val inner = radius - when {
                            isMajor -> 16.dp.toPx()
                            isMid -> 10.dp.toPx()
                            else -> 5.dp.toPx()
                        }
                        val rad = Math.toRadians((deg - 90).toDouble())
                        val start = Offset(
                            center.x + (inner * cos(rad)).toFloat(),
                            center.y + (inner * sin(rad)).toFloat()
                        )
                        val end = Offset(
                            center.x + (radius * cos(rad)).toFloat(),
                            center.y + (radius * sin(rad)).toFloat()
                        )
                        drawLine(
                            color = if (deg == 0) northColor else tickColor,
                            start = start,
                            end = end,
                            strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Qibla directional arrow
                rotate(degrees = animatedNeedleRotation, pivot = center) {
                    val arrowTip = Offset(center.x, center.y - radius + 22.dp.toPx())
                    val arrowPath = Path().apply {
                        moveTo(arrowTip.x, arrowTip.y)
                        lineTo(center.x - 12.dp.toPx(), center.y + 8.dp.toPx())
                        lineTo(center.x, center.y - 4.dp.toPx())
                        lineTo(center.x + 12.dp.toPx(), center.y + 8.dp.toPx())
                        close()
                    }
                    drawPath(path = arrowPath, color = primaryColor)

                    // Kaaba icon dot at tip
                    drawCircle(
                        color = secondaryColor,
                        radius = 6.dp.toPx(),
                        center = Offset(center.x, center.y - radius + 14.dp.toPx())
                    )
                }

                // Center pivot
                drawCircle(color = Color.White, radius = 5.dp.toPx(), center = center)
                drawCircle(color = primaryColor, radius = 3.dp.toPx(), center = center)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Explore,
                    contentDescription = null,
                    tint = secondaryColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "ضع الهاتف بشكل أفقي وبعيداً عن المعادن لدقة أفضل، ويمكنك معايرة البوصلة بتحريك الهاتف على شكل الرقم 8.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}
