package io.github.sriharyi.iku.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Line icons, in a box of 24. */
object IkuIcons {
    val Minus = icon("M5 12H19")
    val Plus = icon("M5 12H19M12 5V19")
    val Back = icon("M20 12H4M11 5L4 12L11 19")
    val Log = icon(
        "M6 5H18A3 3 0 0 1 21 8V18A3 3 0 0 1 18 21H6A3 3 0 0 1 3 18V8A3 3 0 0 1 6 5ZM3 10.5H21M8 2.5V6.5M16 2.5V6.5",
    )
    val Settings = icon(
        "M10.2 4.8L10.5 2.1L13.5 2.1L13.8 4.8L15.8 5.6L17.9 4L20 6.1L18.4 8.2L19.2 10.2L21.9 10.5L21.9 13.5" +
            "L19.2 13.8L18.4 15.8L20 17.9L17.9 20L15.8 18.4L13.8 19.2L13.5 21.9L10.5 21.9L10.2 19.2L8.2 18.4" +
            "L6.1 20L4 17.9L5.6 15.8L4.8 13.8L2.1 13.5L2.1 10.5L4.8 10.2L5.6 8.2L4 6.1L6.1 4L8.2 5.6Z" +
            "M9.2 12A2.8 2.8 0 0 0 14.8 12A2.8 2.8 0 0 0 9.2 12Z",
    )
    val Delete = icon("M4 7H20M9 7V4H15V7M6 7L7 20H17L18 7M10 11V16M14 11V16", line = 1.75f)
    val NextPage = icon("M9 5L16 12L9 19")
    val OpensOutside = icon("M9 5H19V15M19 5L6 18")
    val Lock = icon("M7 11H17A2 2 0 0 1 19 13V18A2 2 0 0 1 17 20H7A2 2 0 0 1 5 18V13A2 2 0 0 1 7 11ZM8 11V8A4 4 0 0 1 16 8V11")
}

private fun icon(path: String, line: Float = 2f) = ImageVector.Builder(
    defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
).addPath(
    addPathNodes(path),
    stroke = SolidColor(Color.Black),
    strokeLineWidth = line,
    strokeLineCap = StrokeCap.Round,
    strokeLineJoin = StrokeJoin.Round,
).build()
