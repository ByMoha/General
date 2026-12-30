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
import sa.nusuk.designlanguage.NusukRadius
import sa.nusuk.designlanguage.NusukSpace
import sa.nusuk.designlanguage.NusukType

/**
 * Shows what people can adjust in the Mushaf, on a real Mushaf page: Ad-Duha fills the screen, the
 * settings open under it, and each choice changes the page and stays: reading mode, colour, line
 * height, word size, ornament. It ends on the whole page, as it was set.
 *
 * Storyboard: Figma 📜 Quran › section "Animation 02" (1772:26183), second row. It takes the place of
 * the gray rectangle in the "Check out new features" sheet (1757:54259). Its shape is 354 × 320, it
 * scales with its width, and its background is clear.
 *
 * The Quran text is never typed or redrawn: whole words are cut from the Figma Mushaf artwork
 * (Ad-Duha, 1629:85668 and 1797:29052) and only moved and scaled. Words, labels and headers are in one
 * image, res/drawable-nodpi/quran_settings_art.png; the page, cards, slider and touches are drawn here.
 * Arabic, light theme.
 *
 * It plays once. Change [restartKey] to play it again, or give a [replayLabel] to show a replay button
 * under the picture. It is longer than 5 s, so a tap on the picture pauses and resumes it (WCAG 2.2.2).
 * When the system has animations turned off it shows the last frame, still. The touch points are not
 * DL components (Proposed): they are drawn with DL colours and opacities. This mirrors the iOS
 * `QuranSettingsView`.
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
        // Stops by itself on the last frame.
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

/**
 * Draws one moment of the animation, in the 354 × 320 units of the Figma frames. It never mirrors.
 *
 * There is one Mushaf page and it never leaves. Settings come up under it and change it, and it keeps
 * every change.
 */
private class SettingsPainter(private val colors: NusukColors, private val art: ImageBitmap) {
    private val layerPaint = Paint()

    fun DrawScope.draw(t: Float, paused: Boolean) {
        page(t)
        panel(t, SettingsSpec.modePanel) { modeControls(t) }
        panel(t, SettingsSpec.colourPanel) { colourControls(t) }
        panel(t, SettingsSpec.linePanel) { lineControls(t) }
        panel(t, SettingsSpec.sizePanel) { sprite(SettingsArt.titleSize, dy = 245f) }
        panel(t, SettingsSpec.ornamentPanel) { ornamentControls(t) }
        touches(t)
        if (paused) pausedBadge()
    }

    // The Mushaf page

    private fun DrawScope.page(t: Float) {
        // Full height while reading, shorter while a setting is open under it.
        val height = SettingsSpec.height(t)
        val settings = SettingsSpec.move(t, SettingsSpec.OPEN, 0.45f) - SettingsSpec.move(t, SettingsSpec.CLOSE, 0.45f)
        val blue = SettingsSpec.ramp(t, SettingsSpec.BLUE_TAP + SettingsSpec.TAP_DOWN, 0.3f)
        val green = SettingsSpec.ramp(t, SettingsSpec.GREEN_TAP + SettingsSpec.TAP_DOWN, 0.3f)

        val at = Offset(12f, 1f)
        val size = Size(330f, height - 2f)
        val radius = CornerRadius(NusukRadius.Md.value)
        drawRoundRect(colors.surface.white01, at, size, radius)
        // The paper of each Mushaf colour, in the order they are picked.
        drawRoundRect(colors.quran.background, at, size, radius)
        drawRoundRect(SettingsSpec.BluePaper, at, size, radius, alpha = blue * (1f - green))
        drawRoundRect(SettingsSpec.GreenPaper, at, size, radius, alpha = green)

        val shape = Path().apply { addRoundRect(RoundRect(Rect(at, size), radius)) }
        clipPath(shape) {
            // The page's own top line scrolls away to leave room for the verses.
            translate(0f, -26f * settings) {
                sprite(SettingsArt.juz, dy = -39f, alpha = 1f - settings)
                sprite(SettingsArt.surah, dx = -42f, dy = -39f, alpha = 1f - settings)
                header(t, blue, green)

                // The Mushaf, or its translation. One is gone before the other shows.
                val translation = SettingsSpec.ramp(t, SettingsSpec.TRANSLATION_TAP + SettingsSpec.TAP_DOWN, 0.4f) -
                    SettingsSpec.ramp(t, SettingsSpec.MUSHAF_TAP + SettingsSpec.TAP_DOWN, 0.4f)
                if (translation < 0.5f) {
                    // The lowest a line may reach: the edge of the page, or the tab bar.
                    val limit = height - 2f + 26f * settings - 72f * (1f - settings)
                    layer(1f - translation * 2f) {
                        sprite(SettingsArt.basmala, dy = -131.5f)
                        verses(t, limit, blue, green)
                    }
                } else {
                    layer(translation * 2f - 1f) { translated() }
                }
            }
        }
        drawRoundRect(colors.surface.ivory02, at, size, radius, Stroke(SettingsSpec.HAIRLINE))

        if (settings < 1f) {
            clipPath(shape) {
                translate(0f, 24f * settings) { layer(1f - settings) { tabBar(t) } }
            }
        }
    }

    private fun DrawScope.header(t: Float, blue: Float, green: Float) {
        val toothed = SettingsSpec.easeOut(SettingsSpec.ramp(t, SettingsSpec.ORNAMENT_TAP + SettingsSpec.TAP_DOWN, 0.3f))
        val dx = -1.35f
        val dy = 52f - 170.8f
        sprite(SettingsArt.curvedGold, dx, dy, 1f - blue)
        sprite(SettingsArt.curvedBlue, dx, dy, blue * (1f - green))
        sprite(SettingsArt.curvedGreen, dx, dy, green * (1f - toothed))
        sprite(SettingsArt.toothedGreen, dx, dy, toothed)
    }

    private fun DrawScope.verses(t: Float, limit: Float, blue: Float, green: Float) {
        // The lines rewrap at once, then the words grow into the new size, as in the Quran view.
        // Every word keeps its place on its line, so none ever crosses another.
        val step = SettingsSpec.sizeSteps.indexOfLast { t >= it }
        val progress = if (step < 0) 1f else SettingsSpec.easeOut(SettingsSpec.ramp(t, SettingsSpec.sizeSteps[step], 0.3f))
        val before = SettingsSpec.sizes[maxOf(step, 0)]
        val size = before + (SettingsSpec.sizes[step + 1] - before) * progress
        var gap = 0f
        for (at in SettingsSpec.lineSteps) gap += 5.5f * SettingsSpec.move(t, at, 0.3f)

        val page = SettingsSpec.pages[step + 1]
        SettingsArt.words.forEachIndexed { index, word ->
            val left = 177f + page[index].left * size
            val centre = 98f + 26f * size + page[index].row * (47f * size + gap)
            // A line shows whole or not at all: no word is ever cut at the edge of the page.
            val fits = (1f - (centre + 23f * size - limit) / 6f).coerceIn(0f, 1f)
            if (word.mark == 0) {
                word(word.sprite, word, left, centre, size, fits)
            } else {
                word(word.sprite, word, left, centre, size, fits * (1f - blue))
                word(SettingsArt.marksBlue[word.mark - 1], word, left, centre, size, fits * blue * (1f - green))
                word(SettingsArt.marksGreen[word.mark - 1], word, left, centre, size, fits * green)
            }
        }
    }

    /** The first verses as the translation view shows them. */
    private fun DrawScope.translated() {
        val scale = SettingsSpec.sizes[0]
        // The indices of a verse's words and of its mark. The second translation is below the page.
        listOf(0..0 to 1, 2..4 to 5).forEachIndexed { row, (words, markIndex) ->
            val top = 76f + row * 73f
            drawCircle(colors.surface.pearl03, 12f, Offset(39.4f, top + 12f), alpha = 0.5f)
            sprite(SettingsArt.play, -3.5f, top + 12f - 71.7f)
            sprite(SettingsArt.more, -44f, top + 12f - 71.7f)

            val mark = SettingsArt.words[markIndex]
            word(mark.sprite, mark, 326.6f - mark.width * scale, top + 12f, scale)
            val right = SettingsArt.words[words.first].right
            for (index in words) {
                val word = SettingsArt.words[index]
                word(word.sprite, word, 326.6f - (right - word.left) * scale, top + 36f, scale)
            }
            if (row == 0) {
                sprite(SettingsArt.english, 27.4f, top + 59f)
                drawRect(colors.surface.pearl03, Offset(27.4f, top + 67f), Size(299.2f, 0.8f))
            }
        }
    }

    private fun DrawScope.tabBar(t: Float) {
        for (box in listOf(Rect(23.5f, 251f, 270.5f, 302f), Rect(279.6f, 251f, 330.6f, 302f))) {
            // A soft shadow, in rings that add up.
            for (ring in 1..6) {
                drawRoundRect(
                    colors.text.heading, Offset(box.left - ring, box.top - ring + 2f),
                    Size(box.width + ring * 2f, box.height + ring * 2f), CornerRadius(box.height / 2 + ring),
                    alpha = NusukOpacity.Hover / 8f,
                )
            }
            val radius = CornerRadius(box.height / 2)
            drawRoundRect(colors.surface.white01, box.topLeft, box.size, radius)
            drawRoundRect(colors.surface.ivory02, box.topLeft, box.size, radius, Stroke(SettingsSpec.HAIRLINE))
        }
        val down = SettingsSpec.TAB_TAP + SettingsSpec.TAP_DOWN
        val pressed = SettingsSpec.ramp(t, down - 0.1f, 0.1f) * (1f - SettingsSpec.ramp(t, down + 0.7f, 0.1f))
        drawRoundRect(
            colors.surface.pearl03, Offset(28.5f, 255.5f), Size(62.5f, 42f), CornerRadius(21f), alpha = 0.7f * pressed,
        )
        sprite(SettingsArt.tabSettings, dy = 121f)
        sprite(SettingsArt.tabBookmarks, dy = 121f)
        sprite(SettingsArt.tabIndex, dy = 121f)
        sprite(SettingsArt.tabSearch, dy = 121f)
        sprite(SettingsArt.tabNusuk, dy = 121f)
        drawRoundRect(colors.surface.ink10, Offset(117.7f, 309.4f), Size(118.2f, 4.1f), CornerRadius(2.05f))
    }

    // The settings under the page

    /** Rises in with ease-out and fades away with ease-in, before the next one arrives. */
    private fun DrawScope.panel(t: Float, times: SettingsSpec.Panel, content: DrawScope.() -> Unit) {
        val arrive = SettingsSpec.easeOut(SettingsSpec.ramp(t, times.start, 0.4f))
        val opacity = arrive * (1f - SettingsSpec.easeIn(SettingsSpec.ramp(t, times.end, 0.2f)))
        if (opacity <= 0f) return
        translate(0f, 14f * (1f - arrive)) { layer(opacity, content) }
    }

    private fun DrawScope.modeControls(t: Float) {
        val translation = SettingsSpec.ramp(t, SettingsSpec.TRANSLATION_TAP + SettingsSpec.TAP_DOWN, 0.15f) -
            SettingsSpec.ramp(t, SettingsSpec.MUSHAF_TAP + SettingsSpec.TAP_DOWN, 0.15f)
        sprite(SettingsArt.titleMode, dy = 125f)
        choice(Rect(18.6f, 225.4f, 175f, 309.9f), translation)
        choice(Rect(181.5f, 225.4f, 337.9f, 309.9f), 1f - translation)
        sprite(SettingsArt.modeTranslation, dy = 120f)
        sprite(SettingsArt.modeMushaf, dy = 120f)
    }

    private class Swatch(val x: Float, val fill: Color, val mark: Color, val sprite: Sprite, val selected: Float)

    private fun DrawScope.colourControls(t: Float) {
        sprite(SettingsArt.titleColour, dy = 83f)
        val blue = SettingsSpec.ramp(t, SettingsSpec.BLUE_TAP + SettingsSpec.TAP_DOWN, 0.15f)
        val green = SettingsSpec.ramp(t, SettingsSpec.GREEN_TAP + SettingsSpec.TAP_DOWN, 0.15f)
        val none = colors.surface.ivory02
        val swatches = listOf(
            Swatch(263.2f, colors.quran.background, SettingsSpec.GoldMark, SettingsArt.colourGold, 1f - blue),
            Swatch(184.4f, colors.quran.emeraldShade.copy(alpha = 0.25f), colors.quran.emerald, SettingsArt.colourGreen, green),
            Swatch(105.6f, SettingsSpec.BlueShade.copy(alpha = 0.15f), SettingsSpec.BlueMark, SettingsArt.colourBlue, blue - green),
            Swatch(26.8f, colors.surface.ivory02.copy(alpha = 0.5f), none, SettingsArt.colourGrey, 0f),
            Swatch(-52f, SettingsSpec.Purple.copy(alpha = 0.07f), none, SettingsArt.colourPurple, 0f),
        )
        // The row goes on to the left: it fades at the edge of the picture.
        layer(1f) {
            for (swatch in swatches) {
                val at = Offset(swatch.x, 226f)
                val size = Size(72.2f, 82.1f)
                val radius = CornerRadius(SettingsSpec.CARD_RADIUS)
                drawRoundRect(colors.surface.white01, at, size, radius)
                drawRoundRect(swatch.fill, at, size, radius)
                drawRoundRect(none, at, size, radius, Stroke(SettingsSpec.HAIRLINE))
                drawRoundRect(swatch.mark, at, size, radius, Stroke(1.2f), alpha = swatch.selected)
                sprite(swatch.sprite, dy = 78f)
            }
            drawRect(
                Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = 22f),
                Offset(-60f, 0f), Size(414f, SettingsSpec.HEIGHT + 20f), blendMode = BlendMode.DstIn,
            )
        }
    }

    private fun DrawScope.lineControls(t: Float) {
        sprite(SettingsArt.titleLine, dy = 158f)
        drawRoundRect(
            colors.surface.ivory02, Offset(18.6f, 276f), Size(319.3f, 34f), CornerRadius(SettingsSpec.CARD_RADIUS),
        )
        // Four bars that thicken, gold up to the thumb.
        val y = SettingsSpec.SLIDER_Y
        val thumb = SettingsSpec.thumb(t)
        for (bar in bars) drawPath(bar, colors.surface.slate07)
        clipRect(0f, 0f, thumb, SettingsSpec.HEIGHT + 20f) {
            for (bar in bars) drawPath(bar, colors.surface.longing)
        }
        val pill = Offset(thumb - 12.6f, y - 7.4f)
        drawRoundRect(colors.surface.longing, pill, Size(25.2f, 14.8f), CornerRadius(7.4f))
        drawRoundRect(colors.surface.illumination, pill, Size(25.2f, 14.8f), CornerRadius(7.4f), Stroke(1f))
    }

    private fun DrawScope.ornamentControls(t: Float) {
        val toothed = SettingsSpec.easeOut(SettingsSpec.ramp(t, SettingsSpec.ORNAMENT_TAP + SettingsSpec.TAP_DOWN, 0.2f))
        sprite(SettingsArt.titleOrnament, dy = 144f)

        fun button(x: Float, label: Sprite, labelOn: Sprite, on: Float) {
            val at = Offset(x, 276f)
            val size = Size(102f, 31f)
            drawRoundRect(colors.surface.ivory02, at, size, CornerRadius(15.5f))
            drawRoundRect(colors.button.primarySurface, at, size, CornerRadius(15.5f), alpha = on)
            sprite(label, dy = 66.4f, alpha = 1f - on)
            sprite(labelOn, dy = 66.4f, alpha = on)
        }
        button(18.6f, SettingsArt.buttonRectangle, SettingsArt.buttonRectangleOn, 0f)
        button(127.2f, SettingsArt.buttonToothed, SettingsArt.buttonToothedOn, toothed)
        button(235.8f, SettingsArt.buttonCurved, SettingsArt.buttonCurvedOn, 1f - toothed)
    }

    private fun DrawScope.touches(t: Float) {
        touch(SettingsSpec.tap(t, SettingsSpec.TAB_TAP, Offset(59.8f, 276.5f)))
        touch(SettingsSpec.tap(t, SettingsSpec.TRANSLATION_TAP, Offset(96.8f, 276f)))
        touch(SettingsSpec.tap(t, SettingsSpec.MUSHAF_TAP, Offset(259.7f, 276f)))
        touch(SettingsSpec.tap(t, SettingsSpec.BLUE_TAP, Offset(141.7f, 267f)))
        touch(SettingsSpec.tap(t, SettingsSpec.GREEN_TAP, Offset(220.5f, 267f)))
        val slider = Offset(SettingsSpec.thumb(t), SettingsSpec.SLIDER_Y)
        touch(SettingsSpec.press(t, SettingsSpec.LINE_TOUCH, SettingsSpec.lineSteps.last() + 0.4f, slider))
        // Two fingers moving apart on the page itself.
        val first = SettingsSpec.sizeSteps.first()
        val last = SettingsSpec.sizeSteps.last()
        val spread = SettingsSpec.move(t, first - 0.15f, last - first + 0.45f)
        for (side in floatArrayOf(-1f, 1f)) {
            val point = Offset(177f + side * (26f + 66f * spread), 160f - side * (20f + 46f * spread))
            touch(SettingsSpec.press(t, SettingsSpec.SIZE_TOUCH, last + 0.4f, point))
        }
        touch(SettingsSpec.tap(t, SettingsSpec.ORNAMENT_TAP, Offset(178.2f, 291.5f)))
    }

    // Parts

    private val bars = SettingsSpec.bars.map { bar ->
        // A bar whose rounded ends have different heights.
        val y = SettingsSpec.SLIDER_Y
        Path().apply {
            arcTo(Rect(bar.x0, y - bar.h0 / 2, bar.x0 + bar.h0, y + bar.h0 / 2), 90f, 180f, false)
            arcTo(Rect(bar.x1 - bar.h1, y - bar.h1 / 2, bar.x1, y + bar.h1 / 2), -90f, 180f, false)
            close()
        }
    }

    /** Draws [content] as one picture with [alpha]. */
    private fun DrawScope.layer(alpha: Float, content: DrawScope.() -> Unit) {
        val canvas = drawContext.canvas
        layerPaint.alpha = alpha.coerceIn(0f, 1f)
        canvas.saveLayer(Rect(-60f, -20f, SettingsSpec.WIDTH + 60f, SettingsSpec.HEIGHT + 40f), layerPaint)
        content()
        canvas.restore()
    }

    private fun DrawScope.choice(box: Rect, selected: Float) {
        val radius = CornerRadius(SettingsSpec.CARD_RADIUS)
        val line = Stroke(SettingsSpec.HAIRLINE)
        drawRoundRect(colors.surface.white01, box.topLeft, box.size, radius)
        drawRoundRect(colors.surface.ivory02, box.topLeft, box.size, radius, line)
        drawRoundRect(colors.surface.shade5, box.topLeft, box.size, radius, alpha = selected)
        drawRoundRect(colors.surface.illumination, box.topLeft, box.size, radius, line, alpha = selected)
    }

    /** A piece where Figma has it, moved by [dx] and [dy]. */
    private fun DrawScope.sprite(sprite: Sprite, dx: Float = 0f, dy: Float = 0f, alpha: Float = 1f) =
        piece(sprite, sprite.x + dx, sprite.y + dy, 1f, alpha)

    /** A word of the Mushaf with its left edge at [left] and its line's centre at [centre]. */
    private fun DrawScope.word(sprite: Sprite, of: Word, left: Float, centre: Float, scale: Float, alpha: Float = 1f) =
        piece(sprite, left + (sprite.x - of.left) * scale, centre + sprite.y * scale, scale, alpha)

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

    // Colours of the Mushaf themes in Figma that have no DL token. The papers are the swatches' own
    // colours, a little deeper so that a whole page shows them.
    val GoldMark = Color(0xFFA16B33)
    val BlueMark = Color(0xFF066072)
    val BlueShade = Color(0xFFC0EFF8)
    val Purple = Color(0xFF5B33A1)
    val BluePaper = Color(0xFFECFAFD)
    val GreenPaper = Color(0xFFF0FBF3)

    // Timeline, in seconds.

    /** From a touch appearing to the finger being down. */
    const val TAP_DOWN = 0.5f

    class Panel(val start: Float, val end: Float)

    const val TAB_TAP = 0.7f
    const val OPEN = 1.3f
    val modePanel = Panel(1.6f, 4.9f)
    const val TRANSLATION_TAP = 2.1f
    const val MUSHAF_TAP = 3.7f
    val colourPanel = Panel(5.1f, 8.3f)
    const val BLUE_TAP = 5.5f
    const val GREEN_TAP = 6.7f
    val linePanel = Panel(8.55f, 11.4f)
    const val LINE_TOUCH = 9f
    val lineSteps = floatArrayOf(9.45f, 9.9f, 10.35f)
    val sizePanel = Panel(11.65f, 14.3f)
    const val SIZE_TOUCH = 11.95f
    val sizeSteps = floatArrayOf(12.45f, 13f)
    val ornamentPanel = Panel(14.55f, 16.9f)
    const val ORNAMENT_TAP = 14.95f
    const val CLOSE = 17f
    /** It rests on the whole page with every change made. */
    const val end = 17.6f

    fun isDone(elapsedNanos: Long): Boolean = elapsedNanos / 1e9 >= end

    /** The height of the page at each stage. */
    fun height(t: Float): Float =
        HEIGHT - 132f * move(t, OPEN, 0.45f) + 52f * move(t, 8.4f, 0.45f) + 46f * move(t, 11.5f, 0.45f) -
            46f * move(t, 14.4f, 0.45f) + 80f * move(t, CLOSE, 0.45f)

    // Slider

    class Bar(val x0: Float, val x1: Float, val h0: Float, val h1: Float)

    const val SLIDER_Y = 293f
    val bars = listOf(
        Bar(29.2f, 94.1f, 3.2f, 4.9f),
        Bar(104f, 170.5f, 4.4f, 6.9f),
        Bar(178.7f, 246.7f, 5.9f, 8.3f),
        Bar(253.3f, 323.1f, 7.2f, 9.9f),
    )

    fun thumb(t: Float): Float {
        var position = 0f
        for (at in lineSteps) position += move(t, at, 0.3f)
        val i = position.toInt().coerceAtMost(bars.size - 2)
        return bars[i].x1 - 12f + (bars[i + 1].x1 - bars[i].x1) * (position - i)
    }

    // Touches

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

    /** A word's line, and its left edge from the middle of the page, in units of the artwork. */
    class Place(val row: Int, val left: Float)

    /** The sizes, and where every word is at each. The first is the Mushaf page as it is. */
    val sizes: List<Float> = listOf(0.775f, 0.94f, 1.12f)
    val pages: List<List<Place>> = sizes.map(::page)

    /** Fills lines from the right in reading order. A verse mark never starts a line. */
    private fun page(scale: Float): List<Place> {
        val words = SettingsArt.words
        val available = 301f / scale
        // The space the artwork has between two neighbours; a plain space where a line ended.
        fun gap(i: Int): Float = if (words[i].line == words[i - 1].line) words[i - 1].left - words[i].right else 3f

        val lines = mutableListOf(mutableListOf<Int>())
        var used = 0f
        var i = 0
        while (i < words.size) {
            val withMark = i + 1 < words.size && words[i + 1].mark > 0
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
            var right = total / 2
            line.forEachIndexed { n, index ->
                if (n > 0) right -= gap(index)
                right -= words[index].width
                places.add(Place(row, right))
            }
        }
        return places
    }

    // Curves

    /** 0 before [start], 1 after [start] + [duration], linear between. */
    fun ramp(t: Float, start: Float, duration: Float): Float = ((t - start) / duration).coerceIn(0f, 1f)

    /** The same, with the DL ease-in-out: for what moves on screen. */
    fun move(t: Float, start: Float, duration: Float): Float = inOut.transform(ramp(t, start, duration))

    // The DL easings.
    private val out = CubicBezierEasing(0f, 0f, 0.2f, 1f)
    private val into = CubicBezierEasing(0.4f, 0f, 1f, 1f)
    private val inOut = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    fun easeOut(x: Float): Float = out.transform(x)
    fun easeIn(x: Float): Float = into.transform(x)
}

/** A piece of the artwork: its pixels in the image, and where its top left corner goes. */
private class Sprite(val px: Int, val py: Int, val w: Int, val h: Int, val x: Float, val y: Float)

/**
 * A word or a verse mark, in reading order. [left] and [right] are its edges on its line of the Mushaf
 * artwork; the sprite's y is from the centre of that line. [mark] is the verse's number, 0 for a word.
 */
private class Word(val sprite: Sprite, val left: Float, val right: Float, val line: Int, val mark: Int = 0) {
    val width: Float get() = right - left
}

/** Generated from the Figma vectors, with the image. The rectangles and the image go together. */
private object SettingsArt {
    const val PIXELS_PER_UNIT = 4f

    val tabSettings = Sprite(1462, 863, 143, 134, 41.75f, 139.75f)
    val tabBookmarks = Sprite(1298, 1007, 128, 123, 101.5f, 140.25f)
    val tabIndex = Sprite(872, 1007, 117, 124, 160.75f, 142.25f)
    val tabSearch = Sprite(1865, 863, 98, 132, 221f, 139.75f)
    val tabNusuk = Sprite(707, 1478, 75, 73, 295.75f, 146.5f)
    val titleMode = Sprite(1091, 1478, 266, 71, 261.25f, 73.5f)
    val modeTranslation = Sprite(609, 2, 364, 224, 51.25f, 120.25f)
    val modeMushaf = Sprite(243, 2, 364, 226, 214.25f, 120.25f)
    val titleColour = Sprite(2, 1585, 273, 67, 259f, 116.25f)
    val colourPurple = Sprite(277, 1585, 168, 67, -37f, 201.5f)
    val colourGrey = Sprite(2, 2, 119, 232, 48f, 160.25f)
    val colourBlue = Sprite(975, 2, 118, 221, 127f, 160.25f)
    val colourGreen = Sprite(1095, 2, 118, 221, 205.75f, 160.25f)
    val colourGold = Sprite(123, 2, 118, 232, 284.5f, 160.25f)
    val titleLine = Sprite(1359, 1478, 281, 70, 257f, 92.75f)
    val titleSize = Sprite(784, 1478, 305, 72, 251.5f, 52.75f)
    val titleOrnament = Sprite(1642, 1478, 269, 69, 260.5f, 106.75f)
    val curvedGold = Sprite(2, 395, 1113, 154, 39.25f, 151.5f)
    val curvedBlue = Sprite(2, 551, 1113, 154, 39.25f, 151.5f)
    val curvedGreen = Sprite(2, 707, 1113, 154, 39.25f, 151.5f)
    val toothedGreen = Sprite(2, 236, 1157, 157, 33.5f, 151.5f)
    val basmala = Sprite(1238, 1370, 730, 106, 85.75f, 203.5f)
    val juz = Sprite(473, 1478, 232, 77, 258.5f, 49.5f)
    val surah = Sprite(272, 1478, 199, 77, 69f, 49.5f)
    val play = Sprite(1866, 1585, 40, 46, 38.25f, 66f)
    val more = Sprite(1908, 1585, 14, 42, 105.75f, 66.5f)
    val english = Sprite(1085, 1585, 527, 51, 0f, -9.25f)
    val buttonRectangle = Sprite(447, 1585, 179, 61, 47.25f, 218.5f)
    val buttonRectangleOn = Sprite(628, 1585, 179, 61, 47.25f, 218.5f)
    val buttonToothed = Sprite(1614, 1585, 124, 51, 162.75f, 221f)
    val buttonToothedOn = Sprite(1740, 1585, 124, 51, 162.75f, 221f)
    val buttonCurved = Sprite(809, 1585, 136, 59, 269.75f, 219f)
    val buttonCurvedOn = Sprite(947, 1585, 136, 59, 269.75f, 219f)
    val marksBlue = listOf(
        Sprite(727, 1262, 101, 106, 295f, -13.4f),
        Sprite(933, 1262, 101, 106, 167f, -13.4f),
        Sprite(1139, 1262, 101, 106, -1f, -13.4f),
        Sprite(1757, 1262, 101, 106, 169f, -13.4f),
        Sprite(2, 1370, 101, 106, 317f, -13.4f),
        Sprite(208, 1370, 101, 106, 154f, -13.4f),
        Sprite(414, 1370, 101, 106, -1f, -13.4f),
        Sprite(826, 1370, 101, 106, 193f, -13.4f),
        Sprite(1032, 1370, 101, 106, -1f, -13.4f),
        Sprite(2, 1262, 102, 106, 204f, -13.25f),
        Sprite(210, 1262, 102, 106, -1f, -13.25f),
    )
    val marksGreen = listOf(
        Sprite(830, 1262, 101, 106, 295f, -13.4f),
        Sprite(1036, 1262, 101, 106, 167f, -13.4f),
        Sprite(1242, 1262, 101, 106, -1f, -13.4f),
        Sprite(1860, 1262, 101, 106, 169f, -13.4f),
        Sprite(105, 1370, 101, 106, 317f, -13.4f),
        Sprite(311, 1370, 101, 106, 154f, -13.4f),
        Sprite(517, 1370, 101, 106, -1f, -13.4f),
        Sprite(929, 1370, 101, 106, 193f, -13.4f),
        Sprite(1135, 1370, 101, 106, -1f, -13.4f),
        Sprite(106, 1262, 102, 106, 204f, -13.25f),
        Sprite(314, 1262, 102, 106, -1f, -13.25f),
    )

    /** Ad-Duha, verses 1 to 11, in reading order. */
    val words: List<Word> = listOf(
        Word(Sprite(1653, 707, 272, 144, 317.75f, -19.15f), 318.89f, 384.69f, 0),
        Word(Sprite(418, 1262, 101, 106, 295f, -13.4f), 296f, 319.1f, 0, mark = 1),
        Word(Sprite(1416, 2, 165, 166, 253f, -23.65f), 254.13f, 293.07f, 0),
        Word(Sprite(108, 1007, 88, 128, 232.75f, -15.4f), 233.88f, 253.71f, 0),
        Word(Sprite(1015, 1140, 167, 115, 190.5f, -10.4f), 191.58f, 231.02f, 0),
        Word(Sprite(521, 1262, 101, 106, 167f, -13.4f), 168f, 191.1f, 0, mark = 2),
        Word(Sprite(204, 1478, 66, 90, 149.75f, -14.4f), 150.85f, 165.01f, 0),
        Word(Sprite(818, 1140, 195, 116, 101.75f, -15.9f), 102.81f, 149.46f, 0),
        Word(Sprite(1630, 1007, 141, 122, 68.25f, -18.65f), 69.4f, 102.48f, 0),
        Word(Sprite(1553, 1140, 101, 108, 46.5f, -13.9f), 47.68f, 70.6f, 0),
        Word(Sprite(1398, 707, 94, 145, 23.25f, -18.4f), 24.35f, 45.62f, 0),
        Word(Sprite(624, 1262, 101, 106, -1f, -13.4f), 0f, 23.1f, 0, mark = 3),
        Word(Sprite(1607, 863, 256, 132, 322f, -16.15f), 323.23f, 384.85f, 1),
        Word(Sprite(1184, 1140, 148, 111, 286.5f, -12.15f), 287.67f, 322.38f, 1),
        Word(Sprite(2, 1007, 104, 131, 263f, -19.9f), 264.17f, 287.77f, 1),
        Word(Sprite(104, 1478, 98, 94, 242.5f, -5.4f), 243.73f, 265.81f, 1),
        Word(Sprite(1215, 2, 199, 168, 191.75f, -22.65f), 192.79f, 240.43f, 1),
        Word(Sprite(1345, 1262, 101, 106, 169f, -13.4f), 170f, 193.1f, 1, mark = 4),
        Word(Sprite(599, 863, 253, 138, 106.25f, -16.4f), 107.44f, 168.48f, 1),
        Word(Sprite(2, 1140, 298, 120, 36.75f, -12.9f), 37.88f, 110.14f, 1),
        Word(Sprite(348, 1007, 152, 127, -2.25f, -15.9f), -1.22f, 34.55f, 1),
        Word(Sprite(1773, 1007, 191, 121, 338.5f, -12.9f), 339.59f, 385.14f, 2),
        Word(Sprite(1448, 1262, 101, 106, 317f, -13.4f), 318f, 341.1f, 2, mark = 5),
        Word(Sprite(1161, 236, 92, 157, 294.5f, -21.4f), 295.73f, 316.4f, 2),
        Word(Sprite(244, 863, 178, 140, 255.25f, -14.4f), 256.27f, 298.58f, 2),
        Word(Sprite(991, 1007, 149, 124, 218.75f, -11.9f), 219.92f, 254.81f, 2),
        Word(Sprite(854, 863, 177, 137, 175.5f, -13.4f), 176.74f, 218.67f, 2),
        Word(Sprite(1551, 1262, 101, 106, 154f, -13.4f), 155f, 178.1f, 2, mark = 6),
        Word(Sprite(1334, 1140, 217, 110, 102.5f, -11.15f), 103.53f, 155.64f, 2),
        Word(Sprite(1494, 707, 157, 144, 65.25f, -21.9f), 66.32f, 103.48f, 2),
        Word(Sprite(689, 1007, 181, 126, 24f, -12.65f), 25.01f, 68f, 2),
        Word(Sprite(1654, 1262, 101, 106, -1f, -13.4f), 0f, 23.1f, 2, mark = 7),
        Word(Sprite(302, 1140, 285, 117, 315.75f, -14.9f), 316.91f, 385.87f, 3),
        Word(Sprite(424, 863, 173, 138, 270.5f, -16.4f), 271.55f, 312.69f, 3),
        Word(Sprite(1583, 2, 217, 164, 214.75f, -20.15f), 215.97f, 267.98f, 3),
        Word(Sprite(620, 1370, 101, 106, 193f, -13.4f), 194f, 217.1f, 3, mark = 8),
        Word(Sprite(1142, 1007, 154, 125, 153.75f, -21.15f), 154.85f, 191.03f, 3),
        Word(Sprite(2, 863, 240, 142, 94.5f, -19.15f), 95.57f, 153.4f, 3),
        Word(Sprite(2, 1478, 100, 105, 71.5f, -16.4f), 72.73f, 95.4f, 3),
        Word(Sprite(1428, 1007, 200, 122, 21f, -14.65f), 22.01f, 69.93f, 3),
        Word(Sprite(723, 1370, 101, 106, -1f, -13.4f), 0f, 23.1f, 3, mark = 9),
        Word(Sprite(1117, 707, 140, 153, 351.25f, -17.25f), 352.48f, 385.05f, 4),
        Word(Sprite(1033, 863, 225, 135, 295.25f, -12.75f), 296.38f, 350.44f, 4),
        Word(Sprite(1656, 1140, 105, 106, 269.25f, -10.75f), 270.28f, 294.29f, 4),
        Word(Sprite(502, 1007, 185, 126, 220.75f, -10f), 221.94f, 265.79f, 4),
        Word(Sprite(1763, 1140, 102, 106, 204f, -13.25f), 205.2f, 228.3f, 4, mark = 10),
        Word(Sprite(1259, 707, 137, 150, 167.5f, -17.25f), 168.57f, 200.59f, 4),
        Word(Sprite(589, 1140, 227, 117, 112.75f, -7f), 113.78f, 168.4f, 4),
        Word(Sprite(198, 1007, 148, 126, 73.75f, -8f), 74.9f, 109.58f, 4),
        Word(Sprite(1260, 863, 200, 134, 23.25f, -13.25f), 24.34f, 72.22f, 4),
        Word(Sprite(1867, 1140, 102, 106, -1f, -13.25f), 0.2f, 23.3f, 4, mark = 11),
    )
}
