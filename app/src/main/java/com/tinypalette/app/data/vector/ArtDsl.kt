package com.tinypalette.app.data.vector

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Logical size of every picture (4:3). The rasteriser scales this to the canvas. */
const val ART_W = 1000f
const val ART_H = 750f

/** Platform-independent path operations so artwork can be unit-tested and previewed on the JVM. */
sealed interface Op {
    data class Move(val x: Float, val y: Float) : Op
    data class Line(val x: Float, val y: Float) : Op
    data class Quad(val cx: Float, val cy: Float, val x: Float, val y: Float) : Op
    data class Cubic(
        val c1x: Float, val c1y: Float, val c2x: Float, val c2y: Float, val x: Float, val y: Float
    ) : Op
    data class Oval(val cx: Float, val cy: Float, val rx: Float, val ry: Float, val rot: Float) : Op
    data object Close : Op
}

/** One drawable outline. Filled shapes hide what is behind them (painter's order). */
class ArtShape(val ops: List<Op>, val fill: Boolean)

class ArtTemplate(val id: String, val shapes: List<ArtShape>)

class PathBuilder {
    internal val ops = ArrayList<Op>()
    fun m(x: Number, y: Number) { ops += Op.Move(x.toFloat(), y.toFloat()) }
    fun l(x: Number, y: Number) { ops += Op.Line(x.toFloat(), y.toFloat()) }
    fun q(cx: Number, cy: Number, x: Number, y: Number) {
        ops += Op.Quad(cx.toFloat(), cy.toFloat(), x.toFloat(), y.toFloat())
    }
    fun c(a: Number, b: Number, c: Number, d: Number, x: Number, y: Number) {
        ops += Op.Cubic(a.toFloat(), b.toFloat(), c.toFloat(), d.toFloat(), x.toFloat(), y.toFloat())
    }
    fun close() { ops += Op.Close }
}

class ArtBuilder {
    internal val shapes = ArrayList<ArtShape>()

    fun oval(cx: Number, cy: Number, rx: Number, ry: Number, rot: Number = 0) {
        shapes += ArtShape(
            listOf(Op.Oval(cx.toFloat(), cy.toFloat(), rx.toFloat(), ry.toFloat(), rot.toFloat())),
            fill = true
        )
    }

    fun circle(cx: Number, cy: Number, r: Number) = oval(cx, cy, r, r)

    /** Filled, closed polygon. */
    fun poly(vararg p: Number) {
        val ops = ArrayList<Op>()
        for (i in p.indices step 2) {
            val x = p[i].toFloat()
            val y = p[i + 1].toFloat()
            ops += if (i == 0) Op.Move(x, y) else Op.Line(x, y)
        }
        ops += Op.Close
        shapes += ArtShape(ops, fill = true)
    }

    /** Filled shape from path commands (auto-closed). */
    fun shape(block: PathBuilder.() -> Unit) {
        val b = PathBuilder().apply(block)
        b.close()
        shapes += ArtShape(b.ops, fill = true)
    }

    /** Open line, decoration only (never forms a colourable region). */
    fun stroke(block: PathBuilder.() -> Unit) {
        val b = PathBuilder().apply(block)
        shapes += ArtShape(b.ops, fill = false)
    }

    fun curve(x0: Number, y0: Number, cx: Number, cy: Number, x1: Number, y1: Number) =
        stroke { m(x0, y0); q(cx, cy, x1, y1) }

    fun star(cx: Number, cy: Number, outer: Number, inner: Number = outer.toFloat() * 0.45f, points: Int = 5, rot: Number = -90) {
        val ps = ArrayList<Number>()
        for (i in 0 until points * 2) {
            val r = (if (i % 2 == 0) outer else inner).toFloat()
            val a = (rot.toFloat() + i * 180f / points) * PI.toFloat() / 180f
            ps += cx.toFloat() + r * cos(a)
            ps += cy.toFloat() + r * sin(a)
        }
        poly(*ps.toTypedArray())
    }

    fun heart(cx: Number, cy: Number, s: Number) {
        val x = cx.toFloat(); val y = cy.toFloat(); val k = s.toFloat() / 100f
        shape {
            m(x, y + 90 * k)
            c(x - 140 * k, y - 10 * k, x - 80 * k, y - 110 * k, x, y - 40 * k)
            c(x + 80 * k, y - 110 * k, x + 140 * k, y - 10 * k, x, y + 90 * k)
        }
    }

    /** Flower head: petals around a centre disc. */
    fun flower(cx: Number, cy: Number, petalR: Number, petals: Int, dist: Number, centerR: Number) {
        for (i in 0 until petals) {
            val a = i * 2f * PI.toFloat() / petals
            circle(cx.toFloat() + dist.toFloat() * cos(a), cy.toFloat() + dist.toFloat() * sin(a), petalR)
        }
        circle(cx, cy, centerR)
    }

    /** Cartoon eye: round white + pupil region. */
    fun eye(cx: Number, cy: Number, r: Number) {
        circle(cx, cy, r)
        circle(cx.toFloat() + r.toFloat() * 0.15f, cy.toFloat() + r.toFloat() * 0.1f, r.toFloat() * 0.5f)
    }

    /** Runs [block] for the left (-1) and right (+1) side. */
    fun both(block: ArtBuilder.(Int) -> Unit) {
        block(-1)
        block(1)
    }
}

fun art(id: String, block: ArtBuilder.() -> Unit): ArtTemplate =
    ArtTemplate(id, ArtBuilder().apply(block).shapes)
