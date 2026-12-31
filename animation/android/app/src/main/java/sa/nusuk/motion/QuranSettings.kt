package sa.nusuk.motion

import android.animation.ValueAnimator
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import sa.nusuk.designlanguage.NusukBorder
import sa.nusuk.designlanguage.NusukBrandTheme
import sa.nusuk.designlanguage.NusukColors
import sa.nusuk.designlanguage.NusukOpacity
import sa.nusuk.designlanguage.NusukPalettes
import sa.nusuk.designlanguage.NusukRadius
import kotlin.math.atan2

/**
 * Shows what people can adjust in the Mushaf. Bilal opens it, with the sheet's text under him. Then
 * Ad-Duha fills the picture, the settings open under it, and each choice changes the page: reading mode,
 * colour, line height, ornament, word size. Bilal and the text come back at the end, rest, and it repeats.
 *
 * Storyboard: Figma 📜 Quran › section "Animation 02" (1772:26183), second row. In the "Check out new
 * features" sheet (1757:54259) it takes the place of the gray rectangle and of the Bilal and text above
 * it: they are the ones shown here. Its shape is 354 × 406. It scales with its width, and its background
 * is clear.
 *
 * The Quran text is never typed or redrawn: whole words are cut from the Figma Mushaf artwork
 * (Ad-Duha, 1629:85668 and 1797:29052) and only moved and scaled. Words, labels, headers and Bilal's glow
 * are in one image, res/drawable-nodpi/quran_settings_art.png; Bilal, the page, cards, slider and touches
 * are drawn here. Arabic.
 *
 * The page and its cards are light in both modes. What lies on the sheet itself follows dark mode: the words
 * take the sheet's text colour, and a thin light line keeps the shape of what is dark on it.
 *
 * It repeats for as long as it is on screen. Change [restartKey] to start again from the first frame. It moves
 * by itself for longer than 5 s, so a tap on the picture pauses and resumes it (WCAG 2.2.2). When the system
 * has animations turned off it shows Bilal and the text, still. The touch points are not DL components
 * (Proposed): they are drawn with DL colours. This mirrors the iOS `QuranSettingsView`.
 *
 * @param dark whether the sheet under it is dark.
 * @param isPlaying pauses and resumes it where it is.
 * @param restartKey change this value to start again from the first frame.
 */
@Composable
fun QuranSettings(
    modifier: Modifier = Modifier,
    theme: NusukBrandTheme = NusukBrandTheme.Gold,
    dark: Boolean = isSystemInDarkTheme(),
    isPlaying: Boolean = true,
    restartKey: Int = 0,
) {
    // The artwork is light, so what is drawn around it uses the light palette in both modes.
    val colors = NusukPalettes.resolve(theme, false)
    val onDark = if (dark) NusukPalettes.resolve(theme, true).text.heading else null
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val art = ImageBitmap.imageResource(R.drawable.quran_settings_art)
    val painter = remember(colors, onDark, art) {
        // The words are drawn smaller than they are stored: mipmaps keep them smooth.
        art.asAndroidBitmap().setHasMipMap(true)
        SettingsPainter(colors, onDark, art)
    }

    // Time played so far, in nanoseconds. Pausing keeps it; restarting clears it.
    var elapsedNanos by remember(restartKey) { mutableLongStateOf(0L) }
    // Paused by a tap on the picture.
    var tapPaused by remember(restartKey) { mutableStateOf(false) }
    LaunchedEffect(isPlaying, tapPaused, restartKey, animationsEnabled) {
        if (!isPlaying || tapPaused || !animationsEnabled) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            elapsedNanos += now - last
            last = now
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(SettingsSpec.WIDTH / SettingsSpec.HEIGHT)
            .pointerInput(isPlaying, animationsEnabled, restartKey) {
                detectTapGestures {
                    if (isPlaying && animationsEnabled) tapPaused = !tapPaused
                }
            }
            // The picture shows the sheet's text, so TalkBack reads it here.
            .clearAndSetSemantics { contentDescription = MESSAGE },
    ) {
        val time = if (animationsEnabled) SettingsSpec.moment(elapsedNanos / 1e9) else SettingsSpec.END
        scale(size.width / SettingsSpec.WIDTH, pivot = Offset.Zero) {
            with(painter) { draw(time, tapPaused) }
        }
    }
}

private const val MESSAGE = "تحكم في اللغة، تباعد الأسطر، حجم الكلمات، والألوان"

/**
 * Draws one moment of the animation, in the 354-wide units of the Figma frames. It never mirrors.
 *
 * [onDark] is the sheet's text colour when the sheet is dark, for what lies on the sheet itself. It is null on a
 * light sheet, where the artwork is right as it is.
 */
private class SettingsPainter(private val colors: NusukColors, private val onDark: Color?, private val art: ImageBitmap) {
    private val layerPaint = Paint()

    /**
     * Bilal and the text, the page, then Bilal and the text again. He is never in one frame with the
     * Quran text.
     */
    fun DrawScope.draw(time: Float, paused: Boolean) {
        when {
            time < SettingsSpec.PAGE_IN -> greeting(time, stays = false)
            time < SettingsSpec.BILAL_BACK -> demo(time - SettingsSpec.PAGE_IN)
            else -> greeting(time - SettingsSpec.BILAL_BACK, stays = true)
        }
        if (paused) pausedBadge()
    }

    // Bilal and the text

    /** He rises in, the words arrive one by one from the right, and he reads along. */
    private fun DrawScope.greeting(t: Float, stays: Boolean) {
        val leave = if (stays) 0f else SettingsSpec.easeIn(SettingsSpec.ramp(t, SettingsSpec.GREETING_OUT, 0.2f))
        layer(1f - leave) {
            val arrive = SettingsSpec.easeOut(SettingsSpec.ramp(t, SettingsSpec.BILAL_IN, 0.4f))
            layer(arrive) {
                translate(137f, SettingsSpec.BILAL_TOP + 8f * (1f - arrive)) {
                    bilal(SettingsSpec.eyes(t, stays), SettingsSpec.light(t))
                }
            }
            SettingsArt.message.forEachIndexed { n, word ->
                val start = SettingsSpec.WORDS_IN + SettingsSpec.WORD_STEP * n
                val shown = SettingsSpec.easeOut(SettingsSpec.ramp(t, start, 0.25f))
                sprite(word, dy = SettingsSpec.MESSAGE_TOP + 8f * (1f - shown), alpha = shown, tint = onDark)
            }
        }
    }

    /**
     * In the sheet the light falls on his face and hides his eyes. Here it slides off as he comes, and stays
     * on his lower right edge, so his white eyes are always on gold.
     */
    private fun DrawScope.bilal(eyes: List<SettingsSpec.Eye>, light: Float) {
        // His glow is soft, so it is stored at a quarter of its size.
        val glow = SettingsArt.bilalGlow
        piece(glow, glow.x * 4f, glow.y * 4f, 4f, 1f)
        val white = colors.surface.white01
        val lit = Array(9) {
            val at = it / 8f
            at to white.copy(alpha = SettingsSpec.smooth(at))
        }
        val from = SettingsSpec.lightPath(light)
        val to = SettingsSpec.lightPath(light + SettingsSpec.LIGHT_WIDTH)
        drawPath(SettingsSpec.bilalBody, colors.surface.longing)
        drawPath(SettingsSpec.bilalBody, Brush.linearGradient(*lit, start = from, end = to))
        for (eye in eyes) {
            drawOval(white, Offset(eye.x - eye.rx, eye.y - eye.ry), Size(eye.rx * 2f, eye.ry * 2f))
        }
    }

    // The Mushaf page

    /**
     * There is one Mushaf page. It is whole while reading, and keeps one shorter size for as long as the
     * settings are open under it. It keeps every change but the word size, which goes back to normal.
     */
    private fun DrawScope.demo(t: Float) {
        val arrive = SettingsSpec.easeOut(SettingsSpec.ramp(t, 0f, 0.4f))
        val leave = SettingsSpec.easeIn(SettingsSpec.ramp(t, SettingsSpec.PAGE_OUT, 0.2f))
        translate(0f, 8f * (1f - arrive)) {
            layer(arrive * (1f - leave)) {
                page(t)
                panel(t, SettingsSpec.modePanel) { modeControls(t) }
                panel(t, SettingsSpec.colourPanel) { colourControls(t) }
                panel(t, SettingsSpec.linePanel) { lineControls(t) }
                panel(t, SettingsSpec.ornamentPanel) { ornamentControls(t) }
                panel(t, SettingsSpec.sizePanel) { title(SettingsArt.titleSize, 229.75f) }
                touches(t)
            }
        }
    }

    private fun DrawScope.page(t: Float) {
        val settings = SettingsSpec.settings(t)
        val blue = SettingsSpec.ramp(t, SettingsSpec.BLUE_TAP + SettingsSpec.TAP_DOWN, 0.3f)
        val green = SettingsSpec.ramp(t, SettingsSpec.GREEN_TAP + SettingsSpec.TAP_DOWN, 0.3f)
        val height = SettingsSpec.READING_HEIGHT +
            (SettingsSpec.SETTINGS_HEIGHT - SettingsSpec.READING_HEIGHT) * settings
        val at = Offset(12f, 1f)
        val size = Size(330f, height)
        val radius = CornerRadius(NusukRadius.Md.value)
        drawRoundRect(colors.surface.white01, at, size, radius)
        // The paper of each Mushaf colour, in the order they are picked.
        drawRoundRect(colors.quran.background, at, size, radius)
        drawRoundRect(SettingsSpec.BluePaper, at, size, radius, alpha = blue * (1f - green))
        drawRoundRect(SettingsSpec.GreenPaper, at, size, radius, alpha = green)

        val shape = Path().apply { addRoundRect(RoundRect(Rect(at, size), radius)) }
        clipPath(shape) {
            // The page's own top line scrolls away when the settings open.
            translate(0f, SettingsSpec.TOP_LINE * (1f - settings)) {
                sprite(SettingsArt.juz, dy = -59f, alpha = 1f - settings)
                sprite(SettingsArt.surah, dx = -42f, dy = -59f, alpha = 1f - settings)
                header(t, blue, green)
                sprite(SettingsArt.basmala, dy = -136.5f)

                // The Mushaf, or its translation. One is gone before the other shows. The Mushaf comes
                // back by itself for the settings that follow.
                val translation = SettingsSpec.ramp(t, SettingsSpec.TRANSLATION_TAP + SettingsSpec.TAP_DOWN, 0.4f) -
                    SettingsSpec.ramp(t, SettingsSpec.modePanel.end, 0.4f)
                if (translation < 0.5f) {
                    val limit = SettingsSpec.READING_LIMIT +
                        (SettingsSpec.SETTINGS_LIMIT - SettingsSpec.READING_LIMIT) * settings
                    layer(1f - translation * 2f) { verses(t, limit, blue, green) }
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
        val toothed = SettingsSpec.easeOut(SettingsSpec.ramp(t, SettingsSpec.TOOTHED_TAP + SettingsSpec.TAP_DOWN, 0.3f))
        val rectangle = SettingsSpec.easeOut(SettingsSpec.ramp(t, SettingsSpec.RECTANGLE_TAP + SettingsSpec.TAP_DOWN, 0.3f))
        val dx = -1.35f
        val dy = 35f - 170.8f
        sprite(SettingsArt.curvedGold, dx, dy, 1f - maxOf(blue, green))
        sprite(SettingsArt.curvedBlue, dx, dy, blue * (1f - green))
        sprite(SettingsArt.curvedGreen, dx, dy, green * (1f - toothed))
        sprite(SettingsArt.toothedGreen, dx, dy, toothed * (1f - rectangle))
        sprite(SettingsArt.rectangleGreen, dx, dy, green * rectangle)
    }

    private fun DrawScope.verses(t: Float, limit: Float, blue: Float, green: Float) {
        // The lines rewrap at once, then the words grow into the new size, as in the Quran view.
        // Every word keeps its place on its line, so none ever crosses another.
        val step = SettingsSpec.sizeSteps.indexOfLast { t >= it }
        val progress = if (step < 0) 1f else SettingsSpec.easeOut(SettingsSpec.ramp(t, SettingsSpec.sizeSteps[step], 0.3f))
        val before = SettingsSpec.sizes[maxOf(step, 0)]
        val size = before + (SettingsSpec.sizes[step + 1] - before) * progress
        // Smaller again, the words shrink first and rewrap once they fit.
        val layout = if (SettingsSpec.sizes[step + 1] < before && progress < 1f) step else step + 1
        var gap = 0f
        for (at in SettingsSpec.lineSteps) gap += 3.5f * SettingsSpec.move(t, at, 0.3f)

        // The first line keeps its place: larger spacing moves only the lines under it.
        val pitch = 47f * size + gap
        val first = SettingsSpec.FIRST_LINE + 26f * (size - SettingsSpec.sizes[0])

        // A line shows whole or not at all: no word is ever cut at the edge of the page.
        fun fits(row: Int): Float = (1f - (first + row * pitch + 23f * size - limit) / 6f).coerceIn(0f, 1f)

        val page = SettingsSpec.pages[layout]
        // The space between the lines shows while it changes.
        val marked = SettingsSpec.ramp(t, SettingsSpec.LINE_TOUCH + SettingsSpec.TAP_DOWN, 0.25f) *
            (1f - SettingsSpec.ramp(t, SettingsSpec.linePanel.end, 0.2f))
        for (row in 1..page.last().row) {
            space(first + (row - 0.5f) * pitch - 1.3f, SettingsSpec.SPACE + gap, marked * fits(row))
        }

        SettingsArt.words.forEachIndexed { index, word ->
            val left = 177f + page[index].left * size
            val centre = first + page[index].row * pitch
            val shown = fits(page[index].row)
            if (word.mark == 0) {
                word(word.sprite, word, left, centre, size, shown)
            } else {
                word(word.sprite, word, left, centre, size, shown * (1f - maxOf(blue, green)))
                word(SettingsArt.marksBlue[word.mark - 1], word, left, centre, size, shown * blue * (1f - green))
                word(SettingsArt.marksGreen[word.mark - 1], word, left, centre, size, shown * green)
            }
        }
    }

    /** The band that fills the space between two lines ("Space Sample" in Figma). */
    private fun DrawScope.space(middle: Float, height: Float, alpha: Float) {
        if (alpha <= 0f) return
        val top = middle - height / 2f
        drawRect(colors.surface.shade5, Offset(26.5f, top), Size(301f, height), alpha = alpha)
        for (y in floatArrayOf(top, top + height)) {
            val line = Offset(26.5f, y - SettingsSpec.HAIRLINE / 2f)
            drawRect(colors.surface.longing, line, Size(301f, SettingsSpec.HAIRLINE), alpha = alpha)
        }
    }

    /** The first verse as the translation view shows it: Arabic, Franco, then English. */
    private fun DrawScope.translated() {
        drawCircle(colors.surface.pearl03, 12f, Offset(39.4f, 128f), alpha = 0.5f)
        sprite(SettingsArt.play, -3.5f, 128f - 71.7f)
        sprite(SettingsArt.more, -44f, 128f - 71.7f)
        val word = SettingsArt.words[0]
        val mark = SettingsArt.words[1]
        word(mark.sprite, mark, 326.6f - mark.width * 0.775f, 128f, 0.775f)
        word(word.sprite, word, 326.6f - word.width * 0.94f, 164f, 0.94f)
        sprite(SettingsArt.franco, 27.4f, 203f)
        sprite(SettingsArt.english, 27.4f, 225f)
    }

    private fun DrawScope.tabBar(t: Float) {
        for (box in listOf(Rect(23.5f, 337f, 270.5f, 388f), Rect(279.6f, 337f, 330.6f, 388f))) {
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
            colors.surface.pearl03, Offset(28.5f, 341.5f), Size(62.5f, 42f), CornerRadius(21f), alpha = 0.7f * pressed,
        )
        sprite(SettingsArt.tabSettings, dy = 207f)
        sprite(SettingsArt.tabBookmarks, dy = 207f)
        sprite(SettingsArt.tabIndex, dy = 207f)
        sprite(SettingsArt.tabSearch, dy = 207f)
        sprite(SettingsArt.tabNusuk, dy = 207f)
        // The home indicator.
        drawRoundRect(colors.surface.ink10, Offset(117.7f, 395.4f), Size(118.2f, 4.1f), CornerRadius(2.05f))
    }

    // The settings under the page

    /** Rises in with ease-out and fades away with ease-in, before the next one arrives. */
    private fun DrawScope.panel(t: Float, times: SettingsSpec.Panel, content: DrawScope.() -> Unit) {
        val arrive = SettingsSpec.easeOut(SettingsSpec.ramp(t, times.start, 0.4f))
        val opacity = arrive * (1f - SettingsSpec.easeIn(SettingsSpec.ramp(t, times.end, 0.2f)))
        if (opacity <= 0f) return
        translate(0f, 8f * (1f - arrive)) { layer(opacity, content) }
    }

    /** The name of a setting, centred under the page. */
    private fun DrawScope.title(name: Sprite, dy: Float) {
        val width = name.w / SettingsArt.PIXELS_PER_UNIT
        sprite(name, dx = SettingsSpec.WIDTH / 2f - name.x - width / 2f, dy = dy, tint = onDark)
    }

    private fun DrawScope.modeControls(t: Float) {
        val translation = SettingsSpec.ramp(t, SettingsSpec.TRANSLATION_TAP + SettingsSpec.TAP_DOWN, 0.15f)
        title(SettingsArt.titleMode, 209f)
        choice(Rect(18.6f, 312f, 175f, 396.5f), translation)
        choice(Rect(181.5f, 312f, 337.9f, 396.5f), 1f - translation)
        sprite(SettingsArt.modeTranslation, dy = 206.6f)
        sprite(SettingsArt.modeMushaf, dy = 206.6f)
    }

    private class Swatch(val x: Float, val fill: Color, val mark: Color, val sprite: Sprite, val selected: Float)

    private fun DrawScope.colourControls(t: Float) {
        title(SettingsArt.titleColour, 167f)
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
                val at = Offset(swatch.x, 312f)
                val size = Size(72.2f, 82.1f)
                val radius = CornerRadius(SettingsSpec.CARD_RADIUS)
                drawRoundRect(colors.surface.white01, at, size, radius)
                drawRoundRect(swatch.fill, at, size, radius)
                drawRoundRect(none, at, size, radius, Stroke(SettingsSpec.HAIRLINE))
                drawRoundRect(swatch.mark, at, size, radius, Stroke(1.2f), alpha = swatch.selected)
                sprite(swatch.sprite, dy = 164f)
            }
            drawRect(
                Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = 22f),
                Offset(-60f, 0f), Size(414f, SettingsSpec.HEIGHT + 20f), blendMode = BlendMode.DstIn,
            )
        }
    }

    private fun DrawScope.lineControls(t: Float) {
        title(SettingsArt.titleLine, 189.75f)
        drawRoundRect(
            colors.surface.ivory02, Offset(18.6f, 312f), Size(319.3f, 34f), CornerRadius(SettingsSpec.CARD_RADIUS),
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
        val toothed = SettingsSpec.ramp(t, SettingsSpec.TOOTHED_TAP + SettingsSpec.TAP_DOWN, 0.15f)
        val rectangle = SettingsSpec.ramp(t, SettingsSpec.RECTANGLE_TAP + SettingsSpec.TAP_DOWN, 0.15f)
        title(SettingsArt.titleOrnament, 175.75f)

        fun button(x: Float, label: Sprite, labelOn: Sprite, on: Float) {
            val at = Offset(x, 312f)
            val size = Size(102f, 31f)
            drawRoundRect(colors.surface.ivory02, at, size, CornerRadius(15.5f))
            drawRoundRect(colors.button.primarySurface, at, size, CornerRadius(15.5f), alpha = on)
            onDark?.let {
                drawRoundRect(it, at, size, CornerRadius(15.5f), Stroke(SettingsSpec.HAIRLINE), alpha = NusukOpacity.Medium * on)
            }
            sprite(label, dy = 102.4f, alpha = 1f - on)
            sprite(labelOn, dy = 102.4f, alpha = on)
        }
        button(18.6f, SettingsArt.buttonRectangle, SettingsArt.buttonRectangleOn, rectangle)
        button(127.2f, SettingsArt.buttonToothed, SettingsArt.buttonToothedOn, toothed - rectangle)
        button(235.8f, SettingsArt.buttonCurved, SettingsArt.buttonCurvedOn, 1f - toothed)
    }

    private fun DrawScope.touches(t: Float) {
        fun tap(start: Float, x: Float, y: Float) =
            touch(SettingsSpec.press(t, start, start + SettingsSpec.TAP_DOWN) { Offset(x, y) })

        tap(SettingsSpec.TAB_TAP, 59.8f, 362.5f)
        tap(SettingsSpec.TRANSLATION_TAP, 96.8f, 362.6f)
        tap(SettingsSpec.BLUE_TAP, 141.7f, 353f)
        tap(SettingsSpec.GREEN_TAP, 220.5f, 353f)
        touch(
            SettingsSpec.press(t, SettingsSpec.LINE_TOUCH, SettingsSpec.lineSteps.last() + 0.5f) {
                Offset(SettingsSpec.thumb(it), SettingsSpec.SLIDER_Y)
            },
        )
        tap(SettingsSpec.TOOTHED_TAP, 178.2f, 327.5f)
        tap(SettingsSpec.RECTANGLE_TAP, 69.6f, 327.5f)
        // Two fingers on the page itself, moving apart and back together.
        val sizes = SettingsSpec.sizeSteps
        for (side in floatArrayOf(-1f, 1f)) {
            touch(
                SettingsSpec.press(t, SettingsSpec.SIZE_TOUCH, sizes.last() + 0.4f) {
                    val spread = SettingsSpec.move(it, sizes[0] - 0.15f, 0.9f) - SettingsSpec.move(it, sizes[2] - 0.15f, 0.85f)
                    Offset(177f + side * (26f + 66f * spread), 183f - side * (18f + 38f * spread))
                },
            )
        }
    }

    // Parts

    private val bars = SettingsSpec.bars.map { taper(it, SettingsSpec.SLIDER_Y) }

    /** A bar whose rounded ends have different heights. */
    private fun taper(bar: SettingsSpec.Bar, y: Float): Path = Path().apply {
        arcTo(Rect(bar.x0, y - bar.h0 / 2, bar.x0 + bar.h0, y + bar.h0 / 2), 90f, 180f, false)
        arcTo(Rect(bar.x1 - bar.h1, y - bar.h1 / 2, bar.x1, y + bar.h1 / 2), -90f, 180f, false)
        close()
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

    /** A piece where Figma has it, moved by [dx] and [dy]. With a [tint], its shape in that one colour. */
    private fun DrawScope.sprite(sprite: Sprite, dx: Float = 0f, dy: Float = 0f, alpha: Float = 1f, tint: Color? = null) =
        piece(sprite, sprite.x + dx, sprite.y + dy, 1f, alpha, tint)

    /** A word of the Mushaf with its left edge at [left] and its line's centre at [centre]. */
    private fun DrawScope.word(sprite: Sprite, of: Word, left: Float, centre: Float, scale: Float, alpha: Float = 1f) =
        piece(sprite, left + (sprite.x - of.left) * scale, centre + sprite.y * scale, scale, alpha)

    private fun DrawScope.piece(sprite: Sprite, x: Float, y: Float, scale: Float, alpha: Float, tint: Color? = null) {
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
                colorFilter = tint?.let { ColorFilter.tint(it) },
                filterQuality = FilterQuality.Medium,
            )
        }
    }

    /** A finger. A ring leaves it when it lands, and a trail follows it while it drags. */
    private fun DrawScope.touch(touch: SettingsSpec.Touch?) {
        if (touch == null) return
        val ink = colors.text.heading
        val radius = SettingsSpec.TOUCH_DIAMETER / 2 * touch.scale

        if (touch.pulse > 0f && touch.pulse < 1f) {
            val ring = 17f + 19f * SettingsSpec.easeOut(touch.pulse)
            val fading = 1f - touch.pulse
            drawCircle(ink, ring, touch.landed, alpha = NusukOpacity.Focus * fading)
            drawCircle(
                ink, ring, touch.landed, alpha = NusukOpacity.Medium * fading, style = Stroke(NusukBorder.Thick.value),
            )
            onDark?.let { edge ->
                val thick = NusukBorder.Thick.value
                drawCircle(edge, ring - thick, touch.landed, alpha = NusukOpacity.Medium * fading, style = Stroke(thick))
            }
        }

        val way = touch.point - touch.tail
        val length = way.getDistance()
        if (length > 1f) {
            // It widens towards the finger, and stops at its edge.
            val finger = Path().apply { addOval(Rect(touch.point, radius)) }
            val trail = taper(SettingsSpec.Bar(-radius / 3f, length + radius, radius / 1.5f, radius * 2f), 0f)
            clipPath(finger, ClipOp.Difference) {
                withTransform({
                    translate(touch.tail.x, touch.tail.y)
                    rotate(Math.toDegrees(atan2(way.y, way.x).toDouble()).toFloat(), Offset.Zero)
                }) {
                    drawPath(
                        trail,
                        Brush.horizontalGradient(
                            listOf(ink.copy(alpha = 0f), ink.copy(alpha = SettingsSpec.TOUCH_FILL)), startX = 0f, endX = length,
                        ),
                        alpha = touch.opacity,
                    )
                }
            }
        }
        drawCircle(ink, radius, touch.point, alpha = SettingsSpec.TOUCH_FILL * touch.opacity)
        drawCircle(
            ink, radius, touch.point,
            alpha = NusukOpacity.Medium * touch.opacity, style = Stroke(NusukBorder.Thin.value),
        )
        drawCircle(
            colors.surface.white01, radius - 1.5f, touch.point,
            alpha = NusukOpacity.Strong * touch.opacity, style = Stroke(NusukBorder.Thick.value),
        )
    }

    /** Says that a tap will play it again. */
    private fun DrawScope.pausedBadge() {
        val x = SettingsSpec.WIDTH / 2
        val y = SettingsSpec.HEIGHT / 2
        drawCircle(colors.surface.ink10, 24f, Offset(x, y), alpha = NusukOpacity.Strong)
        onDark?.let { drawCircle(it, 24f, Offset(x, y), alpha = NusukOpacity.Medium, style = Stroke(SettingsSpec.HAIRLINE)) }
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
    /** As wide as the gray rectangle it takes the place of, and 86 taller, so that the page has room. */
    const val WIDTH = 354f
    const val HEIGHT = 406f
    /** The Mushaf page while reading, and its one size for every setting. */
    const val READING_HEIGHT = 404f
    const val SETTINGS_HEIGHT = 262f
    /** How far the page's own top line pushes the text down while reading. */
    const val TOP_LINE = 20f
    /** The middle of the first line, at the first word size. */
    const val FIRST_LINE = 132f
    /** The lowest a line may reach: over the tab bar while reading, and over the edge of the page. */
    const val READING_LIMIT = 310f
    const val SETTINGS_LIMIT = 250f
    /** The free space between two lines before it grows. */
    const val SPACE = 5f
    const val CARD_RADIUS = 11.5f
    const val HAIRLINE = 0.82f
    const val TOUCH_DIAMETER = 40f
    const val TOUCH_FILL = 0.24f
    /** The top of Bilal, 80 × 92, and of the text under him. */
    const val BILAL_TOP = 106f
    const val MESSAGE_TOP = 238f

    // Colours of the Mushaf themes in Figma that have no DL token. The papers are the swatches' own
    // colours, a little deeper so that a whole page shows them.
    val GoldMark = Color(0xFFA16B33)
    val BlueMark = Color(0xFF066072)
    val BlueShade = Color(0xFFC0EFF8)
    val Purple = Color(0xFF5B33A1)
    val BluePaper = Color(0xFFECFAFD)
    val GreenPaper = Color(0xFFF0FBF3)

    // Timeline, in seconds.

    class Panel(val start: Float, val end: Float)

    // The page, from the moment it comes.

    /** From a touch appearing to the finger being down. */
    const val TAP_DOWN = 0.5f

    const val TAB_TAP = 0.6f
    /** The page gets shorter for the settings, and is whole again when they close. */
    const val OPEN = 1.4f
    const val CLOSE = 19.35f
    fun settings(t: Float): Float = move(t, OPEN, 0.45f) - move(t, CLOSE, 0.45f)
    val modePanel = Panel(1.75f, 4.8f)
    const val TRANSLATION_TAP = 2.2f
    val colourPanel = Panel(5.05f, 8.2f)
    const val BLUE_TAP = 5.45f
    const val GREEN_TAP = 6.65f
    val linePanel = Panel(8.45f, 11.9f)
    const val LINE_TOUCH = 8.75f
    val lineSteps = floatArrayOf(9.6f, 10.15f, 10.7f)
    val ornamentPanel = Panel(12.15f, 15.6f)
    const val TOOTHED_TAP = 12.55f
    const val RECTANGLE_TAP = 13.85f
    val sizePanel = Panel(15.85f, 19.25f)
    const val SIZE_TOUCH = 16.1f
    val sizeSteps = floatArrayOf(16.9f, 17.35f, 18.1f, 18.5f)
    /** It rests on the whole page with every change made, then leaves. */
    const val PAGE_OUT = 20.9f

    /** Bilal and the text come first, then the page, then Bilal and the text again. */
    const val PAGE_IN = 3.7f
    const val BILAL_BACK = PAGE_IN + PAGE_OUT + 0.2f
    /** He looks where he looks in the sheet, and nothing moves for this long. */
    const val END = BILAL_BACK + 3.5f
    const val REST = 4f
    /**
     * Then he looks up, and it goes round. The last scene is also the first, so he does not leave and come
     * back: it goes on from the moment in the first scene where the words are in and he looks up.
     */
    const val LAP = END + REST + 0.5f
    const val AGAIN = 2.25f
    fun moment(elapsed: Double): Float =
        (if (elapsed < LAP) elapsed else AGAIN + (elapsed - LAP) % (LAP - AGAIN)).toFloat()

    // Bilal and the text, from the moment they come.

    const val BILAL_IN = 0.1f
    const val WORDS_IN = 0.5f
    const val WORD_STEP = 0.09f
    const val GREETING_OUT = PAGE_IN - 0.2f

    // Slider

    class Bar(val x0: Float, val x1: Float, val h0: Float, val h1: Float)

    const val SLIDER_Y = 329f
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

    /**
     * A finger at [point]. Its trail starts at [tail], where it was a moment ago. It landed at [landed],
     * and [pulse] is how far its ring has gone from there, from 0 to 1.
     */
    class Touch(
        val point: Offset, val tail: Offset, val opacity: Float, val scale: Float, val landed: Offset, val pulse: Float,
    )

    /** A finger that appears at [start], lands, and lifts at [end]. [at] is where it is at a time. */
    fun press(t: Float, start: Float, end: Float, at: (Float) -> Offset): Touch? {
        val down = start + TAP_DOWN
        val ring = 0.6f
        if (t < start || t >= maxOf(end + 0.4f, down + ring)) return null
        val press = ramp(t, start + 0.35f, 0.15f)
        val lift = ramp(t, end, 0.15f)
        return Touch(
            point = at(t),
            tail = at(t - 0.3f),
            opacity = ramp(t, start, 0.25f) * (1f - ramp(t, end + 0.15f, 0.25f)),
            scale = 1f - 0.15f * (press - lift),
            landed = at(down),
            pulse = ramp(t, down, ring),
        )
    }

    // Bilal

    val bilalBody = Path().apply {
        moveTo(40f, 0f)
        lineTo(0f, 23f)
        lineTo(0f, 69f)
        lineTo(40f, 92f)
        lineTo(80f, 69f)
        lineTo(80f, 23f)
        close()
    }

    /** The line his light follows in the sheet, from his upper left to his lower right. */
    fun lightPath(at: Float): Offset = Offset(-18.26f + 57.94f * at, 10.32f + 82.17f * at)
    const val LIGHT_WIDTH = 0.42f
    /** Where his gold starts to turn white. */
    fun light(t: Float): Float = 0.18f + 0.54f * move(t, BILAL_IN + 0.1f, 0.5f)

    /** One eye, in units of his 80 × 92 body. */
    class Eye(val x: Float, val y: Float, val rx: Float, val ry: Float)

    // Faces of the Figma set `_Eyes`: ahead, to each side, and down. In the sheet he rests looking left.
    private val ahead = listOf(Eye(26.02f, 50f, 7.52f, 11.43f), Eye(52.02f, 50f, 7.52f, 11.43f))
    private val left = listOf(Eye(13.63f, 48.93f, 4.45f, 11.43f), Eye(33.7f, 54.84f, 7.52f, 11.43f))
    private val right = listOf(Eye(46.7f, 54.84f, 7.52f, 11.43f), Eye(66.63f, 48.93f, 4.45f, 11.43f))
    private val down = listOf(Eye(28.5f, 66f, 7f, 7f), Eye(51.5f, 66f, 7f, 7f))

    private class Look(val at: Float, val over: Float, val side: Float, val down: Float)

    /**
     * Where he looks: when he starts to turn, for how long, and where to. 0 is ahead, 1 is all the way to the
     * left or down, -1 all the way to the right. He follows the words from right to left and looks up. The
     * last time he then looks left, as in the sheet, and up again when it goes round.
     */
    private val looks = listOf(Look(0.5f, 0.4f, -0.8f, 0.4f), Look(0.9f, 0.7f, 0.8f, 0.45f), Look(1.7f, 0.5f, 0f, 0f))
    private val lastLooks = listOf(Look(2.85f, 0.55f, 1f, 0f), Look(END + REST - BILAL_BACK, 0.5f, 0f, 0f))
    private const val BLINK = 2.4f

    /** His eyes change from one face into the next in one smooth move, place and shape together. They blink once. */
    fun eyes(t: Float, stays: Boolean): List<Eye> {
        var side = 0f
        var toDown = 0f
        var last = Look(0f, 0f, 0f, 0f)
        for (look in if (stays) looks + lastLooks else looks) {
            val turn = smooth(ramp(t, look.at, look.over))
            side += (look.side - last.side) * turn
            toDown += (look.down - last.down) * turn
            last = look
        }
        val shut = smooth(ramp(t, BLINK, 0.15f)) - smooth(ramp(t, BLINK + 0.17f, 0.25f))
        return List(2) { i ->
            fun mix(shift: Float = 0f, value: (Eye) -> Float): Float {
                // One curve through the three faces, so nothing changes pace in the middle.
                val a = value(ahead[i])
                val l = value(left[i])
                val r = value(right[i])
                val across = a + (l - r) / 2 * side + ((l + r) / 2 - a) * side * side
                return across + (value(down[i]) - shift * side - across) * toDown
            }
            // The lids meet a little under the middle, and the eye widens as it closes.
            val ry = mix { it.ry }
            Eye(
                x = mix(6f) { it.x }, y = mix { it.y } + 0.22f * ry * shut,
                rx = mix { it.rx } * (1f + 0.1f * shut), ry = ry * (1f - 0.92f * shut),
            )
        }
    }

    // Word size

    /** A word's line, and its left edge from the middle of the page, in units of the artwork. */
    class Place(val row: Int, val left: Float)

    /** The sizes, and where every word is at each. It starts and ends as the Mushaf page is. */
    val sizes: List<Float> = listOf(0.775f, 0.94f, 1.12f, 0.94f, 0.775f)
    val pages: List<List<Place>> = sizes.map(::layout)

    /** Fills lines from the right in reading order. A verse mark never starts a line. */
    private fun layout(scale: Float): List<Place> {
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
    /** An even start and stop: for his light, and for his eyes, as the design language moves them. */
    fun smooth(x: Float): Float = x * x * (3f - 2f * x)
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

    val tabSettings = Sprite(1462, 1035, 143, 134, 41.75f, 139.75f)
    val tabBookmarks = Sprite(1372, 1179, 128, 123, 101.5f, 140.25f)
    val tabIndex = Sprite(946, 1179, 117, 124, 160.75f, 142.25f)
    val tabSearch = Sprite(1865, 1035, 98, 132, 221f, 139.75f)
    val tabNusuk = Sprite(426, 1763, 75, 73, 295.75f, 146.5f)
    val titleMode = Sprite(810, 1763, 266, 71, 261.25f, 73.5f)
    val modeTranslation = Sprite(609, 2, 364, 224, 51.25f, 120.25f)
    val modeMushaf = Sprite(243, 2, 364, 226, 214.25f, 120.25f)
    val titleColour = Sprite(1632, 1763, 273, 67, 259f, 116.25f)
    val colourPurple = Sprite(2, 1842, 168, 67, -37f, 201.5f)
    val colourGrey = Sprite(2, 2, 119, 232, 48f, 160.25f)
    val colourBlue = Sprite(975, 2, 118, 221, 127f, 160.25f)
    val colourGreen = Sprite(1095, 2, 118, 221, 205.75f, 160.25f)
    val colourGold = Sprite(123, 2, 118, 232, 284.5f, 160.25f)
    val titleLine = Sprite(1078, 1763, 281, 70, 257f, 92.75f)
    val titleSize = Sprite(503, 1763, 305, 72, 251.5f, 52.75f)
    val titleOrnament = Sprite(1361, 1763, 269, 69, 260.5f, 106.75f)
    val curvedGold = Sprite(2, 567, 1113, 154, 39.25f, 151.5f)
    val curvedBlue = Sprite(2, 723, 1113, 154, 39.25f, 151.5f)
    val curvedGreen = Sprite(2, 879, 1113, 154, 39.25f, 151.5f)
    val toothedGreen = Sprite(2, 408, 1157, 157, 33.5f, 151.5f)
    val basmala = Sprite(105, 1655, 730, 106, 85.75f, 203.5f)
    val juz = Sprite(2, 1763, 232, 77, 258.5f, 49.5f)
    val surah = Sprite(1782, 1655, 199, 77, 69f, 49.5f)
    val play = Sprite(1591, 1842, 40, 46, 38.25f, 66f)
    val more = Sprite(1869, 1842, 14, 42, 105.75f, 66.5f)
    val english = Sprite(810, 1842, 527, 51, 0f, -9.25f)
    val franco = Sprite(1633, 1842, 234, 42, -1f, -9.25f)
    val rectangleGreen = Sprite(2, 236, 1155, 170, 34.25f, 149.75f)
    val buttonRectangle = Sprite(172, 1842, 179, 61, 47.25f, 218.5f)
    val buttonRectangleOn = Sprite(353, 1842, 179, 61, 47.25f, 218.5f)
    val buttonToothed = Sprite(1339, 1842, 124, 51, 162.75f, 221f)
    val buttonToothedOn = Sprite(1465, 1842, 124, 51, 162.75f, 221f)
    val buttonCurved = Sprite(534, 1842, 136, 59, 269.75f, 219f)
    val buttonCurvedOn = Sprite(672, 1842, 136, 59, 269.75f, 219f)
    val bilalGlow = Sprite(1527, 236, 152, 164, -9f, -9f)
    val marksBlue = listOf(
        Sprite(1563, 1434, 101, 106, 295f, -13.4f),
        Sprite(1769, 1434, 101, 106, 167f, -13.4f),
        Sprite(2, 1547, 101, 106, -1f, -13.4f),
        Sprite(620, 1547, 101, 106, 169f, -13.4f),
        Sprite(826, 1547, 101, 106, 317f, -13.4f),
        Sprite(1032, 1547, 101, 106, 154f, -13.4f),
        Sprite(1238, 1547, 101, 106, -1f, -13.4f),
        Sprite(1650, 1547, 101, 106, 193f, -13.4f),
        Sprite(1856, 1547, 101, 106, -1f, -13.4f),
        Sprite(838, 1434, 102, 106, 204f, -13.25f),
        Sprite(1046, 1434, 102, 106, -1f, -13.25f),
    )
    val marksGreen = listOf(
        Sprite(1666, 1434, 101, 106, 295f, -13.4f),
        Sprite(1872, 1434, 101, 106, 167f, -13.4f),
        Sprite(105, 1547, 101, 106, -1f, -13.4f),
        Sprite(723, 1547, 101, 106, 169f, -13.4f),
        Sprite(929, 1547, 101, 106, 317f, -13.4f),
        Sprite(1135, 1547, 101, 106, 154f, -13.4f),
        Sprite(1341, 1547, 101, 106, -1f, -13.4f),
        Sprite(1753, 1547, 101, 106, 193f, -13.4f),
        Sprite(2, 1655, 101, 106, -1f, -13.4f),
        Sprite(942, 1434, 102, 106, 204f, -13.25f),
        Sprite(1150, 1434, 102, 106, -1f, -13.25f),
    )

    /** The sheet's text, in reading order, at 24 (Headline 1). Its x is from the left of the picture, its y from the top of its first line. */
    val message = listOf(
        Sprite(2, 1434, 197, 111, 252f, 4.75f),
        Sprite(108, 1179, 72, 129, 228.5f, 3.5f),
        Sprite(1591, 1655, 189, 82, 175f, 5f),
        Sprite(939, 1655, 182, 100, 124f, 5f),
        Sprite(1456, 1312, 261, 115, 52.75f, 2.25f),
        Sprite(236, 1763, 188, 75, 231f, 44.5f),
        Sprite(1291, 1655, 298, 83, 149.75f, 35.5f),
        Sprite(1184, 1312, 270, 114, 76f, 33f),
    )

    /** Ad-Duha, verses 1 to 11, in reading order. */
    val words: List<Word> = listOf(
        Word(Sprite(1653, 879, 272, 144, 317.75f, -19.15f), 318.89f, 384.69f, 0),
        Word(Sprite(1254, 1434, 101, 106, 295f, -13.4f), 296f, 319.1f, 0, mark = 1),
        Word(Sprite(1360, 236, 165, 166, 253f, -23.65f), 254.13f, 293.07f, 0),
        Word(Sprite(182, 1179, 88, 128, 232.75f, -15.4f), 233.88f, 253.71f, 0),
        Word(Sprite(1015, 1312, 167, 115, 190.5f, -10.4f), 191.58f, 231.02f, 0),
        Word(Sprite(1357, 1434, 101, 106, 167f, -13.4f), 168f, 191.1f, 0, mark = 2),
        Word(Sprite(1223, 1655, 66, 90, 149.75f, -14.4f), 150.85f, 165.01f, 0),
        Word(Sprite(818, 1312, 195, 116, 101.75f, -15.9f), 102.81f, 149.46f, 0),
        Word(Sprite(1704, 1179, 141, 122, 68.25f, -18.65f), 69.4f, 102.48f, 0),
        Word(Sprite(420, 1434, 101, 108, 46.5f, -13.9f), 47.68f, 70.6f, 0),
        Word(Sprite(1398, 879, 94, 145, 23.25f, -18.4f), 24.35f, 45.62f, 0),
        Word(Sprite(1460, 1434, 101, 106, -1f, -13.4f), 0f, 23.1f, 0, mark = 3),
        Word(Sprite(1607, 1035, 256, 132, 322f, -16.15f), 323.23f, 384.85f, 1),
        Word(Sprite(1719, 1312, 148, 111, 286.5f, -12.15f), 287.67f, 322.38f, 1),
        Word(Sprite(2, 1179, 104, 131, 263f, -19.9f), 264.17f, 287.77f, 1),
        Word(Sprite(1123, 1655, 98, 94, 242.5f, -5.4f), 243.73f, 265.81f, 1),
        Word(Sprite(1159, 236, 199, 168, 191.75f, -22.65f), 192.79f, 240.43f, 1),
        Word(Sprite(208, 1547, 101, 106, 169f, -13.4f), 170f, 193.1f, 1, mark = 4),
        Word(Sprite(599, 1035, 253, 138, 106.25f, -16.4f), 107.44f, 168.48f, 1),
        Word(Sprite(2, 1312, 298, 120, 36.75f, -12.9f), 37.88f, 110.14f, 1),
        Word(Sprite(422, 1179, 152, 127, -2.25f, -15.9f), -1.22f, 34.55f, 1),
        Word(Sprite(1847, 1179, 191, 121, 338.5f, -12.9f), 339.59f, 385.14f, 2),
        Word(Sprite(311, 1547, 101, 106, 317f, -13.4f), 318f, 341.1f, 2, mark = 5),
        Word(Sprite(1161, 408, 92, 157, 294.5f, -21.4f), 295.73f, 316.4f, 2),
        Word(Sprite(244, 1035, 178, 140, 255.25f, -14.4f), 256.27f, 298.58f, 2),
        Word(Sprite(1065, 1179, 149, 124, 218.75f, -11.9f), 219.92f, 254.81f, 2),
        Word(Sprite(854, 1035, 177, 137, 175.5f, -13.4f), 176.74f, 218.67f, 2),
        Word(Sprite(414, 1547, 101, 106, 154f, -13.4f), 155f, 178.1f, 2, mark = 6),
        Word(Sprite(201, 1434, 217, 110, 102.5f, -11.15f), 103.53f, 155.64f, 2),
        Word(Sprite(1494, 879, 157, 144, 65.25f, -21.9f), 66.32f, 103.48f, 2),
        Word(Sprite(763, 1179, 181, 126, 24f, -12.65f), 25.01f, 68f, 2),
        Word(Sprite(517, 1547, 101, 106, -1f, -13.4f), 0f, 23.1f, 2, mark = 7),
        Word(Sprite(302, 1312, 285, 117, 315.75f, -14.9f), 316.91f, 385.87f, 3),
        Word(Sprite(424, 1035, 173, 138, 270.5f, -16.4f), 271.55f, 312.69f, 3),
        Word(Sprite(1681, 236, 217, 164, 214.75f, -20.15f), 215.97f, 267.98f, 3),
        Word(Sprite(1444, 1547, 101, 106, 193f, -13.4f), 194f, 217.1f, 3, mark = 8),
        Word(Sprite(1216, 1179, 154, 125, 153.75f, -21.15f), 154.85f, 191.03f, 3),
        Word(Sprite(2, 1035, 240, 142, 94.5f, -19.15f), 95.57f, 153.4f, 3),
        Word(Sprite(837, 1655, 100, 105, 71.5f, -16.4f), 72.73f, 95.4f, 3),
        Word(Sprite(1502, 1179, 200, 122, 21f, -14.65f), 22.01f, 69.93f, 3),
        Word(Sprite(1547, 1547, 101, 106, -1f, -13.4f), 0f, 23.1f, 3, mark = 9),
        Word(Sprite(1117, 879, 140, 153, 351.25f, -17.25f), 352.48f, 385.05f, 4),
        Word(Sprite(1033, 1035, 225, 135, 295.25f, -12.75f), 296.38f, 350.44f, 4),
        Word(Sprite(523, 1434, 105, 106, 269.25f, -10.75f), 270.28f, 294.29f, 4),
        Word(Sprite(576, 1179, 185, 126, 220.75f, -10f), 221.94f, 265.79f, 4),
        Word(Sprite(630, 1434, 102, 106, 204f, -13.25f), 205.2f, 228.3f, 4, mark = 10),
        Word(Sprite(1259, 879, 137, 150, 167.5f, -17.25f), 168.57f, 200.59f, 4),
        Word(Sprite(589, 1312, 227, 117, 112.75f, -7f), 113.78f, 168.4f, 4),
        Word(Sprite(272, 1179, 148, 126, 73.75f, -8f), 74.9f, 109.58f, 4),
        Word(Sprite(1260, 1035, 200, 134, 23.25f, -13.25f), 24.34f, 72.22f, 4),
        Word(Sprite(734, 1434, 102, 106, -1f, -13.25f), 0.2f, 23.3f, 4, mark = 11),
    )
}
