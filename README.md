# Wallbreak

A small tower defense game where you build the maze and the enemies find their way through it.

[How to play](docs/guide.md) · [How it works](docs/how-it-works.md)

![Wave 8: robots walk through a maze of steel walls while soldiers shoot at them, with the base on the right](docs/screenshot.jpg)

Enemies come out of the gate on the left and head for your base. Walls send them the long way round, and towers shoot them on the way. Every wave is bigger and tougher than the last.

You can't just hide, though. If you box your base in, they pick the cheapest way through and break your walls.

| ![A green tile and a range circle show where a new tower would go](docs/build.jpg) | ![Big red brutes, grey normal enemies and a small blue runner](docs/enemies.jpg) | ![Enemies next to a hole they just broke in the wall around the base](docs/breach.jpg) |
|---|---|---|
| Build in the 15 seconds between waves | Runners are fast, brutes are tough | No way in? They make one |

## Play it

There's no download yet, so you run it from the code. You need [JDK 17](https://adoptium.net/temurin/releases/?version=17).

```bash
git clone https://github.com/zakiaminn/Wallbreak.git
cd Wallbreak
./gradlew lwjgl3:run
```

On Windows the last line is `gradlew.bat lwjgl3:run`. The first start can take a few minutes, because it downloads everything else it needs.

Press `1` for a wall or `2` for a tower, then click a tile. Click it again to sell.

## How it's made

It's Java with [libGDX](https://libgdx.com) for drawing and input. The rest (pathfinding, waves, targeting) is written by hand. I started it to get better at OOP and to actually implement A* instead of just reading about it.

[How it works](docs/how-it-works.md) explains the pathfinding, and [CONTRIBUTING.md](CONTRIBUTING.md) covers building a jar and running the tests.

---

Made by [Zaki Amin Ahmad](https://www.linkedin.com/in/zakiamin/)
