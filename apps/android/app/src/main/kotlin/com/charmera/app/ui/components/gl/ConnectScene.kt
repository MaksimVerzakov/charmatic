package com.charmera.app.ui.components.gl

import android.opengl.Matrix
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/** The edge of the screen next to the phone's own USB-C port. */
internal enum class PhonePortSide { BOTTOM, LEFT, RIGHT }

/** Where things go on the surface, in pixels from its top left corner. */
internal data class ConnectLayout(
  val width: Int,
  val height: Int,
  val cameraX: Float,
  val cameraY: Float,
  val cameraWidth: Float,
  /** The point on the edge of the surface where the phone's port is. */
  val portX: Float,
  val portY: Float,
  val portSide: PhonePortSide,
)

/** What one picture of the scene looks like. */
internal data class ConnectFrame(
  /** Runs all the time, for the cable that reaches for both ports while it waits. */
  val idleSeconds: Float = 0f,
  /** 0 = both plugs wait in front of their ports, 1 = both are in. */
  val plugged: Float = 0f,
  val yawDeg: Float = ConnectScene.RESTING_YAW_DEG,
  val pitchDeg: Float = ConnectScene.RESTING_PITCH_DEG,
)

/** What a part belongs to, and where its color comes from. */
internal enum class ConnectObject { CAMERA_BASE, PLUG_METAL, PLUG_GRIP, CABLE }

/** The places of everything that moves, for one [ConnectFrame]. */
internal class ConnectPlacement(
  val camera: FloatArray,
  val cameraPlug: FloatArray,
  val phonePlug: FloatArray,
  /** Vertices for the mesh of [ConnectScene.cableMesh]. */
  val cable: FloatArray,
)

/**
 * A Charmera, and a USB-C cable about to connect it to the phone that shows it, as pure math. 1 unit = 10 mm, like the
 * camera itself. The app draws it with [ConnectGlController]; tests and recordings use the same functions.
 */
internal object ConnectScene {
  const val RESTING_YAW_DEG = -14f

  /** Tips the camera back a little, so its port on the base is in sight. */
  const val RESTING_PITCH_DEG = -9f

  private const val EYE_Z = 30f

  // Measured from photos of the real base, seen with the lens side in front: the port near the right end, then the
  // reset hole, then the card slot, all in one row a little towards the lens side
  private const val PORT_X = 1.78f
  private const val PORT_Z = 0.16f
  private const val RESET_X = 0.64f
  private const val CARD_SLOT_X = -0.92f
  private const val METAL_LENGTH = 0.65f
  private const val GRIP_LENGTH = 1.35f
  private const val RELIEF_LENGTH = 0.35f
  private const val PLUG_LENGTH = METAL_LENGTH + GRIP_LENGTH + RELIEF_LENGTH
  private const val CABLE_RADIUS = 0.15f

  /** From the plug's tip to its port while it waits, and how far it goes in. */
  private const val WAITING_GAP = 0.8f
  private const val PLUGGED_DEPTH = METAL_LENGTH - 0.03f

  /** While it waits, the cable plugs in this far, up to just before the ports, and comes back. */
  private const val REACH = 0.34f
  private const val REACH_SECONDS = 2.4f

  /** Slower than the real plugging in, because it never stops. */
  private const val REACH_SPEED = 7f

  private const val CABLE_RINGS = 72
  private const val CABLE_SIDES = 14

  /** Looks straight at the surface, so that one unit is equally long everywhere on it. */
  fun camera(layout: ConnectLayout): GlCamera {
    val halfHeight = unitsPerPixel(layout) * layout.height / 2f
    return GlCamera.lookAt(
      fovDeg = Math.toDegrees(2.0 * atan((halfHeight / EYE_Z).toDouble())).toFloat(),
      aspect = layout.width.toFloat() / layout.height,
      eyeY = 0f,
      eyeZ = EYE_Z,
      targetY = 0f,
    )
  }

  fun place(layout: ConnectLayout, frame: ConnectFrame): ConnectPlacement {
    val unit = unitsPerPixel(layout)
    fun x(pixels: Float) = (pixels - layout.width / 2f) * unit
    fun y(pixels: Float) = (layout.height / 2f - pixels) * unit

    val gap = mix(WAITING_GAP, -PLUGGED_DEPTH, mix(reach(frame.idleSeconds), 1f, frame.plugged))

    val camera = FloatArray(16).also {
      Matrix.setIdentityM(it, 0)
      Matrix.translateM(it, 0, x(layout.cameraX), y(layout.cameraY), 0f)
      Matrix.rotateM(it, 0, frame.pitchDeg, 1f, 0f, 0f)
      Matrix.rotateM(it, 0, frame.yawDeg, 0f, 1f, 0f)
    }
    val cameraPlug = camera.copyOf().also {
      Matrix.translateM(it, 0, PORT_X, -Charmera3dMeshBuilder.BODY_H / 2f - gap, PORT_Z)
    }

    val roll = when (layout.portSide) {
      PhonePortSide.BOTTOM -> 180f
      PhonePortSide.LEFT -> 90f
      PhonePortSide.RIGHT -> -90f
    }
    val phonePlug = FloatArray(16).also {
      Matrix.setIdentityM(it, 0)
      Matrix.translateM(it, 0, x(layout.portX), y(layout.portY), 0f)
      Matrix.rotateM(it, 0, roll, 0f, 0f, 1f)
      // The plug points along its own Y axis, so this keeps it short of the edge of the screen
      Matrix.translateM(it, 0, 0f, -gap, 0f)
      Matrix.rotateM(it, 0, 18f, 0f, 1f, 0f)
    }

    val curve = cableCurve(layout.portSide, cameraPlug, phonePlug)
    return ConnectPlacement(camera, cameraPlug, phonePlug, cableVertices(curve))
  }

  /**
   * Where a card can lie on the waiting cable, in pixels. The curve is nearly straight there, so the two ends that stay
   * in sight line up as one cable.
   */
  fun cardSpot(layout: ConnectLayout): Pair<Float, Float> {
    val placement = place(layout, ConnectFrame())
    // To the side, a little further from the camera's plug
    val at = if (layout.portSide == PhonePortSide.BOTTOM) 0.5f else 0.62f
    val point = FloatArray(3)
    cableCurve(layout.portSide, placement.cameraPlug, placement.phonePlug).at(at, point, FloatArray(3))
    val unit = unitsPerPixel(layout)
    return Pair(point[0] / unit + layout.width / 2f, layout.height / 2f - point[1] / unit)
  }

  private fun cableCurve(portSide: PhonePortSide, cameraPlug: FloatArray, phonePlug: FloatArray): CableCurve {
    val start = plugEnd(cameraPlug)
    val end = plugEnd(phonePlug)
    val distance = sqrt((end[0] - start[0]) * (end[0] - start[0]) + (end[1] - start[1]) * (end[1] - start[1]))
    // To the side the cable hangs down first, and a long pull would take it off the short screen
    val startPull = if (portSide == PhonePortSide.BOTTOM) 0.5f else 0.3f
    val endPull = if (portSide == PhonePortSide.BOTTOM) 0.5f else 0.4f
    return CableCurve(
      start = start,
      startControl = start + plugBack(cameraPlug, distance * startPull),
      endControl = end + plugBack(phonePlug, distance * endPull),
      end = end,
    )
  }

  /** Everything but the camera and the cable. Plugs point up, with their tip in the origin. */
  fun buildParts(): List<Pair<ConnectObject, CharmeraMeshPart>> = buildList {
    val metal = CharmeraMaterialSpec(r = 0.80f, g = 0.81f, b = 0.84f, roughness = 0.2f, metalness = 0.5f, clearCoat = 0.3f, reflection = 0.9f)
    val rubber = CharmeraMaterialSpec(r = 1f, g = 1f, b = 1f, roughness = 0.5f, metalness = 0f, clearCoat = 0.12f, fresnelStrength = 0.06f)
    val hole = CharmeraMaterialSpec(r = 0.05f, g = 0.05f, b = 0.06f, roughness = 0.8f, metalness = 0f, clearCoat = 0f, fresnelStrength = 0f)
    fun part(mesh: GlMeshData, material: CharmeraMaterialSpec) = CharmeraMeshPart(mesh, material, renderPass = 1)

    val base = -Charmera3dMeshBuilder.BODY_H / 2f
    fun opening(width: Float, depth: Float, x: Float, height: Float, material: CharmeraMaterialSpec) =
      add(ConnectObject.CAMERA_BASE to part(Charmera3dMeshBuilder.buildPillFacingDown(width, depth, x, base - height, PORT_Z), material))
    opening(1.00f, 0.38f, PORT_X, 0.012f, metal)
    opening(0.88f, 0.27f, PORT_X, 0.024f, hole)
    opening(0.13f, 0.13f, RESET_X, 0.012f, hole)
    opening(1.22f, 0.15f, CARD_SLOT_X, 0.012f, hole)

    add(ConnectObject.PLUG_METAL to part(Charmera3dMeshBuilder.buildRoundedBox(0.84f, METAL_LENGTH + 0.1f, 0.26f, radius = 0.11f, cy = -(METAL_LENGTH + 0.1f) / 2f, bevelSegments = 4), metal))
    add(
      ConnectObject.PLUG_GRIP to
        part(Charmera3dMeshBuilder.buildRoundedBox(1.14f, GRIP_LENGTH, 0.58f, radius = 0.2f, cy = -METAL_LENGTH - GRIP_LENGTH / 2f, bevelSegments = 5), rubber),
    )
    add(
      ConnectObject.PLUG_GRIP to part(
        Charmera3dMeshBuilder.buildFrustum(
          rBottom = CABLE_RADIUS + 0.03f, rTop = 0.25f, height = RELIEF_LENGTH + 0.1f,
          cx = 0f, cy = -PLUG_LENGTH + RELIEF_LENGTH / 2f + 0.05f, cz = 0f,
          alongY = true, segments = 28,
        ),
        rubber,
      ),
    )
  }

  /** The cable's mesh. Only its vertices change, see [ConnectPlacement.cable]. */
  fun cableMesh(layout: ConnectLayout): CharmeraMeshPart {
    val perRing = CABLE_SIDES + 1
    val indices = ShortArray((CABLE_RINGS - 1) * CABLE_SIDES * 6)
    var next = 0
    for (ring in 0 until CABLE_RINGS - 1) {
      for (side in 0 until CABLE_SIDES) {
        val a = ring * perRing + side
        val b = a + perRing
        for (index in intArrayOf(a, b, b + 1, a, b + 1, a + 1)) indices[next++] = index.toShort()
      }
    }
    return CharmeraMeshPart(
      mesh = GlMeshData(place(layout, ConnectFrame()).cable, indices),
      material = CharmeraMaterialSpec(r = 1f, g = 1f, b = 1f, roughness = 0.5f, metalness = 0f, clearCoat = 0.12f, fresnelStrength = 0.06f),
      renderPass = 1,
    )
  }

  private fun unitsPerPixel(layout: ConnectLayout) = Charmera3dMeshBuilder.BODY_W / layout.cameraWidth

  /** Where the cable comes out of a plug. */
  private fun plugEnd(plug: FloatArray) = FloatArray(3) { plug[12 + it] - plug[4 + it] * PLUG_LENGTH }

  /** [length] units away from a plug, in the direction its cable leaves. */
  private fun plugBack(plug: FloatArray, length: Float) = FloatArray(3) { -plug[4 + it] * length }

  private operator fun FloatArray.plus(other: FloatArray) = FloatArray(3) { this[it] + other[it] }

  /** One Bézier curve, so the cable has no kinks. */
  private class CableCurve(
    private val start: FloatArray,
    private val startControl: FloatArray,
    private val endControl: FloatArray,
    private val end: FloatArray,
  ) {
    /** Writes the point at [t], from 0 to 1, and the direction of the cable there. */
    fun at(t: Float, point: FloatArray, direction: FloatArray) {
      val r = 1f - t
      for (i in 0..2) {
        point[i] = r * r * r * start[i] + 3f * r * r * t * startControl[i] + 3f * r * t * t * endControl[i] + t * t * t * end[i]
        direction[i] = r * r * (startControl[i] - start[i]) + 2f * r * t * (endControl[i] - startControl[i]) +
          t * t * (end[i] - endControl[i])
      }
    }
  }

  private fun cableVertices(curve: CableCurve): FloatArray {
    val out = FloatArray(CABLE_RINGS * (CABLE_SIDES + 1) * GlMeshData.FLOATS_PER_VERTEX)
    val point = FloatArray(3)
    val along = FloatArray(3)
    var next = 0
    for (ring in 0 until CABLE_RINGS) {
      val t = ring / (CABLE_RINGS - 1f)
      curve.at(t, point, along)
      val length = sqrt(along[0] * along[0] + along[1] * along[1] + along[2] * along[2])
      for (i in 0..2) along[i] /= length
      // The cable never points at the viewer, so across = along × z always has a direction
      val flat = sqrt(along[0] * along[0] + along[1] * along[1])
      val acrossX = along[1] / flat
      val acrossY = -along[0] / flat
      val upX = acrossY * along[2]
      val upY = -acrossX * along[2]
      val upZ = acrossX * along[1] - acrossY * along[0]
      for (side in 0..CABLE_SIDES) {
        val angle = side * 2.0 * PI / CABLE_SIDES
        val c = cos(angle).toFloat()
        val s = sin(angle).toFloat()
        val nx = acrossX * c + upX * s
        val ny = acrossY * c + upY * s
        val nz = upZ * s
        out[next++] = point[0] + nx * CABLE_RADIUS
        out[next++] = point[1] + ny * CABLE_RADIUS
        out[next++] = point[2] + nz * CABLE_RADIUS
        out[next++] = nx
        out[next++] = ny
        out[next++] = nz
        out[next++] = side / CABLE_SIDES.toFloat()
        out[next++] = t
      }
    }
    return out
  }

  /** The movement of a spring without bounce, like plugging in, first out to [REACH] and then back. */
  private fun reach(seconds: Float): Float {
    val half = REACH_SECONDS / 2f
    val inCycle = seconds % REACH_SECONDS
    val t = REACH_SPEED * (inCycle % half)
    val left = (1f + t) * exp(-t)
    return REACH * if (inCycle < half) 1f - left else left
  }

  private fun mix(from: Float, to: Float, amount: Float) = from + (to - from) * amount
}
