package com.zakiaminahmad.wallbreak;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

// the thing the player is actually protecting.
public class Base {
    public int gridX, gridY;
    public float maxHealth = 500f;
    public float currentHealth = 500f;
    private int tileSize;

    public Base(int gridX, int gridY, int tileSize) {
        this.gridX = gridX;
        this.gridY = gridY;
        this.tileSize = tileSize;
    }

    // true for any tile under the 3x3 base sprite
    public boolean covers(int gx, int gy) {
        return Math.abs(gx - gridX) <= 1 && Math.abs(gy - gridY) <= 1;
    }

    public void takeDamage(float amount) {
        currentHealth -= amount;
        if (currentHealth < 0) currentHealth = 0;
    }

    public void draw(SpriteBatch batch, TextureRegion region) {
        // drawn over 3x3 tiles centered on its grid spot
        float drawSize = tileSize * 3;
        float drawX = (gridX * tileSize) - tileSize;
        float drawY = (gridY * tileSize) - tileSize;

        batch.setColor(0f, 0f, 0f, 0.35f);
        batch.draw(region, drawX + 8, drawY - 8, drawSize, drawSize);

        batch.setColor(1f, 1f, 1f, 1f);
        batch.draw(region, drawX, drawY, drawSize, drawSize);
    }

    public void drawHealthBar(ShapeRenderer shapeRenderer) {
        float w = tileSize * 2.4f;
        float x = gridX * tileSize + (tileSize - w) / 2f;
        float y = (gridY + 2) * tileSize + 6;
        float frac = currentHealth / maxHealth;

        shapeRenderer.setColor(0.05f, 0.05f, 0.06f, 0.85f);
        shapeRenderer.rect(x - 2, y - 2, w + 4, 12);
        // goes from green to yellow to red as it drops
        shapeRenderer.setColor(Math.min(1f, 2f * (1f - frac)), Math.min(1f, 2f * frac) * 0.8f, 0.15f, 1f);
        shapeRenderer.rect(x, y, w * frac, 8);
    }
}
