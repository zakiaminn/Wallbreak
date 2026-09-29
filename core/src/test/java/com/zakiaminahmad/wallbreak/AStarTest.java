package com.zakiaminahmad.wallbreak;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// checks the pathfinder against brute force BFS / dijkstra on a bunch of grids
public class AStarTest {

    private static final int BREACH_PENALTY = 50; // has to match AStar.WALL_BREACH_PENALTY

    @Test
    void openGridPathIsManhattanLength() {
        Wall[][] map = new Wall[10][10];
        List<AStar.Node> path = AStar.findPath(map, 0, 0, 5, 3, false);
        assertEquals(8, path.size());
        assertValidSteps(0, 0, path);
        assertEndsAt(path, 5, 3);
    }

    @Test
    void startEqualsGoalGivesEmptyPath() {
        List<AStar.Node> path = AStar.findPath(new Wall[5][5], 2, 2, 2, 2, false);
        assertNotNull(path);
        assertTrue(path.isEmpty());
    }

    @Test
    void adjacentGoalIsOneStep() {
        List<AStar.Node> path = AStar.findPath(new Wall[5][5], 0, 0, 1, 0, false);
        assertEquals(1, path.size());
        assertEndsAt(path, 1, 0);
    }

    @Test
    void pathDoesNotIncludeStartTile() {
        List<AStar.Node> path = AStar.findPath(new Wall[5][5], 0, 0, 3, 0, false);
        for (AStar.Node n : path) assertFalse(n.x == 0 && n.y == 0);
    }

    @Test
    void routesAroundWall() {
        Wall[][] map = new Wall[10][10];
        for (int y = 0; y < 3; y++) map[2][y] = new Wall(2, y);

        List<AStar.Node> path = AStar.findPath(map, 0, 0, 4, 0, false);
        assertNoWalls(map, path);
        assertEquals(bfs(map, 0, 0, 4, 0), path.size());
    }

    @Test
    void noCornerCuttingBetweenTwoWalls() {
        // (0,0) -> (1,1) with both orthogonal neighbours walled. a diagonal
        // mover would slip through, a 4-dir mover has no way in
        Wall[][] map = new Wall[3][3];
        map[1][0] = new Wall(1, 0);
        map[0][1] = new Wall(0, 1);
        assertNull(AStar.findPath(map, 0, 0, 1, 1, false));
    }

    @Test
    void boxedInGoalReturnsNullWithoutBreach() {
        Wall[][] map = new Wall[10][10];
        boxAround(map, 5, 5);
        assertNull(AStar.findPath(map, 0, 0, 5, 5, false));
    }

    @Test
    void breachGoesThroughExactlyOneWallOfTheBox() {
        Wall[][] map = new Wall[10][10];
        boxAround(map, 5, 5);

        List<AStar.Node> path = AStar.findPath(map, 0, 0, 5, 5, true);
        assertNotNull(path);
        assertValidSteps(0, 0, path);
        assertEndsAt(path, 5, 5);
        assertEquals(1, countWalls(map, path));
    }

    @Test
    void breachPrefersLongDetourOverAWall() {
        // gap at the top of the wall line. going through the wall saves a few
        // steps but costs 50, so the detour should win
        Wall[][] map = new Wall[10][10];
        for (int y = 0; y < 9; y++) map[5][y] = new Wall(5, y);

        List<AStar.Node> path = AStar.findPath(map, 0, 0, 9, 0, true);
        assertEquals(0, countWalls(map, path));
        assertEquals(bfs(map, 0, 0, 9, 0), path.size());
    }

    @Test
    void startOnAWallStillWorks() {
        // start tile being a wall shouldn't break the search
        Wall[][] map = new Wall[5][5];
        map[0][0] = new Wall(0, 0);
        List<AStar.Node> path = AStar.findPath(map, 0, 0, 4, 4, false);
        assertEquals(8, path.size());
    }

    @Test
    void gameSizedGridFromSpawnToBase() {
        Wall[][] map = new Wall[20][12];
        List<AStar.Node> path = AStar.findPath(map, 0, 5, 12, 5, false);
        assertEquals(12, path.size());
        assertValidSteps(0, 5, path);
    }

    @Test
    void largeOpenGrid() {
        List<AStar.Node> path = AStar.findPath(new Wall[100][100], 0, 0, 99, 99, false);
        assertEquals(198, path.size());
    }

    @Test
    void matchesBfsOnRandomGrids() {
        Random rng = new Random(42);
        int reachable = 0;

        for (int trial = 0; trial < 500; trial++) {
            int cols = 5 + rng.nextInt(20), rows = 5 + rng.nextInt(12);
            Wall[][] map = randomMap(rng, cols, rows, 0.1 + rng.nextDouble() * 0.35);
            int sx = rng.nextInt(cols), sy = rng.nextInt(rows);
            int gx = rng.nextInt(cols), gy = rng.nextInt(rows);
            map[sx][sy] = null;
            map[gx][gy] = null;

            List<AStar.Node> path = AStar.findPath(map, sx, sy, gx, gy, false);
            int expected = bfs(map, sx, sy, gx, gy);

            if (expected < 0) {
                assertNull(path, "trial " + trial);
                continue;
            }
            reachable++;
            assertNotNull(path, "trial " + trial);
            assertEquals(expected, path.size(), "trial " + trial);
            assertValidSteps(sx, sy, path);
            assertNoWalls(map, path);
            if (expected > 0) assertEndsAt(path, gx, gy);
        }
        assertTrue(reachable > 100, "random grids should mostly be solvable");
    }

    @Test
    void breachCostMatchesDijkstraOnRandomGrids() {
        Random rng = new Random(7);

        for (int trial = 0; trial < 500; trial++) {
            int cols = 5 + rng.nextInt(20), rows = 5 + rng.nextInt(12);
            Wall[][] map = randomMap(rng, cols, rows, 0.2 + rng.nextDouble() * 0.5);
            int sx = rng.nextInt(cols), sy = rng.nextInt(rows);
            int gx = rng.nextInt(cols), gy = rng.nextInt(rows);

            List<AStar.Node> path = AStar.findPath(map, sx, sy, gx, gy, true);
            assertNotNull(path, "breach mode should always find something, trial " + trial);
            assertValidSteps(sx, sy, path);
            if (!(sx == gx && sy == gy)) assertEndsAt(path, gx, gy);
            assertEquals(dijkstra(map, sx, sy, gx, gy), breachCost(map, path), "trial " + trial);
        }
    }

    // ---- helpers ----

    private static Wall[][] randomMap(Random rng, int cols, int rows, double density) {
        Wall[][] map = new Wall[cols][rows];
        for (int i = 0; i < cols; i++)
            for (int j = 0; j < rows; j++)
                if (rng.nextDouble() < density) map[i][j] = new Wall(i, j);
        return map;
    }

    private static void boxAround(Wall[][] map, int cx, int cy) {
        for (int i = cx - 1; i <= cx + 1; i++)
            for (int j = cy - 1; j <= cy + 1; j++)
                if (i != cx || j != cy) map[i][j] = new Wall(i, j);
    }

    private static void assertValidSteps(int sx, int sy, List<AStar.Node> path) {
        int px = sx, py = sy;
        for (AStar.Node n : path) {
            assertEquals(1, Math.abs(n.x - px) + Math.abs(n.y - py),
                "bad step (" + px + "," + py + ") -> (" + n.x + "," + n.y + ")");
            px = n.x;
            py = n.y;
        }
    }

    private static void assertEndsAt(List<AStar.Node> path, int x, int y) {
        AStar.Node last = path.get(path.size() - 1);
        assertEquals(x, last.x);
        assertEquals(y, last.y);
    }

    private static void assertNoWalls(Wall[][] map, List<AStar.Node> path) {
        assertEquals(0, countWalls(map, path));
    }

    private static int countWalls(Wall[][] map, List<AStar.Node> path) {
        int walls = 0;
        for (AStar.Node n : path) if (map[n.x][n.y] != null) walls++;
        return walls;
    }

    private static int breachCost(Wall[][] map, List<AStar.Node> path) {
        return path.size() + BREACH_PENALTY * countWalls(map, path);
    }

    private static final int[] DX = {-1, 1, 0, 0};
    private static final int[] DY = {0, 0, -1, 1};

    // shortest step count avoiding walls, -1 if unreachable
    private static int bfs(Wall[][] map, int sx, int sy, int gx, int gy) {
        int cols = map.length, rows = map[0].length;
        int[][] dist = new int[cols][rows];
        for (int[] col : dist) Arrays.fill(col, -1);
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        dist[sx][sy] = 0;
        queue.add(new int[]{sx, sy});

        while (!queue.isEmpty()) {
            int[] c = queue.poll();
            if (c[0] == gx && c[1] == gy) return dist[gx][gy];
            for (int d = 0; d < 4; d++) {
                int nx = c[0] + DX[d], ny = c[1] + DY[d];
                if (nx < 0 || ny < 0 || nx >= cols || ny >= rows) continue;
                if (map[nx][ny] != null || dist[nx][ny] != -1) continue;
                dist[nx][ny] = dist[c[0]][c[1]] + 1;
                queue.add(new int[]{nx, ny});
            }
        }
        return -1;
    }

    // cheapest cost when walls are passable but cost 1 + penalty to step onto
    private static int dijkstra(Wall[][] map, int sx, int sy, int gx, int gy) {
        int cols = map.length, rows = map[0].length;
        int[][] dist = new int[cols][rows];
        for (int[] col : dist) Arrays.fill(col, Integer.MAX_VALUE);
        PriorityQueue<int[]> pq = new PriorityQueue<>((a, b) -> Integer.compare(a[2], b[2]));
        dist[sx][sy] = 0;
        pq.add(new int[]{sx, sy, 0});

        while (!pq.isEmpty()) {
            int[] c = pq.poll();
            if (c[2] > dist[c[0]][c[1]]) continue;
            if (c[0] == gx && c[1] == gy) return c[2];
            for (int d = 0; d < 4; d++) {
                int nx = c[0] + DX[d], ny = c[1] + DY[d];
                if (nx < 0 || ny < 0 || nx >= cols || ny >= rows) continue;
                int cost = c[2] + 1 + (map[nx][ny] != null ? BREACH_PENALTY : 0);
                if (cost < dist[nx][ny]) {
                    dist[nx][ny] = cost;
                    pq.add(new int[]{nx, ny, cost});
                }
            }
        }
        return -1;
    }
}
