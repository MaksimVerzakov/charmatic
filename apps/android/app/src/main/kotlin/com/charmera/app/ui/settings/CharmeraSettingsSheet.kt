package com.charmera.app.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import com.charmera.app.ui.components.CharmeraEditionCard
import com.charmera.app.ui.components.CharmeraPhotoAccessCard
import com.charmera.app.ui.components.CharmeraStorageCard
import com.charmera.app.ui.components.CharmeraSyncCard
import com.charmera.app.ui.components.CharmeraTopBar
import com.charmera.app.ui.gallery.CameraCleanupUiState
import com.charmera.app.ui.gallery.isBusy
import com.charmera.app.ui.sync.SyncUiState
import com.charmera.app.ui.theme.BlindBoxEdition
import com.charmera.app.ui.theme.CharmeraMotion
import com.charmera.app.ui.theme.CharmeraSpacing
import com.charmera.app.ui.theme.CharmeraTheme
import com.charmera.core.fat32.Fat32StorageStats

/**
 * Minimal live-themed Settings screen opened from the top-right Charmera icon in the header:
 * 1. Select your Charmera (interactive 3D tilt render + bottom visual previews)
 * 2. Photo access, only while it is missing
 * 3. Camera storage with a subtle Clean up Charmera action (only while Charmera is connected)
 * 4. Connection and sync state
 * 5. About section: Punk Tactics, privacy policy, app version
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharmeraSettingsSheet(
  selectedEdition: BlindBoxEdition,
  syncState: SyncUiState,
  isDeviceConnected: Boolean,
  appVersionName: String,
  cleanupState: CameraCleanupUiState,
  onSelectEdition: (BlindBoxEdition) -> Unit,
  onOpenBlindBox: () -> Unit,
  cameraStorageStats: Fat32StorageStats? = null,
  onConnectCamera: () -> Unit = {},
  isUsbAttached: Boolean = false,
  isConnecting: Boolean = false,
  cameraProblem: String? = null,
  onCancelSync: () -> Unit,
  onSyncNow: () -> Unit,
  onCleanUpCharmera: () -> Unit,
  onClose: () -> Unit,
  hasPhotoAccess: Boolean = true,
  onAllowPhotoAccess: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val colors = CharmeraTheme.colors
  var showPrivacyPolicy by rememberSaveable { mutableStateOf(false) }

  AnimatedContent(
    targetState = showPrivacyPolicy,
    transitionSpec = {
      val direction = if (targetState) 1 else -1
      slideInHorizontally(CharmeraMotion.spatial(IntOffset.VisibilityThreshold)) { width -> direction * width }
        .togetherWith(
          slideOutHorizontally(CharmeraMotion.spatial(IntOffset.VisibilityThreshold)) { width -> -direction * width },
        )
    },
    label = "settingsPage",
    modifier = modifier,
  ) { isPrivacyPolicy ->
    if (isPrivacyPolicy) {
      PrivacyPolicyScreen(onBack = { showPrivacyPolicy = false })
    } else {
      Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.surfaceCanvas,
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        ) {
          CharmeraTopBar(
            title = "Settings",
            navigationIcon = {
              IconButton(onClick = onClose) {
                Icon(
                  imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                  contentDescription = "Back",
                  tint = colors.headerContent,
                )
              }
            },
          )

          BoxWithConstraints(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
          ) {
            val viewportHeight = maxHeight
            // The about section sits at the bottom of a tall screen and scrolls with the cards on a short one
            Column(
              modifier = Modifier
                .verticalScroll(rememberScrollState())
                .heightIn(min = viewportHeight)
                .padding(CharmeraSpacing.Lg),
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(CharmeraSpacing.Lg)) {
                // 1. Select your Charmera (3D turntable stage + bottom visual previews)
                CharmeraEditionCard(
                  selectedEdition = selectedEdition,
                  onSelectEdition = onSelectEdition,
                  onOpenBlindBox = onOpenBlindBox,
                )

                // 2. Photo access, only while it is missing
                if (!hasPhotoAccess) {
                  CharmeraPhotoAccessCard(onAllow = onAllowPhotoAccess)
                }

                // 3. Camera storage and clean up, only while Charmera is connected
                CharmeraStorageCard(
                  isDeviceConnected = isDeviceConnected,
                  cameraStorageStats = cameraStorageStats,
                  cleanupState = cleanupState,
                  canCleanUp = !syncState.isRunning && !isConnecting,
                  onCleanUpCharmera = onCleanUpCharmera,
                )

                // 4. Connection and sync
                CharmeraSyncCard(
                  syncState = syncState,
                  isConnecting = isConnecting,
                  isDeviceConnected = isDeviceConnected,
                  isUsbAttached = isUsbAttached,
                  cameraProblem = cameraProblem,
                  canSync = !cleanupState.isBusy,
                  onConnectCamera = onConnectCamera,
                  onCancelSync = onCancelSync,
                  onSyncNow = onSyncNow,
                )
              }

              // 5. Punk Tactics, privacy policy, app version and unofficial companion disclaimer
              AboutSection(
                appVersionName = appVersionName,
                onOpenPrivacyPolicy = { showPrivacyPolicy = true },
                modifier = Modifier.padding(top = CharmeraSpacing.Xl),
              )
            }
          }
        }
      }
    }
  }
}
