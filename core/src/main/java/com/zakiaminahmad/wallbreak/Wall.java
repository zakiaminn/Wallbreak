package com.zakiaminahmad.wallbreak;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

// destructible wall block. neighborIndex is a 4-bit bitmask (N=1,E=2,S=4,W=8)
// telling the renderer which auto-tiled connector sprite to draw.
public class Wall {
    public int gridX, gridY;
    public float maxHealth = 150f;
    public float currentHealth = 150f;

    public int neighborIndex = 0;

    public Wall(int gridX, int gridY) {
        this.gridX = gridX;
        this.gridY = gridY;
    }

    // selling gives back whatever health is left, otherwise sell + rebuild is a free repair
    public int getRefund(int cost) {
        return Math.round(cost * (currentHealth / maxHealth));
    }

    public void takeDamage(float amount) {
        currentHealth -= amount;
        if (currentHealth < 0) currentHealth = 0;
    }

    public void drawHealthBar(ShapeRenderer shapeRenderer, int tileSize) {
        // only show once it's actually taken a hit
        if (currentHealth >= maxHealth) return;

        float x = gridX * tileSize + 12;
        float y = gridY * tileSize + tileSize - 6;
        float w = tileSize - 24;

        shapeRenderer.setColor(0.05f, 0.05f, 0.06f, 0.85f);
        shapeRenderer.rect(x - 1, y - 1, w + 2, 6);
        shapeRenderer.setColor(0.95f, 0.6f, 0.15f, 1);
        shapeRenderer.rect(x, y, w * (currentHealth / maxHealth), 4);
    }
}
