package com.apexspatial.orbitaldeck.model

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class SpaceMission(
    val id: String,
    val name: String,
    val regime: String,
    val altitudeKm: Double,
    val inclinationDeg: Double,
    val eccentricity: Double,
    val colorHex: Long,
    val visualRadiusMeters: Float,
    val summary: String
)

data class OrbitalTelemetry(
    val semiMajorAxisKm: Double,
    val velocityKmPerSec: Double,
    val periodMinutes: Double,
    val orbitsPerDay: Double,
    val escapeVelocityKmPerSec: Double
)

data class HohmannTransfer(
    val fromName: String,
    val toName: String,
    val deltaV1MetersPerSec: Double,
    val deltaV2MetersPerSec: Double,
    val totalDeltaVMetersPerSec: Double,
    val transferHours: Double,
    val propellantMassFractionPct: Double
)

data class Vec3f(val x: Float, val y: Float, val z: Float)

object OrbitalPhysics {
    const val EARTH_RADIUS_KM = 6371.0
    const val EARTH_MU_KM3_S2 = 398600.4418
    const val STANDARD_GRAVITY_M_S2 = 9.80665
    const val DEFAULT_ISP_SECONDS = 348.0 // LOX/RP-1 vacuum upper stage

    val MISSIONS: List<SpaceMission> = listOf(
        SpaceMission(
            id = "iss",
            name = "ISS Expedition",
            regime = "LEO",
            altitudeKm = 408.0,
            inclinationDeg = 51.6,
            eccentricity = 0.0005,
            colorHex = 0xFF38BDF8,
            visualRadiusMeters = 0.195f,
            summary = "Crewed microgravity research laboratory orbiting Earth 15.5 times per day."
        ),
        SpaceMission(
            id = "starlink",
            name = "Starlink Shell 1",
            regime = "LEO",
            altitudeKm = 550.0,
            inclinationDeg = 53.0,
            eccentricity = 0.0002,
            colorHex = 0xFF2CE59B,
            visualRadiusMeters = 0.228f,
            summary = "Low-latency optical-interlink broadband mega-constellation."
        ),
        SpaceMission(
            id = "gps",
            name = "GPS III Navstar",
            regime = "MEO",
            altitudeKm = 20200.0,
            inclinationDeg = 55.0,
            eccentricity = 0.005,
            colorHex = 0xFFF59E0B,
            visualRadiusMeters = 0.285f,
            summary = "Semi-synchronous medium Earth orbit atomic-clock navigation constellation."
        ),
        SpaceMission(
            id = "geo",
            name = "GEO Relay Sat",
            regime = "GEO",
            altitudeKm = 35786.0,
            inclinationDeg = 1.5,
            eccentricity = 0.0003,
            colorHex = 0xFFA855F7,
            visualRadiusMeters = 0.340f,
            summary = "Geostationary communications relay matching Earth's sidereal rotation."
        ),
        SpaceMission(
            id = "gateway",
            name = "Lunar Transfer",
            regime = "TLI",
            altitudeKm = 180000.0,
            inclinationDeg = 24.0,
            eccentricity = 0.14,
            colorHex = 0xFFF43F5E,
            visualRadiusMeters = 0.395f,
            summary = "High-energy cislunar staging orbit bridging Earth and Lunar Gateway."
        )
    )

    fun computeTelemetry(altitudeKm: Double): OrbitalTelemetry {
        val safeAlt = altitudeKm.coerceAtLeast(160.0)
        val r = EARTH_RADIUS_KM + safeAlt
        val v = sqrt(EARTH_MU_KM3_S2 / r)
        val periodSec = 2.0 * PI * sqrt(r.pow(3) / EARTH_MU_KM3_S2)
        val periodMin = periodSec / 60.0
        val orbitsPerDay = 1440.0 / periodMin
        val vEsc = sqrt(2.0 * EARTH_MU_KM3_S2 / r)
        return OrbitalTelemetry(
            semiMajorAxisKm = r,
            velocityKmPerSec = v,
            periodMinutes = periodMin,
            orbitsPerDay = orbitsPerDay,
            escapeVelocityKmPerSec = vEsc
        )
    }

    fun computeHohmannTransfer(
        fromName: String,
        fromAltitudeKm: Double,
        toName: String,
        toAltitudeKm: Double,
        ispSeconds: Double = DEFAULT_ISP_SECONDS
    ): HohmannTransfer {
        val r1 = EARTH_RADIUS_KM + fromAltitudeKm.coerceAtLeast(160.0)
        val r2 = EARTH_RADIUS_KM + toAltitudeKm.coerceAtLeast(160.0)
        if (abs(r1 - r2) < 1.0) {
            return HohmannTransfer(fromName, toName, 0.0, 0.0, 0.0, 0.0, 0.0)
        }
        val aTransfer = (r1 + r2) / 2.0
        val v1Circ = sqrt(EARTH_MU_KM3_S2 / r1)
        val v2Circ = sqrt(EARTH_MU_KM3_S2 / r2)
        val vTransfer1 = sqrt(EARTH_MU_KM3_S2 * (2.0 / r1 - 1.0 / aTransfer))
        val vTransfer2 = sqrt(EARTH_MU_KM3_S2 * (2.0 / r2 - 1.0 / aTransfer))

        val dv1Ms = abs(vTransfer1 - v1Circ) * 1000.0
        val dv2Ms = abs(v2Circ - vTransfer2) * 1000.0
        val totalDvMs = dv1Ms + dv2Ms
        val transferSec = PI * sqrt(aTransfer.pow(3) / EARTH_MU_KM3_S2)
        val propFraction = (1.0 - exp(-totalDvMs / (ispSeconds * STANDARD_GRAVITY_M_S2))) * 100.0

        return HohmannTransfer(
            fromName = fromName,
            toName = toName,
            deltaV1MetersPerSec = dv1Ms,
            deltaV2MetersPerSec = dv2Ms,
            totalDeltaVMetersPerSec = totalDvMs,
            transferHours = transferSec / 3600.0,
            propellantMassFractionPct = propFraction.coerceIn(0.0, 99.5)
        )
    }

    /**
     * Maps real orbital altitude (160 km .. 200,000 km) logarithmically into
     * comfortable PICO Volumetric Container meters (0.155 m .. 0.38 m) around Earth (0.115 m).
     */
    fun altitudeToVisualRadius(altitudeKm: Double): Float {
        val clamped = altitudeKm.coerceIn(160.0, 200000.0)
        val t = (ln(clamped) - ln(160.0)) / (ln(200000.0) - ln(160.0))
        return (0.185 + t * 0.215).toFloat()
    }

    /**
     * Computes 3D Cartesian point on an inclined Keplerian ellipse in meters.
     */
    fun orbitPoint3D(
        radiusMeters: Float,
        inclinationDeg: Double,
        angleRad: Double,
        eccentricity: Double = 0.0
    ): Vec3f {
        val e = eccentricity.coerceIn(0.0, 0.35)
        val r = radiusMeters * (1.0 - e * e) / (1.0 + e * cos(angleRad))
        val xOrb = r * cos(angleRad)
        val zOrb = r * sin(angleRad)
        val inc = inclinationDeg * PI / 180.0
        val y = zOrb * sin(inc)
        val z = zOrb * cos(inc)
        return Vec3f(xOrb.toFloat(), y.toFloat(), z.toFloat())
    }

    /**
     * Computes 3D point along an animated Hohmann half-ellipse transfer (progress in 0..1).
     */
    fun hohmannPoint3D(
        rStartMeters: Float,
        rEndMeters: Float,
        inclinationDeg: Double,
        progress: Float
    ): Vec3f {
        val p = progress.coerceIn(0f, 1f).toDouble()
        val angle = p * PI
        val r = rStartMeters + (rEndMeters - rStartMeters) * (1.0 - cos(angle)) * 0.5
        val xOrb = r * cos(angle)
        val zOrb = r * sin(angle)
        val inc = inclinationDeg * PI / 180.0
        return Vec3f(
            xOrb.toFloat(),
            (zOrb * sin(inc)).toFloat(),
            (zOrb * cos(inc)).toFloat()
        )
    }
}
