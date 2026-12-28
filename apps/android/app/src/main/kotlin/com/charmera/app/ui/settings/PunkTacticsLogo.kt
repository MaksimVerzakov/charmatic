package com.charmera.app.ui.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** One pixel of the artwork. Always whole screen pixels, so that every square has the same size. */
private fun Density.pixelSize(): Float = 2.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()

/** The Punk Tactics logo from https://punk-tactics.github.io/, drawn in one [color]. */
@Composable
internal fun PunkTacticsLogo(color: Color, modifier: Modifier = Modifier) {
  val pixel = with(LocalDensity.current) { pixelSize().toDp() }
  Spacer(
    modifier
      .size(width = pixel * LOGO[0].length, height = pixel * LOGO.size)
      .drawWithCache {
        val path = pixelPath(LOGO, pixelSize())
        onDrawBehind { drawPath(path, color) }
      },
  )
}

/** The water below the fish: short pixel waves, longest in the middle and thinning out to the sides and down. */
@Composable
internal fun PixelWaterline(color: Color, modifier: Modifier = Modifier) {
  val pixel = with(LocalDensity.current) { pixelSize().toDp() }
  Spacer(
    modifier
      .fillMaxWidth()
      .height(pixel * WAVES.size)
      .clipToBounds()
      .drawWithCache {
        val cell = pixelSize()
        val waves = pixelPath(WAVES, cell)
        val left = ((size.width - WAVES[0].length * cell) / 2).roundToInt().toFloat()
        onDrawBehind {
          translate(left = left) { drawPath(waves, color) }
        }
      },
  )
}

private fun pixelPath(rows: List<String>, cell: Float) = Path().apply {
  rows.forEachIndexed { y, row ->
    RUN.findAll(row).forEach { run ->
      addRect(Rect(Offset(run.range.first * cell, y * cell), Size(run.value.length * cell, cell)))
    }
  }
}

private val RUN = Regex("#+")

private val WAVES = listOf(
  "#...........##.........##.........#####......####.......#####.......########.....######...#######...#######.....######......#####.......####.........##.........#...",
  "....................................................................................................................................................................",
  "....................................................................................................................................................................",
  "............#..............##.........##............#####......#####........####............######.....###...........###...........##..........#....................",
  "....................................................................................................................................................................",
  "....................................................................................................................................................................",
  ".................................#.......................###...................###...............###..................#.............................................",
)

private val LOGO = listOf(
  "...................#.....#........................................................",
  "...................##...##........................................................",
  "..............##...###.#.#...##...................................................",
  "...............##..#.###.#.###....................................................",
  "...............#.###.###.###.#....................................................",
  "..........##..##.###.##.###.#.........#########..###....###.###.....###.###....###",
  "...........######.##.##.###.#.........##########.###....###.####....###.###...####",
  "...........##.###.##.##.##.#..........##########.###....###.#####...###.###..#####",
  "...........###.##########.##..........###....###.###....###.######..###.###.#####.",
  "........##########......####..........###....###.###....###.#######.###.########..",
  ".........##.####...........##.........##########.###....###.###########.#######...",
  "####.....#####....#..........#........##########.###....###.###########.#######...",
  "#..##....###...#.#...#........#.......#########..###....###.###.#######.########..",
  "##...##...##..#.#...#..#####...#......###........###....###.###..######.###.#####.",
  ".#.##.##..#.....#..#...#.#.#....#.....###........##########.###...#####.###..#####",
  ".#...#####.####....#............#.....###........##########.###....####.###...####",
  "..###.##...#...####.....###...#..#....###.........########..###.....###.###....###",
  "..#..###...####...#..............#................................................",
  "..###.##....#..##.#....#......####................................................",
  ".#...#####..###...#.....#....#...#....######..####...####..######.##..####...#####",
  ".#.##.##..#..#..#..#.....####...#.....######.######.######.######.##.######.######",
  "##...##..###.###...#............#.......##...##..##.##..##...##...##.##..##.##....",
  "#..##...#..#........#..........#........##...##..##.##.......##...##.##.....#####.",
  "####....#.#.#........##......##.........##...######.##.......##...##.##......#####",
  "........##..#..............##...........##...######.##..##...##...##.##..##.....##",
  "........#..#.##############.............##...##..##.######...##...##.######.######",
  "........####....#...#.####..............##...##..##..####....##...##..####..#####.",
  "................#.#.#.####........................................................",
  "................##.#...##.........................................................",
  "...............#..#....#..........................................................",
  "...............####...............................................................",
)
