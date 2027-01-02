package com.charmera.app.ui.gallery

import android.content.res.Configuration
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.charmera.app.data.assets.Charmera3dAssetSpec
import com.charmera.app.ui.areAnimationsOff
import com.charmera.app.ui.components.Charmera3dBitmapCache
import com.charmera.app.ui.components.CharmeraCard
import com.charmera.app.ui.components.CharmeraStageMotionEffect
import com.charmera.app.ui.components.CharmeraSyncCard
import com.charmera.app.ui.components.gl.ConnectGlController
import com.charmera.app.ui.components.gl.ConnectLayout
import com.charmera.app.ui.components.gl.ConnectScene
import com.charmera.app.ui.components.gl.PhonePortSide
import com.charmera.app.ui.sync.SyncUiState
import com.charmera.app.ui.theme.BlindBoxEdition
import com.charmera.app.ui.theme.CharmeraMotion
import com.charmera.app.ui.theme.CharmeraSpacing
import com.charmera.app.ui.theme.CharmeraTheme

/** Below this height the camera stands next to the card instead of above it. */
private val ShortScreenHeight = 480.dp
private val MaxCardWidth = 320.dp
private val MaxCameraWidth = 400.dp

/**
 * The gallery before the first sync: one card, the picked camera in 3D, and a cable from it to the edge of the
 * screen where the phone's own port is. Plugging in the camera plugs in the cable on screen, and the card then shows
 * the sync. Everything else waits in Settings.
 */
@Composable
internal fun ConnectCharmeraScreen(
  uiState: PhoneGalleryUiState,
  syncState: SyncUiState,
  edition: BlindBoxEdition,
  onConnectCamera: () -> Unit,
  onCancelSync: () -> Unit,
  onSyncNow: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  // The cable reaches down behind the gesture bar, but stays above navigation buttons
  val below = with(density) {
    (WindowInsets.navigationBars.getBottom(this) - WindowInsets.tappableElement.getBottom(this)).coerceAtLeast(0)
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val screenHeight = maxHeight
    val layout = connectLayout(
      width = constraints.maxWidth,
      height = constraints.maxHeight,
      below = below,
      isShort = screenHeight < ShortScreenHeight,
    )
    ConnectStage(
      layout = layout,
      edition = edition,
      isPluggedIn = uiState.isDeviceConnected,
      modifier = Modifier.layout { measurable, limits ->
        val placeable = measurable.measure(limits.copy(minHeight = layout.height, maxHeight = layout.height))
        layout(limits.maxWidth, limits.maxHeight) { placeable.place(0, 0) }
      },
    )

    val isWaiting = !uiState.isDeviceConnected && !uiState.isMountingCamera && !syncState.isRunning &&
      uiState.cameraProblem == null && syncState.problem == null
    Box(
      modifier = Modifier
        .fillMaxSize()
        // Scrollable so that pull to sync works here too
        .verticalScroll(rememberScrollState()),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(screenHeight)
          .layout { measurable, limits ->
            val placeable = measurable.measure(limits.copy(minWidth = 0, minHeight = 0))
            val (x, y) = cardCenter(layout)
            layout(limits.maxWidth, limits.maxHeight) {
              // Large text makes the card grow downwards instead of under the top bar
              placeable.place(
                x = (x - placeable.width / 2f).toInt(),
                y = (y - placeable.height / 2f).toInt().coerceAtLeast(CharmeraSpacing.Lg.roundToPx()),
              )
            }
          }
          .padding(horizontal = CharmeraSpacing.Lg)
          .widthIn(max = MaxCardWidth),
      ) {
        if (isWaiting) {
          CharmeraCard {
            Text(
              text = "Connect your Charmera",
              style = CharmeraTheme.type.headline,
              color = CharmeraTheme.colors.inkPrimary,
              textAlign = TextAlign.Center,
              modifier = Modifier
                .fillMaxWidth()
                .padding(CharmeraSpacing.Xl),
            )
          }
        } else {
          CharmeraSyncCard(
            syncState = syncState,
            isConnecting = uiState.isMountingCamera,
            isDeviceConnected = uiState.isCameraMounted,
            isUsbAttached = uiState.isUsbAttachedOnly,
            cameraProblem = uiState.cameraProblem,
            canSync = !uiState.cleanupState.isBusy,
            onConnectCamera = onConnectCamera,
            onCancelSync = onCancelSync,
            onSyncNow = onSyncNow,
          )
        }
      }
    }
  }
}

@Composable
private fun connectLayout(width: Int, height: Int, below: Int, isShort: Boolean): ConnectLayout {
  val density = LocalDensity.current
  val maxCameraWidth = with(density) { MaxCameraWidth.toPx() }
  val portSide = if (isShort) phonePortSideInLandscape() else PhonePortSide.BOTTOM
  return remember(width, height, below, portSide, maxCameraWidth) {
    connectLayout(width, height, below, portSide, maxCameraWidth)
  }
}

/** A phone's port is in the middle of its bottom edge, which turns to the side with the phone. */
internal fun connectLayout(
  width: Int,
  height: Int,
  below: Int,
  portSide: PhonePortSide,
  maxCameraWidth: Float,
): ConnectLayout {
  if (portSide == PhonePortSide.BOTTOM) {
    return ConnectLayout(
      width = width,
      height = height + below,
      cameraX = width * 0.5f,
      cameraY = height * 0.34f,
      cameraWidth = minOf(width * 0.7f, height * 0.36f, maxCameraWidth),
      portX = width * 0.5f,
      portY = (height + below).toFloat(),
      portSide = portSide,
    )
  }
  val isRight = portSide == PhonePortSide.RIGHT
  fun across(share: Float) = width * if (isRight) share else 1f - share
  return ConnectLayout(
    width = width,
    height = height + below,
    cameraX = across(0.19f),
    cameraY = height * 0.25f,
    cameraWidth = minOf(width * 0.27f, height * 0.76f),
    portX = across(1f),
    portY = height * 0.42f,
    portSide = portSide,
  )
}

/** Clear of the camera and the cable, which both show in full. */
private fun cardCenter(layout: ConnectLayout): Pair<Float, Float> = when (layout.portSide) {
  PhonePortSide.BOTTOM -> Pair(layout.width * 0.5f, layout.height * 0.11f)
  PhonePortSide.RIGHT -> Pair(layout.width * 0.58f, layout.height * 0.28f)
  PhonePortSide.LEFT -> Pair(layout.width * 0.42f, layout.height * 0.28f)
}

@Composable
private fun phonePortSideInLandscape(): PhonePortSide {
  // Read again when the phone turns
  val configuration = LocalConfiguration.current
  val view = LocalView.current
  return remember(configuration, view) {
    when {
      configuration.orientation != Configuration.ORIENTATION_LANDSCAPE -> PhonePortSide.BOTTOM
      view.display?.rotation == Surface.ROTATION_270 -> PhonePortSide.LEFT
      else -> PhonePortSide.RIGHT
    }
  }
}

/** The live 3D scene, tilting with the phone. Previews have no OpenGL and show a picture of the camera. */
@Composable
private fun ConnectStage(
  layout: ConnectLayout,
  edition: BlindBoxEdition,
  isPluggedIn: Boolean,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  if (LocalInspectionMode.current) {
    val picture = remember(edition) { Charmera3dBitmapCache.getOrDecode(context, Charmera3dAssetSpec.heroAssetPath(edition)) }
    val size = with(LocalDensity.current) { layout.cameraWidth.toDp() }
    Box(modifier.fillMaxSize()) {
      if (picture != null) {
        Image(
          bitmap = picture,
          contentDescription = null,
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .offset { IntOffset((layout.cameraX - layout.cameraWidth / 2f).toInt(), (layout.cameraY - layout.cameraWidth / 2f).toInt()) }
            .size(size),
        )
      }
    }
    return
  }

  val colors = CharmeraTheme.colors
  val controller = remember { ConnectGlController(edition) }
  val plugged = animateFloatAsState(
    targetValue = if (isPluggedIn) 1f else 0f,
    animationSpec = CharmeraMotion.spatial(),
    label = "cablePlugged",
  )
  CharmeraStageMotionEffect(
    stage = controller,
    restingYawDeg = ConnectScene.RESTING_YAW_DEG,
    restingPitchDeg = ConnectScene.RESTING_PITCH_DEG,
    onTilt = controller::setTargetTilt,
  )
  val isStill = remember(context) { areAnimationsOff(context) }
  SideEffect {
    controller.layout = layout
    controller.edition = edition
    controller.isStill = isStill
    controller.cableRgb = colors.accent.toRgb()
    controller.gripRgb = colors.inkPrimary.toRgb()
  }
  LaunchedEffect(controller) {
    snapshotFlow { plugged.value }.collect { controller.plugged = it }
  }
  AndroidView(
    modifier = modifier.fillMaxSize(),
    factory = { viewContext ->
      TextureView(viewContext).apply {
        isOpaque = false
        surfaceTextureListener = controller
      }
    },
  )
}

private fun Color.toRgb() = floatArrayOf(red, green, blue)
