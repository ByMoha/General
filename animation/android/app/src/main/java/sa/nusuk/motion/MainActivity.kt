package sa.nusuk.motion

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import sa.nusuk.designlanguage.NusukRadius
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import sa.nusuk.designlanguage.NusukBrandTheme
import sa.nusuk.designlanguage.NusukButton
import sa.nusuk.designlanguage.NusukPalettes
import sa.nusuk.designlanguage.NusukSpace
import sa.nusuk.designlanguage.NusukType

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { CatalogApp() }
    }
}

enum class CatalogItem(@StringRes val title: Int, @StringRes val summary: Int) {
    Kaaba(R.string.kaaba_title, R.string.kaaba_summary),
    Signature(R.string.signature_title, R.string.signature_summary),
    Bookmark(R.string.bookmark_title, R.string.bookmark_summary),
    QuranSettings(R.string.quran_settings_title, R.string.quran_settings_summary),
}

/** The animations catalogue, and the review screen of the animation that is open. */
@Composable
fun CatalogApp() {
    var open by rememberSaveable { mutableStateOf<CatalogItem?>(null) }
    val item = open
    if (item == null) {
        CatalogScreen(onOpen = { open = it })
    } else {
        BackHandler { open = null }
        ReviewScreen(item = item, onBack = { open = null })
    }
}

/** One row per animation, each opening its review screen. */
@Composable
fun CatalogScreen(onOpen: (CatalogItem) -> Unit) {
    val colors = NusukPalettes.resolve(NusukBrandTheme.Gold, isSystemInDarkTheme())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface.screenBk)
            .safeDrawingPadding()
            .padding(horizontal = NusukSpace.Md),
    ) {
        Text(
            text = stringResource(R.string.catalog_title),
            style = NusukType.Display1Regular,
            color = colors.text.heading,
            modifier = Modifier.padding(top = NusukSpace.Xl, bottom = NusukSpace.Md),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(NusukRadius.Xl))
                .background(colors.surface.white01),
        ) {
            CatalogItem.entries.forEach { item ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(item) }
                        .padding(horizontal = NusukSpace.Md, vertical = NusukSpace.Nr),
                    verticalArrangement = Arrangement.spacedBy(NusukSpace.Xxs),
                ) {
                    Text(stringResource(item.title), style = NusukType.Body2Regular, color = colors.text.heading)
                    Text(stringResource(item.summary), style = NusukType.Notes1Regular, color = colors.text.subtle)
                }
            }
        }
    }
}

/**
 * Review screen for one animation. The controls are for reviewing the motion only;
 * they are not part of the component.
 */
@Composable
fun ReviewScreen(item: CatalogItem, onBack: () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = NusukPalettes.resolve(NusukBrandTheme.Gold, dark)
    var isPlaying by rememberSaveable { mutableStateOf(true) }
    var restartKey by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface.screenBk)
            .safeDrawingPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NusukSpace.Xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) {
                Text(
                    text = stringResource(R.string.back),
                    style = NusukType.Body2Regular,
                    color = colors.text.content,
                )
            }
            Text(
                text = stringResource(item.title),
                style = NusukType.Body1Regular,
                color = colors.text.heading,
                modifier = Modifier.padding(start = NusukSpace.Xs),
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            when (item) {
                CatalogItem.Kaaba ->
                    KaabaTawaf(dark = dark, isPlaying = isPlaying, restartKey = restartKey)
                CatalogItem.Signature ->
                    SignatureDraw(
                        modifier = Modifier.width(220.dp),
                        dark = dark,
                        isPlaying = isPlaying,
                        restartKey = restartKey,
                    )
                CatalogItem.Bookmark ->
                    // The size of the phone in the empty state it is made for.
                    BookmarkHint(
                        modifier = Modifier.width(235.dp),
                        isPlaying = isPlaying,
                        restartKey = restartKey,
                        replayLabel = stringResource(R.string.replay),
                        dark = dark,
                    )
                CatalogItem.QuranSettings ->
                    // The size of the picture in the "Check out new features" sheet.
                    QuranSettings(
                        modifier = Modifier.width(354.dp),
                        isPlaying = isPlaying,
                        restartKey = restartKey,
                        replayLabel = stringResource(R.string.replay),
                        dark = dark,
                    )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NusukSpace.Md)
                .padding(bottom = NusukSpace.Sm),
            horizontalArrangement = Arrangement.spacedBy(NusukSpace.Sm),
        ) {
            Button(
                onClick = { isPlaying = !isPlaying },
                modifier = Modifier
                    .weight(1f)
                    .height(NusukButton.HeightLr),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.button.primarySurface,
                    contentColor = if (dark) colors.button.primaryContentOnDark else colors.button.primaryContent,
                ),
            ) {
                Text(
                    text = stringResource(if (isPlaying) R.string.pause else R.string.play),
                    style = NusukType.Body2Regular,
                )
            }
            Button(
                onClick = {
                    restartKey += 1
                    isPlaying = true
                },
                modifier = Modifier
                    .weight(1f)
                    .height(NusukButton.HeightLr),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.button.secondarySurface,
                    contentColor = colors.button.secondaryContent,
                ),
            ) {
                Text(text = stringResource(R.string.restart), style = NusukType.Body2Regular)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 402, heightDp = 874)
@Composable
private fun ReviewScreenPreview() {
    CatalogApp()
}
