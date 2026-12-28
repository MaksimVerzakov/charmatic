package com.charmera.app.ui.settings

import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.charmera.app.ui.theme.CharmeraMotion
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

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    MakerSignature()

    FlowRow(
      modifier = Modifier.padding(top = CharmeraSpacing.Md),
      horizontalArrangement = Arrangement.Center,
      itemVerticalAlignment = Alignment.CenterVertically,
    ) {
      TextButton(onClick = onOpenPrivacyPolicy) {
        Text(
          text = "Privacy policy",
          style = CharmeraTheme.type.label,
          color = colors.inkPrimary,
        )
      }
      Text(
        text = "Version $appVersionName",
        style = CharmeraTheme.type.label,
        color = colors.inkSecondary,
        modifier = Modifier.padding(horizontal = CharmeraSpacing.Md),
      )
    }
    Text(
      text = "Unofficial companion for Kodak Charmera.\nNot affiliated with Eastman\u00A0Kodak\u00A0Co. or RETO\u00A0Production\u00A0Ltd.",
      // Lines of similar length, so no single word is left on the last one
      style = CharmeraTheme.type.monoMeta.copy(lineBreak = LineBreak.Heading),
      color = colors.inkSecondary,
      textAlign = TextAlign.Center,
    )
  }
}

/** The Punk Tactics fish above its water. It dips while pressed, and a tap opens the website. */
@Composable
private fun MakerSignature() {
  val colors = CharmeraTheme.colors
  val uriHandler = LocalUriHandler.current
  val interactions = remember { MutableInteractionSource() }
  val isPressed by interactions.collectIsPressedAsState()
  val dip by animateDpAsState(
    targetValue = if (isPressed) CharmeraSpacing.Xs else 0.dp,
    animationSpec = CharmeraMotion.spatial(Dp.VisibilityThreshold),
    label = "makerDip",
  )

  Column(
    modifier = Modifier
      .clickable(interactionSource = interactions, indication = null, role = Role.Button) {
        uriHandler.openWebsite()
      },
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = "Brought to you by",
      style = CharmeraTheme.type.label,
      color = colors.inkSecondary,
    )
    PunkTacticsLogo(
      color = colors.inkPrimary,
      modifier = Modifier
        .padding(top = CharmeraSpacing.Md, bottom = CharmeraSpacing.Xs)
        .offset { IntOffset(0, dip.roundToPx()) }
        .semantics { contentDescription = "Punk Tactics" },
    )
    PixelWaterline(color = colors.inkSecondary)
    Text(
      text = "Do good. Throw it in the water.",
      style = CharmeraTheme.type.label,
      color = colors.inkPrimary,
      textAlign = TextAlign.Center,
      modifier = Modifier.padding(top = CharmeraSpacing.Md),
    )
  }
}

/** The browser loads the page, the app itself has no internet permission. Without a browser nothing happens. */
private fun UriHandler.openWebsite() {
  try {
    openUri(MAKER_WEBSITE)
  } catch (_: IllegalArgumentException) {
  }
}
