package au.com.fjellconsulting.roadahead

import android.Manifest
import android.content.pm.PackageManager
import android.os.Environment
import android.os.SystemClock
import android.util.Log
import au.com.fjellconsulting.roadahead.core.End
import au.com.fjellconsulting.roadahead.core.Geo
import au.com.fjellconsulting.roadahead.core.HgtFolder
import au.com.fjellconsulting.roadahead.core.Look
import au.com.fjellconsulting.roadahead.core.MapRoads
import au.com.fjellconsulting.roadahead.core.Polyline
import au.com.fjellconsulting.roadahead.core.Pt
import au.com.fjellconsulting.roadahead.core.Route
import au.com.fjellconsulting.roadahead.core.Tracker
import au.com.fjellconsulting.roadahead.core.WithRoute
import io.hammerhead.karooext.models.OnNavigationState
import io.hammerhead.karooext.models.OnLocationChanged
import io.hammerhead.karooext.models.UserProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.Executors

/**
 * Runs the prediction on the Karoo. Every GPS fix goes to the tracker, and what the field should
 * show comes out as [look]. It runs for as long as the app's process does, with or without the
 * field on screen.
 *
 * All of the work happens on one background thread, because reading a map tile off storage is
 * too slow for the main thread, and because the tracker's state wants a single writer.
 */
class Engine(private val app: RoadAheadApp) {
    private class Fix(val pt: Pt, val orientation: Double?)

    private val worker = Executors.newSingleThreadExecutor { Thread(it, "road-ahead").apply { isDaemon = true } }.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + worker)
    // Only the newest fix matters. If the worker is busy reading a map tile, older ones are dropped.
    private val fixes = Channel<Fix>(Channel.CONFLATED)

    val heightsDir: File = File(app.filesDir, "heights").apply { mkdirs() }
    private val heights = HgtFolder(heightsDir)
    private var roads: MapRoads? = null
    private var tracker: Tracker? = null
    private var last: Fix? = null
    private var demoUntilMs = 0L

    /** The route loaded on the Karoo, whatever the setting, and what it was made from. */
    @Volatile private var loaded: Route? = null
    private var loadedKey: String? = null

    private val shown = MutableStateFlow<Look>(Look.Waiting)

    /** What the field should show right now. */
    val look: StateFlow<Look> = shown

    /** Whether the rider's Karoo is set to miles and feet. */
    @Volatile var imperial = false
        private set

    /** The map files found on the Karoo. Empty until the rider allows access. */
    @Volatile var mapFiles: List<String> = emptyList()
        private set

    /** Where the last fix was, for the status screen. */
    @Volatile var lastAt: Pt? = null
        private set

    /** Why the last new prediction was made, and how many there have been. For the status screen. */
    @Volatile var lastWhy: String = ""
        private set

    /** The Karoo keeps its maps in a folder that only the storage permission's group can read. */
    val mapsAllowed: Boolean
        get() = app.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED

    fun start() {
        scope.launch {
            openMaps()
            for (fix in fixes) if (SystemClock.elapsedRealtime() >= demoUntilMs) take(fix)
        }
        app.karoo.addConsumer { event: OnLocationChanged ->
            fixes.trySend(Fix(Pt(event.lat, event.lng), event.orientation))
        }
        app.karoo.addConsumer { profile: UserProfile ->
            imperial = profile.preferredUnit.distance == UserProfile.PreferredUnit.UnitType.IMPERIAL
            again()
        }
        app.karoo.addConsumer { event: OnNavigationState ->
            scope.launch { navigation(event.state) }
        }
        app.prefs.listen { again() }
    }

    /** Work the picture out again from the last fix: a setting changed. */
    fun again() {
        scope.launch {
            useRoute()
            last?.let { take(it) }
        }
    }

    /**
     * A route was loaded, changed or cleared on the Karoo. The Karoo sends its navigation state
     * again as you ride, so a route is only read again when its line changes. A route ridden in
     * reverse comes as the forward line with a flag, and is turned round here.
     */
    private fun navigation(state: OnNavigationState.NavigationState) {
        val key = when (state) {
            is OnNavigationState.NavigationState.NavigatingRoute -> "route ${state.reversed} ${state.routePolyline}"
            is OnNavigationState.NavigationState.NavigatingToDestination -> "to ${state.polyline}"
            else -> null
        }
        if (key == loadedKey) return
        loadedKey = key
        loaded = when (state) {
            is OnNavigationState.NavigationState.NavigatingRoute -> state.routePolyline?.let { line ->
                val pts = Polyline.decode(line)
                Route(if (state.reversed) pts.asReversed() else pts, state.name)
            }
            is OnNavigationState.NavigationState.NavigatingToDestination -> state.polyline?.let { Route(Polyline.decode(it), null) }
            else -> null
        }?.takeIf { it.points.size >= 2 }
        Log.i(TAG, loaded?.let { "route loaded: ${it.name ?: "no name"}, %.1f km, ${it.points.size} points".format(it.lengthM / 1000.0) } ?: "no route loaded")
        useRoute()
        last?.let { take(it) }
    }

    /** Hand the tracker the loaded route, unless the rider has asked to keep guessing. */
    private fun useRoute() {
        tracker?.route = if (app.prefs.withRoute == WithRoute.SHOW) loaded else null
    }

    /** Whether a route is loaded on the Karoo, and whether the field is following it. For the status screen. */
    val routeStatus: String
        get() = when {
            loaded == null -> "No route loaded."
            app.prefs.withRoute == WithRoute.GUESS -> "Route loaded, set to keep guessing."
            tracker?.onRoute == true -> "Following the loaded route."
            else -> "Route loaded. You're not on it, so it's guessing."
        }

    /** Look for map files again: the rider has just allowed access. */
    fun reopenMaps() {
        scope.launch {
            openMaps()
            last?.let { take(it) }
        }
    }

    /** An elevation file arrived or was deleted. */
    fun heightsChanged() {
        scope.launch {
            heights.refresh()
            tracker?.forget()
            last?.let { take(it) }
        }
    }

    /**
     * Put the Karoo somewhere, heading somewhere, for a minute: a check at the desk that needs no
     * ride. Real fixes are ignored until the minute is up.
     */
    fun demo(lat: Double, lng: Double, course: Double) {
        scope.launch {
            demoUntilMs = SystemClock.elapsedRealtime() + 60_000L
            tracker?.restart()
            val at = Pt(lat, lng)
            // Two fixes a few metres apart are what tell the tracker which way it's heading.
            take(Fix(Geo.offset(at, course + 180.0, 24.0), null))
            take(Fix(Geo.offset(at, course + 180.0, 12.0), null))
            take(Fix(at, null))
            Log.i(TAG, "demo at $lat,$lng heading $course: ${describe(shown.value)}")
        }
    }

    private fun openMaps() {
        roads?.close()
        roads = null
        tracker = null
        mapFiles = emptyList()
        if (!mapsAllowed) {
            Log.i(TAG, "no access to the map folder yet")
            return
        }
        val dir = File(File(Environment.getExternalStorageDirectory(), "offline"), "maps")
        val files = dir.listFiles { f -> f.isFile && f.extension.equals("map", ignoreCase = true) }?.toList().orEmpty()
        if (files.isEmpty()) {
            Log.w(TAG, "no map files in $dir")
            return
        }
        // 24 map tiles is about 50 km of riding in hand, and a few megabytes of roads.
        val opened = MapRoads(files, keep = 24)
        roads = opened
        mapFiles = opened.fileNames
        tracker = Tracker(opened, heights)
        useRoute()
        Log.i(TAG, "opened ${opened.fileCount} of ${files.size} map files")
    }

    private fun take(fix: Fix) {
        last = fix
        lastAt = fix.pt
        val t = tracker
        val before = t?.predictions
        val look = if (t == null) Look.NoMap else runCatching {
            t.junction = app.prefs.junction
            t.update(fix.pt, fix.orientation, app.prefs.wantKm * 1000.0, app.prefs.behind.behindM(app.prefs.wantKm * 1000.0))
        }.getOrElse {
            Log.w(TAG, "the prediction failed", it)
            Look.NoRoad
        }
        if (t != null && t.predictions != before) {
            lastWhy = "${t.predictions}: ${t.why}"
            Log.i(TAG, "prediction ${t.predictions} (${t.why}): ${describe(look)}")
        }
        shown.value = look
        app.download.consider(fix.pt)
    }

    /** One line saying what a look is, for the log and the status screen. */
    fun describe(look: Look): String = when (look) {
        is Look.Road -> look.ahead.let {
            val stop = when (it.end) {
                End.FAR_ENOUGH -> "the road carries on past that"
                End.TURN -> "then a junction"
                End.ROAD_ENDS -> "then the road ends"
                End.LOOP -> "then it comes back round"
                End.NO_MAP -> "then the map ends"
                End.NO_HEIGHTS -> "then the elevation files end"
                End.ROUTE_ENDS -> "then the route ends"
            }
            val guess = it.guessFromM?.let { g -> ", a guess past the junction in %.0f m".format(g) } ?: ""
            "%s, %.0f m of %.0f m shown, %.0f m of climbing, %.0f%% average to the top, %s%s".format(it.roadName ?: "a road with no name", it.lengthM, it.wantM, it.climbM, it.averageToTopPct(), stop, guess)
        }
        Look.Waiting -> "waiting for you to move"
        Look.NoRoad -> "no mapped road nearby"
        Look.NoMap -> "no map for this spot"
        is Look.NoHeights -> "no elevation file here (${look.file})"
    }

    companion object {
        const val TAG = "RoadAhead"
    }
}
