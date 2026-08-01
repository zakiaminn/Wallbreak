package com.zakiaminahmad.aegisgrid;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import java.util.List;

// static defense structure. picks the nearest enemy in range and fires at it.
public class Tower {
    public int gridX, gridY;
    private final float range = 300f;
    private final float rangeSq = range * range;
    private final float cooldown = 1.0f;
    private float timer = 0f;
    private float rotationAngle = 0f;

    public Tower(int gridX, int gridY) {
        this.gridX = gridX;
        this.gridY = gridY;
    }

    public void update(float delta, List<Enemy> enemies, List<Projectile> projectiles, int tileSize) {
        timer += delta;
        Enemy target = null;
        float closestDistSq = rangeSq;

        float centerX = (gridX * tileSize) + (tileSize / 2f);
        float centerY = (gridY * tileSize) + (tileSize / 2f);

        // squared-distance comparisons so we're not calling sqrt for every
        // enemy, every tower, every frame - we only need the ordering, not
        // the actual distance
        for (Enemy e : enemies) {
            float dx = e.position.x + (tileSize / 2f) - centerX;
            float dy = e.position.y + (tileSize / 2f) - centerY;
            float distSq = dx * dx + dy * dy;
            if (distSq < closestDistSq) {
                closestDistSq = distSq;
                target = e;
            }
        }

        if (target != null) {
            rotationAngle = (float) Math.toDegrees(Math.atan2(target.position.y + (tileSize / 2f) - centerY,
                target.position.x + (tileSize / 2f) - centerX));
            if (timer >= cooldown) {
                projectiles.add(new Projectile(centerX, centerY, target));
                timer = 0f;
            }
        }
    }

    public void draw(SpriteBatch batch, Texture texture, int tileSize) {
        TextureRegion region = new TextureRegion(texture);
        float x = gridX * tileSize;
        float y = gridY * tileSize;
        batch.draw(region, x, y, tileSize / 2f, tileSize / 2f, tileSize, tileSize, 1f, 1f, rotationAngle);
    }
}
