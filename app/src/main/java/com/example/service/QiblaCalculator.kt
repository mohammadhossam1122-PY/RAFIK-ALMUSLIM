package com.example.service

import kotlin.math.*

object QiblaCalculator {

    private const val KAABA_LAT = 21.4225
    private const val KAABA_LNG = 39.8262

    /**
     * Calculates the azimuth direction (in degrees from North 0..360) towards the Kaaba.
     */
    fun calculateQiblaAngle(latitude: Double, longitude: Double): Double {
        val lat1Rad = Math.toRadians(latitude)
        val lat2Rad = Math.toRadians(KAABA_LAT)
        val deltaLngRad = Math.toRadians(KAABA_LNG - longitude)

        val y = sin(deltaLngRad) * cos(lat2Rad)
        val x = cos(lat1Rad) * sin(lat2Rad) - sin(lat1Rad) * cos(lat2Rad) * cos(deltaLngRad)

        var angle = Math.toDegrees(atan2(y, x))
        if (angle < 0) {
            angle += 360.0
        }
        return angle
    }
}
