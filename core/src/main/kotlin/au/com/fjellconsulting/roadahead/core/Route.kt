package au.com.fjellconsulting.roadahead.core

/**
 * The Karoo hands an extension the loaded route as an encoded polyline: Google's format, five
 * decimal places. This turns it back into points.
 */
object Polyline {
    fun decode(encoded: String, precision: Int = 5): List<Pt> {
        val factor = Math.pow(10.0, precision.toDouble())
        val out = ArrayList<Pt>()
        var i = 0
        var lat = 0L
        var lng = 0L
        fun next(): Long? {
            var result = 0L
            var shift = 0
            while (true) {
                if (i >= encoded.length) return null
                val b = encoded[i++].code - 63
                result = result or ((b and 0x1f).toLong() shl shift)
                shift += 5
                if (b < 0x20) break
            }
            return if (result and 1L != 0L) (result shr 1).inv() else result shr 1
        }
        while (i < encoded.length) {
            lat += next() ?: break
            lng += next() ?: break
            out += Pt(lat / factor, lng / factor)
        }
        return out
    }
}

/**
 * A route the rider has loaded on the Karoo. While they ride it, the picture shows the route
 * instead of a guess. Off it, the guessing takes over again until they rejoin it.
 */
class Route(points: List<Pt>, name: String? = null) {
    /** Each point with its distance from the start. Repeated points are dropped. */
    val points: List<PathPoint>
    val name: String? = name?.trim()?.takeIf { it.isNotEmpty() }

    init {
        val out = ArrayList<PathPoint>()
        var d = 0.0
        for (p in points) {
            val last = out.lastOrNull()
            if (last != null) {
                val step = Geo.metres(last.pt, p)
                if (step < 0.01) continue
                d += step
            }
            out += PathPoint(p, d, false)
        }
        this.points = out
    }

    val lengthM: Double get() = points.lastOrNull()?.distM ?: 0.0

    /**
     * How far along the route you are, or null when you aren't on it: further than `radiusM`
     * from it, or heading more than `maxAngle` away from the way it runs.
     *
     * A route can pass the same spot more than once: an out-and-back the other way, which the
     * heading rules out, or a lap the same way. Of the stretches you could be on, it takes the
     * first at or past [lastM], where you were on the route last; with nothing known yet, the
     * first from the start.
     */
    fun locate(p: Pt, heading: Double, radiusM: Double, maxAngle: Double, lastM: Double? = null): Double? {
        // Each run of neighbouring segments near you is one stretch, at its closest point.
        val stretches = ArrayList<Pair<Double, Double>>() // along, offM
        var bestAlong = 0.0
        var bestOff = Double.MAX_VALUE
        var inRun = false
        for (i in 0 until points.size - 1) {
            val a = points[i]
            val b = points[i + 1]
            val land = Geo.land(p, a.pt, b.pt)
            val fits = land.offM <= radiusM && Geo.turn(heading, Geo.bearing(a.pt, b.pt)) <= maxAngle
            if (fits) {
                val along = a.distM + (b.distM - a.distM) * land.t
                if (!inRun || land.offM < bestOff) {
                    bestOff = land.offM
                    bestAlong = along
                }
                inRun = true
            } else if (inRun) {
                stretches += bestAlong to bestOff
                inRun = false
                bestOff = Double.MAX_VALUE
            }
        }
        if (inRun) stretches += bestAlong to bestOff
        if (stretches.isEmpty()) return null
        val from = (lastM ?: 0.0) - BACK_M
        return (stretches.firstOrNull { it.first >= from } ?: stretches.first()).first
    }

    /**
     * The route from [fromM] on, [lengthM] of it or to its end, as a road the tracker can hold.
     * It ends [End.ROUTE_ENDS] when it reaches the end of the route.
     */
    fun cut(fromM: Double, lengthM: Double): Path {
        val start = fromM.coerceIn(0.0, this.lengthM)
        val stop = minOf(start + lengthM, this.lengthM)
        val out = ArrayList<PathPoint>()
        out += PathPoint(at(start), 0.0, false)
        for (pt in points) {
            if (pt.distM <= start + 0.01) continue
            if (pt.distM >= stop - 0.01) break
            out += PathPoint(pt.pt, pt.distM - start, false)
        }
        out += PathPoint(at(stop), stop - start, false)
        val end = if (stop >= this.lengthM - 0.5) End.ROUTE_ENDS else End.FAR_ENOUGH
        return Path(out, end, name ?: "Route", "route")
    }

    private fun at(distM: Double): Pt {
        if (distM <= 0.0) return points.first().pt
        for (i in 1 until points.size) {
            val b = points[i]
            if (b.distM >= distM) {
                val a = points[i - 1]
                return Geo.between(a.pt, b.pt, (distM - a.distM) / (b.distM - a.distM))
            }
        }
        return points.last().pt
    }

    private companion object {
        /** A fix can land a little behind where you were last, from GPS wobble. */
        const val BACK_M = 200.0
    }
}

/** What the field shows with a route loaded on the Karoo. */
enum class WithRoute(val label: String) {
    SHOW("Show the route"),
    GUESS("Keep guessing, as with no route"),
}
