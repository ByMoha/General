package sa.nusuk.motion

import android.animation.ValueAnimator
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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

/**
 * Shows what people can adjust in the Mushaf, one setting at a time: reading mode, colour,
 * line height, word size and ornament, starting from the settings tab.
 *
 * Storyboard: Figma 📜 Quran › section "Animation 02" (1772:26183). It takes the place of the gray
 * rectangle in the "Check out new features" sheet (1757:54259). Its shape is 354 × 320, it scales with
 * its width, and its background is clear.
 *
 * The Quran text is never typed or redrawn: whole words are cut from the Figma Mushaf artwork
 * (Ad-Duha, 1629:85668) and only moved and scaled. Words, labels and headers are in one image,
 * res/drawable-nodpi/quran_settings_art.png; cards, slider and touches are drawn here. It shows the
 * light theme in Arabic.
 *
 * It plays once and rests on the last setting. Change [restartKey] to play it again, or give a
 * [replayLabel] to show a replay button under the picture. It is longer than 5 s, so a tap on the
 * picture pauses and resumes it (WCAG 2.2.2). When the system has animations turned off it shows the
 * last frame, still. The touch points are not DL components (Proposed): they are drawn with DL colours
 * and opacities. This mirrors the iOS `QuranSettingsView`.
 *
 * @param isPlaying pauses and resumes it where it is.
 * @param restartKey change this value to start again from the first frame.
 * @param replayLabel text of the replay button, already localized. The button appears under the picture
 * once it has played; its space is kept from the start, so nothing moves. `null` leaves it out.
 * @param dark the theme of the replay button. The picture is light in both.
 */
@Composable
fun QuranSettings(
    modifier: Modifier = Modifier,
    theme: NusukBrandTheme = NusukBrandTheme.Gold,
    isPlaying: Boolean = true,
    restartKey: Int = 0,
    replayLabel: String? = null,
    dark: Boolean = isSystemInDarkTheme(),
) {
    // The artwork is light, so what is drawn around it uses the light palette in both modes.
    val colors = NusukPalettes.resolve(theme, false)
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val art = ImageBitmap.imageResource(R.drawable.quran_settings_art)
    val painter = remember(colors, art) {
        // The words are drawn smaller than they are stored: mipmaps keep them smooth.
        art.asAndroidBitmap().setHasMipMap(true)
        SettingsPainter(colors, art)
    }

    // Time played so far, in nanoseconds. Pausing keeps it; restarting clears it.
    var replays by remember { mutableIntStateOf(0) }
    var elapsedNanos by remember(restartKey, replays) { mutableLongStateOf(0L) }
    // Paused by a tap on the picture.
    var tapPaused by remember(restartKey, replays) { mutableStateOf(false) }
    LaunchedEffect(isPlaying, tapPaused, restartKey, replays, animationsEnabled) {
        if (!isPlaying || tapPaused || !animationsEnabled) return@LaunchedEffect
        var last = withFrameNanos { it }
        // Stops by itself on the last setting.
        while (!SettingsSpec.isDone(elapsedNanos)) {
            val now = withFrameNanos { it }
            elapsedNanos += now - last
            last = now
        }
    }

    val picture: @Composable (Modifier) -> Unit = { pictureModifier ->
        Canvas(
            modifier = pictureModifier
                .fillMaxWidth()
                .aspectRatio(SettingsSpec.WIDTH / SettingsSpec.HEIGHT)
                .pointerInput(isPlaying, animationsEnabled, restartKey, replays) {
                    detectTapGestures {
                        if (isPlaying && animationsEnabled && !SettingsSpec.isDone(elapsedNanos)) tapPaused = !tapPaused
                    }
                }
                .clearAndSetSemantics {},
        ) {
            val time = if (animationsEnabled) (elapsedNanos / 1e9).toFloat() else SettingsSpec.end
            scale(size.width / SettingsSpec.WIDTH, pivot = Offset.Zero) {
                with(painter) { draw(time, tapPaused) }
            }
        }
    }

    if (replayLabel == null || !animationsEnabled) {
        picture(modifier)
    } else {
        val finished by remember(restartKey, replays) { derivedStateOf { SettingsSpec.isDone(elapsedNanos) } }
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NusukSpace.Xs),
        ) {
            picture(Modifier)
            SettingsReplayButton(replayLabel, NusukPalettes.resolve(theme, dark), visible = finished) { replays += 1 }
        }
    }
}

@Composable
private fun SettingsReplayButton(label: String, colors: NusukColors, visible: Boolean, onClick: () -> Unit) {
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

/** Draws one moment of the animation, in the 354 × 320 units of the Figma frames. It never mirrors. */
private class SettingsPainter(private val colors: NusukColors, private val art: ImageBitmap) {
    private val layerPaint = Paint()

    fun DrawScope.draw(time: Float, paused: Boolean) {
        SettingsSpec.scenes.forEachIndexed { index, scene ->
            val t = time - scene.start
            // Arrives with ease-out over the DL `page` token; leaves with ease-in, faster. One is gone
            // before the next arrives, so nothing ever shows through the Quran text.
            val arrive = if (index == 0) 1f else SettingsSpec.easeOut(SettingsSpec.ramp(t, 0f, 0.4f))
            val leave = if (index == SettingsSpec.scenes.lastIndex) 0f
            else SettingsSpec.easeIn(SettingsSpec.ramp(t, scene.duration - 0.2f, 0.2f))
            val opacity = arrive * (1f - leave)
            if (opacity <= 0f) return@forEachIndexed

            translate(0f, 8f * (1f - arrive)) {
                layer(opacity) {
                    when (scene.kind) {
                        SettingsSpec.Kind.Tabs -> tabs(t)
                        SettingsSpec.Kind.Mode -> mode(t)
                        SettingsSpec.Kind.Colour -> colour(t)
                        SettingsSpec.Kind.LineHeight -> lineHeight(t)
                        SettingsSpec.Kind.WordSize -> wordSize(t)
                        SettingsSpec.Kind.Ornament -> ornament(t)
                    }
                }
            }
        }
        if (paused) pausedBadge()
    }

    // Scenes

    private fun DrawScope.tabs(t: Float) {
        for (box in listOf(Rect(23.5f, 130f, 270.5f, 181f), Rect(279.6f, 130f, 330.6f, 181f))) {
            val radius = CornerRadius(box.height / 2)
            drawRoundRect(
                Brush.verticalGradient(
                    listOf(colors.surface.ivory02, colors.surface.white01), startY = box.top, endY = box.top + 18f,
                ),
                box.topLeft, box.size, radius,
            )
            drawRoundRect(colors.surface.ivory02, box.topLeft, box.size, radius, Stroke(SettingsSpec.HAIRLINE))
        }
        val pressed = SettingsSpec.ramp(t, SettingsSpec.TAB_TAP + SettingsSpec.TAP_DOWN - 0.1f, 0.1f)
        drawRoundRect(
            colors.surface.pearl03, Offset(28.5f, 134.5f), Size(62.5f, 42f), CornerRadius(21f), alpha = 0.7f * pressed,
        )
        sprite(SettingsArt.tabSettings)
        sprite(SettingsArt.tabBookmarks)
        sprite(SettingsArt.tabIndex)
        sprite(SettingsArt.tabSearch)
        sprite(SettingsArt.tabNusuk)
        drawRoundRect(colors.surface.ink10, Offset(117.7f, 188.4f), Size(118.2f, 4.1f), CornerRadius(2.05f))
        touch(SettingsSpec.tap(t, SettingsSpec.TAB_TAP, Offset(59.8f, 155.5f)))
    }

    private fun DrawScope.mode(t: Float) {
        val down = SettingsSpec.MODE_TAP + SettingsSpec.TAP_DOWN
        val selected = SettingsSpec.easeOut(SettingsSpec.ramp(t, down, 0.15f))
        val field = SettingsSpec.easeOut(SettingsSpec.ramp(t, down + 0.15f, 0.4f))
        // Centred while the language field is not there; moves up to make room for it.
        translate(0f, 29f * (1f - field)) {
            sprite(SettingsArt.titleMode)
            choice(Rect(18.6f, 105.4f, 175f, 189.9f), selected)
            choice(Rect(181.5f, 105.4f, 337.9f, 189.9f), 1f - selected)
            sprite(SettingsArt.modeTranslation)
            sprite(SettingsArt.modeMushaf)
            if (field > 0f) {
                translate(0f, -10f * (1f - field)) {
                    layer(field) {
                        card(Rect(18.6f, 196.5f, 337.9f, 247.4f), 14.8f)
                        sprite(SettingsArt.language)
                    }
                }
            }
            touch(SettingsSpec.tap(t, SettingsSpec.MODE_TAP, Offset(96.8f, 158f)))
        }
    }

    private class Swatch(val x: Float, val fill: Color, val mark: Color, val sprite: Sprite, val selected: Float)

    private fun DrawScope.colour(t: Float) {
        sprite(SettingsArt.titleColour)
        val toGreen = SettingsSpec.ramp(t, SettingsSpec.GREEN_TAP + SettingsSpec.TAP_DOWN, 0.15f)
        val toBlue = SettingsSpec.ramp(t, SettingsSpec.BLUE_TAP + SettingsSpec.TAP_DOWN, 0.15f)
        val none = colors.surface.ivory02
        val swatches = listOf(
            Swatch(263.2f, colors.quran.background, SettingsSpec.GoldMark, SettingsArt.colourGold, 1f - toGreen),
            Swatch(184.4f, colors.quran.emeraldShade.copy(alpha = 0.25f), colors.quran.emerald, SettingsArt.colourGreen, toGreen - toBlue),
            Swatch(105.6f, SettingsSpec.BlueShade.copy(alpha = 0.15f), SettingsSpec.BlueMark, SettingsArt.colourBlue, toBlue),
            Swatch(26.8f, colors.surface.ivory02.copy(alpha = 0.5f), none, SettingsArt.colourGrey, 0f),
            Swatch(-52f, SettingsSpec.Purple.copy(alpha = 0.07f), none, SettingsArt.colourPurple, 0f),
        )
        // The row goes on to the left: it fades at the edge of the picture.
        layer(1f) {
            for (swatch in swatches) {
                val at = Offset(swatch.x, 148f)
                val size = Size(72.2f, 82.1f)
                val radius = CornerRadius(SettingsSpec.CARD_RADIUS)
                drawRoundRect(colors.surface.white01, at, size, radius)
                drawRoundRect(swatch.fill, at, size, radius)
                drawRoundRect(none, at, size, radius, Stroke(SettingsSpec.HAIRLINE))
                drawRoundRect(swatch.mark, at, size, radius, Stroke(SettingsSpec.HAIRLINE), alpha = swatch.selected)
                sprite(swatch.sprite)
            }
            drawRect(
                Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = 22f),
                Offset(-60f, 0f), Size(414f, SettingsSpec.HEIGHT), blendMode = BlendMode.DstIn,
            )
        }
        touch(SettingsSpec.tap(t, SettingsSpec.GREEN_TAP, Offset(220.5f, 189f)))
        touch(SettingsSpec.tap(t, SettingsSpec.BLUE_TAP, Offset(141.7f, 189f)))
    }

    private fun DrawScope.lineHeight(t: Float) {
        sprite(SettingsArt.titleLine)
        // 0…3: the slider's four stops.
        var position = 0f
        for (at in SettingsSpec.lineSteps) position += SettingsSpec.easeInOut(SettingsSpec.ramp(t, at, 0.3f))

        drawRoundRect(
            colors.surface.ivory02, Offset(21f, 125.2f), Size(312f, 129.7f), CornerRadius(SettingsSpec.CARD_RADIUS),
        )
        card(Rect(21f, 125.2f, 333f, 220.5f), SettingsSpec.CARD_RADIUS)

        // The two lines, and the space between them that the setting changes.
        val middle = 172.9f
        val gap = SettingsSpec.interpolate(lineGaps, position)
        val left = 67.8f
        val width = 218.4f
        drawRect(colors.surface.shade5, Offset(left, middle - gap / 2), Size(width, gap))
        for (y in floatArrayOf(middle - gap / 2, middle + gap / 2)) {
            drawRect(colors.surface.longing, Offset(left, y - 0.4f), Size(width, 0.8f))
        }
        val scale = width / SettingsSpec.PAGE_WIDTH
        for (word in SettingsArt.words) {
            if (word.line > 1) continue
            val side = if (word.line == 0) -1f else 1f
            word(word, left + word.left * scale, middle + side * (gap / 2 + 12.5f), scale)
        }

        // The slider: four bars that thicken, gold up to the thumb.
        val y = 237.7f
        val thumb = SettingsSpec.interpolate(thumbStops, position)
        for (bar in bars) drawPath(bar, colors.surface.slate07)
        clipRect(0f, 0f, thumb, SettingsSpec.HEIGHT) {
            for (bar in bars) drawPath(bar, colors.surface.longing)
        }
        val pill = Offset(thumb - 12.6f, y - 7.4f)
        drawRoundRect(colors.surface.longing, pill, Size(25.2f, 14.8f), CornerRadius(7.4f))
        drawRoundRect(colors.surface.illumination, pill, Size(25.2f, 14.8f), CornerRadius(7.4f), Stroke(1f))

        touch(SettingsSpec.press(t, SettingsSpec.LINE_TOUCH, SettingsSpec.lineSteps.last() + 0.35f, Offset(thumb, y)))
    }

    private fun DrawScope.wordSize(t: Float) {
        sprite(SettingsArt.titleSize)
        val box = Rect(18.6f, 85f, 337.9f, 255f)
        val radius = CornerRadius(SettingsSpec.CARD_RADIUS)
        val paper = colors.quran.background
        drawRoundRect(paper, box.topLeft, box.size, radius)

        // A step at a time, like the Quran view: the lines rewrap at once, then the page grows from
        // the size it had to the new one. Every word keeps its place, so none ever crosses another.
        val step = SettingsSpec.sizeSteps.indexOfLast { t >= it }
        val progress = if (step < 0) 1f else SettingsSpec.easeOut(SettingsSpec.ramp(t, SettingsSpec.sizeSteps[step], 0.25f))
        val before = SettingsSpec.sizes[maxOf(step, 0)]
        val size = SettingsSpec.sizes[step + 1]
        val grow = (before + (size - before) * progress) / size
        val page = SettingsSpec.pages[step + 1]
        clipPath(Path().apply { addRoundRect(RoundRect(box, radius)) }) {
            scale(grow, pivot = Offset(SettingsSpec.WIDTH / 2, SettingsSpec.PAGE_TOP)) {
                SettingsArt.words.forEachIndexed { index, word ->
                    word(word, page[index].left, page[index].centre, size)
                }
            }
            // The page goes on below.
            drawRect(
                Brush.verticalGradient(listOf(paper.copy(alpha = 0f), paper), startY = 228f, endY = 252f),
                Offset(box.left, 228f), Size(box.width, 28f),
            )
        }
        drawRoundRect(colors.surface.ivory02, box.topLeft, box.size, radius, Stroke(SettingsSpec.HAIRLINE))

        // Two fingers moving apart.
        val first = SettingsSpec.sizeSteps.first()
        val last = SettingsSpec.sizeSteps.last()
        val spread = SettingsSpec.easeInOut(SettingsSpec.ramp(t, first - 0.1f, last - first + 0.3f))
        for (side in floatArrayOf(-1f, 1f)) {
            val point = Offset(box.center.x + side * (26f + 62f * spread), box.center.y - side * (18f + 34f * spread))
            touch(SettingsSpec.press(t, SettingsSpec.SIZE_TOUCH, last + 0.35f, point))
        }
    }

    private fun DrawScope.ornament(t: Float) {
        val toothed = SettingsSpec.easeOut(SettingsSpec.ramp(t, SettingsSpec.ORNAMENT_TAP + SettingsSpec.TAP_DOWN, 0.25f))
        sprite(SettingsArt.titleOrnament)
        card(Rect(18.6f, 139f, 337.9f, 203f), SettingsSpec.CARD_RADIUS)
        sprite(SettingsArt.ornamentCurved, 1f - toothed)
        sprite(SettingsArt.ornamentToothed, toothed)

        fun button(x: Float, label: Sprite, labelOn: Sprite, on: Float) {
            val at = Offset(x, 209.6f)
            val size = Size(102f, 31f)
            drawRoundRect(colors.button.secondarySurface, at, size, CornerRadius(15.5f))
            drawRoundRect(colors.button.primarySurface, at, size, CornerRadius(15.5f), alpha = on)
            sprite(label, 1f - on)
            sprite(labelOn, on)
        }
        button(18.6f, SettingsArt.buttonRectangle, SettingsArt.buttonRectangleOn, 0f)
        button(127.2f, SettingsArt.buttonToothed, SettingsArt.buttonToothedOn, toothed)
        button(235.8f, SettingsArt.buttonCurved, SettingsArt.buttonCurvedOn, 1f - toothed)
        touch(SettingsSpec.tap(t, SettingsSpec.ORNAMENT_TAP, Offset(178.2f, 225.1f)))
    }

    // Parts

    private val lineGaps = floatArrayOf(6.6f, 9.9f, 14.8f, 19.7f)
    private val thumbStops = floatArrayOf(82.1f, 158.5f, 234.7f, 311.1f)
    private val bars = listOf(
        taper(29.2f, 94.1f, 3.2f, 4.9f),
        taper(104f, 170.5f, 4.4f, 6.9f),
        taper(178.7f, 246.7f, 5.9f, 8.3f),
        taper(253.3f, 323.1f, 7.2f, 9.9f),
    )

    /** A bar from [x0] to [x1] whose rounded ends are [h0] and [h1] high. */
    private fun taper(x0: Float, x1: Float, h0: Float, h1: Float): Path {
        val y = 237.7f
        return Path().apply {
            arcTo(Rect(x0, y - h0 / 2, x0 + h0, y + h0 / 2), 90f, 180f, false)
            arcTo(Rect(x1 - h1, y - h1 / 2, x1, y + h1 / 2), -90f, 180f, false)
            close()
        }
    }

    /** Draws [content] as one picture with [alpha]. */
    private fun DrawScope.layer(alpha: Float, content: DrawScope.() -> Unit) {
        val canvas = drawContext.canvas
        layerPaint.alpha = alpha
        canvas.saveLayer(Rect(-60f, -20f, SettingsSpec.WIDTH + 60f, SettingsSpec.HEIGHT + 20f), layerPaint)
        content()
        canvas.restore()
    }

    private fun DrawScope.card(box: Rect, radius: Float) {
        drawRoundRect(colors.surface.white01, box.topLeft, box.size, CornerRadius(radius))
        drawRoundRect(colors.surface.ivory02, box.topLeft, box.size, CornerRadius(radius), Stroke(SettingsSpec.HAIRLINE))
    }

    private fun DrawScope.choice(box: Rect, selected: Float) {
        val radius = CornerRadius(SettingsSpec.CARD_RADIUS)
        card(box, SettingsSpec.CARD_RADIUS)
        drawRoundRect(colors.surface.shade5, box.topLeft, box.size, radius, alpha = selected)
        drawRoundRect(
            colors.surface.illumination, box.topLeft, box.size, radius, Stroke(SettingsSpec.HAIRLINE), alpha = selected,
        )
    }

    private fun DrawScope.sprite(sprite: Sprite, alpha: Float = 1f) = piece(sprite, sprite.x, sprite.y, 1f, alpha)

    /** A word of the Mushaf with its left edge at [left] and its line's centre at [centre]. */
    private fun DrawScope.word(word: Word, left: Float, centre: Float, scale: Float) =
        piece(word.sprite, left + (word.sprite.x - word.left) * scale, centre + word.sprite.y * scale, scale, 1f)

    private fun DrawScope.piece(sprite: Sprite, x: Float, y: Float, scale: Float, alpha: Float) {
        if (alpha <= 0f) return
        val k = scale / SettingsArt.PIXELS_PER_UNIT
        val size = IntSize(sprite.w, sprite.h)
        withTransform({
            translate(x, y)
            scale(k, k, Offset.Zero)
        }) {
            drawImage(
                image = art,
                srcOffset = IntOffset(sprite.px, sprite.py),
                srcSize = size,
                dstOffset = IntOffset.Zero,
                dstSize = size,
                alpha = alpha,
                filterQuality = FilterQuality.Medium,
            )
        }
    }

    private fun DrawScope.touch(touch: SettingsSpec.Touch?) {
        if (touch == null) return
        val radius = SettingsSpec.TOUCH_DIAMETER / 2 * touch.scale
        val border = NusukBorder.Medium.value
        drawCircle(colors.text.heading, radius, touch.point, alpha = NusukOpacity.Focus * touch.opacity)
        drawCircle(
            colors.text.heading, radius - border / 2, touch.point,
            alpha = NusukOpacity.Disabled * touch.opacity, style = Stroke(border),
        )
    }

    /** Says that a tap will play it again. */
    private fun DrawScope.pausedBadge() {
        val x = SettingsSpec.WIDTH / 2
        val y = SettingsSpec.HEIGHT / 2
        drawCircle(colors.surface.ink10, 24f, Offset(x, y), alpha = NusukOpacity.Strong)
        drawPath(
            Path().apply {
                moveTo(x - 6f, y - 9f)
                lineTo(x + 10f, y)
                lineTo(x - 6f, y + 9f)
                close()
            },
            colors.surface.white01,
        )
    }
}

private object SettingsSpec {
    /** The gray rectangle this takes the place of. */
    const val WIDTH = 354f
    const val HEIGHT = 320f
    const val CARD_RADIUS = 11.5f
    const val HAIRLINE = 0.82f
    const val TOUCH_DIAMETER = 40f
    /** Width of a line in the Mushaf artwork. */
    const val PAGE_WIDTH = 386f

    // Colours of the Mushaf themes in Figma that have no DL token.
    val GoldMark = Color(0xFFA16B33)
    val BlueMark = Color(0xFF066072)
    val BlueShade = Color(0xFFC0EFF8)
    val Purple = Color(0xFF5B33A1)

    // Timeline, in seconds.
    enum class Kind { Tabs, Mode, Colour, LineHeight, WordSize, Ornament }

    class Scene(val kind: Kind, val start: Float, val duration: Float)

    val scenes: List<Scene> = buildList {
        var start = 0f
        fun scene(kind: Kind, duration: Float) {
            add(Scene(kind, start, duration))
            start += duration
        }
        scene(Kind.Tabs, 1.6f)
        scene(Kind.Mode, 2.6f)
        scene(Kind.Colour, 2.7f)
        scene(Kind.LineHeight, 2.8f)
        scene(Kind.WordSize, 3.3f)
        scene(Kind.Ornament, 1.9f)
    }

    /** It rests on the last setting. */
    val end: Float = scenes.last().let { it.start + it.duration }

    // Inside each scene, from its start.
    const val TAB_TAP = 0.4f
    const val MODE_TAP = 0.5f
    const val GREEN_TAP = 0.4f
    const val BLUE_TAP = 1.2f
    const val LINE_TOUCH = 0.4f
    val lineSteps = floatArrayOf(0.85f, 1.25f, 1.65f)
    const val SIZE_TOUCH = 0.4f
    val sizeSteps = floatArrayOf(0.95f, 1.45f, 1.95f)
    const val ORNAMENT_TAP = 0.5f
    /** From a touch appearing to the finger being down. */
    const val TAP_DOWN = 0.5f

    fun isDone(elapsedNanos: Long): Boolean = elapsedNanos / 1e9 >= end

    class Touch(val point: Offset, val opacity: Float, val scale: Float)

    /** A tap: the point fades in, presses, lifts and fades out. */
    fun tap(t: Float, start: Float, point: Offset): Touch? = press(t, start, start + TAP_DOWN, point)

    /** A finger that appears at [start], stays down and lifts at [end]. */
    fun press(t: Float, start: Float, end: Float, point: Offset): Touch? {
        if (t < start || t >= end + 0.4f) return null
        val press = ramp(t, start + 0.35f, 0.15f)
        val lift = ramp(t, end, 0.15f)
        return Touch(
            point = point,
            opacity = ramp(t, start, 0.25f) * (1f - ramp(t, end + 0.15f, 0.25f)),
            scale = 1f - 0.15f * (press - lift),
        )
    }

    // Word size

    class Place(val left: Float, val centre: Float)

    /** Where the text starts, inside the card. */
    const val PAGE_TOP = 94f

    /** The four sizes, and where every word is at each. The first is the Mushaf page as it is. */
    val sizes: List<Float> = listOf(0.75f, 0.9f, 1.08f, 1.28f)
    val pages: List<List<Place>> = sizes.map(::page)

    /** Fills lines from the right in reading order. A verse mark never starts a line. */
    private fun page(scale: Float): List<Place> {
        val words = SettingsArt.words
        val available = 291f / scale
        // The space the artwork has between two neighbours; a plain space where a line ended.
        fun gap(i: Int): Float = if (words[i].line == words[i - 1].line) words[i - 1].left - words[i].right else 3f

        val lines = mutableListOf(mutableListOf<Int>())
        var used = 0f
        var i = 0
        while (i < words.size) {
            val withMark = i + 1 < words.size && words[i + 1].isMark
            val group = if (withMark) listOf(i, i + 1) else listOf(i)
            val width = words[i].width + if (withMark) gap(i + 1) + words[i + 1].width else 0f
            val space = if (lines.last().isEmpty()) 0f else gap(i)
            if (lines.last().isNotEmpty() && used + space + width > available) {
                lines.add(group.toMutableList())
                used = width
            } else {
                lines.last().addAll(group)
                used += space + width
            }
            i += group.size
        }

        val places = mutableListOf<Place>()
        lines.forEachIndexed { row, line ->
            var total = 0f
            line.forEachIndexed { n, index -> total += words[index].width + if (n > 0) gap(index) else 0f }
            var right = WIDTH / 2 + total * scale / 2
            line.forEachIndexed { n, index ->
                if (n > 0) right -= gap(index) * scale
                val left = right - words[index].width * scale
                places.add(Place(left, PAGE_TOP + (24f + 47f * row) * scale))
                right = left
            }
        }
        return places
    }

    // Curves

    /** 0 before [start], 1 after [start] + [duration], linear between. */
    fun ramp(t: Float, start: Float, duration: Float): Float = ((t - start) / duration).coerceIn(0f, 1f)

    /** The value at [position] between the entries of [stops]. */
    fun interpolate(stops: FloatArray, position: Float): Float {
        val i = position.toInt().coerceIn(0, stops.size - 2)
        return stops[i] + (stops[i + 1] - stops[i]) * (position - i)
    }

    // The DL easings.
    private val out = CubicBezierEasing(0f, 0f, 0.2f, 1f)
    private val into = CubicBezierEasing(0.4f, 0f, 1f, 1f)
    private val inOut = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    fun easeOut(x: Float): Float = out.transform(x)
    fun easeIn(x: Float): Float = into.transform(x)
    fun easeInOut(x: Float): Float = inOut.transform(x)
}

/** A piece of the artwork: its pixels in the image, and where its top left corner goes. */
private class Sprite(val px: Int, val py: Int, val w: Int, val h: Int, val x: Float, val y: Float)

/**
 * A word or a verse mark, in reading order. [left] and [right] are its edges on its line of the
 * Mushaf artwork; the sprite's y is from the centre of that line.
 */
private class Word(val sprite: Sprite, val left: Float, val right: Float, val line: Int, val isMark: Boolean = false) {
    val width: Float get() = right - left
}

/** Generated from the Figma vectors, with the image. The rectangles and the image go together. */
private object SettingsArt {
    const val PIXELS_PER_UNIT = 4f

    val tabSettings = Sprite(791, 551, 143, 134, 41.75f, 139.75f)
    val tabBookmarks = Sprite(1571, 693, 128, 123, 101.5f, 140.25f)
    val tabIndex = Sprite(1145, 693, 117, 124, 160.75f, 142.25f)
    val tabSearch = Sprite(1194, 551, 98, 132, 221f, 139.75f)
    val tabNusuk = Sprite(787, 943, 75, 73, 295.75f, 146.5f)
    val titleMode = Sprite(1171, 943, 266, 71, 261.25f, 73.5f)
    val modeTranslation = Sprite(609, 2, 364, 224, 51.25f, 120.25f)
    val modeMushaf = Sprite(243, 2, 364, 226, 214.25f, 120.25f)
    val language = Sprite(2, 693, 1141, 125, 36.5f, 207.25f)
    val titleColour = Sprite(2, 1051, 273, 67, 259f, 116.25f)
    val colourPurple = Sprite(277, 1051, 168, 67, -37f, 201.5f)
    val colourGrey = Sprite(2, 2, 119, 232, 48f, 160.25f)
    val colourBlue = Sprite(975, 2, 118, 221, 127f, 160.25f)
    val colourGreen = Sprite(1095, 2, 118, 221, 205.75f, 160.25f)
    val colourGold = Sprite(123, 2, 118, 232, 284.5f, 160.25f)
    val titleLine = Sprite(1439, 943, 281, 70, 257f, 92.75f)
    val titleSize = Sprite(864, 943, 305, 72, 251.5f, 52.75f)
    val titleOrnament = Sprite(1722, 943, 269, 69, 260.5f, 106.75f)
    val ornamentCurved = Sprite(2, 395, 1113, 154, 39.25f, 151.5f)
    val ornamentToothed = Sprite(2, 236, 1157, 157, 33.5f, 151.5f)
    val buttonRectangle = Sprite(447, 1051, 179, 61, 47.25f, 218.5f)
    val buttonRectangleOn = Sprite(628, 1051, 179, 61, 47.25f, 218.5f)
    val buttonToothed = Sprite(1085, 1051, 124, 51, 162.75f, 221f)
    val buttonToothedOn = Sprite(1211, 1051, 124, 51, 162.75f, 221f)
    val buttonCurved = Sprite(809, 1051, 136, 59, 269.75f, 219f)
    val buttonCurvedOn = Sprite(947, 1051, 136, 59, 269.75f, 219f)

    /** Ad-Duha, verses 1 to 9. */
    val words: List<Word> = listOf(
        Word(Sprite(1372, 395, 272, 144, 317.75f, -19.15f), left = 318.89f, right = 384.69f, line = 0),
        Word(Sprite(1620, 820, 101, 106, 295f, -13.4f), left = 296f, right = 319.1f, line = 0, isMark = true),  // 1
        Word(Sprite(1416, 2, 165, 166, 253f, -23.65f), left = 254.13f, right = 293.07f, line = 0),
        Word(Sprite(1400, 551, 88, 128, 232.75f, -15.4f), left = 233.88f, right = 253.71f, line = 0),
        Word(Sprite(979, 820, 167, 115, 190.5f, -10.4f), left = 191.58f, right = 231.02f, line = 0),
        Word(Sprite(1723, 820, 101, 106, 167f, -13.4f), left = 168f, right = 191.1f, line = 0, isMark = true),  // 2
        Word(Sprite(719, 943, 66, 90, 149.75f, -14.4f), left = 150.85f, right = 165.01f, line = 0),
        Word(Sprite(782, 820, 195, 116, 101.75f, -15.9f), left = 102.81f, right = 149.46f, line = 0),
        Word(Sprite(1903, 693, 141, 122, 68.25f, -18.65f), left = 69.4f, right = 102.48f, line = 0),
        Word(Sprite(1517, 820, 101, 108, 46.5f, -13.9f), left = 47.68f, right = 70.6f, line = 0),
        Word(Sprite(1117, 395, 94, 145, 23.25f, -18.4f), left = 24.35f, right = 45.62f, line = 0),
        Word(Sprite(1826, 820, 101, 106, -1f, -13.4f), left = 0f, right = 23.1f, line = 0, isMark = true),  // 3
        Word(Sprite(936, 551, 256, 132, 322f, -16.15f), left = 323.23f, right = 384.85f, line = 1),
        Word(Sprite(1148, 820, 148, 111, 286.5f, -12.15f), left = 287.67f, right = 322.38f, line = 1),
        Word(Sprite(1294, 551, 104, 131, 263f, -19.9f), left = 264.17f, right = 287.77f, line = 1),
        Word(Sprite(619, 943, 98, 94, 242.5f, -5.4f), left = 243.73f, right = 265.81f, line = 1),
        Word(Sprite(1215, 2, 199, 168, 191.75f, -22.65f), left = 192.79f, right = 240.43f, line = 1),
        Word(Sprite(1929, 820, 101, 106, 169f, -13.4f), left = 170f, right = 193.1f, line = 1, isMark = true),  // 4
        Word(Sprite(357, 551, 253, 138, 106.25f, -16.4f), left = 107.44f, right = 168.48f, line = 1),
        Word(Sprite(195, 820, 298, 120, 36.75f, -12.9f), left = 37.88f, right = 110.14f, line = 1),
        Word(Sprite(1490, 551, 152, 127, -2.25f, -15.9f), left = -1.22f, right = 34.55f, line = 1),
        Word(Sprite(2, 820, 191, 121, 338.5f, -12.9f), left = 339.59f, right = 385.14f, line = 2),
        Word(Sprite(2, 943, 101, 106, 317f, -13.4f), left = 318f, right = 341.1f, line = 2, isMark = true),  // 5
        Word(Sprite(1161, 236, 92, 157, 294.5f, -21.4f), left = 295.73f, right = 316.4f, line = 2),
        Word(Sprite(2, 551, 178, 140, 255.25f, -14.4f), left = 256.27f, right = 298.58f, line = 2),
        Word(Sprite(1264, 693, 149, 124, 218.75f, -11.9f), left = 219.92f, right = 254.81f, line = 2),
        Word(Sprite(612, 551, 177, 137, 175.5f, -13.4f), left = 176.74f, right = 218.67f, line = 2),
        Word(Sprite(105, 943, 101, 106, 154f, -13.4f), left = 155f, right = 178.1f, line = 2, isMark = true),  // 6
        Word(Sprite(1298, 820, 217, 110, 102.5f, -11.15f), left = 103.53f, right = 155.64f, line = 2),
        Word(Sprite(1213, 395, 157, 144, 65.25f, -21.9f), left = 66.32f, right = 103.48f, line = 2),
        Word(Sprite(1644, 551, 181, 126, 24f, -12.65f), left = 25.01f, right = 68f, line = 2),
        Word(Sprite(208, 943, 101, 106, -1f, -13.4f), left = 0f, right = 23.1f, line = 2, isMark = true),  // 7
        Word(Sprite(495, 820, 285, 117, 315.75f, -14.9f), left = 316.91f, right = 385.87f, line = 3),
        Word(Sprite(182, 551, 173, 138, 270.5f, -16.4f), left = 271.55f, right = 312.69f, line = 3),
        Word(Sprite(1583, 2, 217, 164, 214.75f, -20.15f), left = 215.97f, right = 267.98f, line = 3),
        Word(Sprite(311, 943, 101, 106, 193f, -13.4f), left = 194f, right = 217.1f, line = 3, isMark = true),  // 8
        Word(Sprite(1415, 693, 154, 125, 153.75f, -21.15f), left = 154.85f, right = 191.03f, line = 3),
        Word(Sprite(1646, 395, 240, 142, 94.5f, -19.15f), left = 95.57f, right = 153.4f, line = 3),
        Word(Sprite(517, 943, 100, 105, 71.5f, -16.4f), left = 72.73f, right = 95.4f, line = 3),
        Word(Sprite(1701, 693, 200, 122, 21f, -14.65f), left = 22.01f, right = 69.93f, line = 3),
        Word(Sprite(414, 943, 101, 106, -1f, -13.4f), left = 0f, right = 23.1f, line = 3, isMark = true),  // 9
    )
}
