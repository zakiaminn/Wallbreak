package com.zakiaminahmad.aegisgrid;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import java.util.List;

// handles enemy movement, wall-attacking (breach) logic, and animation.
public class Enemy {

    // runners are fast and fragile, brutes are slow tanks that hit walls hard
    public enum Type { NORMAL, RUNNER, BRUTE }

    public final Type type;
    public Vector2 position;
    private List<AStar.Node> path;
    private int currentPathIndex = 0;
    private float speed;

    public float maxHealth;
    public float currentHealth;
    public boolean reachedTarget = false;
    public float reward;
    public float reachDamage;

    private float attackCooldown;
    private float attackTimer = 0f;
    private float attackDamage;

    private float stateTime = 0f;
    private Animation<TextureRegion> walkAnimation;
    private TextureRegion currentFrame;
    private final Color tint;

    public Enemy(float startX, float startY, Type type) {
        position = new Vector2(startX, startY);
        this.type = type;

        switch (type) {
            case RUNNER:
                maxHealth = 55f; speed = 190f; attackDamage = 15f; attackCooldown = 0.8f;
                reachDamage = 12f; reward = 10f; tint = new Color(0.65f, 0.95f, 1f, 1f);
                break;
            case BRUTE:
                maxHealth = 220f; speed = 65f; attackDamage = 45f; attackCooldown = 1.1f;
                reachDamage = 35f; reward = 28f; tint = new Color(1f, 0.55f, 0.45f, 1f);
                break;
            case NORMAL:
            default:
                maxHealth = 100f; speed = 100f; attackDamage = 25f; attackCooldown = 1.0f;
                reachDamage = 20f; reward = 15f; tint = new Color(1f, 1f, 1f, 1f);
                break;
        }
        currentHealth = maxHealth;
    }

    // bumps stats up based on the wave number, on top of the type's base stats
    public void applyWaveScaling(int wave) {
        float healthMult = 1f + 0.12f * (wave - 1);
        float speedMult = Math.min(1f + 0.03f * (wave - 1), 1.6f);
        float wallDmgMult = 1f + 0.05f * (wave - 1);

        maxHealth *= healthMult;
        currentHealth = maxHealth;
        speed *= speedMult;
        attackDamage *= wallDmgMult;
    }

    public void setAnimation(TextureRegion[][] frames, float frameDuration) {
        walkAnimation = new Animation<>(frameDuration, frames[0]);
    }

    public Animation<TextureRegion> getWalkAnimation() {
        return walkAnimation;
    }

    public void setPath(List<AStar.Node> path) {
        this.path = path;
        this.currentPathIndex = 0;
    }

    // the tile this enemy is currently walking toward, or null if it has none
    public AStar.Node getNextNode() {
        if (path == null || currentPathIndex >= path.size()) return null;
        return path.get(currentPathIndex);
    }

    public void takeDamage(float amount) {
        currentHealth -= amount;
        if (currentHealth < 0) currentHealth = 0;
    }

    public void update(float delta, int tileSize, Wall[][] map) {
        stateTime += delta;

        if (path == null || currentPathIndex >= path.size()) {
            reachedTarget = true;
            return;
        }

        AStar.Node targetNode = path.get(currentPathIndex);

        // next tile is a wall (breach path), stop and hit it until it breaks
        Wall targetWall = map[targetNode.x][targetNode.y];
        if (targetWall != null) {
            attackTimer += delta;
            if (attackTimer >= attackCooldown) {
                targetWall.takeDamage(attackDamage);
                attackTimer = 0f;
            }
            return;
        }

        float targetX = targetNode.x * tileSize;
        float targetY = targetNode.y * tileSize;
        float directionX = targetX - position.x;
        float directionY = targetY - position.y;
        float distance = (float) Math.sqrt(directionX * directionX + directionY * directionY);
        float moveDistance = speed * delta;

        if (distance < moveDistance) {
            position.x = targetX;
            position.y = targetY;
            currentPathIndex++;
        } else {
            position.x += (directionX / distance) * moveDistance;
            position.y += (directionY / distance) * moveDistance;
        }
    }

    public void draw(SpriteBatch batch, TextureRegion region, int tileSize) {
        currentFrame = (walkAnimation != null) ? walkAnimation.getKeyFrame(stateTime, true) : region;

        batch.setColor(0f, 0f, 0f, 0.5f);
        batch.draw(currentFrame, position.x + 4, position.y - 4, tileSize, tileSize);

        batch.setColor(tint);
        batch.draw(currentFrame, position.x, position.y, tileSize, tileSize);
        batch.setColor(1f, 1f, 1f, 1f);
    }

    public void drawHealthBar(ShapeRenderer shapeRenderer, int tileSize) {
        shapeRenderer.setColor(0.8f, 0.1f, 0.1f, 1);
        shapeRenderer.rect(position.x, position.y + tileSize + 2, tileSize, 6);

        shapeRenderer.setColor(0.1f, 0.8f, 0.1f, 1);
        shapeRenderer.rect(position.x, position.y + tileSize + 2, tileSize * (currentHealth / maxHealth), 6);
    }
}
