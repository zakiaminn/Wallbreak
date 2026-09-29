package com.zakiaminahmad.wallbreak;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import java.util.List;

// static defense structure. picks the nearest enemy in range and fires at it.
public class Tower {
    public int gridX, gridY;
    public static final float RANGE = 300f;
    private static final float RANGE_SQ = RANGE * RANGE;
    private final float cooldown = 1.0f;
    private float timer = 0f;
    private boolean facingLeft = false;
    private float flashTimer = 0f;

    public Tower(int gridX, int gridY) {
        this.gridX = gridX;
        this.gridY = gridY;
    }

    public void update(float delta, List<Enemy> enemies, List<Projectile> projectiles, int tileSize) {
        timer += delta;
        flashTimer = Math.max(0f, flashTimer - delta);
        Enemy target = null;
        float closestDistSq = RANGE_SQ;

        float centerX = (gridX * tileSize) + (tileSize / 2f);
        float centerY = (gridY * tileSize) + (tileSize / 2f);

        // compare squared distances, no need for sqrt just to find the closest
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
            facingLeft = target.position.x + (tileSize / 2f) < centerX;
            if (timer >= cooldown) {
                projectiles.add(new Projectile(muzzleX(tileSize), muzzleY(tileSize), target));
                timer = 0f;
                flashTimer = 0.07f;
            }
        }
    }

    // where the gun barrel ends on the sprite, so shots come out of the gun
    private float muzzleX(int tileSize) {
        float centerX = (gridX * tileSize) + (tileSize / 2f);
        return facingLeft ? centerX - tileSize * 0.42f : centerX + tileSize * 0.42f;
    }

    private float muzzleY(int tileSize) {
        return gridY * tileSize + tileSize * 0.66f;
    }

    // the sprite is a side view, so it flips left/right instead of rotating
    public void draw(SpriteBatch batch, TextureRegion region, Texture glow, int tileSize) {
        float h = tileSize * 1.05f;
        float w = h * region.getRegionWidth() / region.getRegionHeight();
        float x = gridX * tileSize + (tileSize - w) / 2f;
        float y = gridY * tileSize + 2;

        if (facingLeft) batch.draw(region, x + w, y, -w, h);
        else batch.draw(region, x, y, w, h);

        if (flashTimer > 0) {
            float s = 26f;
            batch.setColor(1f, 0.85f, 0.4f, 0.9f);
            batch.draw(glow, muzzleX(tileSize) - s / 2f, muzzleY(tileSize) - s / 2f, s, s);
            batch.setColor(1f, 1f, 1f, 1f);
        }
    }
}
