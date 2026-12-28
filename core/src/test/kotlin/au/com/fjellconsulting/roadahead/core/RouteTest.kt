package au.com.fjellconsulting.roadahead.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The loaded route: reading it from the Karoo, and riding it in place of a guess. */
class RouteTest {
    private val o = Pt(-35.30, 149.10)
    private fun east(m: Double) = Geo.offset(o, 90.0, m)
    private fun north(from: Pt, m: Double) = Geo.offset(from, 0.0, m)

    /** Ground that climbs at 5% going east and is level north to south. */
    private val slope = HeightSource { p -> 600.0 + Geo.metres(Pt(p.lat, o.lng), p) * (if (p.lng >= o.lng) 0.05 else -0.05) }

    private fun along(from: Pt, bearing: Double, m: Double) = (0..(m / 50.0).toInt()).map { Geo.offset(from, bearing, it * 50.0) }

    // Reading the route.

    @Test fun decodesGooglesPolyline() {
        // The worked example in Google's description of the format.
        val pts = Polyline.decode("_p~iF~ps|U_ulLnnqC_mqNvxq`@")
        assertEquals(3, pts.size)
        assertEquals(38.5, pts[0].lat, 1e-6); assertEquals(-120.2, pts[0].lng, 1e-6)
        assertEquals(40.7, pts[1].lat, 1e-6); assertEquals(-120.95, pts[1].lng, 1e-6)
        assertEquals(43.252, pts[2].lat, 1e-6); assertEquals(-126.453, pts[2].lng, 1e-6)
    }

    @Test fun aCutOffLineKeepsTheWholePointsOnly() {
        assertEquals(2, Polyline.decode("_p~iF~ps|U_ulLnnqC_mqN").size)
        assertTrue(Polyline.decode("").isEmpty())
    }

    @Test fun measuresTheRouteAndDropsRepeatedPoints() {
        val r = Route(listOf(east(0.0), east(0.0), east(500.0), east(1000.0)), "  Saturday loop ")
        assertEquals(3, r.points.size)
        assertEquals(1000.0, r.lengthM, 0.5)
        assertEquals("Saturday loop", r.name)
        assertNull(Route(along(o, 90.0, 100.0), " ").name)
    }

    @Test fun findsWhereYouAreOnIt() {
        val r = Route(along(o, 90.0, 2000.0))
        assertEquals(700.0, r.locate(north(east(700.0), 10.0), 90.0, 35.0, 50.0)!!, 0.5)
        // Too far off, or heading the other way: not on it.
        assertNull(r.locate(north(east(700.0), 60.0), 90.0, 35.0, 50.0))
        assertNull(r.locate(east(700.0), 270.0, 35.0, 50.0))
    }

    @Test fun cutsTheStretchAhead() {
        val r = Route(along(o, 90.0, 2000.0), "Loop")
        val ahead = r.cut(500.0, 800.0)
        assertEquals(800.0, ahead.lengthM, 0.5)
        assertEquals(End.FAR_ENOUGH, ahead.end)
        assertEquals("Loop", ahead.roadName)
        assertEquals(0.0, Geo.metres(ahead.points.first().pt, east(500.0)), 0.5)
        val last = r.cut(1500.0, 800.0)
        assertEquals(500.0, last.lengthM, 0.5)
        assertEquals(End.ROUTE_ENDS, last.end)
        assertEquals("Route", Route(along(o, 90.0, 100.0)).cut(0.0, 50.0).roadName)
    }

    // Riding it.

    /** Main runs 3 km east from `o`, with Side going north at 600 m: the guess stays on Main. */
    private val side = Road(listOf(east(600.0), north(east(600.0), 1000.0)), name = "Side")
    private fun roads() = RoadList(listOf(Road(along(o, 90.0, 3000.0), name = "Main"), side))

    /** A route east along Main for 600 m, then north up Side for 1,000 m. */
    private fun turningRoute() = Route(along(o, 90.0, 600.0) + along(east(600.0), 0.0, 1000.0).drop(1), "Up Side")

    @Test fun showsTheRouteInsteadOfTheGuess() {
        val t = Tracker(roads(), slope)
        t.route = turningRoute()
        var look: Look = Look.Waiting
        for (m in 0..200 step 10) look = t.update(east(m.toDouble()), null, 2000.0)
        assertTrue(t.onRoute)
        val ahead = (look as Look.Road).ahead
        // 400 m more of Main, which climbs, then Side, which is level: 1,400 m to the route's end.
        assertEquals(1400.0, ahead.lengthM, 1.0)
        assertEquals(End.ROUTE_ENDS, ahead.end)
        assertEquals("Up Side", ahead.roadName)
        assertEquals(20.0, ahead.climbM, 0.5)
        assertNull(ahead.guessFromM)
    }

    @Test fun withNoRouteItStillGuesses() {
        val t = Tracker(roads(), slope)
        var look: Look = Look.Waiting
        for (m in 0..200 step 10) look = t.update(east(m.toDouble()), null, 2000.0)
        assertFalse(t.onRoute)
        assertEquals("Main", (look as Look.Road).ahead.roadName)
        assertEquals(End.FAR_ENOUGH, look.ahead.end)
    }

    @Test fun holdsTheRouteRoundItsTurns() {
        val t = Tracker(roads(), slope)
        t.route = turningRoute()
        for (m in 0..600 step 10) t.update(east(m.toDouble()), null, 2000.0)
        val before = t.predictions
        var look: Look = Look.Waiting
        for (m in 10..500 step 10) look = t.update(north(east(600.0), m.toDouble()), null, 2000.0)
        assertTrue(t.onRoute)
        assertEquals(before, t.predictions)
        assertEquals(500.0, (look as Look.Road).ahead.lengthM, 1.0)
    }

    @Test fun guessesOffTheRouteAndGoesBackToItWhenYouRejoin() {
        val t = Tracker(roads(), slope)
        t.route = turningRoute()
        for (m in 0..600 step 10) t.update(east(m.toDouble()), null, 2000.0)
        // Missed the turn: carried on along Main.
        var look: Look = Look.Waiting
        for (m in 610..800 step 10) look = t.update(east(m.toDouble()), null, 2000.0)
        assertFalse(t.onRoute)
        assertEquals("Main", (look as Look.Road).ahead.roadName)
        // Turned round and came back to the turn, then up Side.
        for (m in 790 downTo 600 step 10) t.update(east(m.toDouble()), null, 2000.0)
        for (m in 10..100 step 10) look = t.update(north(east(600.0), m.toDouble()), null, 2000.0)
        assertTrue(t.onRoute)
        assertEquals("Up Side", (look as Look.Road).ahead.roadName)
        assertEquals(900.0, look.ahead.lengthM, 1.0)
    }

    @Test fun takesTheWayBackOnAnOutAndBack() {
        // Out 1,000 m east along Main and back the same way.
        val out = along(o, 90.0, 1000.0)
        val t = Tracker(roads(), slope)
        t.route = Route(out + out.asReversed().drop(1), "Out and back")
        var look: Look = Look.Waiting
        for (m in 0..400 step 10) look = t.update(east(m.toDouble()), null, 2000.0)
        // The picture runs to the turn and back home: up, then down the same hill.
        assertEquals(1600.0, (look as Look.Road).ahead.lengthM, 1.0)
        assertEquals(End.ROUTE_ENDS, look.ahead.end)
        assertTrue(look.ahead.averageToTopPct() > 4.0)
        for (m in 410..1000 step 10) t.update(east(m.toDouble()), null, 2000.0)
        for (m in 990 downTo 500 step 10) look = t.update(east(m.toDouble()), null, 2000.0)
        assertTrue(t.onRoute)
        // Heading home: 500 m left, all downhill.
        assertEquals(500.0, (look as Look.Road).ahead.lengthM, 1.0)
        assertEquals(End.ROUTE_ENDS, look.ahead.end)
        assertEquals(0.0, look.ahead.climbM, 0.5)
    }

    @Test fun onASecondLapItShowsTheLapYouAreOn() {
        // A 2,400 m circuit ridden twice: the same spot comes up at 500 m and at 2,900 m.
        val se = east(1000.0)
        val ne = north(se, 200.0)
        val nw = north(o, 200.0)
        val lap = along(o, 90.0, 1000.0) + along(se, 0.0, 200.0).drop(1) + along(ne, 270.0, 1000.0).drop(1) + along(nw, 180.0, 200.0).drop(1)
        val r = Route(lap + lap.drop(1), "Two laps")
        assertEquals(4800.0, r.lengthM, 1.0)
        assertEquals(500.0, r.locate(east(500.0), 90.0, 35.0, 50.0)!!, 1.0)
        assertEquals(2900.0, r.locate(east(500.0), 90.0, 35.0, 50.0, lastM = 2850.0)!!, 1.0)
    }

    @Test fun aRouteRiddenEndToEndRunsOutAtItsEnd() {
        val t = Tracker(roads(), slope)
        t.route = Route(along(o, 90.0, 1500.0))
        val shown = ArrayList<Double>()
        for (m in 0..1500 step 10) (t.update(east(m.toDouble()), null, 2000.0) as? Look.Road)?.let { shown += it.ahead.lengthM }
        // Always to the route's end, never further.
        assertEquals(1500.0 - 10.0, shown.first(), 1.0)
        assertTrue(shown.zipWithNext().all { (a, b) -> b <= a + 0.5 })
    }

    @Test fun aLongRouteIsCutAsYouGo() {
        val t = Tracker(RoadList(listOf(Road(along(o, 90.0, 9000.0), name = "Main"))), slope)
        t.route = Route(along(o, 90.0, 9000.0))
        val shown = ArrayList<Double>()
        for (m in 0..5000 step 10) (t.update(east(m.toDouble()), null, 2000.0) as? Look.Road)?.let { shown += it.ahead.lengthM }
        assertTrue(t.predictions > 1)
        assertTrue("shortest ${shown.min()}", shown.all { it >= 1999.0 })
    }

    @Test fun blocksKeepTheirColoursFromOneStretchOfRouteToTheNext() {
        val t = Tracker(RoadList(emptyList()), slope)
        t.route = Route(along(o, 90.0, 9000.0))
        val grades = HashMap<Long, MutableSet<Long>>()
        for (m in 0..5000 step 5) {
            val look = t.update(east(m.toDouble()), null, 2000.0) as? Look.Road ?: continue
            for (b in look.ahead.colourBlocks.drop(1)) grades.getOrPut(Math.round(t.alongM + b.fromM)) { HashSet() } += Math.round(b.gradePct * 100)
        }
        assertTrue(t.predictions > 1)
        assertTrue(grades.values.all { it.size == 1 })
    }

    @Test fun clearingTheRouteGoesBackToGuessing() {
        val t = Tracker(roads(), slope)
        t.route = turningRoute()
        for (m in 0..200 step 10) t.update(east(m.toDouble()), null, 2000.0)
        assertTrue(t.onRoute)
        t.route = null
        val look = t.update(east(210.0), null, 2000.0)
        assertFalse(t.onRoute)
        assertEquals("Main", (look as Look.Road).ahead.roadName)
    }

    @Test fun aDeskDemoFindsTheRouteAfterAJump() {
        // As the demo does: somewhere else first, then three fixes 12 m apart on the route.
        val t = Tracker(roads(), slope)
        t.route = turningRoute()
        for (m in 0..100 step 10) t.update(north(east(2000.0), m.toDouble()), null, 2000.0)
        t.restart()
        var look: Look = Look.Waiting
        for (m in listOf(176.0, 188.0, 200.0)) look = t.update(east(m), null, 2000.0)
        assertTrue(t.onRoute)
        assertEquals("Up Side", (look as Look.Road).ahead.roadName)
    }

    @Test fun aRouteWithNoRoadMapStillDraws() {
        // The route carries its own line, so a gap in the Karoo's map doesn't stop it.
        val t = Tracker(RoadList(emptyList()), slope)
        t.route = Route(along(o, 90.0, 3000.0))
        var look: Look = Look.Waiting
        for (m in 0..100 step 10) look = t.update(east(m.toDouble()), null, 2000.0)
        assertEquals(2000.0, (look as Look.Road).ahead.lengthM, 1.0)
    }

    @Test fun saysWhereTheRouteEnds() {
        val ahead = Ahead(25.0, DoubleArray(17) { 600.0 + it }, 400.0, 2000.0, End.ROUTE_ENDS, "Loop")
        val texts = FieldPainter.paint(Look.Road(ahead), 480, 150, FieldSettings()).shapes.filterIsInstance<Label>().map { l -> l.runs.joinToString("") { it.text } }
        assertTrue(texts.toString(), texts.any { it.startsWith("route ends") })
    }
}
