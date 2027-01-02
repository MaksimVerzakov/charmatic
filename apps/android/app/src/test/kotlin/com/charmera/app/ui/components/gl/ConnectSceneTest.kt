package com.charmera.app.ui.components.gl

import com.charmera.app.ui.gallery.connectLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ConnectSceneTest {

  private fun layout(side: PhonePortSide) =
    if (side == PhonePortSide.BOTTOM) {
      connectLayout(1080, 2000, below = 60, portSide = side, maxCameraWidth = 1050f)
    } else {
      connectLayout(2340, 850, below = 60, portSide = side, maxCameraWidth = 1050f)
    }

  /** Pixels of a point in a plug's own space: its tip is the origin. */
  private fun ConnectLayout.toPixels(model: FloatArray, y: Float = 0f): Pair<Float, Float> {
    val m = ConnectScene.camera(this).viewProj
    val p = FloatArray(3) { model[12 + it] + model[4 + it] * y }
    val clip = FloatArray(4) { m[it] * p[0] + m[4 + it] * p[1] + m[8 + it] * p[2] + m[12 + it] }
    return Pair((clip[0] / clip[3] + 1f) / 2f * width, (1f - clip[1] / clip[3]) / 2f * height)
  }

  @Test
  fun thePhonesPlugWaitsInsideTheScreenAndLeavesItOncePluggedIn() {
    for (side in PhonePortSide.entries) {
      val layout = layout(side)
      fun beyondEdge(plugged: Float): Float {
        val (x, y) = layout.toPixels(ConnectScene.place(layout, ConnectFrame(plugged = plugged)).phonePlug)
        return when (side) {
          PhonePortSide.BOTTOM -> y - layout.portY
          PhonePortSide.LEFT -> layout.portX - x
          PhonePortSide.RIGHT -> x - layout.portX
        }
      }
      assertTrue("$side waiting", beyondEdge(0f) < -10f)
      assertTrue("$side plugged in", beyondEdge(1f) > 10f)
    }
  }

  @Test
  fun theCamerasPlugGoesIntoItsBase() {
    val layout = layout(PhonePortSide.BOTTOM)
    fun gap(plugged: Float): Float {
      val placed = ConnectScene.place(layout, ConnectFrame(plugged = plugged))
      val base = layout.toPixels(placed.camera, y = -Charmera3dMeshBuilder.BODY_H / 2f).second
      return layout.toPixels(placed.cameraPlug).second - base
    }
    assertTrue(gap(0f) > 10f)
    assertTrue(gap(1f) < -10f)
  }

  @Test
  fun theWaitingCableReachesForBothPortsWithoutTouchingThem() {
    val layout = layout(PhonePortSide.BOTTOM)
    val frames = (0..48).map { ConnectScene.place(layout, ConnectFrame(idleSeconds = it / 10f)) }
    val cameraGaps = frames.map { layout.toPixels(it.cameraPlug).second - layout.toPixels(it.camera, y = -Charmera3dMeshBuilder.BODY_H / 2f).second }
    val phoneGaps = frames.map { layout.portY - layout.toPixels(it.phonePlug).second }
    for (gaps in listOf(cameraGaps, phoneGaps)) {
      assertTrue("touches: ${gaps.min()}", gaps.min() > 5f)
      assertTrue("barely moves", gaps.max() - gaps.min() > 40f)
    }
    assertTrue("the camera moves", frames.all { it.camera.contentEquals(frames.first().camera) })
  }

  @Test
  fun theCableKeepsItsMeshInEveryFrame() {
    for (side in PhonePortSide.entries) {
      val mesh = ConnectScene.cableMesh(layout(side)).mesh
      for (frame in listOf(ConnectFrame(), ConnectFrame(idleSeconds = 7f), ConnectFrame(idleSeconds = 3f, plugged = 1f))) {
        val vertices = ConnectScene.place(layout(side), frame).cable
        assertEquals(mesh.vertices.size, vertices.size)
        assertTrue(vertices.all { it.isFinite() })
      }
      assertTrue(mesh.indices.all { it in 0 until mesh.vertexCount })
    }
  }
}
