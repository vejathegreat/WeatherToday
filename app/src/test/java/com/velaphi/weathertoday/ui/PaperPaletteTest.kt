package com.velaphi.weathertoday.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.velaphi.weathertoday.domain.model.Condition
import com.velaphi.weathertoday.ui.landscape.paperPalette
import org.junit.Assert.assertTrue
import org.junit.Test

class PaperPaletteTest {
    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    @Test
    fun `text is readable in every palette`() {
        for (condition in Condition.entries) for (night in listOf(true, false)) for (golden in listOf(true, false)) {
            val palette = paperPalette(condition, night, golden)
            mapOf(
                "sky" to (palette.ink to palette.sky),
                "ridge" to (palette.paper to palette.ridge),
                "ground" to (palette.paper to palette.ground)
            ).forEach { (layer, colors) ->
                val ratio = contrast(colors.first, colors.second)
                assertTrue("$condition night=$night golden=$golden $layer: $ratio", ratio >= 4.5f)
            }
        }
    }
}
