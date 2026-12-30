package sa.nusuk.motion

import android.animation.ValueAnimator
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import sa.nusuk.designlanguage.NusukBorder
import sa.nusuk.designlanguage.NusukBrandTheme
import sa.nusuk.designlanguage.NusukButton
import sa.nusuk.designlanguage.NusukColors
import sa.nusuk.designlanguage.NusukOpacity
import sa.nusuk.designlanguage.NusukPalettes
import sa.nusuk.designlanguage.NusukSpace
import sa.nusuk.designlanguage.NusukType
import kotlin.math.roundToInt

/**
 * Teaches how to bookmark a verse: long press the verse, pick a bookmark type in the sheet,
 * close the sheet, and the verse shows its bookmark.
 *
 * Screens: Figma 📜 Quran › section "Animation" (1609:81761).
 * The composable is the top of a phone showing those screens, fading out at the bottom so it
 * sits on any background. Its shape is 437 × 455.5 (235 × 245 dp in the empty state); it
 * scales with its width. The four screen layers are images exported from the Figma screens
 * (res/drawable-nodpi/bookmark_*.png); the Quran text is the Mushaf artwork itself and is never
 * redrawn. They show the light theme in Arabic.
 *
 * It plays once and rests on the bookmarked verse. Change [restartKey] to play it again, or give a
 * [replayLabel] to show a replay button under the picture. When the system has animations turned off
 * it shows that last frame, still, and there is nothing to replay. The phone frame and the touch point are not DL components
 * (Proposed): they are drawn with DL colours and opacities. This mirrors the iOS `BookmarkHintView`.
 *
 * @param isPlaying pauses and resumes it where it is.
 * @param restartKey change this value to start again from the first frame.
 * @param replayLabel text of the replay button, already localized. The button appears under the picture
 * once it has played; its space is kept from the start, so nothing moves. `null` leaves it out.
 * @param dark the theme of the replay button. The picture is light in both.
 */
@Composable
fun BookmarkHint(
    modifier: Modifier = Modifier,
    theme: NusukBrandTheme = NusukBrandTheme.Gold,
    isPlaying: Boolean = true,
    restartKey: Int = 0,
    replayLabel: String? = null,
    dark: Boolean = isSystemInDarkTheme(),
) {
    // The exported screens are light, so the overlays use the light palette in both modes.
    val colors = NusukPalettes.resolve(theme, false)
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    val mushaf = ImageBitmap.imageResource(R.drawable.bookmark_mushaf)
    val mushafSaved = ImageBitmap.imageResource(R.drawable.bookmark_mushaf_saved)
    val sheet = ImageBitmap.imageResource(R.drawable.bookmark_sheet)
    val sheetSaved = ImageBitmap.imageResource(R.drawable.bookmark_sheet_saved)

    // Time played so far, in nanoseconds. Pausing keeps it; restarting clears it.
    var replays by remember { mutableIntStateOf(0) }
    var elapsedNanos by remember(restartKey, replays) { mutableLongStateOf(0L) }
    LaunchedEffect(isPlaying, restartKey, replays, animationsEnabled) {
        if (!isPlaying || !animationsEnabled) return@LaunchedEffect
        var last = withFrameNanos { it }
        // Stops by itself on the bookmarked verse.
        while (!BookmarkSpec.isDone(elapsedNanos)) {
            val now = withFrameNanos { it }
            elapsedNanos += now - last
            last = now
        }
    }

    val picture: @Composable (Modifier) -> Unit = { pictureModifier ->
        Picture(pictureModifier, colors, mushaf, mushafSaved, sheet, sheetSaved) {
            if (animationsEnabled) BookmarkSpec.frame(elapsedNanos) else BookmarkSpec.Frame.Rest
        }
    }

    if (replayLabel == null || !animationsEnabled) {
        picture(modifier)
    } else {
        val finished by remember(restartKey, replays) { derivedStateOf { BookmarkSpec.isDone(elapsedNanos) } }
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NusukSpace.Xs),
        ) {
            picture(Modifier)
            ReplayButton(replayLabel, NusukPalettes.resolve(theme, dark), visible = finished) { replays += 1 }
        }
    }
}

@Composable
private fun ReplayButton(label: String, colors: NusukColors, visible: Boolean, onClick: () -> Unit) {
    // DL `ui` token, ease-out, to arrive; it leaves at once when tapped.
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (visible) tween(250, easing = CubicBezierEasing(0f, 0f, 0.2f, 1f)) else snap(),
        label = "replay",
    )
    Box(
        modifier = Modifier
            .graphicsLayer { this.alpha = alpha }
            .then(if (visible) Modifier else Modifier.clearAndSetSemantics {})
            .clip(CircleShape)
            .background(colors.button.secondarySurface)
            .clickable(enabled = visible, role = Role.Button, onClick = onClick)
            // Android's 48 dp touch target.
            .heightIn(min = NusukButton.HeightLr)
            .padding(horizontal = NusukButton.PaddingMd),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(label, style = NusukType.Notes1Regular.copy(color = colors.button.secondaryContent))
    }
}

/** A picture of a phone, drawn in its own coordinates: it never mirrors. */
@Composable
private fun Picture(
    modifier: Modifier,
    colors: NusukColors,
    mushaf: ImageBitmap,
    mushafSaved: ImageBitmap,
    sheet: ImageBitmap,
    sheetSaved: ImageBitmap,
    currentFrame: () -> BookmarkSpec.Frame,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(BookmarkSpec.CANVAS_WIDTH / BookmarkSpec.CANVAS_HEIGHT)
            // Drawn off screen so the fade at the bottom can erase to nothing.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .clearAndSetSemantics {},
    ) {
        val frame = currentFrame()
        val scale = size.width / BookmarkSpec.CANVAS_WIDTH
        val bezel = BookmarkSpec.BEZEL * scale
        val screenRadius = BookmarkSpec.SCREEN_RADIUS * scale
        val screenWidth = BookmarkSpec.WIDTH * scale

        // The phone's body. It runs past the bottom, so its bottom corners are never seen.
        val bodyRadius = CornerRadius(screenRadius + bezel)
        drawRoundRect(colors.text.heading, size = Size(size.width, size.height * 2), cornerRadius = bodyRadius)
        val rim = BookmarkSpec.RIM * scale
        drawRoundRect(
            colors.surface.mist04,
            topLeft = Offset(rim / 2, rim / 2),
            size = Size(size.width - rim, size.height * 2),
            cornerRadius = CornerRadius(screenRadius + bezel - rim / 2),
            style = Stroke(rim),
        )

        // The screen, in screen units (402 wide), with its top corners rounded.
        val screen = Path().apply {
            addRoundRect(
                RoundRect(
                    Rect(0f, 0f, screenWidth, size.height),
                    topLeft = CornerRadius(screenRadius), topRight = CornerRadius(screenRadius),
                ),
            )
        }
        translate(bezel, bezel) {
            clipPath(screen) {
                fun layer(image: ImageBitmap, top: Float, height: Float, alpha: Float) {
                    if (alpha <= 0f) return
                    drawImage(
                        image = image,
                        dstOffset = IntOffset(0, (top * scale).roundToInt()),
                        dstSize = IntSize(screenWidth.roundToInt(), (height * scale).roundToInt()),
                        alpha = alpha,
                        filterQuality = FilterQuality.High,
                    )
                }

                layer(mushaf, 0f, BookmarkSpec.HEIGHT, 1f)
                layer(mushafSaved, 0f, BookmarkSpec.HEIGHT, frame.saved)

                drawRect(colors.overlay.backdrop, size = Size(screenWidth, size.height), alpha = frame.sheet)

                // The finger on the verse stays on the page: the sheet rises over it.
                frame.touch?.takeIf { it.onPage }?.let { touchPoint(it, colors.text.heading, scale) }

                if (frame.sheet > 0f) {
                    val sheetTop = BookmarkSpec.SHEET_START -
                        (BookmarkSpec.SHEET_START - BookmarkSpec.SHEET_TOP) * frame.sheet
                    layer(sheet, sheetTop, BookmarkSpec.SHEET_HEIGHT, 1f)
                    layer(sheetSaved, sheetTop, BookmarkSpec.SHEET_HEIGHT, frame.chipSaved)
                }

                frame.touch?.takeIf { !it.onPage }?.let { touchPoint(it, colors.text.heading, scale) }
            }
        }

        // The fade at the bottom: keeps what is drawn above, erases to nothing below.
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Black, BookmarkSpec.FADE_FROM to Color.Black, 1f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    }
}

private fun DrawScope.touchPoint(touch: BookmarkSpec.Touch, color: Color, scale: Float) {
    val center = Offset(touch.x * scale, touch.y * scale)
    val radius = BookmarkSpec.TOUCH_DIAMETER * scale / 2
    withTransform({ scale(touch.scale, touch.scale, center) }) {
        drawCircle(color, radius, center, alpha = NusukOpacity.Focus * touch.opacity)
        val border = NusukBorder.Medium.toPx()
        drawCircle(
            color, radius - border / 2, center,
            alpha = NusukOpacity.Disabled * touch.opacity, style = Stroke(border),
        )
        // Fills round while the finger stays down: the press is a long one.
        if (touch.hold > 0f) {
            val ring = radius + NusukSpace.Xxs.toPx()
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * touch.hold,
                useCenter = false,
                topLeft = Offset(center.x - ring, center.y - ring),
                size = Size(ring * 2, ring * 2),
                alpha = touch.opacity,
                style = Stroke(NusukBorder.Thick.toPx(), cap = StrokeCap.Round),
            )
        }
    }
}

private object BookmarkSpec {
    /** The part of the 402 × 874 screen that is shown: its top 438. */
    const val WIDTH = 402f
    const val HEIGHT = 438f
    /** The phone's edge around the screen, and the lighter rim on it, in screen units. */
    const val BEZEL = 17.5f
    const val RIM = 3f
    /** DL `radius-ios` (54), the screen's corner, in screen units. */
    const val SCREEN_RADIUS = 54f
    /** The whole picture: the screen plus the edge on the left, right and top. */
    const val CANVAS_WIDTH = WIDTH + BEZEL * 2
    const val CANVAS_HEIGHT = HEIGHT + BEZEL
    /** Where the fade to nothing begins, as a share of the height. */
    const val FADE_FROM = 0.86f

    /**
     * Where the top of the sheet rests and where it starts from (just below the part of the screen that is shown),
     * and the height of the sheet image, in screen units.
     */
    const val SHEET_TOP = 71f
    const val SHEET_START = 480f
    const val SHEET_HEIGHT = 400f
    const val TOUCH_DIAMETER = 48f

    // Where the finger goes, in screen units.
    private val verse = Offset(80f, 309f)               // verse 21 of Al-Layl, the last on its line
    private val chip = Offset(333f, SHEET_TOP + 177f)    // the «توقف» chip
    private val close = Offset(40f, SHEET_TOP + 41f)    // the sheet's close button

    // Timeline, in seconds.
    private const val PRESS_AT = 0.8f
    private const val PRESS_HOLD = 0.5f
    private const val SHEET_UP_AT = 1.7f
    private const val SHEET_UP = 0.9f       // slower than a real sheet, so the eye can follow it
    private const val CHIP_AT = 3.2f
    private const val CLOSE_AT = 4.8f
    private const val SHEET_DOWN = 0.4f     // DL `page` token
    /** From a touch appearing to the finger being down. */
    private const val TAP_DOWN = 0.5f
    /**
     * The sheet has gone: it rests on the bookmarked verse. What moves runs from [PRESS_AT] to here,
     * 4.9 s: motion that starts by itself stops within 5 s (M10, WCAG 2.2.2).
     */
    private const val END = CLOSE_AT + TAP_DOWN + SHEET_DOWN

    /** DL ease-in-out. */
    private val sheetRise = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    private val easeIn = CubicBezierEasing(0.4f, 0f, 1f, 1f)

    /** [hold]: 0…1 while a long press is held, 0 for a tap. [onPage]: the touch on the verse, under the sheet. */
    class Touch(val x: Float, val y: Float, val opacity: Float, val scale: Float, val hold: Float, val onPage: Boolean)

    /** [saved]: the verse shows its bookmark. [sheet]: the sheet is up. [chipSaved]: the chip is filled. All 0…1. */
    class Frame(val saved: Float, val sheet: Float, val chipSaved: Float, val touch: Touch?) {
        companion object {
            val Rest = Frame(1f, 0f, 1f, null)
        }
    }

    fun isDone(elapsedNanos: Long): Boolean = elapsedNanos / 1e9 >= END

    fun frame(elapsedNanos: Long): Frame {
        if (isDone(elapsedNanos)) return Frame.Rest
        val t = (elapsedNanos / 1e9).toFloat()
        val chipDown = CHIP_AT + TAP_DOWN
        val closeDown = CLOSE_AT + TAP_DOWN

        val up = sheetRise.transform(ramp(t, SHEET_UP_AT, SHEET_UP))
        val down = easeIn.transform(ramp(t, closeDown, SHEET_DOWN))

        val chipSaved = ramp(t, chipDown, 0.25f)

        val touch = gesture(t, PRESS_AT, PRESS_HOLD, verse)
            ?: gesture(t, CHIP_AT, 0f, chip)
            ?: gesture(t, CLOSE_AT, 0f, close)

        // The verse changes under the sheet, with the chip.
        return Frame(chipSaved, up * (1f - down), chipSaved, touch)
    }

    /** One touch: the point fades in, presses, holds for [hold], lifts and fades out. */
    private fun gesture(t: Float, start: Float, hold: Float, point: Offset): Touch? {
        if (t < start || t >= start + 0.9f + hold) return null
        val appear = ramp(t, start, 0.25f)
        val press = ramp(t, start + 0.35f, 0.15f)
        val lift = ramp(t, start + TAP_DOWN + hold, 0.15f)
        val leave = ramp(t, start + 0.65f + hold, 0.25f)
        return Touch(
            x = point.x,
            y = point.y,
            opacity = appear * (1f - leave),
            scale = 1f - 0.15f * (press - lift),
            hold = if (hold > 0f) ramp(t, start + TAP_DOWN, hold) * (1f - lift) else 0f,
            onPage = hold > 0f,
        )
    }

    /** 0 before [start], 1 after [start] + [duration], linear between. */
    private fun ramp(t: Float, start: Float, duration: Float): Float =
        ((t - start) / duration).coerceIn(0f, 1f)
}
