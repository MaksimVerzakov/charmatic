package com.charmera.app.ui.components.gl

import com.charmera.app.ui.theme.BlindBoxEdition
import kotlin.math.exp

/** Draws [ConnectScene]: the picked camera, and a cable that reaches for it and for the phone. */
internal class ConnectGlController(initialEdition: BlindBoxEdition) : GlStageController() {
  @Volatile var edition: BlindBoxEdition = initialEdition

  @Volatile var layout: ConnectLayout? = null

  /** See [ConnectFrame.plugged]. */
  @Volatile var plugged: Float = 0f

  /** Keeps the cable still, for people who turned animations off. */
  @Volatile var isStill: Boolean = false

  /** Red, green and blue from 0 to 1. */
  @Volatile var cableRgb: FloatArray = floatArrayOf(1f, 1f, 1f)

  @Volatile var gripRgb: FloatArray = floatArrayOf(0f, 0f, 0f)

  @Volatile private var targetYaw = ConnectScene.RESTING_YAW_DEG
  @Volatile private var targetPitch = ConnectScene.RESTING_PITCH_DEG

  // Render thread only
  private var yaw = targetYaw
  private var pitch = targetPitch
  private var idleSeconds = 0f
  private var loadedEdition: BlindBoxEdition? = null
  private var camera: GpuCamera? = null
  private var parts: List<Pair<ConnectObject, GpuPart>> = emptyList()
  private var cable: GpuPart? = null

  fun setTargetTilt(yawDeg: Float, pitchDeg: Float) {
    targetYaw = yawDeg
    targetPitch = pitchDeg
  }

  override fun onStart(gl: GlToolkit) {
    // A new surface comes with a new, empty GPU context
    camera = null
    loadedEdition = null
    cable = null
    parts = ConnectScene.buildParts().map { (what, part) -> what to gl.uploadPart(part) }
  }

  override fun onDraw(gl: GlToolkit, width: Int, height: Int, deltaSeconds: Float) {
    val current = layout ?: return
    val amount = 1f - exp(-deltaSeconds * 11.5f)
    yaw += (targetYaw - yaw) * amount
    pitch += (targetPitch - pitch) * amount
    if (!isStill) idleSeconds += deltaSeconds

    val wanted = edition
    if (wanted != loadedEdition) {
      camera?.delete(gl)
      camera = GpuCamera(gl, wanted)
      loadedEdition = wanted
    }
    val cablePart = cable ?: gl.uploadPart(ConnectScene.cableMesh(current)).also { cable = it }

    val placement = ConnectScene.place(current, ConnectFrame(idleSeconds, plugged, yaw, pitch))
    gl.updateVertices(cablePart, placement.cable)

    gl.beginFrame(width, height, ConnectScene.camera(current))
    for ((what, part) in parts) {
      when (what) {
        ConnectObject.CAMERA_BASE -> gl.drawPart(part, placement.camera, texId = 0)
        else -> {
          val tint = gripRgb.takeIf { what == ConnectObject.PLUG_GRIP }
          gl.drawPart(part, placement.cameraPlug, texId = 0, tint = tint)
          gl.drawPart(part, placement.phonePlug, texId = 0, tint = tint)
        }
      }
    }
    gl.drawPart(cablePart, IDENTITY, texId = 0, tint = cableRgb)
    // Last, because a see-through camera shows what is behind it. It floats, so it has no shadow.
    val loaded = camera ?: return
    for (part in loaded.parts) {
      if (part.renderPass != 0) gl.drawPart(part, placement.camera, loaded.textureFor(part))
    }
  }

  private companion object {
    val IDENTITY = FloatArray(16) { if (it % 5 == 0) 1f else 0f }
  }
}
