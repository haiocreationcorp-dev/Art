package com.tinypalette.app.data.vector

import android.graphics.Matrix
import android.graphics.Path
import android.graphics.RectF

/** Converts platform-independent [Op]s into an android [Path] in art units (1000 x 750). */
fun List<Op>.toAndroidPath(into: Path = Path()): Path {
    val tmp = Path()
    val m = Matrix()
    val r = RectF()
    for (op in this) {
        when (op) {
            is Op.Move -> into.moveTo(op.x, op.y)
            is Op.Line -> into.lineTo(op.x, op.y)
            is Op.Quad -> into.quadTo(op.cx, op.cy, op.x, op.y)
            is Op.Cubic -> into.cubicTo(op.c1x, op.c1y, op.c2x, op.c2y, op.x, op.y)
            is Op.Oval -> {
                r.set(op.cx - op.rx, op.cy - op.ry, op.cx + op.rx, op.cy + op.ry)
                tmp.rewind()
                tmp.addOval(r, Path.Direction.CW)
                if (op.rot != 0f) {
                    m.setRotate(op.rot, op.cx, op.cy)
                    tmp.transform(m)
                }
                into.addPath(tmp)
            }
            Op.Close -> into.close()
        }
    }
    return into
}
