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

        float pixelX = gridX * tileSize;
        float pixelY = gridY * tileSize;

        shapeRenderer.setColor(0.8f, 0.1f, 0.1f, 1);
        shapeRenderer.rect(pixelX, pixelY + tileSize - 8, tileSize, 6);

        shapeRenderer.setColor(0.1f, 0.8f, 0.1f, 1);
        float healthPercentage = currentHealth / maxHealth;
        shapeRenderer.rect(pixelX, pixelY + tileSize - 8, tileSize * healthPercentage, 6);
    }
}
