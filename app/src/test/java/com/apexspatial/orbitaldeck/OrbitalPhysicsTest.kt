package com.apexspatial.orbitaldeck

import com.apexspatial.orbitaldeck.model.OrbitalPhysics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class OrbitalPhysicsTest {

    @Test
    fun issVelocityAndPeriodMatchRealAstrodynamics() {
        val telemetry = OrbitalPhysics.computeTelemetry(408.0)
        // ISS orbital speed ~ 7.66 km/s, orbital period ~ 92.7 min
        assertEquals(7.66, telemetry.velocityKmPerSec, 0.05)
        assertEquals(92.7, telemetry.periodMinutes, 0.6)
        assertTrue(telemetry.orbitsPerDay > 15.0 && telemetry.orbitsPerDay < 16.0)
    }

    @Test
    fun geoPeriodMatchesSiderealDay() {
        val telemetry = OrbitalPhysics.computeTelemetry(35786.0)
        // Sidereal day ~ 1436 minutes
        assertEquals(1436.0, telemetry.periodMinutes, 4.0)
        assertEquals(3.07, telemetry.velocityKmPerSec, 0.03)
    }

    @Test
    fun hohmannLeoToGeoMatchesTextbooks() {
        val transfer = OrbitalPhysics.computeHohmannTransfer("ISS", 408.0, "GEO", 35786.0)
        // Standard LEO -> GEO Hohmann delta-v is ~3,850 - 3,950 m/s, transfer time ~5.25 hours
        assertTrue(transfer.totalDeltaVMetersPerSec in 3750.0..4000.0)
        assertEquals(5.26, transfer.transferHours, 0.15)
        assertTrue(transfer.propellantMassFractionPct in 60.0..75.0)
    }

    @Test
    fun orbitPointPreservesRadiusForCircularOrbit() {
        val p = OrbitalPhysics.orbitPoint3D(0.25f, 51.6, 1.23, 0.0)
        val dist = sqrt(p.x * p.x + p.y * p.y + p.z * p.z)
        assertEquals(0.25f, dist, 0.0005f)
    }
}
