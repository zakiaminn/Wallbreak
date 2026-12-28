# Building and testing

You need a JDK (I use 17). Gradle downloads everything else. On Windows, use `gradlew.bat` instead of `./gradlew`.

## Run the game

```bash
./gradlew lwjgl3:run
```

You can also open the folder in IntelliJ as a Gradle project and run `Lwjgl3Launcher`.

## Build a jar

```bash
./gradlew lwjgl3:jar
```

It ends up in `lwjgl3/build/libs/`. Start it with `java -jar`.

## Tests

```bash
./gradlew core:test
```

The tests live in `core/src/test/java/com/zakiaminahmad/wallbreak/` and they're headless, so no game window opens. Gradle prints nothing when they all pass, and writes a full report to `core/build/reports/tests/test/index.html`. `./gradlew build` runs them too, so a broken change fails the build.

- **`AStarTest.java`** compares every path against a plain BFS on 500 random grids, and breach mode against a Dijkstra search. If A* ever returns a path that isn't the shortest (or cheapest), it fails.
- **`GameLogicTest.java`** covers tower targeting and cooldown, homing shots, enemies walking paths and attacking walls, wave sizes and spawn mix, wall refunds, and the no-build zones.

## Wall pieces

`assets/wall_atlas.png` is made by a script. It needs Python with Pillow:

```bash
python3 tools/make_wall_atlas.py
```

## Project layout

```
core/     all the game code (AStar, Enemy, Tower, Wall, EnemySpawner, ...)
lwjgl3/   desktop launcher
assets/   sprites
docs/     guides, and the pictures in the readme
tools/    script that generates the wall atlas
```
