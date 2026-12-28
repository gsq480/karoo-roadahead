# Road Ahead

A Hammerhead Karoo extension with one ride field, **Road ahead**: the elevation profile of the
road in front of you. With no route loaded, it guesses the road ahead from the one you're on, as
Wahoo's route-less Summit view does. With a route loaded, it shows the route. It runs entirely on
the Karoo: no phone, no server, no account.

![The Road ahead field at four sizes, and what it shows before you move or with no elevation file](docs/field.png)

This is version 0.6.0, a beta. It has been ridden on a Karoo 3 and tested against recorded
rides. Route following has been checked on a Karoo 3 at the desk with a real route, not yet on a
ride. It has not been tested on a Karoo 2. If it gets a road wrong, open an issue and say where.

The page for riders, with pictures and a straight install button: https://karoo-roadahead.pages.dev

Road Ahead is free. If it's useful to you, you can [leave a tip](https://ko-fi.com/glen840924).

## What the field shows

- The profile of the road ahead, coloured by grade in blocks, with you at the left edge. The
  colours match the Karoo's own climb colours. Downhill is grey. Each block is fixed to the
  road, so it keeps its colour as you ride up to it and through it.
- Up to four numbers, in the order you pick: the distance shown, the climbing inside it, the
  average grade to the highest point ahead, the steepest pitch, and the Karoo's own current grade
  and elevation.
- The name of the road it is following.
- If you want it, the road you've just ridden, in dark grey to the left of you.
- At a T-junction or a fork it carries on along the likeliest road, or turns left or right first
  if you set it to, so the field always shows the distance you asked for. Past the first guess
  the profile is dimmer, with a tick on the line where the guessing starts. It goes round a
  roundabout and out the likeliest exit. Turn off the road shown and it redraws within a couple
  of seconds.
- The Karoo's map has no service roads, so a slip lane, or a stretch of road mapped as one, is
  missing. Where the road it picks at a junction stops within 35 m, it goes back and takes
  another road from that junction, as a guess.
- On a circuit street it shows the whole lap, however far round you are.
- The Karoo's map doesn't say which roads are roundabouts, so it knows one by its shape: a small
  circle. A roundabout mapped in several pieces, one between each pair of roads that meet it,
  counts too.
- The graph fills the tile, so small rises are easy to see. A flat road still runs through the
  middle, a climb starts low and a descent starts high.
- On a half-width tile it is the graph alone, unless you ask for words on every tile.
- With a route loaded, or while the Karoo navigates you to a place, it shows the route in place of
  a guess, with the route's name, and says **route ends** where the route finishes. Leave the
  route and it guesses again; rejoin it and it goes back to the route. Out-and-backs, laps and
  routes ridden in reverse all work. To keep guessing with a route loaded, change **With a route
  loaded**.

Tap the field to step between 2, 5 and 10 km. It works before you press start.

## Install

**On a Karoo 3:**

1. On your phone, open the [latest release](https://github.com/gsq480/karoo-roadahead/releases/latest).
2. Press and hold `roadahead.apk`, choose **Share**, then the Hammerhead app.
3. On the Karoo, tap **Install**.

**On a Karoo 2:** download `roadahead.apk` and run `adb install roadahead.apk` over a cable.

To update, press and hold the app's icon on the Karoo and tap **Update**.

## Set it up

1. Open **Road Ahead** and tap **Allow map access**, then **Allow**. The app closes when you
   allow it, so open it again.
2. Leave the Karoo on Wi-Fi for a minute or two, somewhere it can find GPS (outside, or by a
   window). It fetches the elevation file for where it is, and for anywhere within 30 km. One
   file is about 12 MB. The first fetch needs a GPS fix; after that the Karoo remembers where it
   last was, so it fetches indoors too. The Karoo turns Wi-Fi off on a ride, so do this at home,
   or where you're staying when you travel.
3. Add the field to a ride page: **Profiles**, your profile, **Data Pages**, a page, **Add
   Field**, **ROAD AHEAD**, **Road ahead**.
4. Before a trip, type where you're going under **Going somewhere?** and tap **Fetch for this
   place**, on Wi-Fi. Otherwise the field says **No elevation here** and names the file it needs.

The field says **Start riding** until you have moved about 8 m. With no elevation file for where
you are, it says so and draws nothing.

## Settings

The app's screen shows the field as it looks right now, at full and half width, what it has
found, and every setting:

- The distances a tap steps through: any of 1, 2, 5, 10 and 20 km.
- Words and numbers on the field: always, only on full-width tiles, or never.
- Text size: large or small. Large leaves the road name off a tile of ordinary height, to keep the graph tall.
- At a junction: carry on along the likeliest road; carry on turning left if you can, then
  straight on, then right; the same turning right first; or stop the picture there. This only
  matters where the road you're on doesn't carry on by name or straight ahead.
- With a route loaded: show the route (the default), or keep guessing as if no route were loaded.
- The colours: the Karoo's or Wahoo's.
- The numbers on the field: four slots, left to right. Each holds one of the distance shown,
  climbing ahead, average grade to the top, steepest pitch, current grade and current elevation,
  or None. Current grade and elevation are the Karoo's own readings, the same as its Grade and
  Elevation fields. The average runs from you to the highest point ahead, or down to the lowest
  when the road only drops. If the numbers don't fit a tile, they shrink, then drop off in this
  order: distance, current elevation, climbing, current grade, average.
- Graph height: fill the tile, or true to the slope, which keeps gentle roads looking gentle.
- The road behind you: off, a fifth of the field or a third.
- How far around you to fetch elevation: 10, 30 or 60 km.
- The elevation files held, each with **Delete**, and **Fetch now**.
- **Going somewhere?**: type a town and fetch its elevation files before you travel.

Units follow the Karoo's rider profile.

## What it doesn't do well

- It predicts one road. Past a junction it is a guess: the road with the same name, otherwise
  the smallest turn, or the side you picked. Turn the other way and the picture jumps. Load a route when you need to be
  sure: the field then shows the route.
- Off a loaded route it guesses the road you're on. It doesn't follow the Karoo's line back to
  the route.
- Set to stop at junctions, in suburbs the profile is often shorter than the distance you asked
  for.
- A road that carries on only as a service road, into a car park or a driveway, still ends
  where the Karoo's map ends it.
- The elevation grid is 30 m. Off-road, under heavy tree cover and in cuttings, expect the
  shape to be right and the pitch numbers to be soft.
- It doesn't detect climbs or send alerts. The Karoo's Climber does both with no route.
- Its battery use hasn't been measured. Since 0.6.0 it only redraws when the picture changes, and
  every 2 seconds when only the graph has moved.

Against nine recorded rides (454 km), the predicted heights sat a median 1.5 to 3.0 m from the
altitude the ride recorded. Carrying on through junctions, the field showed the full 2 km 88% of
the time on average, against 45% when it stops at them. The full 2 km was shown and was the road
then ridden 29% of the time, against 24%. The price is that less of what is shown turns out
right: 58% of the picture on average, against 74%. On the Karoo's own map, which has no service
roads, it showed the full 2 km 89% of the time.

## How it works

1. **Find the road** (`core/.../RoadSnap.kt`). Each GPS fix snaps to the nearest mapped road or
   path that runs the way you're heading. A footpath or driveway loses to a road beside it.
2. **Follow the road** (`core/.../RoadFollow.kt`). At the end of a mapped piece it carries on
   along the piece with the same name, otherwise the one that runs straightest (within 30
   degrees), otherwise round a bend where nothing else meets the road. Anything else is a
   junction. There it guesses (the same name, otherwise the smallest turn, or the leftmost or
   rightmost way on if the rider picked that) and notes where, or stops if the rider set it to.
   A roundabout takes the exit with your road's name, otherwise the one that best carries on the
   way you came in, and never the road you came in on. Where the road it took at a junction
   stops on the map within 35 m, it goes back to the junction and guesses another road there,
   even a sharp turn. A circuit is drawn one full lap.
3. **Read the heights** (`core/.../Heights.kt`, `Profile.kt`). It samples a 30 m elevation grid
   every 25 m along that road, smooths it, and draws a straight line across bridges and tunnels.
4. **Keep it going** (`core/.../Tracker.kt`). The prediction holds while you stay on it, and a new
   one is worked out when you leave it. Nothing is worked out while you're stopped. The coloured
   blocks sit at fixed places along the road, and each keeps the grade it was given until you
   turn onto another road or change the distance shown.
5. **Ride the route** (`core/.../Route.kt`). The Karoo hands over a loaded route as an encoded line.
   While you're within reach of it and heading its way, the road in hand is the route itself, cut
   off a stretch at a time as you ride it. Off it, the guessing takes over, and it looks for the
   route again every 25 m. Where a route passes the same spot twice, it takes the stretch after
   where you were last.
6. **Draw only what changed** (`core/.../PictureSignature.kt`). A picture that would look the same
   on screen isn't drawn or sent to the Karoo again. When only the graph has moved, the field
   redraws every 2 seconds; words and numbers still update every second.

Most numbers those rules turn on are in `core/.../Rules.kt`.

The roads come from the Karoo's own offline maps, which are Mapsforge files in
`/sdcard/offline/maps`. Only the storage permission opens that folder, so the app targets
Android API 28, where the ordinary prompt can still grant it. Nothing is written there. If the
prompt doesn't appear, grant it over a cable:

```
adb shell pm grant au.com.fjellconsulting.roadahead android.permission.WRITE_EXTERNAL_STORAGE
adb shell pm grant au.com.fjellconsulting.roadahead android.permission.READ_EXTERNAL_STORAGE
```

The elevation comes from Terrain Tiles on AWS Open Data, one file for each degree square.

## Build it yourself

### Layout

- `core/` is the engine. Plain Kotlin, no Android, so it runs and tests on a computer. It also
  holds the reader for the Karoo's map files (`MapRoads.kt`) and the drawing (`Picture.kt`), which
  decides every shape and colour so the Karoo and the computer draw the same picture.
- `app/` is the Karoo extension: the field, the Wi-Fi elevation fetch and the settings screen.
- `replay/` runs a recorded ride through the engine on a computer and scores it.
- `fixtures/` and `out/` are not in git: test data and the replay tool's output.

### Build and test

You need JDK 17 and the Android SDK.

```
./gradlew :core:test
./gradlew :replay:installDist
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

A debug build won't install over the published app, because the published app is signed with a
different key. Uninstall that first.

### Check it at the desk

```
adb shell am start -n au.com.fjellconsulting.roadahead/.SettingsActivity --activity-clear-top --ez demo true --ef lat -35.3272 --ef lng 149.0192 --ef course 330
adb shell am start -n au.com.fjellconsulting.roadahead/.SettingsActivity --activity-clear-top --ez fetch true
adb logcat -s RoadAhead
```

The first command puts the Karoo at the foot of Mount Stromlo Road in Canberra for a minute,
heading up. Use a point and a heading on a road in a map your Karoo holds. The second fetches
elevation files now. The third shows the maps opened, the files fetched and each new prediction.

### Check a map file

```
./replay/build/install/replay/bin/replay map fixtures/some.map -35.3272 149.0192 330
```

It prints the file's version and zoom levels, which tags its roads carry, whether pieces stop at
the map tile's edge, how many roundabouts it finds, and where the engine goes from that point. A
`.map` file also works as the road file of a replay, in place of the text extract.

### Replay a ride

```
./replay/build/install/replay/bin/replay fixtures/roads.tsv fixtures fixtures/ride.csv
```

Arguments: the road file, the folder that holds the `.hgt` elevation files, and the ride. Options:

- `--want 5000` asks for 5 km ahead in place of 2 km.
- `--cut` chops the roads into map tiles first, the way the Karoo's map files hand them over.
  The scores must not change.
- `--junction left` replays the left-first choice at junctions. It also takes `right`, `stop`
  and `likeliest`, the default. `--stop` is the same as `--junction stop`.
- `--trace` lists every new prediction and every miss.
- `--png 58` draws what the field shows at fix 58, at four field sizes, to `out/field-58.png`.
- `--dump 319` writes the predicted road and the ride after fix 319 to `out/dump-319.txt`.
- `--moments out/m.json` writes a sample of what the field would have shown.

It reports how often the picture was the road then ridden, who turned when it wasn't, how far
the predicted heights sat from the ride's own altitude, and how often a stretch of road changed
colour while it was in view.

### Test data

All of it lives in `fixtures/`, which git ignores.

- **Elevation:** a `.hgt` file from Terrain Tiles on AWS Open Data, named by its south-west
  corner. For example, `curl -O https://elevation-tiles-prod.s3.amazonaws.com/skadi/S36/S36E149.hgt.gz`,
  then `gunzip`.
- **Roads:** a text file made from an Overpass API query for every `highway` way in a box
  (`out tags geom`). One road a line, tab-separated: kind, name, ref, flags (`o` one-way, `r`
  roundabout, `b` bridge, `t` tunnel), then the points as `lat,lng` pairs with spaces between.
  Overpass answers 406 without a `User-Agent` header.
- **A map in the Karoo's format:** any file from `download.mapsforge.org/maps/v5/`.
- **Rides:** a CSV with no header: `time_s,lat,lng,altitude_m`.

## Credits and licence

Road Ahead was created by Glen Sinnott and is released under the Apache License 2.0. See
`LICENSE`. If you share a copy or a changed version, keep the `NOTICE` file with it.

Road data is from OpenStreetMap contributors (ODbL). Elevation data is from Terrain Tiles on AWS
Open Data. Map files are read with Mapsforge (LGPL-3.0), unmodified. The Karoo SDK is
Hammerhead's `karoo-ext` (Apache-2.0). Grade colours follow the Karoo's own climb colours.

Road Ahead is not made or endorsed by Hammerhead, SRAM or Wahoo.
