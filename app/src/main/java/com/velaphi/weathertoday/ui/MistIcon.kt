package com.velaphi.weathertoday.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp

/** A cloud above two lines of fog. The Material icons for Compose have none for mist. */
val MistIcon: ImageVector by lazy {
    val white = SolidColor(Color.White)
    ImageVector.Builder("Mist", 24.dp, 24.dp, 24f, 24f).apply {
        group(scaleX = 0.75f, scaleY = 0.75f, translationX = 3f, translationY = 0f) {
            addPath(
                pathData = addPathNodes(
                    "M19.35,10.04C18.67,6.59 15.64,4 12,4 9.11,4 6.6,5.64 5.35,8.04 2.34,8.36 0,10.91 " +
                        "0,14c0,3.31 2.69,6 6,6h13c2.76,0 5,-2.24 5,-5 0,-2.64 -2.05,-4.78 -4.65,-4.96z"
                ),
                fill = white
            )
        }
        addPath(
            pathData = addPathNodes("M5,18H19M8,21.5H16"),
            stroke = white,
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round
        )
    }.build()
}
