package com.charmera.app.ui.settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.charmera.app.ui.CharmeraAppShell
import com.charmera.app.ui.gallery.PhoneGalleryUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w390dp-h844dp")
class AboutSectionTest {

  @get:Rule
  val compose = createComposeRule()

  private fun showSettings(onOpenUri: (String) -> Unit) {
    val uriHandler = object : UriHandler {
      override fun openUri(uri: String) = onOpenUri(uri)
    }
    compose.setContent {
      // Preview mode shows a still picture in place of the OpenGL camera
      CompositionLocalProvider(LocalInspectionMode provides true, LocalUriHandler provides uriHandler) {
        CharmeraAppShell(
          galleryState = PhoneGalleryUiState(isLoadingGallery = false),
          appVersionName = "1.2.3",
          initialShowSettings = true,
        )
      }
    }
  }

  @Test
  fun makerLogoOpensThePunkTacticsWebsite() {
    val opened = mutableListOf<String>()
    showSettings { opened += it }

    compose.onNodeWithContentDescription("Punk Tactics").assertIsDisplayed().performClick()

    assertEquals(listOf("https://punk-tactics.github.io/"), opened)
  }

  @Test
  fun makerLogoDoesNothingWithoutABrowser() {
    showSettings { throw IllegalArgumentException("No browser") }

    compose.onNodeWithContentDescription("Punk Tactics").performClick().assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w844dp-h390dp-land")
  fun privacyPolicyCanBeReachedOnAShortScreen() {
    showSettings {}

    compose.onNodeWithText("Privacy policy").performScrollTo().performClick()

    compose.onNodeWithText("Children").performScrollTo().assertIsDisplayed()
  }
}
