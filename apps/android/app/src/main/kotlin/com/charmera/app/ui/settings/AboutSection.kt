package com.charmera.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import com.charmera.app.ui.theme.CharmeraSpacing
import com.charmera.app.ui.theme.CharmeraTheme

internal const val MAKER_WEBSITE = "https://punk-tactics.github.io/"

/** Who makes the app, its privacy policy, version and unofficial-app notice, at the end of Settings. */
@Composable
internal fun AboutSection(
  appVersionName: String,
  onOpenPrivacyPolicy: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CharmeraTheme.colors
  val uriHandler = LocalUriHandler.current

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(CharmeraSpacing.Xs),
  ) {
    TextButton(
      onClick = {
        // The browser loads the page, the app itself has no internet permission. Without a browser nothing happens.
        try {
          uriHandler.openUri(MAKER_WEBSITE)
        } catch (_: IllegalArgumentException) {
        }
      },
    ) {
      Text(
        text = buildAnnotatedString {
          append("Brought to you by ")
          withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) { append("Punk Tactics") }
        },
        style = CharmeraTheme.type.label,
        color = colors.inkPrimary,
        textAlign = TextAlign.Center,
      )
    }
    Text(
      text = "Do good. Throw it in the water.",
      style = CharmeraTheme.type.title,
      color = colors.inkPrimary,
      textAlign = TextAlign.Center,
    )
    TextButton(onClick = onOpenPrivacyPolicy) {
      Text(
        text = "Privacy policy",
        style = CharmeraTheme.type.label,
        color = colors.inkPrimary,
      )
    }
    Text(
      text = "Version $appVersionName",
      style = CharmeraTheme.type.monoMeta,
      color = colors.inkSecondary,
      textAlign = TextAlign.Center,
    )
    Text(
      text = "Unofficial companion for Kodak Charmera.\nNot affiliated with Eastman Kodak Co. or RETO Production Ltd.",
      style = CharmeraTheme.type.monoMeta,
      color = colors.inkSecondary,
      textAlign = TextAlign.Center,
    )
  }
}
