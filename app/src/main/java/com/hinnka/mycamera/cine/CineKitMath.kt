package com.hinnka.mycamera.cine

import java.util.Locale
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Pure exposure and focus calculations used by Cine Kit.
 *
 * All camera-facing shutter speeds use seconds and all depth values use millimetres
 * until they are converted at the edge of this API. Keeping the formulas independent
 * of Android and Compose makes the field-critical numbers straightforward to verify.
 */
object CineKitMath {
    private const val LN_2 = 0.6931471805599453
    private const val FULL_FRAME_COC_MICROMETERS = 30.0

    /** Common cinema frame rates in ascending order. */
    val frameRates: List<Double> = listOf(23.976, 24.0, 25.0, 30.0, 50.0, 60.0)

    /** Shutter angles available as one-tap presets. */
    val shutterAngles: List<Int> = listOf(45, 90, 144, 180, 216, 270, 360)

    /**
     * One-stop metered shutter presets from fastest to slowest. These are exposure
     * inputs, not the calculated target speed (which can be 1/47.95 s at 23.976 fps).
     */
    val baseShutterSeconds: List<Double> = listOf(
        1.0 / 8000,
        1.0 / 4000,
        1.0 / 2000,
        1.0 / 1000,
        1.0 / 500,
        1.0 / 250,
        1.0 / 125,
        1.0 / 60,
        1.0 / 30,
        1.0 / 15,
        1.0 / 8,
        1.0 / 4,
        1.0 / 2,
        1.0,
        2.0,
        4.0,
        8.0,
        15.0,
        30.0,
    )

    val focalLengthsMm: List<Int> = listOf(
        14, 18, 20, 24, 28, 35, 40, 50, 65, 85, 100, 135, 200,
    )

    val apertures: List<Double> = listOf(
        0.95, 1.0, 1.2, 1.4, 1.8, 2.0, 2.8, 4.0, 5.6, 8.0, 11.0, 16.0, 22.0,
    )

    /** Focus distances exposed as presets, in metres. */
    val focusDistancesMeters: List<Double> = listOf(
        0.25, 0.35, 0.5, 0.7, 1.0, 1.5, 2.0, 3.0, 4.0, 5.0, 7.0, 10.0, 15.0,
        20.0, 30.0, 50.0, 100.0,
    )

    /**
     * Exposure duration for a frame rate and shutter angle.
     *
     * A 180 degree shutter at 24 fps exposes each frame for half of its period,
     * i.e. 1/48 s. The calculation intentionally keeps fractional PAL/NTSC rates
     * such as 23.976 fps exact.
     */
    fun targetShutterSeconds(fps: Double, shutterAngleDegrees: Double): Double {
        require(fps.isFinite() && fps > 0.0) { "Frame rate must be positive" }
        require(shutterAngleDegrees.isFinite() && shutterAngleDegrees > 0.0 &&
            shutterAngleDegrees <= 360.0) { "Shutter angle must be in (0, 360]" }
        return shutterAngleDegrees / (360.0 * fps)
    }

    /**
     * ND strength required to keep the target shutter when the camera meters
     * [baseShutterSeconds] without an ND filter. Positive values need an ND filter;
     * negative values mean the natural exposure is already longer than the target
     * and adding ND would only make the image darker.
     */
    fun requiredNdStops(
        baseShutterSeconds: Double,
        targetShutterSeconds: Double,
    ): Double {
        require(baseShutterSeconds.isFinite() && baseShutterSeconds > 0.0) {
            "Base shutter must be positive"
        }
        require(targetShutterSeconds.isFinite() && targetShutterSeconds > 0.0) {
            "Target shutter must be positive"
        }
        return ln(targetShutterSeconds / baseShutterSeconds) / LN_2
    }

    /**
     * Rounded whole-stop ND filters, named by their optical density multiplier.
     * A filter of ND2 transmits half the light (one stop), ND4 one quarter (two stops).
     */
    val standardNdFilters: List<NdFilter> = listOf(
        NdFilter("ND2", 1),
        NdFilter("ND4", 2),
        NdFilter("ND8", 3),
        NdFilter("ND16", 4),
        NdFilter("ND32", 5),
        NdFilter("ND64", 6),
        NdFilter("ND128", 7),
        NdFilter("ND256", 8),
        NdFilter("ND512", 9),
        NdFilter("ND1024", 10),
    )

    /**
     * Nearest common whole-stop ND filter. Returns null when the requirement is
     * below the smallest standard filter or beyond a single ND1024.
     */
    fun nearestStandardNd(requiredStops: Double): NdFilter? {
        if (!requiredStops.isFinite() || requiredStops < 0.5 || requiredStops > 10.5) {
            return null
        }
        return standardNdFilters.minByOrNull { abs(it.stops - requiredStops) }
    }

    /**
     * Exposure offset at the target shutter when [filterStops] of ND are fitted.
     * Positive means brighter than correct (overexposed); negative means darker
     * than correct (underexposed). Multiply exposure by 2^offset to compensate.
     */
    fun residualEvAtTarget(requiredStops: Double, filterStops: Int): Double {
        require(filterStops >= 0)
        return requiredStops - filterStops
    }

    /**
     * Circle of confusion for the same viewed image size as a 30 micrometre
     * full-frame reference. Smaller formats use progressively smaller circles.
     */
    fun circleOfConfusionMicrometers(cropFactor: Double): Double {
        require(cropFactor.isFinite() && cropFactor > 0.0) {
            "Sensor crop factor must be positive"
        }
        return FULL_FRAME_COC_MICROMETERS / cropFactor
    }

    /**
     * Depth of field using a thin-lens model and the standard hyperfocal formula
     *
     *     H = f^2 / (N * c) + f
     *     near = s * (H - f) / (H + s - 2f)
     *     far  = s * (H - f) / (H - s), or infinity when s >= H
     *
     * @param focalLengthMm focal length, not full-frame equivalent
     * @param apertureFNumber f-number such as 2.8
     * @param focusMeters focus distance from the sensor plane
     * @param cropFactor sensor crop relative to full frame
     */
    fun depthOfField(
        focalLengthMm: Double,
        apertureFNumber: Double,
        focusMeters: Double,
        cropFactor: Double,
    ): DepthOfFieldResult {
        require(focalLengthMm.isFinite() && focalLengthMm > 0.0) {
            "Focal length must be positive"
        }
        require(apertureFNumber.isFinite() && apertureFNumber > 0.0) {
            "Aperture must be positive"
        }
        require(focusMeters.isFinite() && focusMeters > 0.0) {
            "Focus distance must be positive"
        }

        val focusMm = focusMeters * 1000.0
        require(focusMm > focalLengthMm) {
            "Focus distance must be farther than the focal length"
        }

        val cocMm = circleOfConfusionMicrometers(cropFactor) / 1000.0
        val hyperfocalMm = focalLengthMm * focalLengthMm / (apertureFNumber * cocMm) + focalLengthMm
        val nearMm = focusMm * (hyperfocalMm - focalLengthMm) /
            (hyperfocalMm + focusMm - 2.0 * focalLengthMm)
        val farMm = if (focusMm >= hyperfocalMm) {
            null
        } else {
            focusMm * (hyperfocalMm - focalLengthMm) / (hyperfocalMm - focusMm)
        }

        return DepthOfFieldResult(
            hyperfocalMeters = hyperfocalMm / 1000.0,
            nearMeters = nearMm / 1000.0,
            farMeters = farMm?.div(1000.0),
        )
    }

    /**
     * Formats a shutter as a photographic fraction when shorter than one second.
     * Fractional frame rates are rounded to the whole fractions displayed by cameras.
     */
    fun formatShutter(seconds: Double): String {
        require(seconds.isFinite() && seconds > 0.0) { "Shutter must be positive" }
        if (seconds >= 1.0) {
            val rounded = seconds.roundToInt()
            return if (abs(seconds - rounded) < 0.05) {
                "$rounded s"
            } else {
                String.format(Locale.US, "%.1f s", seconds)
            }
        }
        val denominator = (1.0 / seconds).roundToInt().coerceAtLeast(1)
        return if (denominator >= 10) {
            "1/$denominator s"
        } else {
            String.format(Locale.US, "1/%.1f s", 1.0 / seconds)
        }
    }

    fun formatStops(stops: Double, decimals: Int = 2): String {
        require(decimals in 0..3)
        return String.format(Locale.US, "%.${decimals}f", stops)
    }
}

data class NdFilter(val name: String, val stops: Int)

data class DepthOfFieldResult(
    val hyperfocalMeters: Double,
    val nearMeters: Double,
    /** Null means the far limit is infinity. */
    val farMeters: Double?,
) {
    val totalMeters: Double?
        get() = farMeters?.let { (it - nearMeters).coerceAtLeast(0.0) }
}
