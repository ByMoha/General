package sa.nusuk.motion

import android.animation.ValueAnimator
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.isSystemInDarkTheme
import sa.nusuk.designlanguage.NusukBrandTheme
import sa.nusuk.designlanguage.NusukColors
import sa.nusuk.designlanguage.NusukPalettes
import kotlin.math.floor

/**
 * The animated Kabaa component: seven rings of pilgrims' names turning around the Kaaba.
 *
 * Artwork: Figma ⚡️ Animation › `Kabaa` (component set 71426:43). It starts on variant 1.
 * Motion: an endless loop of three steps, timed like the Figma prototype
 * (Smart Animate, ease out, 8 s per step), with one change agreed for Nusuk:
 * every ring turns counter-clockwise only, the direction of tawaf.
 * Each ring travels the size of Figma's own step, so the loop never rewinds.
 * When the system has animations turned off nothing moves: the component rests on variant 1.
 * Geometry in [Spec] is read from Figma (1 px = 1 dp); colours come from NusukTokens.kt.
 * This mirrors the iOS `KaabaTawafView`.
 *
 * @param isPlaying pauses and resumes the loop where it is.
 * @param restartKey change this value to start again from variant 1.
 * @param stepDurationMillis milliseconds per step. Figma: 8000.
 */
@Composable
fun KaabaTawaf(
    modifier: Modifier = Modifier,
    theme: NusukBrandTheme = NusukBrandTheme.Gold,
    dark: Boolean = isSystemInDarkTheme(),
    isPlaying: Boolean = true,
    restartKey: Int = 0,
    stepDurationMillis: Int = Spec.STEP_MILLIS,
) {
    val colors = NusukPalettes.resolve(theme, dark)
    // The system "remove animations" setting (M10): no travel.
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    // Time played so far, in nanoseconds. Pausing keeps it; restarting clears it.
    var elapsedNanos by remember(restartKey) { mutableLongStateOf(0L) }
    LaunchedEffect(isPlaying, restartKey, animationsEnabled) {
        if (!isPlaying || !animationsEnabled) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            elapsedNanos += now - last
            last = now
        }
    }
    val stepNanos = stepDurationMillis.coerceAtLeast(10) * 1_000_000.0

    // The artwork is a picture, not a layout: it never mirrors in Arabic.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(Spec.WIDTH / Spec.HEIGHT)
                .clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            val fit = maxWidth / Spec.WIDTH.dp

            // Built at Figma size, then scaled as a whole to the width it is given.
            Box(
                modifier = Modifier
                    .requiredSize(Spec.WIDTH.dp, Spec.HEIGHT.dp)
                    .graphicsLayer { scaleX = fit; scaleY = fit },
                contentAlignment = Alignment.Center,
            ) {
                // Figma order: seven mask groups, then Kabaa on top.
                Rings(colors) { elapsedNanos / stepNanos }
                Kaaba()
            }
        }
    }
}

/**
 * "Fade": one radial gradient, surface-10-ink → surface-03-pearl, shown only through
 * the names (the names are the mask in Figma).
 */
@Composable
private fun Rings(colors: NusukColors, progress: () -> Double) {
    Box(
        modifier = Modifier
            .requiredSize(Spec.FADE_CANVAS.dp)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val centre = Offset(
                    (Spec.FADE_CENTER_X - Spec.WIDTH / 2 + Spec.FADE_CANVAS / 2).dp.toPx(),
                    (Spec.FADE_CENTER_Y - Spec.HEIGHT / 2 + Spec.FADE_CANVAS / 2).dp.toPx(),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.surface.ink10, colors.surface.pearl03),
                        center = centre,
                        radius = Spec.FADE_RADIUS.dp.toPx(),
                    ),
                    blendMode = BlendMode.SrcIn,
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Spec.rings.forEach { ring ->
            Image(
                painter = painterResource(ring.drawable),
                contentDescription = null,
                modifier = Modifier
                    .absoluteOffset(
                        x = (ring.centerX - Spec.WIDTH / 2).dp,
                        y = (ring.centerY - Spec.HEIGHT / 2).dp,
                    )
                    .requiredSize(ring.side.dp)
                    // Read inside the layer block, so a frame only moves the layer.
                    .graphicsLayer { rotationZ = ring.degrees(progress()) },
            )
        }
    }
}

/** `Kabaa` group, drawn in its own unrotated space (Figma coordinates) and then turned as a whole. */
@Composable
private fun Kaaba() {
    val ink = NusukPalettes.GoldLight.neutral.ink10
    val charcoal = NusukPalettes.GoldLight.neutral.charcoal08
    val smoke = NusukPalettes.GoldLight.neutral.smoke05
    val longing = NusukPalettes.GoldLight.surface.longing
    val door = NusukPalettes.GoldLight.surface.shade6

    Box(
        modifier = Modifier
            .absoluteOffset(
                x = (Spec.KAABA_CENTER_X - Spec.WIDTH / 2).dp,
                y = (Spec.KAABA_CENTER_Y - Spec.HEIGHT / 2).dp,
            )
            .requiredSize(Spec.KAABA_CANVAS_W.dp, Spec.KAABA_CANVAS_H.dp)
            .graphicsLayer { rotationZ = Spec.KAABA_DEGREES },
    ) {
        // "Shade": a blurred wedge behind the cube, 60 %. The blur needs Android 12 or later;
        // on older versions the wedge is left out rather than drawn sharp.
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            Canvas(
                modifier = Modifier
                    .requiredSize(Spec.KAABA_CANVAS_W.dp, Spec.KAABA_CANVAS_H.dp)
                    .alpha(Spec.SHADE_ALPHA)
                    .blur(Spec.SHADE_BLUR_RADIUS.dp, BlurredEdgeTreatment.Unbounded),
            ) {
                figmaSpace {
                    val wedge = Path().apply {
                        moveTo(67.689f, 118.968f)
                        lineTo(167.862f, 67.689f)
                        lineTo(167.862f, 163.39f)
                        lineTo(67.689f, 169.033f)
                        close()
                    }
                    drawPath(
                        path = wedge,
                        brush = Brush.linearGradient(
                            colors = listOf(ink.copy(alpha = 0f), ink),
                            start = Offset(105.254f, 131.49f),
                            end = Offset(165.775f, 118.67f),
                        ),
                    )
                }
            }
        }

        Canvas(modifier = Modifier.requiredSize(Spec.KAABA_CANVAS_W.dp, Spec.KAABA_CANVAS_H.dp)) {
            figmaSpace {
                // "Icon": 70.228 square, charcoal → smoke.
                val cube = Path().apply {
                    moveTo(168.03f, 67.428f)
                    lineTo(118.371f, 117.087f)
                    lineTo(168.03f, 166.746f)
                    lineTo(217.689f, 117.087f)
                    close()
                }
                drawPath(
                    path = cube,
                    brush = Brush.linearGradient(
                        colors = listOf(charcoal, smoke),
                        start = Offset(179.677f, 49.229f),
                        end = Offset(120.700f, 148.948f),
                    ),
                )
                // "Rectangle 212": the gold mark, surface-longing.
                val mark = Path().apply {
                    moveTo(121.353f, 116.728f)
                    lineTo(124.304f, 113.777f)
                    lineTo(127.256f, 116.728f)
                    lineTo(124.304f, 119.679f)
                    close()
                }
                drawPath(mark, color = longing)
                // "Rectangle 214": the door, surface-shade-6.
                val doorPath = Path().apply {
                    moveTo(174.564f, 157.598f)
                    lineTo(168.347f, 163.815f)
                    lineTo(161.899f, 157.367f)
                    cubicTo(165.333f, 153.933f, 170.899f, 153.933f, 174.333f, 157.367f)
                    close()
                }
                drawPath(doorPath, color = door)
            }
        }
    }
}

/** Draw with Figma px as the unit (1 px = 1 dp). */
private inline fun DrawScope.figmaSpace(block: DrawScope.() -> Unit) {
    scale(scale = 1.dp.toPx(), pivot = Offset.Zero, block = block)
}

// region Spec (Figma values, 1 px = 1 dp)

internal object Spec {
    /** Variant frame, `Property 1=1` (71426:44). */
    const val WIDTH = 523.386f
    const val HEIGHT = 528f

    /** Figma prototype: Smart Animate, 8000 ms per step, "Ease out" = cubic-bezier(0, 0, 0.58, 1). */
    const val STEP_MILLIS = 8000
    val easeOut = CubicBezierEasing(0f, 0f, 0.58f, 1f)

    /** "Fade" ellipse (522 × 527 at 1, 1): radial gradient handles resolved from its gradientTransform. */
    const val FADE_CANVAS = 600f
    const val FADE_RADIUS = 127f
    const val FADE_CENTER_X = 345.26f
    const val FADE_CENTER_Y = 216.33f

    /**
     * `Kabaa` group (71859:2404): its unrotated canvas, its centre in the variant frame,
     * and its rotation (Figma −89.4°, clockwise on screen).
     */
    const val KAABA_CANVAS_W = 235.551f
    const val KAABA_CANVAS_H = 236.722f
    const val KAABA_CENTER_X = 257.16f
    const val KAABA_CENTER_Y = 215.60f
    const val KAABA_DEGREES = 89.4f

    /**
     * "Shade": layer blur 67.69 (standard deviation 33.84), opacity 60 %.
     * Android's blur radius is not a standard deviation: sigma = 0.57735 × radius + 0.5.
     */
    const val SHADE_BLUR_RADIUS = 57.75f
    const val SHADE_ALPHA = 0.6f

    class Ring(
        @DrawableRes val drawable: Int,
        /** Square canvas of the exported ring, centred on its pivot. */
        val side: Float,
        /** Pivot inside the variant frame. */
        val centerX: Float,
        val centerY: Float,
        /** Starting rotation: Figma variant 1, in Figma degrees (counter-clockwise positive). */
        val rest: Double,
        /** Size of Figma's three steps (1 → 2, 2 → 3, 3 → 1), each applied counter-clockwise. */
        val steps: DoubleArray,
    ) {
        private val lap = steps.sum()

        /**
         * [progress] counts steps played: 2.5 is halfway through the third step.
         * `rotationZ` is clockwise for positive angles, so Figma degrees are negated.
         */
        fun degrees(progress: Double): Float {
            val whole = floor(progress).toLong()
            val index = (whole % steps.size).toInt()
            var turned = (whole / steps.size) * lap
            for (i in 0 until index) turned += steps[i]
            turned += steps[index] * easeOut.transform((progress - whole).toFloat())
            // Keep the angle small so it stays exact as a Float over a long run.
            return (-(rest + turned) % 360.0).toFloat()
        }
    }

    /** `_Tawaf Names` Status=01 (innermost) … Status=07 (outermost). */
    val rings = listOf(
        Ring(R.drawable.tawaf_names_1, 224f, 261.88f, 265.05f, 82.83, doubleArrayOf(75.0, 23.15, 51.85)),
        Ring(R.drawable.tawaf_names_2, 284f, 261.72f, 265.20f, -37.17, doubleArrayOf(45.0, 36.85, 8.15)),
        Ring(R.drawable.tawaf_names_3, 326f, 261.20f, 264.36f, 67.83, doubleArrayOf(60.0, 143.15, 83.15)),
        Ring(R.drawable.tawaf_names_4, 384f, 259.98f, 264.58f, -67.17, doubleArrayOf(75.0, 81.85, 6.85)),
        Ring(R.drawable.tawaf_names_5, 432f, 261.56f, 264.61f, -52.17, doubleArrayOf(60.0, 23.15, 83.15)),
        Ring(R.drawable.tawaf_names_6, 484f, 262.24f, 265.80f, 97.83, doubleArrayOf(90.0, 83.15, 6.85)),
        Ring(R.drawable.tawaf_names_7, 538f, 262.21f, 264.31f, -97.17, doubleArrayOf(105.0, 51.85, 53.15)),
    )
}

// endregion
