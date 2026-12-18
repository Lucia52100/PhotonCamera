package com.hinnka.mycamera.ui.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hinnka.mycamera.R
import com.hinnka.mycamera.cine.CineKitMath
import com.hinnka.mycamera.cine.DepthOfFieldResult
import com.hinnka.mycamera.cine.NdFilter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val CineInk = Color(0xFF090B0D)
private val CinePanel = Color(0xFF15191C)
private val CinePanelRaised = Color(0xFF1D2327)
private val CineAmber = Color(0xFFF2BF7A)
private val CineCream = Color(0xFFF4EFE5)
private val CineMuted = Color(0xFFA8B0B2)
private val CineMint = Color(0xFF8DD6C1)
private val CineCoral = Color(0xFFF2A48B)
private val CinePanelShape = RoundedCornerShape(20.dp)

private val sensorCropFactors = listOf(1.0, 1.5, 2.0, 2.7)

/**
 * An on-set exposure and focus companion.
 *
 * Cine Kit deliberately performs no capture or camera reconfiguration. The
 * calculator is useful before a shot is taken and keeps working even when camera
 * controls are locked, while all formulas remain in CineKitMath for verification.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CineKitScreen(onBack: () -> Unit) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.cine_kit_title),
                            color = CineCream,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.cine_kit_top_subtitle),
                            color = CineAmber.copy(alpha = 0.86f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cine_kit_back),
                            tint = CineCream,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CineInk,
                    titleContentColor = CineCream,
                    navigationIconContentColor = CineCream,
                ),
            )
        },
        containerColor = CineInk,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF121416), CineInk, CineInk),
                    )
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.cine_kit_intro),
                color = CineMuted,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            )
            Spacer(modifier = Modifier.height(18.dp))
            CineTabSwitcher(
                selectedTab = selectedTab,
                onSelect = { selectedTab = it },
            )
            Spacer(modifier = Modifier.height(22.dp))
            if (selectedTab == 0) {
                ExposureTool()
            } else {
                DepthTool()
            }
            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

@Composable
private fun CineTabSwitcher(selectedTab: Int, onSelect: (Int) -> Unit) {
    val labels = listOf(
        stringResource(R.string.cine_kit_tab_exposure),
        stringResource(R.string.cine_kit_tab_depth),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(CinePanel)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val selected = selectedTab == index
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (selected) CineAmber else Color.Transparent)
                    .selectable(
                        selected = selected,
                        role = Role.Tab,
                        onClick = { onSelect(index) },
                    )
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (selected) CineInk else CineMuted,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ExposureTool() {
    // 24 fps and a 180 degree shutter are the classic motion-picture starting point.
    var frameRateIndex by rememberSaveable { mutableIntStateOf(1) }
    var shutterAngleIndex by rememberSaveable { mutableIntStateOf(3) }
    // 1/500 s at the metered exposure makes the ND example immediately meaningful.
    var baseShutterIndex by rememberSaveable { mutableIntStateOf(4) }

    val frameRate = CineKitMath.frameRates[frameRateIndex]
    val shutterAngle = CineKitMath.shutterAngles[shutterAngleIndex]
    val baseShutter = CineKitMath.baseShutterSeconds[baseShutterIndex]
    val targetShutter = remember(frameRate, shutterAngle) {
        CineKitMath.targetShutterSeconds(frameRate, shutterAngle.toDouble())
    }
    val requiredStops = remember(baseShutter, targetShutter) {
        CineKitMath.requiredNdStops(baseShutter, targetShutter)
    }
    val nearestFilter = remember(requiredStops) {
        CineKitMath.nearestStandardNd(requiredStops)
    }

    val fpsOptions = CineKitMath.frameRates.map { formatFrameRate(it) }
    val angleOptions = CineKitMath.shutterAngles.map {
        stringResource(R.string.cine_kit_degree_value, it)
    }
    val frameRateLabel = stringResource(R.string.cine_kit_frame_rate_label)
    val angleLabel = stringResource(R.string.cine_kit_shutter_angle_label)
    val baseTitle = stringResource(R.string.cine_kit_base_shutter_label)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeading(
            eyebrow = stringResource(R.string.cine_kit_exposure_title),
            title = stringResource(R.string.cine_kit_rhythm_title),
            description = stringResource(R.string.cine_kit_rhythm_description),
        )
        ChoiceStrip(
            label = frameRateLabel,
            options = fpsOptions,
            selectedIndex = frameRateIndex,
            onSelect = { frameRateIndex = it },
        )
        ChoiceStrip(
            label = angleLabel,
            options = angleOptions,
            selectedIndex = shutterAngleIndex,
            onSelect = { shutterAngleIndex = it },
        )

        ShutterResultCard(
            frameRate = frameRate,
            shutterAngle = shutterAngle,
            targetShutter = targetShutter,
        )

        SectionHeading(
            eyebrow = stringResource(R.string.cine_kit_nd_measure_title),
            title = stringResource(R.string.cine_kit_nd_measure_description),
            description = null,
        )
        ParameterStepper(
            title = baseTitle,
            value = CineKitMath.formatShutter(baseShutter),
            helper = stringResource(R.string.cine_kit_base_shutter_help),
            canDecrease = baseShutterIndex > 0,
            canIncrease = baseShutterIndex < CineKitMath.baseShutterSeconds.lastIndex,
            onDecrease = { baseShutterIndex -= 1 },
            onIncrease = { baseShutterIndex += 1 },
        )
        NdRecommendationCard(
            requiredStops = requiredStops,
            nearestFilter = nearestFilter,
        )
        Text(
            text = stringResource(R.string.cine_kit_exposure_note),
            color = CineMuted.copy(alpha = 0.8f),
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
    }
}

@Composable
private fun ShutterResultCard(
    frameRate: Double,
    shutterAngle: Int,
    targetShutter: Double,
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF2A2118), CinePanel),
                )
            )
            .border(1.dp, CineAmber.copy(alpha = 0.30f), shape)
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.cine_kit_target_eyebrow),
                color = CineAmber,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(CineAmber.copy(alpha = 0.13f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = stringResource(
                        R.string.cine_kit_target_meta,
                        formatFrameRate(frameRate),
                        shutterAngle,
                    ),
                    color = CineAmber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = CineKitMath.formatShutter(targetShutter),
            color = CineCream,
            fontFamily = FontFamily.Serif,
            fontSize = 42.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 48.sp,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.cine_kit_target_hint),
            color = CineMuted,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
    }
}

@Composable
private fun NdRecommendationCard(
    requiredStops: Double,
    nearestFilter: NdFilter?,
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CinePanel)
            .border(1.dp, CineCream.copy(alpha = 0.08f), shape)
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Text(
            text = stringResource(R.string.cine_kit_nd_eyebrow),
            color = CineMint,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp,
        )
        Spacer(modifier = Modifier.height(10.dp))

        when {
            requiredStops < -0.1 -> {
                NdResultHeadline(
                    title = stringResource(R.string.cine_kit_nd_insufficient),
                    accent = CineCoral,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(
                        R.string.cine_kit_nd_low_light_detail,
                        CineKitMath.formatStops(abs(requiredStops), 1),
                    ),
                    color = CineCream.copy(alpha = 0.88f),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            }

            requiredStops <= 0.1 -> {
                NdResultHeadline(
                    title = stringResource(R.string.cine_kit_nd_no_filter),
                    accent = CineMint,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.cine_kit_nd_already_matched),
                    color = CineCream.copy(alpha = 0.88f),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            }

            nearestFilter != null -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NdResultHeadline(title = nearestFilter.name, accent = CineAmber)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(CineAmber.copy(alpha = 0.14f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.cine_kit_nd_filter_stops,
                                nearestFilter.stops,
                            ),
                            color = CineAmber,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(
                        R.string.cine_kit_nd_filter_detail,
                        CineKitMath.formatStops(requiredStops, 2),
                    ),
                    color = CineCream.copy(alpha = 0.88f),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = CineCream.copy(alpha = 0.09f))
                Spacer(modifier = Modifier.height(10.dp))
                NdResidualAdvice(
                    residualEv = CineKitMath.residualEvAtTarget(
                        requiredStops,
                        nearestFilter.stops,
                    ),
                )
            }

            requiredStops < 0.5 -> {
                NdResultHeadline(
                    title = stringResource(R.string.cine_kit_nd_small_stops),
                    accent = CineMint,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(
                        R.string.cine_kit_nd_small_detail,
                        CineKitMath.formatStops(requiredStops, 2),
                    ),
                    color = CineCream.copy(alpha = 0.88f),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            }

            else -> {
                NdResultHeadline(
                    title = stringResource(R.string.cine_kit_nd_too_strong),
                    accent = CineCoral,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(
                        R.string.cine_kit_nd_too_strong_detail,
                        CineKitMath.formatStops(requiredStops, 2),
                    ),
                    color = CineCream.copy(alpha = 0.88f),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            }
        }
    }
}

@Composable
private fun NdResultHeadline(title: String, accent: Color) {
    Text(
        text = title,
        color = accent,
        fontFamily = FontFamily.Serif,
        fontSize = 31.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 36.sp,
    )
}

@Composable
private fun NdResidualAdvice(residualEv: Double) {
    val text: String
    val color: Color
    when {
        abs(residualEv) < 0.01 -> {
            text = stringResource(R.string.cine_kit_nd_residual_exact)
            color = CineMint
        }

        residualEv > 0.0 -> {
            text = stringResource(
                R.string.cine_kit_nd_residual_bright,
                CineKitMath.formatStops(residualEv, 2),
            )
            color = CineAmber
        }

        else -> {
            text = stringResource(
                R.string.cine_kit_nd_residual_dark,
                CineKitMath.formatStops(abs(residualEv), 2),
            )
            color = CineMint
        }
    }
    Text(
        text = text,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 18.sp,
    )
}

@Composable
private fun DepthTool() {
    var sensorIndex by rememberSaveable { mutableIntStateOf(0) }
    // 50 mm, f/2, focused at 3 m: familiar full-frame portrait settings.
    var focalIndex by rememberSaveable { mutableIntStateOf(7) }
    var apertureIndex by rememberSaveable { mutableIntStateOf(5) }
    var focusIndex by rememberSaveable { mutableIntStateOf(7) }

    val cropFactor = sensorCropFactors[sensorIndex]
    val focalLength = CineKitMath.focalLengthsMm[focalIndex]
    val aperture = CineKitMath.apertures[apertureIndex]
    val focusDistance = CineKitMath.focusDistancesMeters[focusIndex]
    val result = remember(cropFactor, focalLength, aperture, focusDistance) {
        CineKitMath.depthOfField(
            focalLengthMm = focalLength.toDouble(),
            apertureFNumber = aperture,
            focusMeters = focusDistance,
            cropFactor = cropFactor,
        )
    }

    val sensorLabels = listOf(
        stringResource(R.string.cine_kit_sensor_full_frame),
        stringResource(R.string.cine_kit_sensor_super_35),
        stringResource(R.string.cine_kit_sensor_micro_four_thirds),
        stringResource(R.string.cine_kit_sensor_one_inch),
    )
    val focalLabel = stringResource(R.string.cine_kit_focal_label)
    val apertureLabel = stringResource(R.string.cine_kit_aperture_label)
    val focusLabel = stringResource(R.string.cine_kit_focus_label)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeading(
            eyebrow = stringResource(R.string.cine_kit_depth_title),
            title = stringResource(R.string.cine_kit_lens_title),
            description = stringResource(R.string.cine_kit_lens_description),
        )
        ChoiceStrip(
            label = stringResource(R.string.cine_kit_sensor_label),
            options = sensorLabels,
            selectedIndex = sensorIndex,
            onSelect = { sensorIndex = it },
        )
        ParameterStepper(
            title = focalLabel,
            value = stringResource(R.string.cine_kit_unit_mm, focalLength.toString()),
            helper = stringResource(R.string.cine_kit_focal_help),
            canDecrease = focalIndex > 0,
            canIncrease = focalIndex < CineKitMath.focalLengthsMm.lastIndex,
            onDecrease = { focalIndex -= 1 },
            onIncrease = { focalIndex += 1 },
        )
        ParameterStepper(
            title = apertureLabel,
            value = stringResource(
                R.string.cine_kit_fnumber,
                formatAperture(aperture),
            ),
            helper = null,
            canDecrease = apertureIndex > 0,
            canIncrease = apertureIndex < CineKitMath.apertures.lastIndex,
            onDecrease = { apertureIndex -= 1 },
            onIncrease = { apertureIndex += 1 },
        )
        ParameterStepper(
            title = focusLabel,
            value = stringResource(
                R.string.cine_kit_distance_value,
                formatDistance(focusDistance),
            ),
            helper = stringResource(R.string.cine_kit_focus_help),
            canDecrease = focusIndex > 0,
            canIncrease = focusIndex < CineKitMath.focusDistancesMeters.lastIndex,
            onDecrease = { focusIndex -= 1 },
            onIncrease = { focusIndex += 1 },
        )
        DepthResultCard(result)
        Text(
            text = stringResource(R.string.cine_kit_depth_note),
            color = CineMuted.copy(alpha = 0.8f),
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
    }
}

@Composable
private fun DepthResultCard(result: DepthOfFieldResult) {
    val shape = RoundedCornerShape(24.dp)
    val farMeters = result.farMeters
    val farReachesInfinity = farMeters == null
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF1B2928), CinePanel),
                )
            )
            .border(1.dp, CineMint.copy(alpha = 0.24f), shape)
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Text(
            text = stringResource(R.string.cine_kit_dof_eyebrow),
            color = CineMint,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DofMetric(
                label = stringResource(R.string.cine_kit_dof_near),
                value = formatDistance(result.nearMeters),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "→",
                color = CineAmber,
                fontSize = 22.sp,
                fontWeight = FontWeight.Light,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            DofMetric(
                label = stringResource(R.string.cine_kit_dof_far),
                value = if (farMeters == null) {
                    stringResource(R.string.cine_kit_infinity)
                } else {
                    formatDistance(farMeters)
                },
                modifier = Modifier.weight(1f),
                alignEnd = true,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = CineCream.copy(alpha = 0.09f))
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SecondaryMetric(
                label = stringResource(R.string.cine_kit_hyperfocal),
                value = formatDistance(result.hyperfocalMeters),
                modifier = Modifier.weight(1f),
            )
            SecondaryMetric(
                label = stringResource(R.string.cine_kit_total_depth),
                value = if (farReachesInfinity) {
                    stringResource(R.string.cine_kit_infinity)
                } else {
                    formatDistance(result.totalMeters ?: 0.0)
                },
                modifier = Modifier.weight(1f),
            )
        }
        if (farReachesInfinity) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CineMint.copy(alpha = 0.09f))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                Text(
                    text = stringResource(R.string.cine_kit_focus_past_hyperfocal),
                    color = CineMint,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }
        }
    }
}

@Composable
private fun DofMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
    ) {
        Text(
            text = label,
            color = CineMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            color = CineCream,
            fontFamily = FontFamily.Serif,
            fontSize = 29.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 34.sp,
            textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
        )
    }
}

@Composable
private fun SecondaryMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            color = CineMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            color = CineCream,
            fontFamily = FontFamily.Serif,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun SectionHeading(
    eyebrow: String,
    title: String,
    description: String?,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = eyebrow,
            color = CineAmber,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = title,
            color = CineCream,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
        )
        if (description != null) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = description,
                color = CineMuted,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
    }
}

@Composable
private fun ChoiceStrip(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label.uppercase(Locale.getDefault()),
            color = CineMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            modifier = Modifier.padding(start = 2.dp, bottom = 8.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEachIndexed { index, option ->
                val selected = selectedIndex == index
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (selected) CineAmber else CinePanel)
                        .border(
                            width = 1.dp,
                            color = if (selected) CineAmber else CineCream.copy(alpha = 0.07f),
                            shape = RoundedCornerShape(13.dp),
                        )
                        .selectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = { onSelect(index) },
                        )
                        .padding(horizontal = 15.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = option,
                        color = if (selected) CineInk else CineCream,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun ParameterStepper(
    title: String,
    value: String,
    helper: String?,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CinePanelShape)
            .background(CinePanel)
            .border(1.dp, CineCream.copy(alpha = 0.07f), CinePanelShape)
            .padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        Text(
            text = title.uppercase(Locale.getDefault()),
            color = CineMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepButton(
                symbol = "−",
                description = stringResource(R.string.cine_kit_decrease, title),
                enabled = canDecrease,
                onClick = onDecrease,
            )
            Text(
                text = value,
                color = CineCream,
                fontFamily = FontFamily.Serif,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            StepButton(
                symbol = "+",
                description = stringResource(R.string.cine_kit_increase, title),
                enabled = canIncrease,
                onClick = onIncrease,
            )
        }
        if (helper != null) {
            Text(
                text = helper,
                color = CineMuted,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(top = 5.dp, start = 2.dp, end = 2.dp),
            )
        }
    }
}

@Composable
private fun StepButton(
    symbol: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val background = if (enabled) CinePanelRaised else CinePanelRaised.copy(alpha = 0.45f)
    val foreground = if (enabled) CineAmber else CineMuted.copy(alpha = 0.35f)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(background)
            .border(
                width = 1.dp,
                color = if (enabled) CineAmber.copy(alpha = 0.24f) else Color.Transparent,
                shape = CircleShape,
            )
            .semantics { contentDescription = description }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            color = foreground,
            fontSize = 26.sp,
            fontWeight = FontWeight.Light,
            lineHeight = 28.sp,
            textAlign = TextAlign.Center,
        )
    }
}

private fun formatFrameRate(frameRate: Double): String {
    return if (abs(frameRate - frameRate.roundToInt()) < 1e-6) {
        frameRate.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.3f", frameRate).trimEnd('0').trimEnd('.')
    }
}

private fun formatAperture(aperture: Double): String {
    return if (abs(aperture - aperture.roundToInt()) < 1e-6) {
        aperture.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.2f", aperture).trimEnd('0').trimEnd('.')
    }
}

private fun formatDistance(meters: Double): String {
    return when {
        meters >= 100.0 -> String.format(Locale.US, "%.0f", meters)
        meters >= 10.0 -> String.format(Locale.US, "%.1f", meters)
        meters >= 1.0 -> String.format(Locale.US, "%.2f", meters)
        else -> String.format(Locale.US, "%.2f", meters)
    }
}
