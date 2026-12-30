package sa.nusuk.motion

import android.animation.ValueAnimator
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import sa.nusuk.designlanguage.NusukBrandTheme
import sa.nusuk.designlanguage.NusukPalettes
import kotlin.math.hypot

/**
 * A signature that writes itself, as a hint for where to sign.
 *
 * Artwork: Figma 🎨 Icons › `signature`, Style=Stroke, Type=Standard (64404:19657).
 * The icon is an outlined shape 1.5 wide. To allow a lighter line, the composable draws the
 * icon's centre line instead ([SignatureSpec.strokes], traced by hand over the icon) as a
 * stroke of [lineWidth], up to the point the pen has reached.
 *
 * It plays once: write → hold → fade out. Change [restartKey] to play it again.
 * When the system has animations turned off nothing is drawn: the whole signature is shown, still.
 * The ink colour is `surface-04-mist` from NusukTokens.kt, so it follows dark mode.
 * This mirrors the iOS `SignatureDrawView`.
 *
 * @param isPlaying pauses and resumes the loop where it is.
 * @param restartKey change this value to start again from an empty line.
 * @param inkOpacity how strong the ink is, 0…1.
 * @param lineWidth thickness of the line, in the icon's 24 × 24 units. The Figma icon is 1.5.
 */
@Composable
fun SignatureDraw(
    modifier: Modifier = Modifier,
    theme: NusukBrandTheme = NusukBrandTheme.Gold,
    dark: Boolean = isSystemInDarkTheme(),
    isPlaying: Boolean = true,
    restartKey: Int = 0,
    lineWidth: Float = SignatureSpec.LINE_WIDTH,
    inkOpacity: Float = SignatureSpec.INK_OPACITY,
) {
    val ink = NusukPalettes.resolve(theme, dark).surface.mist04
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    // Time played so far, in nanoseconds. Pausing keeps it; restarting clears it.
    var elapsedNanos by remember(restartKey) { mutableLongStateOf(0L) }
    LaunchedEffect(isPlaying, restartKey, animationsEnabled) {
        if (!isPlaying || !animationsEnabled) return@LaunchedEffect
        var last = withFrameNanos { it }
        // Stops by itself once the line has faded out.
        while (!SignatureSpec.isDone(elapsedNanos)) {
            val now = withFrameNanos { it }
            elapsedNanos += now - last
            last = now
        }
    }

    // Drawn in its own coordinates, so it never mirrors in Arabic.
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(SignatureSpec.WIDTH / SignatureSpec.HEIGHT)
            .clearAndSetSemantics { }
            .graphicsLayer {
                alpha = inkOpacity * (if (animationsEnabled) SignatureSpec.frame(elapsedNanos).opacity else 1f)
            },
    ) {
        val drawn = if (animationsEnabled) SignatureSpec.frame(elapsedNanos).drawn else 1f
        val scale = size.width / SignatureSpec.WIDTH
        drawPath(
            path = SignatureSpec.penPath(drawn, scale),
            color = ink,
            style = Stroke(lineWidth * scale, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

internal object SignatureSpec {
    /** The icon's 24 × 24 frame; the pen path is traced in the same units. */
    const val WIDTH = 24f
    const val HEIGHT = 24f

    /** Lighter than the Figma icon, which is 1.5. */
    const val LINE_WIDTH = 0.6f

    /** Full strength: the mist colour is already quiet. */
    const val INK_OPACITY = 1f

    /**
     * The order the hand moves: the signature in one line from its lower left end, then the underline.
     * The first list is a smooth curve through hand-placed points, sampled.
     */
    val strokes: List<List<Offset>> = listOf(
        listOf(
            Offset(2.000f, 22.000f), Offset(2.260f, 21.670f), Offset(2.550f, 21.310f), Offset(2.860f, 20.920f),
            Offset(3.160f, 20.520f), Offset(3.450f, 20.130f), Offset(3.710f, 19.750f), Offset(3.960f, 19.370f),
            Offset(4.200f, 18.990f), Offset(4.430f, 18.610f), Offset(4.660f, 18.230f), Offset(4.870f, 17.870f),
            Offset(5.050f, 17.550f), Offset(5.200f, 17.270f), Offset(5.330f, 17.040f), Offset(5.440f, 16.810f),
            Offset(5.560f, 16.570f), Offset(5.680f, 16.300f), Offset(5.810f, 16.010f), Offset(5.940f, 15.710f),
            Offset(6.070f, 15.400f), Offset(6.200f, 15.100f), Offset(6.340f, 14.800f), Offset(6.470f, 14.500f),
            Offset(6.600f, 14.200f), Offset(6.730f, 13.890f), Offset(6.870f, 13.590f), Offset(6.990f, 13.300f),
            Offset(7.110f, 13.030f), Offset(7.210f, 12.770f), Offset(7.300f, 12.530f), Offset(7.400f, 12.260f),
            Offset(7.510f, 11.930f), Offset(7.640f, 11.510f), Offset(7.790f, 11.040f), Offset(7.940f, 10.530f),
            Offset(8.090f, 10.010f), Offset(8.220f, 9.500f), Offset(8.340f, 9.000f), Offset(8.440f, 8.500f),
            Offset(8.530f, 7.990f), Offset(8.600f, 7.490f), Offset(8.650f, 6.980f), Offset(8.690f, 6.490f),
            Offset(8.700f, 6.030f), Offset(8.700f, 5.600f), Offset(8.680f, 5.210f), Offset(8.640f, 4.850f),
            Offset(8.580f, 4.530f), Offset(8.510f, 4.230f), Offset(8.410f, 3.960f), Offset(8.280f, 3.700f),
            Offset(8.100f, 3.420f), Offset(7.860f, 3.120f), Offset(7.560f, 2.820f), Offset(7.240f, 2.540f),
            Offset(6.890f, 2.310f), Offset(6.540f, 2.150f), Offset(6.180f, 2.070f), Offset(5.810f, 2.040f),
            Offset(5.440f, 2.080f), Offset(5.070f, 2.170f), Offset(4.700f, 2.330f), Offset(4.350f, 2.530f),
            Offset(4.030f, 2.780f), Offset(3.750f, 3.060f), Offset(3.510f, 3.380f), Offset(3.300f, 3.740f),
            Offset(3.120f, 4.130f), Offset(2.960f, 4.560f), Offset(2.820f, 5.020f), Offset(2.720f, 5.510f),
            Offset(2.650f, 6.000f), Offset(2.620f, 6.500f), Offset(2.620f, 7.000f), Offset(2.650f, 7.500f),
            Offset(2.710f, 8.000f), Offset(2.790f, 8.500f), Offset(2.900f, 9.000f), Offset(3.030f, 9.500f),
            Offset(3.200f, 10.010f), Offset(3.390f, 10.530f), Offset(3.600f, 11.040f), Offset(3.810f, 11.510f),
            Offset(4.010f, 11.920f), Offset(4.170f, 12.250f), Offset(4.320f, 12.520f), Offset(4.470f, 12.770f),
            Offset(4.650f, 13.060f), Offset(4.870f, 13.400f), Offset(5.130f, 13.780f), Offset(5.390f, 14.180f),
            Offset(5.660f, 14.550f), Offset(5.910f, 14.900f), Offset(6.150f, 15.220f), Offset(6.370f, 15.490f),
            Offset(6.580f, 15.700f), Offset(6.770f, 15.860f), Offset(6.950f, 15.960f), Offset(7.130f, 15.980f),
            Offset(7.320f, 15.930f), Offset(7.520f, 15.780f), Offset(7.740f, 15.560f), Offset(7.970f, 15.290f),
            Offset(8.200f, 14.980f), Offset(8.440f, 14.650f), Offset(8.690f, 14.310f), Offset(8.950f, 13.960f),
            Offset(9.220f, 13.610f), Offset(9.510f, 13.270f), Offset(9.810f, 12.960f), Offset(10.100f, 12.680f),
            Offset(10.370f, 12.460f), Offset(10.620f, 12.300f), Offset(10.840f, 12.200f), Offset(11.050f, 12.160f),
            Offset(11.250f, 12.160f), Offset(11.470f, 12.190f), Offset(11.680f, 12.270f), Offset(11.890f, 12.380f),
            Offset(12.100f, 12.530f), Offset(12.310f, 12.720f), Offset(12.510f, 12.960f), Offset(12.710f, 13.230f),
            Offset(12.890f, 13.530f), Offset(13.070f, 13.870f), Offset(13.230f, 14.240f), Offset(13.370f, 14.620f),
            Offset(13.460f, 14.980f), Offset(13.490f, 15.330f), Offset(13.490f, 15.650f), Offset(13.450f, 15.920f),
            Offset(13.390f, 16.150f), Offset(13.310f, 16.310f), Offset(13.220f, 16.410f), Offset(13.110f, 16.460f),
            Offset(12.990f, 16.470f), Offset(12.870f, 16.430f), Offset(12.740f, 16.350f), Offset(12.620f, 16.230f),
            Offset(12.530f, 16.080f), Offset(12.460f, 15.900f), Offset(12.430f, 15.690f), Offset(12.420f, 15.450f),
            Offset(12.440f, 15.160f), Offset(12.490f, 14.840f), Offset(12.570f, 14.470f), Offset(12.680f, 14.090f),
            Offset(12.830f, 13.700f), Offset(13.020f, 13.320f), Offset(13.250f, 12.940f), Offset(13.530f, 12.570f),
            Offset(13.840f, 12.200f), Offset(14.190f, 11.850f), Offset(14.570f, 11.530f), Offset(14.950f, 11.260f),
            Offset(15.310f, 11.100f), Offset(15.620f, 11.060f), Offset(15.900f, 11.120f), Offset(16.150f, 11.250f),
            Offset(16.400f, 11.430f), Offset(16.650f, 11.640f), Offset(16.900f, 11.880f), Offset(17.150f, 12.140f),
            Offset(17.400f, 12.380f), Offset(17.650f, 12.610f), Offset(17.890f, 12.820f), Offset(18.150f, 13.010f),
            Offset(18.410f, 13.190f), Offset(18.680f, 13.360f), Offset(18.960f, 13.500f), Offset(19.260f, 13.600f),
            Offset(19.580f, 13.630f), Offset(19.930f, 13.600f), Offset(20.290f, 13.500f), Offset(20.640f, 13.350f),
            Offset(20.980f, 13.190f), Offset(21.280f, 13.010f), Offset(21.560f, 12.830f), Offset(21.790f, 12.660f),
            Offset(22.000f, 12.500f),
        ),
        listOf(Offset(9f, 21f), Offset(19f, 21f)),
    )

    private fun distance(a: Offset, b: Offset) = hypot(b.x - a.x, b.y - a.y)

    private val totalLength: Float =
        strokes.sumOf { s -> s.zipWithNext { a, b -> distance(a, b).toDouble() }.sum() }.toFloat()

    /** The pen path up to [drawn] (0…1 of its length), scaled to the screen. */
    fun penPath(drawn: Float, scale: Float): Path {
        val path = Path()
        var left = totalLength * drawn.coerceIn(0f, 1f)
        if (left <= 0f) return path
        for (stroke in strokes) {
            path.moveTo(stroke[0].x * scale, stroke[0].y * scale)
            for (i in 1 until stroke.size) {
                val a = stroke[i - 1]
                val b = stroke[i]
                val length = distance(a, b)
                if (length >= left) {
                    val t = left / length
                    path.lineTo((a.x + (b.x - a.x) * t) * scale, (a.y + (b.y - a.y) * t) * scale)
                    return path
                }
                path.lineTo(b.x * scale, b.y * scale)
                left -= length
            }
        }
        return path
    }

    // Timeline, in seconds. It plays once.
    /** Writing time, at a steady pen speed. */
    private const val DRAW = 0.9
    private const val HOLD = 1.2
    /** DL `page` token (400 ms) for the exit. */
    private const val FADE = 0.4

    /** DL ease-in for an exit. */
    private val easeIn = CubicBezierEasing(0.4f, 0f, 1f, 1f)

    /** [drawn]: how much of the pen path is drawn, 0…1. */
    class Frame(val drawn: Float, val opacity: Float) {
        companion object {
            val Complete = Frame(1f, 1f)
        }
    }

    fun isDone(elapsedNanos: Long): Boolean = elapsedNanos / 1e9 >= DRAW + HOLD + FADE

    fun frame(elapsedNanos: Long): Frame {
        val t = elapsedNanos / 1e9
        if (t < DRAW) return Frame((t / DRAW).toFloat(), 1f)
        val leaving = ((t - DRAW - HOLD) / FADE).toFloat()
        return when {
            leaving <= 0f -> Frame.Complete
            leaving >= 1f -> Frame(1f, 0f)
            else -> Frame(1f, 1f - easeIn.transform(leaving))
        }
    }
}
