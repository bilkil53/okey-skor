package com.bilkil53.okeyskor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Bağımlılık eklemeden çizgi ikonlar (24×24). */
object OkeyIcons {
    private fun stroke(name: String, vararg paths: String): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        paths.forEach {
            b.addPath(
                pathData = addPathNodes(it),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return b.build()
    }

    val Settings = stroke(
        "settings",
        "M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0-6z",
        "M12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9l2.1 2.1M17 17l2.1 2.1M4.9 19.1L7 17M17 7l2.1-2.1",
    )
    val Share = stroke("share", "M4 12v7a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1v-7", "M12 3v12", "M7 8l5-5 5 5")
    val Back = stroke("back", "M15 5l-7 7 7 7")
    val Stats = stroke("stats", "M4 20h16", "M7 16v-5", "M12 16V6", "M17 16v-8")

    val Crown: ImageVector = ImageVector.Builder("crown", 16.dp, 12.dp, 16f, 12f)
        .addPath(pathData = addPathNodes("M1 3l3.5 3L8 1l3.5 5L15 3l-1.5 8h-11z"), fill = SolidColor(Color.Black))
        .build()
}
