package com.tinypalette.app.data.vector

import android.content.Context
import android.graphics.Matrix
import android.graphics.Path
import androidx.core.graphics.PathParser
import java.util.concurrent.ConcurrentHashMap

/** A parsed SVG line-art picture: one combined outline path in [srcW] x [srcH] view-box units. */
class SvgArt(val path: Path, val srcW: Float, val srcH: Float)

/**
 * Loads potrace-style line-art SVGs from assets (assets/svg/<id>.svg). The outline is kept as a
 * single [Path] in view-box units; [ArtRaster] rasterises it and derives fillable regions exactly
 * as it does for the hand-authored templates, so bucket-fill and scoring just work.
 *
 * A level uses one of these by setting its template id to "svg:<id>".
 */
object SvgArtLoader {
    const val PREFIX = "svg:"

    private val cache = ConcurrentHashMap<String, SvgArt>()

    private val viewBoxRe = Regex("""viewBox\s*=\s*"([^"]+)"""")
    private val transformRe = Regex("""<g[^>]*\btransform\s*=\s*"([^"]+)"""")
    private val pathDataRe = Regex("""\bd\s*=\s*"([^"]+)"""")
    private val translateRe = Regex("""translate\(\s*([-\d.eE]+)[\s,]+([-\d.eE]+)\s*\)""")
    private val scaleRe = Regex("""scale\(\s*([-\d.eE]+)(?:[\s,]+([-\d.eE]+))?\s*\)""")

    /** [templateId] is either "svg:<id>" or the bare asset id. */
    fun load(context: Context, templateId: String): SvgArt? {
        val id = templateId.removePrefix(PREFIX)
        cache[id]?.let { return it }
        val text = runCatching {
            context.assets.open("svg/$id.svg").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return null

        val (vbW, vbH) = parseViewBox(text) ?: return null
        val group = transformRe.find(text)?.groupValues?.get(1)
        val matrix = group?.let { parseTransform(it) }

        val combined = Path()
        var parsed = 0
        for (m in pathDataRe.findAll(text)) {
            // androidx PathParser only treats space/comma as delimiters, but potrace wraps long
            // lines (even mid-number), so collapse all whitespace to single spaces first.
            val d = m.groupValues[1].replace(Regex("\\s+"), " ")
            val p = runCatching { PathParser.createPathFromPathData(d) }.getOrNull() ?: continue
            if (matrix != null) p.transform(matrix)
            combined.addPath(p)
        }
        return SvgArt(combined, vbW, vbH).also { cache[id] = it }
    }

    private fun parseViewBox(text: String): Pair<Float, Float>? {
        val nums = viewBoxRe.find(text)?.groupValues?.get(1)?.trim()?.split(Regex("[\\s,]+")) ?: return null
        if (nums.size < 4) return null
        val w = nums[2].toFloatOrNull() ?: return null
        val h = nums[3].toFloatOrNull() ?: return null
        return w to h
    }

    /** Handles the "translate(tx,ty) scale(sx,sy)" that potrace emits (applied translate-then-scale). */
    private fun parseTransform(s: String): Matrix {
        val m = Matrix()
        scaleRe.find(s)?.let {
            val sx = it.groupValues[1].toFloatOrNull() ?: 1f
            val sy = it.groupValues[2].toFloatOrNull() ?: sx
            m.setScale(sx, sy)
        }
        translateRe.find(s)?.let {
            val tx = it.groupValues[1].toFloatOrNull() ?: 0f
            val ty = it.groupValues[2].toFloatOrNull() ?: 0f
            m.postTranslate(tx, ty)
        }
        return m
    }
}
