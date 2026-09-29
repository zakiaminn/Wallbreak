package com.zakiaminahmad.aegisgrid;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// everything that doesn't need a GL context: towers, shots, enemies, waves, walls
public class GameLogicTest {

    private static final int TILE = 64;

    private static List<AStar.Node> pathOf(int... xy) {
        List<AStar.Node> path = new ArrayList<>();
        for (int i = 0; i < xy.length; i += 2) path.add(new AStar.Node(xy[i], xy[i + 1]));
        return path;
    }

    // ---- towers ----

    @Test
    void towerShootsTheClosestEnemy() {
        Tower tower = new Tower(5, 5);
        Enemy close = new Enemy(6 * TILE, 5 * TILE, Enemy.Type.NORMAL);
        Enemy far = new Enemy(8 * TILE, 5 * TILE, Enemy.Type.NORMAL);
        List<Enemy> enemies = new ArrayList<>(Arrays.asList(far, close));
        List<Projectile> shots = new ArrayList<>();

        tower.update(1f, enemies, shots, TILE);
        assertEquals(1, shots.size());

        for (int i = 0; i < 100 && shots.get(0).active; i++) shots.get(0).update(0.016f, TILE);
        assertTrue(close.currentHealth < close.maxHealth);
        assertEquals(far.maxHealth, far.currentHealth);
    }

    @Test
    void towerIgnoresEnemiesOutOfRange() {
        Tower tower = new Tower(0, 0);
        List<Enemy> enemies = new ArrayList<>();
        enemies.add(new Enemy(5 * TILE, 0, Enemy.Type.NORMAL)); // 320px away, range is 300
        List<Projectile> shots = new ArrayList<>();

        tower.update(5f, enemies, shots, TILE);
        assertTrue(shots.isEmpty());
    }

    @Test
    void towerRespectsCooldown() {
        Tower tower = new Tower(5, 5);
        List<Enemy> enemies = new ArrayList<>();
        enemies.add(new Enemy(6 * TILE, 5 * TILE, Enemy.Type.NORMAL));
        List<Projectile> shots = new ArrayList<>();

        tower.update(1f, enemies, shots, TILE);
        tower.update(0.5f, enemies, shots, TILE);
        assertEquals(1, shots.size());
        tower.update(0.5f, enemies, shots, TILE);
        assertEquals(2, shots.size());
    }

    // ---- projectiles ----

    @Test
    void projectileHitsForItsDamage() {
        Enemy target = new Enemy(5 * TILE, 5 * TILE, Enemy.Type.NORMAL);
        Projectile shot = new Projectile(2 * TILE, 5 * TILE, target);
        for (int i = 0; i < 100 && shot.active; i++) shot.update(0.016f, TILE);

        assertFalse(shot.active);
        assertEquals(target.maxHealth - 35f, target.currentHealth, 0.001f);
    }

    @Test
    void projectileFizzlesIfTargetDied() {
        Enemy target = new Enemy(5 * TILE, 5 * TILE, Enemy.Type.NORMAL);
        Projectile shot = new Projectile(0, 0, target);
        target.takeDamage(999);
        shot.update(0.016f, TILE);
        assertFalse(shot.active);
    }

    @Test
    void projectileFizzlesIfTargetAlreadyReachedBase() {
        // enemy got removed from the game after hitting the base, the shot
        // shouldn't keep flying at where it used to be
        Enemy target = new Enemy(5 * TILE, 5 * TILE, Enemy.Type.NORMAL);
        Projectile shot = new Projectile(0, 0, target);
        target.reachedTarget = true;
        shot.update(0.016f, TILE);
        assertFalse(shot.active);
        assertEquals(target.maxHealth, target.currentHealth);
    }

    // ---- enemies ----

    @Test
    void enemyWalksItsPathAndReachesTheEnd() {
        Enemy e = new Enemy(0, 0, Enemy.Type.NORMAL);
        e.setPath(pathOf(1, 0, 2, 0, 2, 1));
        Wall[][] map = new Wall[5][5];

        for (int i = 0; i < 500 && !e.reachedTarget; i++) e.update(0.016f, TILE, map);
        assertTrue(e.reachedTarget);
        assertEquals(2 * TILE, e.position.x, 0.001f);
        assertEquals(TILE, e.position.y, 0.001f);
    }

    @Test
    void enemyStopsAndHitsAWallInItsPath() {
        Enemy e = new Enemy(0, 0, Enemy.Type.NORMAL);
        e.setPath(pathOf(1, 0));
        Wall[][] map = new Wall[5][5];
        map[1][0] = new Wall(1, 0);

        e.update(1f, TILE, map);
        assertEquals(0f, e.position.x);
        assertEquals(map[1][0].maxHealth - 25f, map[1][0].currentHealth, 0.001f);
        assertFalse(e.reachedTarget);
    }

    @Test
    void nextNodeTracksProgress() {
        Enemy e = new Enemy(0, 0, Enemy.Type.NORMAL);
        assertNull(e.getNextNode());
        e.setPath(pathOf(1, 0, 2, 0));
        assertEquals(1, e.getNextNode().x);

        Wall[][] map = new Wall[5][5];
        for (int i = 0; i < 100 && e.position.x < TILE; i++) e.update(0.016f, TILE, map);
        e.update(0.016f, TILE, map);
        assertEquals(2, e.getNextNode().x);
    }

    @Test
    void waveOneHasNoScaling() {
        Enemy e = new Enemy(0, 0, Enemy.Type.NORMAL);
        e.applyWaveScaling(1);
        assertEquals(100f, e.maxHealth, 0.001f);
        assertEquals(100f, e.currentHealth, 0.001f);
    }

    @Test
    void laterWavesScaleHealth() {
        Enemy e = new Enemy(0, 0, Enemy.Type.BRUTE);
        e.applyWaveScaling(11); // +12% per wave after the first
        assertEquals(220f * 2.2f, e.maxHealth, 0.01f);
        assertEquals(e.maxHealth, e.currentHealth);
    }

    @Test
    void typesHaveDifferentRewards() {
        float normal = new Enemy(0, 0, Enemy.Type.NORMAL).reward;
        float runner = new Enemy(0, 0, Enemy.Type.RUNNER).reward;
        float brute = new Enemy(0, 0, Enemy.Type.BRUTE).reward;
        assertTrue(brute > normal && normal > runner);
    }

    // ---- spawner / waves ----

    @Test
    void spawnerSpawnsAtTheGateWithAPath() {
        EnemySpawner spawner = new EnemySpawner();
        List<Enemy> enemies = new ArrayList<>();
        spawner.update(1.5f, enemies, new Wall[20][12], TILE, new Base(12, 5, TILE));

        assertEquals(1, enemies.size());
        Enemy e = enemies.get(0);
        assertEquals(EnemySpawner.SPAWN_X * TILE, e.position.x);
        assertEquals(EnemySpawner.SPAWN_Y * TILE, e.position.y);
        assertNotNull(e.getNextNode());
    }

    @Test
    void spawnerStopsAtWaveSize() {
        EnemySpawner spawner = new EnemySpawner();
        List<Enemy> enemies = new ArrayList<>();
        Wall[][] map = new Wall[20][12];
        Base base = new Base(12, 5, TILE);
        for (int i = 0; i < 20; i++) spawner.update(1.5f, enemies, map, TILE, base);

        assertEquals(5, enemies.size());
        for (Enemy e : enemies) assertEquals(Enemy.Type.NORMAL, e.type); // waves 1-2 are normal only
    }

    @Test
    void spawnerStillFindsAPathWhenBaseIsWalledIn() {
        Wall[][] map = new Wall[20][12];
        for (int i = 10; i <= 14; i++) {
            map[i][3] = new Wall(i, 3);
            map[i][7] = new Wall(i, 7);
        }
        for (int j = 3; j <= 7; j++) {
            map[10][j] = new Wall(10, j);
            map[14][j] = new Wall(14, j);
        }
        List<Enemy> enemies = new ArrayList<>();
        new EnemySpawner().update(1.5f, enemies, map, TILE, new Base(12, 5, TILE));
        assertNotNull(enemies.get(0).getNextNode());
    }

    @Test
    void wavesGrowByTwo() {
        EnemySpawner spawner = new EnemySpawner();
        spawner.nextWave();
        spawner.nextWave();
        assertEquals(9, spawner.enemiesPerWave);
        assertEquals(0, spawner.enemiesSpawnedThisWave);
    }

    @Test
    void resetClearsSpawnTimer() {
        EnemySpawner spawner = new EnemySpawner();
        List<Enemy> enemies = new ArrayList<>();
        Wall[][] map = new Wall[20][12];
        Base base = new Base(12, 5, TILE);

        spawner.update(1.4f, enemies, map, TILE, base);
        spawner.reset();
        spawner.update(0.2f, enemies, map, TILE, base);
        assertTrue(enemies.isEmpty(), "leftover timer from the last game shouldn't carry over");
        assertEquals(5, spawner.enemiesPerWave);
    }

    // ---- walls / placement ----

    @Test
    void wallRefundScalesWithHealth() {
        Wall wall = new Wall(0, 0);
        assertEquals(10, wall.getRefund(10));
        wall.takeDamage(wall.maxHealth / 2);
        assertEquals(5, wall.getRefund(10));
        wall.takeDamage(999);
        assertEquals(0, wall.getRefund(10));
    }

    @Test
    void wallHealthClampsAtZero() {
        Wall wall = new Wall(0, 0);
        wall.takeDamage(1000);
        assertEquals(0f, wall.currentHealth);
    }

    @Test
    void baseCoversItsThreeByThreeFootprint() {
        Base base = new Base(12, 5, TILE);
        int covered = 0;
        for (int x = 0; x < 20; x++)
            for (int y = 0; y < 12; y++)
                if (base.covers(x, y)) covered++;
        assertEquals(9, covered);
        assertTrue(base.covers(11, 4));
        assertTrue(base.covers(13, 6));
        assertFalse(base.covers(14, 5));
    }

    @Test
    void spawnGateTilesAreReserved() {
        assertTrue(EnemySpawner.coversSpawn(0, 5));
        assertTrue(EnemySpawner.coversSpawn(1, 4));
        assertTrue(EnemySpawner.coversSpawn(1, 6));
        assertFalse(EnemySpawner.coversSpawn(2, 5));
        assertFalse(EnemySpawner.coversSpawn(0, 3));
    }

    @Test
    void baseHealthClampsAtZero() {
        Base base = new Base(12, 5, TILE);
        base.takeDamage(10_000);
        assertEquals(0f, base.currentHealth);
    }
}
