package com.unitconverter.rust.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object ConverterIcons {
  val SwapVert: ImageVector by lazy {
    ImageVector.Builder(
      name = "SwapVert",
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    ).apply {
      path(fill = SolidColor(Color.Black)) {
        moveTo(16f, 17.01f)
        verticalLineTo(10f)
        horizontalLineToRelative(-2f)
        verticalLineToRelative(7.01f)
        horizontalLineToRelative(-3f)
        lineTo(15f, 21f)
        lineToRelative(4f, -3.99f)
        horizontalLineToRelative(-3f)
        close()
        moveTo(9f, 3f)
        lineTo(5f, 6.99f)
        horizontalLineToRelative(3f)
        verticalLineTo(14f)
        horizontalLineToRelative(2f)
        verticalLineTo(6.99f)
        horizontalLineToRelative(3f)
        lineTo(9f, 3f)
        close()
      }
    }.build()
  }

  val ContentCopy: ImageVector by lazy {
    ImageVector.Builder(
      name = "ContentCopy",
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    ).apply {
      path(fill = SolidColor(Color.Black)) {
        moveTo(16f, 1f)
        horizontalLineTo(4f)
        curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
        verticalLineToRelative(14f)
        horizontalLineToRelative(2f)
        verticalLineTo(3f)
        horizontalLineToRelative(12f)
        verticalLineTo(1f)
        close()
        moveTo(19f, 5f)
        horizontalLineTo(8f)
        curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
        verticalLineToRelative(14f)
        curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
        horizontalLineToRelative(11f)
        curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
        verticalLineTo(7f)
        curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
        close()
        moveTo(19f, 21f)
        horizontalLineTo(8f)
        verticalLineTo(7f)
        horizontalLineToRelative(11f)
        verticalLineToRelative(14f)
        close()
      }
    }.build()
  }

  val Clear: ImageVector by lazy {
    ImageVector.Builder(
      name = "Clear",
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    ).apply {
      path(fill = SolidColor(Color.Black)) {
        moveTo(19f, 6.41f)
        lineTo(17.59f, 5f)
        lineTo(12f, 10.59f)
        lineTo(6.41f, 5f)
        lineTo(5f, 6.41f)
        lineTo(10.59f, 12f)
        lineTo(5f, 17.59f)
        lineTo(6.41f, 19f)
        lineTo(12f, 13.41f)
        lineTo(17.59f, 19f)
        lineTo(19f, 17.59f)
        lineTo(13.41f, 12f)
        close()
      }
    }.build()
  }

  val ArrowDropDown: ImageVector by lazy {
    ImageVector.Builder(
      name = "ArrowDropDown",
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    ).apply {
      path(fill = SolidColor(Color.Black)) {
        moveTo(7f, 10f)
        lineToRelative(5f, 5f)
        lineToRelative(5f, -5f)
        close()
      }
    }.build()
  }

  val StarFilled: ImageVector by lazy {
    ImageVector.Builder(
      name = "StarFilled",
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    ).apply {
      path(fill = SolidColor(Color.Black)) {
        moveTo(12f, 17.27f)
        lineTo(18.18f, 21f)
        lineToRelative(-1.64f, -7.03f)
        lineTo(22f, 9.24f)
        lineToRelative(-7.19f, -0.61f)
        lineTo(12f, 2f)
        lineTo(9.19f, 8.63f)
        lineTo(2f, 9.24f)
        lineToRelative(5.46f, 4.73f)
        lineTo(5.82f, 21f)
        close()
      }
    }.build()
  }

  val StarOutline: ImageVector by lazy {
    ImageVector.Builder(
      name = "StarOutline",
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    ).apply {
      path(fill = SolidColor(Color.Black)) {
        moveTo(22f, 9.24f)
        lineToRelative(-7.19f, -0.62f)
        lineTo(12f, 2f)
        lineTo(9.19f, 8.63f)
        lineTo(2f, 9.24f)
        lineToRelative(5.46f, 4.73f)
        lineTo(5.82f, 21f)
        lineTo(12f, 17.27f)
        lineTo(18.18f, 21f)
        lineToRelative(-1.63f, -7.03f)
        lineTo(22f, 9.24f)
        close()
        moveTo(12f, 15.4f)
        lineToRelative(-3.76f, 2.27f)
        lineToRelative(1f, -4.28f)
        lineToRelative(-3.32f, -2.88f)
        lineToRelative(4.38f, -0.38f)
        lineTo(12f, 6.1f)
        lineToRelative(1.71f, 4.04f)
        lineToRelative(4.38f, 0.38f)
        lineToRelative(-3.32f, 2.88f)
        lineToRelative(1f, 4.28f)
        lineTo(12f, 15.4f)
        close()
      }
    }.build()
  }

  val Tune: ImageVector by lazy {
    ImageVector.Builder(
      name = "Tune",
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    ).apply {
      path(fill = SolidColor(Color.Black)) {
        moveTo(3f, 17f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(6f)
        verticalLineToRelative(-2f)
        horizontalLineTo(3f)
        close()
        moveTo(3f, 5f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(10f)
        verticalLineTo(5f)
        horizontalLineTo(3f)
        close()
        moveTo(13f, 21f)
        verticalLineToRelative(-2f)
        horizontalLineToRelative(8f)
        verticalLineToRelative(-2f)
        horizontalLineToRelative(-8f)
        verticalLineToRelative(-2f)
        horizontalLineToRelative(-2f)
        verticalLineToRelative(6f)
        horizontalLineToRelative(2f)
        close()
        moveTo(7f, 9f)
        verticalLineToRelative(2f)
        horizontalLineTo(3f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(4f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(2f)
        verticalLineTo(9f)
        horizontalLineTo(7f)
        close()
        moveTo(21f, 13f)
        verticalLineToRelative(-2f)
        horizontalLineTo(11f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(10f)
        close()
        moveTo(15f, 9f)
        horizontalLineToRelative(2f)
        verticalLineTo(7f)
        horizontalLineToRelative(4f)
        verticalLineTo(5f)
        horizontalLineToRelative(-4f)
        verticalLineTo(3f)
        horizontalLineToRelative(-2f)
        verticalLineToRelative(6f)
        close()
      }
    }.build()
  }

  val History: ImageVector by lazy {
    ImageVector.Builder(
      name = "History",
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    ).apply {
      path(fill = SolidColor(Color.Black)) {
        moveTo(13f, 3f)
        curveToRelative(-4.97f, 0f, -9f, 4.03f, -9f, 9f)
        horizontalLineTo(1f)
        lineToRelative(3.89f, 3.89f)
        lineToRelative(0.07f, 0.14f)
        lineTo(9f, 12f)
        horizontalLineTo(6f)
        curveToRelative(0f, -3.87f, 3.13f, -7f, 7f, -7f)
        reflectiveCurveToRelative(7f, 3.13f, 7f, 7f)
        reflectiveCurveToRelative(-3.13f, 7f, -7f, 7f)
        curveToRelative(-1.93f, 0f, -3.68f, -0.79f, -4.94f, -2.06f)
        lineToRelative(-1.42f, 1.42f)
        curveTo(8.27f, 19.99f, 10.51f, 21f, 13f, 21f)
        curveToRelative(4.97f, 0f, 9f, -4.03f, 9f, -9f)
        reflectiveCurveToRelative(-4.03f, -9f, -9f, -9f)
        close()
        moveTo(12f, 8f)
        verticalLineToRelative(5f)
        lineToRelative(4.28f, 2.54f)
        lineToRelative(0.72f, -1.21f)
        lineToRelative(-3.5f, -2.08f)
        verticalLineTo(8f)
        horizontalLineTo(12f)
        close()
      }
    }.build()
  }

  val DeleteOutline: ImageVector by lazy {
    ImageVector.Builder(
      name = "DeleteOutline",
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    ).apply {
      path(fill = SolidColor(Color.Black)) {
        moveTo(6f, 19f)
        curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
        horizontalLineToRelative(8f)
        curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
        verticalLineTo(7f)
        horizontalLineTo(6f)
        verticalLineToRelative(12f)
        close()
        moveTo(8f, 9f)
        horizontalLineToRelative(8f)
        verticalLineToRelative(10f)
        horizontalLineTo(8f)
        verticalLineTo(9f)
        close()
        moveTo(15.5f, 4f)
        lineToRelative(-1f, -1f)
        horizontalLineToRelative(-5f)
        lineToRelative(-1f, 1f)
        horizontalLineTo(5f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(14f)
        verticalLineTo(4f)
        close()
      }
    }.build()
  }
}
