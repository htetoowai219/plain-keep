package com.plainsuite.plainkeep.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Monochrome 1.5dp stroke vector icons matching Stitch specifications.
 */
object PlainIcons {
    private fun buildIcon(
        name: String,
        paths: List<String>,
        fillPaths: List<String> = emptyList()
    ): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        paths.forEach { d ->
            builder.addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
        fillPaths.forEach { d ->
            builder.addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                fill = SolidColor(Color.Black)
            )
        }
        return builder.build()
    }

    val Lock: ImageVector by lazy {
        buildIcon(
            name = "Lock",
            paths = listOf(
                "M6,11 H18 A2,2 0 0,1 20,13 V19 A2,2 0 0,1 18,21 H6 A2,2 0 0,1 4,19 V13 A2,2 0 0,1 6,11 Z",
                "M8,11 V7 A4,4 0 0,1 16,7 V11"
            )
        )
    }

    val Settings: ImageVector by lazy {
        buildIcon(
            name = "Settings",
            paths = listOf(
                "M12,9 A3,3 0 1,0 12,15 A3,3 0 1,0 12,9 Z",
                "M19.4,15 a1.65,1.65 0 0,0 0.33,1.82 l0.06,0.06 a2,2 0 0,1 -2.83,2.83 l-0.06,-0.06 a1.65,1.65 0 0,0 -1.82,-0.33 a1.65,1.65 0 0,0 -1,1.51 V21 a2,2 0 0,1 -4,0 v-0.09 A1.65,1.65 0 0,0 9,19.4 a1.65,1.65 0 0,0 -1.82,0.33 l-0.06,0.06 a2,2 0 0,1 -2.83,-2.83 l0.06,-0.06 a1.65,1.65 0 0,0 0.33,-1.82 a1.65,1.65 0 0,0 -1.51,-1 H3 a2,2 0 0,1 0,-4 h0.09 A1.65,1.65 0 0,0 4.6,9 a1.65,1.65 0 0,0 -0.33,-1.82 l-0.06,-0.06 a2,2 0 0,1 2.83,-2.83 l0.06,0.06 a1.65,1.65 0 0,0 1.82,0.33 H9 a1.65,1.65 0 0,0 1,-1.51 V3 a2,2 0 0,1 4,0 v0.09 a1.65,1.65 0 0,0 1,1.51 a1.65,1.65 0 0,0 1.82,-0.33 l0.06,-0.06 a2,2 0 0,1 2.83,2.83 l-0.06,0.06 a1.65,1.65 0 0,0 -0.33,1.82 V9 a1.65,1.65 0 0,0 1.51,1 H21 a2,2 0 0,1 0,4 h-0.09 a1.65,1.65 0 0,0 -1.51,1 Z"
            )
        )
    }

    val Search: ImageVector by lazy {
        buildIcon(
            name = "Search",
            paths = listOf(
                "M11,4 A7,7 0 1,0 11,18 A7,7 0 1,0 11,4 Z",
                "M20,20 L16.5,16.5"
            )
        )
    }

    val Close: ImageVector by lazy {
        buildIcon(
            name = "Close",
            paths = listOf(
                "M18,6 L6,18",
                "M6,6 L18,18"
            )
        )
    }

    val Copy: ImageVector by lazy {
        buildIcon(
            name = "Copy",
            paths = listOf(
                "M11,9 H18 A2,2 0 0,1 20,11 V18 A2,2 0 0,1 18,20 H11 A2,2 0 0,1 9,18 V11 A2,2 0 0,1 11,9 Z",
                "M5,15 H4 A2,2 0 0,1 2,13 V4 A2,2 0 0,1 4,2 H13 A2,2 0 0,1 15,4 V5"
            )
        )
    }

    val Plus: ImageVector by lazy {
        buildIcon(
            name = "Plus",
            paths = listOf(
                "M12,5 V19",
                "M5,12 H19"
            )
        )
    }

    val Shield: ImageVector by lazy {
        buildIcon(
            name = "Shield",
            paths = listOf(
                "M12,3 L4,6 V12 C4,17 7.4,20.4 12,22 C16.6,20.4 20,17 20,12 V6 L12,3 Z",
                "M12,10.5 A1.5,1.5 0 1,0 12,13.5 A1.5,1.5 0 1,0 12,10.5 Z"
            )
        )
    }

    val Refresh: ImageVector by lazy {
        buildIcon(
            name = "Refresh",
            paths = listOf(
                "M21,12 A9,9 0 0,0 12,3 A9.75,9.75 0 0,0 5.26,5.74 L3,8",
                "M3,3 V8 H8",
                "M3,12 A9,9 0 0,0 12,21 A9.75,9.75 0 0,0 18.74,18.26 L21,16",
                "M16,16 H21 V21"
            )
        )
    }

    val Back: ImageVector by lazy {
        buildIcon(
            name = "Back",
            paths = listOf("M15,18 L9,12 L15,6")
        )
    }

    val Eye: ImageVector by lazy {
        buildIcon(
            name = "Eye",
            paths = listOf(
                "M2,12 C2,12 5.5,5 12,5 C18.5,5 22,12 22,12 C22,12 18.5,19 12,19 C5.5,19 2,12 2,12 Z",
                "M12,9 A3,3 0 1,0 12,15 A3,3 0 1,0 12,9 Z"
            )
        )
    }

    val EyeOff: ImageVector by lazy {
        buildIcon(
            name = "EyeOff",
            paths = listOf(
                "M9.88,9.88 A3,3 0 1,0 14.12,14.12",
                "M10.73,5.08 A10.43,10.43 0 0,1 12,5 C19,5 22,12 22,12 A13.16,13.16 0 0,1 20.33,14.68",
                "M6.61,6.61 A13.526,13.526 0 0,0 2,12 C2,12 5,19 12,19 A9.74,9.74 0 0,0 17.39,17.39",
                "M2,2 L22,22"
            )
        )
    }

    val ExternalLink: ImageVector by lazy {
        buildIcon(
            name = "ExternalLink",
            paths = listOf(
                "M18,13 V19 A2,2 0 0,1 16,21 H5 A2,2 0 0,1 3,19 V8 A2,2 0 0,1 5,6 H11",
                "M15,3 H21 V9",
                "M10,14 L21,3"
            )
        )
    }

    val Fingerprint: ImageVector by lazy {
        buildIcon(
            name = "Fingerprint",
            paths = listOf(
                "M12,11 c0,3.517 -1.009,6.799 -2.753,9.571",
                "M5.807,18.531 l0.054,-0.09 A13.916,13.916 0 0,0 8,11 a4,4 0 1,1 8,0 c0,1.017 -0.07,2.019 -0.203,3",
                "M13.679,20.844 A21.88,21.88 0 0,0 15.171,17",
                "M19.01,18.132 c0.645,-2.266 0.99,-4.659 0.99,-7.132 A8,8 0 0,0 8,4.07",
                "M3,15.364 c0.64,-1.319 1,-2.8 1,-4.364 c0,-1.457 0.39,-2.823 1.07,-4"
            )
        )
    }

    val Download: ImageVector by lazy {
        buildIcon(
            name = "Download",
            paths = listOf(
                "M21,15 V19 A2,2 0 0,1 19,21 H5 A2,2 0 0,1 3,19 V15",
                "M7,10 L12,15 L17,10",
                "M12,15 V3"
            )
        )
    }

    val Upload: ImageVector by lazy {
        buildIcon(
            name = "Upload",
            paths = listOf(
                "M21,15 V19 A2,2 0 0,1 19,21 H5 A2,2 0 0,1 3,19 V15",
                "M17,8 L12,3 L7,8",
                "M12,3 V15"
            )
        )
    }

    val Check: ImageVector by lazy {
        buildIcon(
            name = "Check",
            paths = listOf("M20,6 L9,17 L4,12")
        )
    }

    val Trash: ImageVector by lazy {
        buildIcon(
            name = "Trash",
            paths = listOf(
                "M3,6 H21",
                "M19,6 V20 C19,21 18,22 17,22 H7 C6,22 5,21 5,20 V6",
                "M8,6 V4 C8,3 9,2 10,2 H14 C15,2 16,3 16,4 V6"
            )
        )
    }
}
