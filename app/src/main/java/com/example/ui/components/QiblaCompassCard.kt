package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.service.QiblaCalculator
import com.example.ui.theme.IslamicGold
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun QiblaCompassCard(
    latitude: Double,
    longitude: Double,
    cityName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var deviceAzimuth by remember { mutableFloatStateOf(0f) }
    var hasCompassSensor by remember { mutableStateOf(true) }

    val qiblaAngle = remember(latitude, longitude) {
        QiblaCalculator.calculateQiblaAngle(latitude, longitude).toFloat()
    }

    // Sensor listener
    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationSensor = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val gravitySensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magneticSensor = sm?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (gravitySensor == null || magneticSensor == null)) {
            hasCompassSensor = false
        }

        var gravity: FloatArray? = null
        var geomagnetic: FloatArray? = null

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return

                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    val rotationMatrix = FloatArray(9)
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    val orientation = FloatArray(3)
                    SensorManager.getOrientation(rotationMatrix, orientation)
                    val azimuthInDegrees = Math.toDegrees(orientation[0].toDouble()).toFloat()
                    val normalized = (azimuthInDegrees + 360f) % 360f
                    // Smooth filter
                    deviceAzimuth = (deviceAzimuth * 0.75f) + (normalized * 0.25f)
                } else {
                    if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) gravity = event.values
                    if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) geomagnetic = event.values

                    if (gravity != null && geomagnetic != null) {
                        val r = FloatArray(9)
                        val i = FloatArray(9)
                        if (SensorManager.getRotationMatrix(r, i, gravity, geomagnetic)) {
                            val actualOrientation = FloatArray(3)
                            SensorManager.getOrientation(r, actualOrientation)
                            val azimuthInDegrees = Math.toDegrees(actualOrientation[0].toDouble()).toFloat()
                            val normalized = (azimuthInDegrees + 360f) % 360f
                            deviceAzimuth = (deviceAzimuth * 0.75f) + (normalized * 0.25f)
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        rotationSensor?.let { sm?.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
            ?: run {
                gravitySensor?.let { sm?.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
                magneticSensor?.let { sm?.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
            }

        onDispose {
            sm?.unregisterListener(listener)
        }
    }

    // Relative difference between needle and phone heading
    val relativeAngle = (qiblaAngle - deviceAzimuth + 360f) % 360f
    val isAligned = relativeAngle < 4f || relativeAngle > 356f

    // Trigger subtle vibration once when reaching exact alignment
    LaunchedEffect(isAligned) {
        if (isAligned) {
            try {
                val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager
                    vibratorManager?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vib?.vibrate(VibrationEffect.createOneShot(70, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vib?.vibrate(70)
                }
            } catch (_: Exception) {}
        }
    }

    val animatedDialRotation by animateFloatAsState(
        targetValue = -deviceAzimuth,
        animationSpec = tween(durationMillis = 180),
        label = "compassDial"
    )

    val animatedNeedleRotation by animateFloatAsState(
        targetValue = relativeAngle,
        animationSpec = tween(durationMillis = 180),
        label = "qiblaNeedle"
    )

    val cardBorderColor by animateColorAsState(
        targetValue = if (isAligned) IslamicGold else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
        label = "borderColor"
    )

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .fillMaxWidth()
            .border(if (isAligned) 2.dp else 1.dp, cardBorderColor, RoundedCornerShape(24.dp))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Explore,
                        contentDescription = null,
                        tint = IslamicGold,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "بوصلة القبلة التفاعلية",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Text(
                    text = "$cityName (${qiblaAngle.roundToInt()}°)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Compass Dial View
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF1E3A2F),
                                Color(0xFF11221B)
                            )
                        )
                    )
                    .border(3.dp, if (isAligned) IslamicGold else Color(0xFF8C7335).copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                // Dial Markers (North, South, East, West)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .rotate(animatedDialRotation)
                ) {
                    Text(
                        text = "ش", // North
                        color = Color(0xFFE57373),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
                    )
                    Text(
                        text = "ج", // South
                        color = Color.LightGray,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                    )
                    Text(
                        text = "ق", // East
                        color = Color.LightGray,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp)
                    )
                    Text(
                        text = "غ", // West
                        color = Color.LightGray,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp)
                    )
                }

                // Rotating Needle towards Qibla
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .rotate(animatedNeedleRotation),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxHeight().padding(vertical = 24.dp)
                    ) {
                        // Kaaba Icon pointer
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black)
                                .border(1.5.dp, IslamicGold, RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🕋", fontSize = 16.sp)
                        }

                        Icon(
                            imageVector = Icons.Filled.Navigation,
                            contentDescription = null,
                            tint = if (isAligned) IslamicGold else Color(0xFFE5B842),
                            modifier = Modifier.size(28.dp)
                        )

                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                // Center Pivot Dot
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(IslamicGold)
                        .border(2.dp, Color.White, CircleShape)
                )
            }

            // Direction text readout
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (isAligned) {
                    Text(
                        text = "✨ أنت تواجه اتجاه القبلة تماماً ✨",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = IslamicGold
                    )
                } else {
                    Text(
                        text = "قم بتدوير الهاتف حتى تستقر الكعبة في الأعلى",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "زاوية انحراف الهاتف: ${deviceAzimuth.roundToInt()}° • القبلة: ${qiblaAngle.roundToInt()}°",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}
