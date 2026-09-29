package com.zakiaminahmad.wallbreak;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// purely visual stuff: little square particles for hits/deaths/debris and
// floating text like "+$15". nothing in here affects gameplay
public class Effects {

    private static class Particle {
        float x, y, vx, vy, life, maxLife, size;
        Color color;
    }

    private static class FloatText {
        float x, y, life;
        String text;
        Color color;
    }

    private static final float TEXT_LIFE = 0.9f;

    private final List<Particle> particles = new ArrayList<>();
    private final List<FloatText> texts = new ArrayList<>();
    private final Random rng = new Random();
    private final GlyphLayout layout = new GlyphLayout();

    public void burst(float x, float y, int count, Color color, float speed, float size) {
        for (int i = 0; i < count; i++) {
            Particle p = new Particle();
            double a = rng.nextDouble() * Math.PI * 2;
            float v = speed * (0.4f + rng.nextFloat() * 0.6f);
            p.x = x;
            p.y = y;
            p.vx = (float) Math.cos(a) * v;
            p.vy = (float) Math.sin(a) * v;
            p.maxLife = p.life = 0.35f + rng.nextFloat() * 0.35f;
            p.size = size * (0.6f + rng.nextFloat() * 0.8f);
            p.color = color;
            particles.add(p);
        }
    }

    public void text(float x, float y, String text, Color color) {
        FloatText t = new FloatText();
        t.x = x;
        t.y = y;
        t.text = text;
        t.color = color;
        t.life = TEXT_LIFE;
        texts.add(t);
    }

    public void update(float delta) {
        for (int i = particles.size() - 1; i >= 0; i--) {
            Particle p = particles.get(i);
            p.life -= delta;
            if (p.life <= 0) { particles.remove(i); continue; }
            p.x += p.vx * delta;
            p.y += p.vy * delta;
            p.vx *= 0.9f;
            p.vy *= 0.9f;
        }
        for (int i = texts.size() - 1; i >= 0; i--) {
            FloatText t = texts.get(i);
            t.life -= delta;
            t.y += 40f * delta;
            if (t.life <= 0) texts.remove(i);
        }
    }

    public void drawParticles(SpriteBatch batch, Texture pixel) {
        for (Particle p : particles) {
            float a = p.life / p.maxLife;
            batch.setColor(p.color.r, p.color.g, p.color.b, a);
            batch.draw(pixel, p.x - p.size / 2f, p.y - p.size / 2f, p.size, p.size);
        }
        batch.setColor(1f, 1f, 1f, 1f);
    }

    public void drawTexts(SpriteBatch batch, BitmapFont font) {
        for (FloatText t : texts) {
            font.setColor(t.color.r, t.color.g, t.color.b, Math.min(1f, t.life / TEXT_LIFE * 2f));
            layout.setText(font, t.text);
            font.draw(batch, t.text, t.x - layout.width / 2f, t.y);
        }
        font.setColor(1f, 1f, 1f, 1f);
    }

    public void clear() {
        particles.clear();
        texts.clear();
    }
}
