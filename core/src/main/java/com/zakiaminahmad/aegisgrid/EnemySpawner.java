package com.zakiaminahmad.aegisgrid;

import java.util.List;
import java.util.Random;

// paces out wave spawning and decides what mix of enemy types shows up.
public class EnemySpawner {
    private float spawnTimer = 0f;
    private float spawnInterval = 1.5f;
    public int enemiesSpawnedThisWave = 0;
    public int enemiesPerWave = 5;
    private int currentWave = 1;

    private final Random rng = new Random();

    public void update(float delta, List<Enemy> enemies, Wall[][] map, int tileSize, Base targetBase) {
        if (enemiesSpawnedThisWave >= enemiesPerWave) return;
        spawnTimer += delta;

        if (spawnTimer >= spawnInterval) {
            Enemy newEnemy = new Enemy(0, 5 * tileSize, pickType());
            newEnemy.applyWaveScaling(currentWave);

            // clean path first, fall back to a wall-breaching route if the player boxed us out
            List<AStar.Node> path = AStar.findPath(map, 0, 5, targetBase.gridX, targetBase.gridY, false);
            if (path == null) {
                path = AStar.findPath(map, 0, 5, targetBase.gridX, targetBase.gridY, true);
            }
            if (path != null) newEnemy.setPath(path);

            enemies.add(newEnemy);
            spawnTimer = 0f;
            enemiesSpawnedThisWave++;
        }
    }

    // waves 1-2 are all grunts to let players learn the ropes. runners show up
    // from wave 3, brutes from wave 5, and the mix skews tougher as it goes.
    private Enemy.Type pickType() {
        int roll = rng.nextInt(100);

        if (currentWave < 3) {
            return Enemy.Type.NORMAL;
        } else if (currentWave < 5) {
            return roll < 30 ? Enemy.Type.RUNNER : Enemy.Type.NORMAL;
        } else if (currentWave < 8) {
            if (roll < 20) return Enemy.Type.BRUTE;
            if (roll < 50) return Enemy.Type.RUNNER;
            return Enemy.Type.NORMAL;
        } else {
            if (roll < 30) return Enemy.Type.BRUTE;
            if (roll < 65) return Enemy.Type.RUNNER;
            return Enemy.Type.NORMAL;
        }
    }

    public void nextWave() {
        enemiesSpawnedThisWave = 0;
        enemiesPerWave += 2;
        currentWave++;
    }

    public void reset() {
        enemiesSpawnedThisWave = 0;
        enemiesPerWave = 5;
        currentWave = 1;
    }
}
