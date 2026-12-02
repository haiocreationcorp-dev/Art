package com.tinypalette.app.data

/** Where the child was when the app last closed (SPEC R-2). */
data class ResumeTarget(val kind: Kind, val levelId: Int = 0) {
    enum class Kind { MAP, PICTURE, DOODLE }

    companion object {
        val Map = ResumeTarget(Kind.MAP)
        val Doodle = ResumeTarget(Kind.DOODLE)
        fun picture(id: Int) = ResumeTarget(Kind.PICTURE, id)
    }
}

/** Tiny, defensive text format: "map", "doodle" or "picture:<id>". Anything odd falls back to the map. */
object ResumeCodec {
    fun encode(target: ResumeTarget): String = when (target.kind) {
        ResumeTarget.Kind.MAP -> "map"
        ResumeTarget.Kind.DOODLE -> "doodle"
        ResumeTarget.Kind.PICTURE -> "picture:${target.levelId}"
    }

    fun decode(raw: String?, isPictureOpen: (Int) -> Boolean): ResumeTarget {
        val text = raw?.trim()?.lowercase() ?: return ResumeTarget.Map
        if (text == "doodle") return ResumeTarget.Doodle
        if (text.startsWith("picture:")) {
            val id = text.removePrefix("picture:").toIntOrNull() ?: return ResumeTarget.Map
            return if (id > 0 && isPictureOpen(id)) ResumeTarget.picture(id) else ResumeTarget.Map
        }
        return ResumeTarget.Map
    }
}
