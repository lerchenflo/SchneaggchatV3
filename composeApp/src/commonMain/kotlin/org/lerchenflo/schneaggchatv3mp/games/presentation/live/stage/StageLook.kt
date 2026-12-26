package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import io.github.erkko68.filament.AntiAliasing as EdgeSmoothing
import io.github.erkko68.filament.ColorGrading
import io.github.erkko68.filament.Engine
import io.github.erkko68.filament.ShadowType
import io.github.erkko68.filament.ToneMapper
import io.github.erkko68.filament.View
import io.github.erkko68.filament.compose.scene.AntiAliasing
import io.github.erkko68.filament.compose.scene.Bloom
import io.github.erkko68.filament.compose.scene.ColorGrade
import io.github.erkko68.filament.compose.scene.PostProcessing
import io.github.erkko68.filament.compose.scene.Shadows
import io.github.erkko68.filament.compose.scene.ToneMapping

private const val SATURATION = 1.2f
private const val EDGE_SAMPLES = 4
private val PhotoGrade = ColorGrade(toneMapping = ToneMapping.PBRNeutral, contrast = 1.06f, saturation = 0.94f)

/** Clear, strong colors like in a toy world, instead of the usual film look. */
internal val StageLook = lookWith(ColorGrade(toneMapping = ToneMapping.PBRNeutral, saturation = SATURATION))

/** As a camera sees it. */
internal val PhotoLook = lookWith(PhotoGrade)

/** As a camera sees it in the dark: lamps glow. */
internal val NightLook = lookWith(PhotoGrade, glow = Bloom(strength = 0.12f, thresholdEnabled = true))

private fun lookWith(grade: ColorGrade, glow: Bloom? = null) = PostProcessing(
    colorGrade = grade,
    bloom = glow,
    antiAliasing = AntiAliasing(msaaEnabled = true, msaaSampleCount = EDGE_SAMPLES, fxaaEnabled = false),
)

internal val StageShadows: Shadows? = Shadows.Pcf.takeIf { canStageCastShadows }

/** The same as [StageLook] and [StageShadows] for a view without a composable. What comes back has to be destroyed after the view. */
internal fun View.applyStageLook(engine: Engine): ColorGrading {
    antiAliasing = EdgeSmoothing.NONE
    multiSampleAntiAliasingOptions = multiSampleAntiAliasingOptions.apply {
        enabled = true
        sampleCount = EDGE_SAMPLES
    }
    isShadowingEnabled = canStageCastShadows
    shadowType = ShadowType.PCF
    val grading = ToneMapper.PBRNeutralToneMapper().use { ColorGrading.Builder().saturation(SATURATION).toneMapper(it).build(engine) }
    return grading.also { colorGrading = it }
}
