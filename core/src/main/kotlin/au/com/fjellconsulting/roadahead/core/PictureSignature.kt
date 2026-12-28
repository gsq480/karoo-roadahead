package au.com.fjellconsulting.roadahead.core

import kotlin.math.roundToInt

/**
 * A number that changes only when the picture would look different on the Karoo's screen.
 *
 * Positions round to whole pixels, so a line that moves a fraction of a pixel counts as the same
 * picture. The field compares it with the last picture sent and skips the redraw when it matches,
 * which saves drawing a bitmap and sending it to the Karoo while nothing on screen changes:
 * stopped at lights, or a grade and height that read the same as a second ago.
 */
fun Picture.signature(): Long = sign(words = true, profile = true)

/**
 * The same, for the words and numbers alone. When only the profile has moved, the field redraws
 * less often, because the profile slides a pixel or two a second and nobody reads that change.
 */
fun Picture.wordsSignature(): Long = sign(words = true, profile = false)

private fun Picture.sign(words: Boolean, profile: Boolean): Long {
    var s = 17L
    fun add(v: Long) { s = s * 1_000_003L + v }
    fun add(v: Int) = add(v.toLong())
    fun add(v: Float) = add(v.roundToInt())
    fun add(text: String) = add(text.hashCode())

    add(w)
    add(h)
    for (shape in shapes) {
        when (shape) {
            is Fill -> if (profile) {
                add(1); add(shape.argb); add(shape.xs.size)
                for (i in shape.xs.indices) { add(shape.xs[i]); add(shape.ys[i]) }
            }
            is Stroke -> if (profile) {
                add(2); add(shape.argb); add(shape.width); add(if (shape.dashed) 1 else 0); add(shape.xs.size)
                for (i in shape.xs.indices) { add(shape.xs[i]); add(shape.ys[i]) }
            }
            is Dot -> if (profile) {
                add(3); add(shape.argb); add(shape.x); add(shape.y); add(shape.r)
            }
            is Label -> if (words) {
                // A label that slides with the profile moves with it, so its place counts as profile.
                add(4); if (profile) { add(shape.x); add(shape.y) }; add(shape.align.ordinal); add(shape.panel ?: 0)
                add(shape.runs.size)
                for (run in shape.runs) { add(run.text); add(run.size); add(run.argb); add(if (run.bold) 1 else 0) }
            }
        }
    }
    return s
}
