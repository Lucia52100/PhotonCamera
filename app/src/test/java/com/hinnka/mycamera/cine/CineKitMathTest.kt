package com.hinnka.mycamera.cine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CineKitMathTest {

    @Test
    fun `180 degree shutter at 24 fps is one forty eighth`() {
        val seconds = CineKitMath.targetShutterSeconds(24.0, 180.0)
        assertEquals(1.0 / 48.0, seconds, 1e-12)
        assertEquals("1/48 s", CineKitMath.formatShutter(seconds))
    }

    @Test
    fun `fractional frame rate retains its exact period before display rounding`() {
        val seconds = CineKitMath.targetShutterSeconds(23.976, 180.0)
        assertEquals(1.0 / 47.952, seconds, 1e-12)
        assertEquals("1/48 s", CineKitMath.formatShutter(seconds))
    }

    @Test
    fun `180 degree shutter at 25 30 and 60 fps matches camera fractions`() {
        assertEquals("1/50 s", CineKitMath.formatShutter(CineKitMath.targetShutterSeconds(25.0, 180.0)))
        assertEquals("1/60 s", CineKitMath.formatShutter(CineKitMath.targetShutterSeconds(30.0, 180.0)))
        assertEquals("1/120 s", CineKitMath.formatShutter(CineKitMath.targetShutterSeconds(60.0, 180.0)))
    }

    @Test
    fun `90 and 360 degree shutters clamp the exposure window`() {
        assertEquals(1.0 / 96.0, CineKitMath.targetShutterSeconds(24.0, 90.0), 1e-12)
        assertEquals(1.0 / 24.0, CineKitMath.targetShutterSeconds(24.0, 360.0), 1e-12)
    }

    @Test
    fun `bright scene requires ND to hold the cinematic shutter`() {
        val target = CineKitMath.targetShutterSeconds(24.0, 180.0)
        val stops = CineKitMath.requiredNdStops(1.0 / 500.0, target)
        assertEquals(3.380818, stops, 1e-5)
        val filter = CineKitMath.nearestStandardNd(stops)
        assertEquals("ND8", filter?.name)
        assertEquals(3, filter?.stops)
        assertEquals(0.380818, CineKitMath.residualEvAtTarget(stops, 3), 1e-5)
    }

    @Test
    fun `exact ND16 requirement leaves no exposure residual`() {
        val stops = CineKitMath.requiredNdStops(1.0 / 768.0, 1.0 / 48.0)
        assertEquals(4.0, stops, 1e-9)
        assertEquals("ND16", CineKitMath.nearestStandardNd(stops)?.name)
        assertEquals(0.0, CineKitMath.residualEvAtTarget(stops, 4), 1e-9)
    }

    @Test
    fun `weak requirement below half a stop is left to fine exposure control`() {
        val stops = CineKitMath.requiredNdStops(1.0 / 100.0, 1.0 / 80.0)
        assertEquals(0.321928, stops, 1e-6)
        assertNull(CineKitMath.nearestStandardNd(stops))
        assertEquals(-0.678072, CineKitMath.residualEvAtTarget(stops, 1), 1e-6)
    }

    @Test
    fun `low light produces negative ND requirement and no filter recommendation`() {
        val stops = CineKitMath.requiredNdStops(1.0 / 15.0, 1.0 / 48.0)
        assertTrue(stops < 0.0)
        assertEquals(-1.678072, stops, 1e-6)
        assertNull(CineKitMath.nearestStandardNd(stops))
    }

    @Test
    fun `ND recommendation is bounded to realistic single-filter range`() {
        assertNull(CineKitMath.nearestStandardNd(0.49))
        assertNull(CineKitMath.nearestStandardNd(10.51))
        assertEquals("ND1024", CineKitMath.nearestStandardNd(10.0)?.name)
        assertNull(CineKitMath.nearestStandardNd(Double.NaN))
    }

    @Test
    fun `full frame 50mm f8 at hyperfocal focuses from half H to infinity`() {
        val hyperfocalMeters = 50.0 * 50.0 / (8.0 * 0.03) / 1000.0 + 0.05
        val result = CineKitMath.depthOfField(
            focalLengthMm = 50.0,
            apertureFNumber = 8.0,
            focusMeters = hyperfocalMeters,
            cropFactor = 1.0,
        )
        assertEquals(10.466667, result.hyperfocalMeters, 1e-5)
        assertEquals(hyperfocalMeters / 2.0, result.nearMeters, 1e-6)
        assertNull(result.farMeters)
        assertNull(result.totalMeters)
    }

    @Test
    fun `full frame 50mm f2 focused at three metres has finite depth limits`() {
        val result = CineKitMath.depthOfField(50.0, 2.0, 3.0, 1.0)
        assertEquals(41.716667, result.hyperfocalMeters, 1e-5)
        assertEquals(2.801644, result.nearMeters, 1e-5)
        assertEquals(3.228584, result.farMeters!!, 1e-5)
        assertEquals(0.426940, result.totalMeters!!, 1e-5)
        assertTrue(result.nearMeters < 3.0 && result.farMeters > 3.0)
    }

    @Test
    fun `smaller sensor uses a tighter circle of confusion with the same physical lens`() {
        val fullFrame = CineKitMath.depthOfField(50.0, 2.8, 3.0, 1.0)
        val microFourThirds = CineKitMath.depthOfField(50.0, 2.8, 3.0, 2.0)
        assertEquals(30.0, CineKitMath.circleOfConfusionMicrometers(1.0), 1e-12)
        assertEquals(15.0, CineKitMath.circleOfConfusionMicrometers(2.0), 1e-12)
        assertTrue(microFourThirds.nearMeters > fullFrame.nearMeters)
        assertTrue(microFourThirds.farMeters!! < fullFrame.farMeters!!)
        assertTrue(microFourThirds.hyperfocalMeters > fullFrame.hyperfocalMeters)
    }

    @Test
    fun `focus beyond hyperfocal reaches infinity and wider aperture narrows depth`() {
        val farPast = CineKitMath.depthOfField(24.0, 11.0, 50.0, 1.0)
        assertNull(farPast.farMeters)

        val wideAperture = CineKitMath.depthOfField(85.0, 1.4, 2.0, 1.0)
        val narrowAperture = CineKitMath.depthOfField(85.0, 8.0, 2.0, 1.0)
        assertTrue(wideAperture.totalMeters!! < narrowAperture.totalMeters!!)
        assertNotNull(wideAperture.farMeters)
        assertNotNull(narrowAperture.farMeters)
        assertTrue(wideAperture.nearMeters > 1.8 && wideAperture.farMeters!! < 2.2)
    }

    @Test
    fun `focus equals focal length is rejected instead of dividing by zero`() {
        var rejected = false
        try {
            CineKitMath.depthOfField(50.0, 2.0, 0.05, 1.0)
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test
    fun `invalid exposure inputs are rejected`() {
        val invalidFps = runCatching { CineKitMath.targetShutterSeconds(0.0, 180.0) }.isFailure
        val invalidAngle = runCatching { CineKitMath.targetShutterSeconds(24.0, 361.0) }.isFailure
        val invalidShutter = runCatching { CineKitMath.requiredNdStops(0.0, 1.0 / 48.0) }.isFailure
        assertTrue(invalidFps && invalidAngle && invalidShutter)
    }
}
