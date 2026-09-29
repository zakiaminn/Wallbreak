# Aegis Grid

<p align="center">
  <img src="docs/gamedemo.gif" alt="gameplay" width="600"/>
</p>

A small tower defense game I made in Java with libGDX. No game engine, just libGDX for drawing and input, and everything else (pathfinding, waves, targeting, the game loop) is written by hand.

I started it to get better at OOP and to actually implement A* instead of just reading about it. The fun part turned out to be making enemies smart enough that you can't cheese the game by walling off your base.

## How to play

You get 15 seconds of prep between waves. You start with $150.

- **Walls ($10)** block enemies and force them to walk around. Enemies take the shortest open route, so you can build a maze to make them walk further.
- **Towers ($50)** shoot the closest enemy in range and do 35 damage per shot. The shots home in on their target.
- Pick Wall or Tower at the top left, then click a tile to build. Clicking something you already built (in the same mode) sells it. Towers give the full $50 back. Walls give back whatever health they have left, so a half broken wall is worth $5.
- You can't build on the base or on the spawn gate.

Enemies come out of the gate on the left and head for your base. Every kill gives you money. If one reaches the base it does damage, and at 0 HP it's game over (click or press Enter to restart).

Each wave has 2 more enemies than the last, and every enemy gets tougher as the waves go up (+12% health per wave, a bit faster, and they hit walls harder). Waves 1 and 2 are only normal enemies. Runners (fast, fragile) start showing up at wave 3 and brutes (slow, tanky, wreck walls) at wave 5.

If you box the base in completely, enemies don't just stand there. They pick the cheapest way through and start breaking your walls.

## How it works

**Pathfinding.** Enemies use A* on the 20x12 grid. Movement is 4 directions only, so the heuristic is Manhattan distance. There are two modes:

1. Normal: walls are solid. This is what enemies use when there's an open route.
2. Breach: only used when normal mode finds nothing. Walls count as walkable but each one adds 50 to the cost, so enemies go through as few walls as possible, and only when there's no reasonable way around.

When an enemy's next tile is a wall it stops and attacks it until it breaks. When any wall breaks, every enemy on the map re-plans its route. An enemy that's between two tiles finishes the step it's on before turning, so nobody snaps backwards.

The open list is a `PriorityQueue`. Java's version has no decrease-key, so when a tile finds a cheaper route it just gets pushed again and the old entry gets skipped when it comes out. The queue stores a copy of the cost instead of the node itself. I originally had it store the node, and updating the cost of something already in the heap quietly broke the ordering and gave slightly wrong breach paths. The tests caught that one.

**Towers.** Each frame a tower finds the closest enemy within 300px (comparing squared distances so there's no `sqrt` per enemy), rotates to face it with `atan2`, and fires once a second.

**Walls.** Walls auto-tile. Every wall stores a 4 bit mask of which neighbours are also walls (N=1, E=2, S=4, W=8), and that number picks one of 16 sprites from `wall_atlas.png`, so lines, corners and T-junctions connect properly.

**Game states.** `PREP`, `DEFEND` and `GAMEOVER`. You can only build during prep, and the wave only ends once every enemy has spawned and died or reached the base.

## Running it

You need a JDK (I use 17). Gradle downloads everything else.

```bash
./gradlew lwjgl3:run
```

On Windows use `gradlew.bat lwjgl3:run`. You can also open the folder in IntelliJ as a Gradle project and run `Lwjgl3Launcher`.

To build a runnable jar:

```bash
./gradlew lwjgl3:jar
```

It ends up in `lwjgl3/build/libs/`.

## Tests

```bash
./gradlew core:test
```

The tests are all headless (no window needed). The A* tests compare every path against a plain BFS on 500 random grids, and compare breach mode against a Dijkstra search, so if A* ever returns a path that isn't the shortest (or cheapest) they fail. There are also tests for tower targeting and cooldown, homing shots, enemies walking paths and attacking walls, wave sizes and spawn mix, wall refunds, and the no-build zones.

## Project layout

```
core/     all the game code (AStar, Enemy, Tower, Wall, EnemySpawner, ...)
lwjgl3/   desktop launcher
assets/   sprites
docs/     gif/screenshot for this readme
```

## Stuff I want to add

- A button to skip the prep timer
- More tower types (splash, slow)
- More than one map
- Towers blocking enemies too, not just walls

---

Made by [Zaki Amin Ahmad](https://www.linkedin.com/in/zakiamin/)
