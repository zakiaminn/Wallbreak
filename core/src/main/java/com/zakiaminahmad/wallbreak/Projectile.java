package com.zakiaminahmad.wallbreak;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;

// homing shot fired by a tower. chases its target until it hits, or fizzles if the target is already gone
public class Projectile {
    public Vector2 position;
    private Enemy target;
    private float speed = 500f;
    private float damage = 35f;
    public boolean active = true;
    public boolean hit = false; // false if it fizzled instead of landing
    private float angle = 0f;

    public Projectile(float startX, float startY, Enemy target) {
        this.position = new Vector2(startX, startY);
        this.target = target;
    }

    public void update(float delta, int tileSize) {
        if (target == null || target.currentHealth <= 0 || target.reachedTarget) {
            active = false;
            return;
        }

        float targetX = target.position.x + (tileSize / 2f);
        float targetY = target.position.y + (tileSize / 2f);

        float dirX = targetX - position.x;
        float dirY = targetY - position.y;
        float distance = (float) Math.sqrt(dirX * dirX + dirY * dirY);

        angle = (float) Math.toDegrees(Math.atan2(dirY, dirX));
        if (distance < speed * delta) {
            target.takeDamage(damage);
            active = false;
            hit = true;
        } else {
            position.x += (dirX / distance) * speed * delta;
            position.y += (dirY / distance) * speed * delta;
        }
    }

    // small glow plus a tracer pointing the way it's flying
    public void draw(SpriteBatch batch, Texture bullet, Texture glow) {
        batch.setColor(1f, 0.8f, 0.35f, 0.55f);
        batch.draw(glow, position.x - 10, position.y - 10, 20, 20);
        batch.setColor(1f, 1f, 1f, 1f);
        // bullet.png points up, so rotate it 90 degrees less than the travel angle
        batch.draw(bullet, position.x - 3, position.y - 8, 3, 8, 6, 16, 1f, 1f, angle - 90f,
            0, 0, bullet.getWidth(), bullet.getHeight(), false, false);
    }
}
