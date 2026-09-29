package com.zakiaminahmad.wallbreak;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import java.util.ArrayList;
import java.util.List;

// main game loop and systems manager.
public class WallbreakGame extends ApplicationAdapter {
    public enum GameState { PREP, DEFEND, GAMEOVER }
    public enum BuildMode { NONE, WALL, TOWER }

    private OrthographicCamera camera;
    private Viewport viewport;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch batch;
    private BitmapFont font;
    private BitmapFont largeFont;
    private final GlyphLayout layout = new GlyphLayout();

    // assets
    private Texture groundTexture;
    private TextureRegion groundRegion;
    private Texture baseTexture;
    private TextureRegion baseRegion;
    private Texture wallAtlasTexture;
    private TextureRegion[] wallRegions; // indexed by neighbor bitmask (N=1,E=2,S=4,W=8)
    private Texture towerTexture;
    private TextureRegion towerRegion;
    private Texture enemySheet;
    private TextureRegion[] enemyWalkFrames;
    private Texture projectileTexture;
    private Texture spawnTowerTexture;
    private TextureRegion spawnRegion;
    private Texture pixel; // 1x1 white, for particles and overlays
    private Texture glow;  // soft white circle, for shadows and lights

    // grid
    private final int tileSize = 64;
    private final int cols = 20;
    private final int rows = 12;
    private Wall[][] map = new Wall[cols][rows];

    // the HUD strip sits above the grid so it never covers any tiles
    private static final int HUD_HEIGHT = 56;
    private static final float BANNER_Y = 560f;
    private final float worldWidth = cols * tileSize;
    private final float gridHeight = rows * tileSize;
    private final float worldHeight = gridHeight + HUD_HEIGHT;

    private List<Enemy> enemies;
    private List<Tower> towers;
    private List<Projectile> projectiles;
    private EnemySpawner spawner;
    private Base mainBase;
    private Effects effects;

    private GameState currentState = GameState.PREP;
    private BuildMode currentMode = BuildMode.NONE;
    private float prepTimer = 15f;
    private int money = 150;
    private final int wallCost = 10;
    private final int towerCost = 50;
    private int wave = 1;

    private String bannerText = "";
    private Color bannerColor = new Color(Color.WHITE);
    private float bannerTimer = 0f;
    private float shakeTimer = 0f;
    private float clock = 0f;

    private Rectangle wallButton;
    private Rectangle towerButton;
    private final Vector3 mouse = new Vector3();
    private int hoverX = -1, hoverY = -1;

    private static final Color GOLD = new Color(1f, 0.82f, 0.3f, 1f);
    private static final Color ACCENT = new Color(0.88f, 0.54f, 0.17f, 1f);

    @Override
    public void create() {
        camera = new OrthographicCamera();
        viewport = new FitViewport(worldWidth, worldHeight, camera);
        shapeRenderer = new ShapeRenderer();
        batch = new SpriteBatch();

        font = new BitmapFont(); font.getData().setScale(1.4f);
        largeFont = new BitmapFont(); largeFont.getData().setScale(3.5f);
        // default font is tiny, smooth it out since we scale it up
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        largeFont.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);

        // the sprites are drawn a lot smaller than their source images, mipmaps
        // keep them from looking crunchy when scaled down
        groundTexture = loadSmooth("ground.png");
        baseTexture = loadSmooth("base.png");
        towerTexture = loadSmooth("tower.png");
        spawnTowerTexture = loadSmooth("spawn_tower.png");
        enemySheet = loadSmooth("enemy.png");
        projectileTexture = new Texture("bullet.png");

        // the source images have a lot of empty space around the art, so these
        // regions crop to just the drawing so nothing gets squashed
        groundRegion = new TextureRegion(groundTexture, 0, 0, 2560, 1536); // same 5:3 as the grid
        baseRegion = new TextureRegion(baseTexture, 174, 15, 329, 335);
        towerRegion = new TextureRegion(towerTexture, 86, 11, 82, 115);
        spawnRegion = new TextureRegion(spawnTowerTexture, 229, 10, 221, 310);

        int frameWidth = enemySheet.getWidth() / 4;
        enemyWalkFrames = new TextureRegion[4];
        for (int i = 0; i < 4; i++) enemyWalkFrames[i] = new TextureRegion(enemySheet, i * frameWidth + 8, 112, 160, 146);

        wallAtlasTexture = new Texture("wall_atlas.png");
        int piece = wallAtlasTexture.getWidth() / 4;
        TextureRegion[][] wallSplit = TextureRegion.split(wallAtlasTexture, piece, piece);
        wallRegions = new TextureRegion[16];
        for (int m = 0; m < 16; m++) wallRegions[m] = wallSplit[m / 4][m % 4];

        pixel = makePixel();
        glow = makeGlow(64);

        enemies = new ArrayList<>();
        towers = new ArrayList<>();
        projectiles = new ArrayList<>();
        spawner = new EnemySpawner();
        mainBase = new Base(12, 5, tileSize);
        effects = new Effects();

        wallButton = new Rectangle(12, gridHeight + 8, 170, 40);
        towerButton = new Rectangle(192, gridHeight + 8, 170, 40);
    }

    private static Texture loadSmooth(String file) {
        Texture t = new Texture(Gdx.files.internal(file), true);
        t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        return t;
    }

    private static Texture makePixel() {
        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        pm.fill();
        Texture t = new Texture(pm);
        pm.dispose();
        return t;
    }

    // white circle that fades out toward the edge. tinted at draw time
    private static Texture makeGlow(int size) {
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pm.setBlending(Pixmap.Blending.None);
        float r = size / 2f;
        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                float d = (float) Math.sqrt((x + 0.5f - r) * (x + 0.5f - r) + (y + 0.5f - r) * (y + 0.5f - r)) / r;
                float a = Math.max(0f, 1f - d);
                pm.drawPixel(x, y, Color.rgba8888(1f, 1f, 1f, a * a));
            }
        }
        Texture t = new Texture(pm);
        t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pm.dispose();
        return t;
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    public void recalculateEnemyPaths() {
        for (Enemy e : enemies) {
            // if it's mid-step, let it finish walking to the tile it was heading for and
            // plan from there, otherwise enemies turn around halfway between tiles
            AStar.Node next = e.getNextNode();
            if (next != null && map[next.x][next.y] == null) {
                List<AStar.Node> path = findPathToBase(next.x, next.y);
                if (path != null) {
                    path.add(0, new AStar.Node(next.x, next.y));
                    e.setPath(path);
                }
                continue;
            }

            int gx = Math.max(0, Math.min(cols - 1, (int) (e.position.x / tileSize)));
            int gy = Math.max(0, Math.min(rows - 1, (int) (e.position.y / tileSize)));
            List<AStar.Node> path = findPathToBase(gx, gy);
            if (path != null) e.setPath(path);
        }
    }

    // clean route first, breach route if the player walled everything off
    private List<AStar.Node> findPathToBase(int gx, int gy) {
        List<AStar.Node> path = AStar.findPath(map, gx, gy, mainBase.gridX, mainBase.gridY, false);
        if (path == null) path = AStar.findPath(map, gx, gy, mainBase.gridX, mainBase.gridY, true);
        return path;
    }

    // recomputes each wall's neighbor bitmask so the auto-tile atlas shows the
    // right connector piece (straight/corner/T/cross) for its neighbors
    private void updateWallConnections() {
        for (int i = 0; i < cols; i++) {
            for (int j = 0; j < rows; j++) {
                if (map[i][j] == null) continue;
                int mask = 0;
                if (j + 1 < rows && map[i][j + 1] != null) mask |= 1; // north
                if (i + 1 < cols && map[i + 1][j] != null) mask |= 2; // east
                if (j - 1 >= 0 && map[i][j - 1] != null) mask |= 4;   // south
                if (i - 1 >= 0 && map[i - 1][j] != null) mask |= 8;   // west
                map[i][j].neighborIndex = mask;
            }
        }
    }

    private Tower findTowerAt(int gx, int gy) {
        for (Tower t : towers) {
            if (t.gridX == gx && t.gridY == gy) return t;
        }
        return null;
    }

    private boolean isTileOccupied(int gx, int gy) {
        return map[gx][gy] != null || findTowerAt(gx, gy) != null
            || mainBase.covers(gx, gy) || EnemySpawner.coversSpawn(gx, gy);
    }

    private boolean inGrid(int gx, int gy) {
        return gx >= 0 && gx < cols && gy >= 0 && gy < rows;
    }

    private void showBanner(String text, Color color) {
        bannerText = text;
        bannerColor.set(color);
        bannerTimer = 1.8f;
    }

    private void resetGame() {
        mainBase.currentHealth = mainBase.maxHealth;
        enemies.clear(); towers.clear(); projectiles.clear();
        effects.clear();
        money = 150; wave = 1; currentState = GameState.PREP;
        currentMode = BuildMode.NONE; prepTimer = 15f;
        bannerTimer = 0f; shakeTimer = 0f;
        spawner.reset();
        for (int i = 0; i < cols; i++) {
            for (int j = 0; j < rows; j++) map[i][j] = null;
        }
    }

    @Override
    public void render() {
        // cap delta so dragging the window doesn't make everything jump forward
        float delta = Math.min(Gdx.graphics.getDeltaTime(), 0.1f);
        clock += delta;

        update(delta);

        Gdx.gl.glClearColor(0.05f, 0.05f, 0.06f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        // small camera shake when the base gets hit
        float shake = shakeTimer > 0 ? 6f * (shakeTimer / 0.3f) : 0f;
        camera.position.set(worldWidth / 2f + MathUtils.random(-shake, shake),
            worldHeight / 2f + MathUtils.random(-shake, shake), 0);
        camera.update();
        batch.setProjectionMatrix(camera.combined);
        shapeRenderer.setProjectionMatrix(camera.combined);

        drawWorld();
        drawOverlays();
        drawHud();
    }

    // ================= logic ================= //

    private void update(float delta) {
        if (bannerTimer > 0) bannerTimer -= delta;
        if (shakeTimer > 0) shakeTimer -= delta;
        effects.update(delta);

        mouse.set(Gdx.input.getX(), Gdx.input.getY(), 0);
        viewport.unproject(mouse);
        hoverX = mouse.y < gridHeight ? (int) Math.floor(mouse.x / tileSize) : -1;
        hoverY = mouse.y < gridHeight ? (int) Math.floor(mouse.y / tileSize) : -1;

        if (mainBase.currentHealth <= 0 && currentState != GameState.GAMEOVER) currentState = GameState.GAMEOVER;

        if (currentState == GameState.GAMEOVER) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) resetGame();
            return;
        }

        if (currentState == GameState.PREP) {
            prepTimer -= delta;
            if (prepTimer <= 0) {
                currentState = GameState.DEFEND;
                showBanner("WAVE " + wave, Color.WHITE);
            }
            handleBuildInput();
        } else if (currentState == GameState.DEFEND) {
            spawner.update(delta, enemies, map, tileSize, mainBase);
            if (spawner.enemiesSpawnedThisWave >= spawner.enemiesPerWave && enemies.isEmpty()) {
                showBanner("WAVE " + wave + " CLEARED", GOLD);
                wave++;
                currentState = GameState.PREP;
                prepTimer = 15f;
                spawner.nextWave();
            }
        }

        // sweep for walls that got beaten down to 0 hp and clear them out. batched into
        // one path recalc / connection refresh even if several died the same frame
        boolean wallDestroyed = false;
        for (int i = 0; i < cols; i++) {
            for (int j = 0; j < rows; j++) {
                if (map[i][j] != null && map[i][j].currentHealth <= 0) {
                    map[i][j] = null;
                    wallDestroyed = true;
                    float cx = i * tileSize + tileSize / 2f, cy = j * tileSize + tileSize / 2f;
                    effects.burst(cx, cy, 18, new Color(0.45f, 0.47f, 0.52f, 1f), 220f, 7f);
                    effects.burst(cx, cy, 6, ACCENT, 160f, 4f);
                }
            }
        }
        if (wallDestroyed) {
            recalculateEnemyPaths();
            updateWallConnections();
        }

        for (Tower t : towers) t.update(delta, enemies, projectiles, tileSize);

        for (int i = enemies.size() - 1; i >= 0; i--) {
            Enemy e = enemies.get(i);
            e.update(delta, tileSize, map);
            float cx = e.position.x + tileSize / 2f, cy = e.position.y + tileSize / 2f;

            if (e.reachedTarget) {
                mainBase.takeDamage(e.reachDamage);
                enemies.remove(i);
                effects.burst(cx, cy, 16, new Color(1f, 0.25f, 0.2f, 1f), 200f, 6f);
                shakeTimer = 0.3f;
            } else if (e.currentHealth <= 0) {
                money += (int) e.reward;
                enemies.remove(i);
                effects.burst(cx, cy, 14, new Color(0.55f, 0.5f, 0.46f, 1f), 180f, 6f);
                effects.burst(cx, cy, 8, ACCENT, 240f, 4f);
                effects.text(cx, cy + 30, "+$" + (int) e.reward, GOLD);
            }
        }

        for (int i = projectiles.size() - 1; i >= 0; i--) {
            Projectile p = projectiles.get(i);
            p.update(delta, tileSize);
            if (!p.active) {
                if (p.hit) effects.burst(p.position.x, p.position.y, 4, new Color(1f, 0.85f, 0.4f, 1f), 120f, 3f);
                projectiles.remove(i);
            }
        }
    }

    private void handleBuildInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)) currentMode = BuildMode.WALL;
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)) currentMode = BuildMode.TOWER;
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) currentMode = BuildMode.NONE;
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) return;

        if (wallButton.contains(mouse.x, mouse.y)) { currentMode = BuildMode.WALL; return; }
        if (towerButton.contains(mouse.x, mouse.y)) { currentMode = BuildMode.TOWER; return; }

        int gx = hoverX, gy = hoverY;
        if (!inGrid(gx, gy)) return;
        float cx = gx * tileSize + tileSize / 2f, cy = gy * tileSize + tileSize / 2f;
        Color dust = new Color(0.62f, 0.5f, 0.36f, 1f);

        if (currentMode == BuildMode.WALL) {
            if (map[gx][gy] == null) {
                if (!isTileOccupied(gx, gy) && money >= wallCost) {
                    map[gx][gy] = new Wall(gx, gy);
                    money -= wallCost;
                    recalculateEnemyPaths();
                    updateWallConnections();
                    effects.burst(cx, cy - 20, 8, dust, 120f, 4f);
                }
            } else {
                int refund = map[gx][gy].getRefund(wallCost);
                money += refund;
                map[gx][gy] = null;
                recalculateEnemyPaths();
                updateWallConnections();
                effects.text(cx, cy + 20, "+$" + refund, GOLD);
            }
        } else if (currentMode == BuildMode.TOWER) {
            Tower existing = findTowerAt(gx, gy);
            if (existing != null) {
                towers.remove(existing);
                money += towerCost;
                effects.text(cx, cy + 20, "+$" + towerCost, GOLD);
            } else if (!isTileOccupied(gx, gy) && money >= towerCost) {
                towers.add(new Tower(gx, gy));
                money -= towerCost;
                effects.burst(cx, cy - 20, 8, dust, 120f, 4f);
            }
        }
    }

    // ================= drawing ================= //

    private void drawWorld() {
        batch.begin();
        batch.draw(groundRegion, 0, 0, worldWidth, gridHeight);

        // red pulse behind the spawn gate. the gate itself is drawn after the
        // enemies so they look like they're walking out of it
        float gateH = tileSize * 3f;
        float gateW = gateH * spawnRegion.getRegionWidth() / spawnRegion.getRegionHeight();
        float gateX = tileSize - gateW / 2f;
        float gateY = (EnemySpawner.SPAWN_Y - 1) * tileSize;
        float pulse = 0.35f + 0.15f * MathUtils.sin(clock * 2.5f);
        batch.setColor(1f, 0.15f, 0.08f, pulse);
        batch.draw(glow, tileSize - 130, gateY + gateH / 2f - 130, 260, 260);
        batch.setColor(0f, 0f, 0f, 0.35f);
        batch.draw(spawnRegion, gateX + 8, gateY - 8, gateW, gateH);
        batch.setColor(1f, 1f, 1f, 1f);

        // walls get darker as they take damage
        for (int i = 0; i < cols; i++) {
            for (int j = 0; j < rows; j++) {
                Wall w = map[i][j];
                if (w == null) continue;
                float shade = 0.55f + 0.45f * (w.currentHealth / w.maxHealth);
                batch.setColor(shade, shade, shade, 1f);
                batch.draw(wallRegions[w.neighborIndex], i * tileSize, j * tileSize, tileSize, tileSize);
            }
        }
        batch.setColor(1f, 1f, 1f, 1f);

        mainBase.draw(batch, baseRegion);

        // soft shadows under everything that stands on the ground
        batch.setColor(0f, 0f, 0f, 0.4f);
        for (Tower t : towers) batch.draw(glow, t.gridX * tileSize + 10, t.gridY * tileSize - 4, tileSize - 20, 16);
        for (Enemy e : enemies) {
            float w = 44f * e.getDrawScale();
            batch.draw(glow, e.position.x + (tileSize - w) / 2f, e.position.y - 2, w, 14);
        }
        batch.setColor(1f, 1f, 1f, 1f);

        // draw back to front so things lower on screen overlap things behind them
        for (int row = rows - 1; row >= 0; row--) {
            for (Tower t : towers) if (t.gridY == row) t.draw(batch, towerRegion, glow, tileSize);
        }
        for (Enemy e : enemies) {
            if (e.getWalkAnimation() == null) e.setAnimation(new TextureRegion[][]{enemyWalkFrames}, 0.15f);
            e.draw(batch, enemyWalkFrames[0], tileSize);
        }
        batch.draw(spawnRegion, gateX, gateY, gateW, gateH);
        for (Projectile p : projectiles) p.draw(batch, projectileTexture, glow);
        effects.drawParticles(batch, pixel);
        batch.end();
    }

    private void drawOverlays() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        boolean building = currentState == GameState.PREP && currentMode != BuildMode.NONE;
        boolean hovering = building && inGrid(hoverX, hoverY);

        // faint grid while building so it's easier to line things up
        if (building) {
            shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
            shapeRenderer.setColor(1f, 1f, 1f, 0.07f);
            for (int i = 1; i < cols; i++) shapeRenderer.line(i * tileSize, 0, i * tileSize, gridHeight);
            for (int j = 1; j < rows; j++) shapeRenderer.line(0, j * tileSize, worldWidth, j * tileSize);
            shapeRenderer.end();
        }

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        if (hovering) {
            Color c = hoverColor();
            shapeRenderer.setColor(c.r, c.g, c.b, 0.22f);
            shapeRenderer.rect(hoverX * tileSize, hoverY * tileSize, tileSize, tileSize);
        }
        mainBase.drawHealthBar(shapeRenderer);
        for (int i = 0; i < cols; i++) {
            for (int j = 0; j < rows; j++) if (map[i][j] != null) map[i][j].drawHealthBar(shapeRenderer, tileSize);
        }
        for (Enemy e : enemies) e.drawHealthBar(shapeRenderer, tileSize);
        shapeRenderer.end();

        if (hovering) {
            Color c = hoverColor();
            shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
            shapeRenderer.setColor(c.r, c.g, c.b, 0.9f);
            shapeRenderer.rect(hoverX * tileSize + 1, hoverY * tileSize + 1, tileSize - 2, tileSize - 2);

            // show tower range when placing one or hovering an existing one
            boolean towerHere = findTowerAt(hoverX, hoverY) != null;
            if (currentMode == BuildMode.TOWER && (towerHere || !isTileOccupied(hoverX, hoverY))) {
                shapeRenderer.setColor(1f, 1f, 1f, 0.35f);
                shapeRenderer.circle(hoverX * tileSize + tileSize / 2f, hoverY * tileSize + tileSize / 2f, Tower.RANGE, 64);
            }
            shapeRenderer.end();
        }
    }

    // green = can build, gold = will sell, red = can't
    private Color hoverColor() {
        if (currentMode == BuildMode.WALL && map[hoverX][hoverY] != null) return GOLD;
        if (currentMode == BuildMode.TOWER && findTowerAt(hoverX, hoverY) != null) return GOLD;
        int cost = currentMode == BuildMode.WALL ? wallCost : towerCost;
        if (isTileOccupied(hoverX, hoverY) || money < cost) return new Color(0.95f, 0.25f, 0.2f, 1f);
        return new Color(0.3f, 0.95f, 0.4f, 1f);
    }

    private void drawHud() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        boolean prep = currentState == GameState.PREP;

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.08f, 0.085f, 0.1f, 1f);
        shapeRenderer.rect(0, gridHeight, worldWidth, HUD_HEIGHT);
        shapeRenderer.setColor(ACCENT.r, ACCENT.g, ACCENT.b, 0.8f);
        shapeRenderer.rect(0, gridHeight, worldWidth, 2);
        drawButtonBg(wallButton, currentMode == BuildMode.WALL, prep);
        drawButtonBg(towerButton, currentMode == BuildMode.TOWER, prep);
        if (bannerTimer > 0 && currentState != GameState.GAMEOVER) {
            shapeRenderer.setColor(0f, 0f, 0f, 0.45f * Math.min(1f, bannerTimer));
            shapeRenderer.rect(0, BANNER_Y - 70, worldWidth, 90);
        }
        if (currentState == GameState.GAMEOVER) {
            shapeRenderer.setColor(0f, 0f, 0f, 0.7f);
            shapeRenderer.rect(0, 0, worldWidth, worldHeight);
        }
        shapeRenderer.end();

        batch.begin();
        effects.drawTexts(batch, font);

        float textY = gridHeight + 38;
        drawButtonLabel(wallButton, "1   WALL  $" + wallCost, prep && money >= wallCost);
        drawButtonLabel(towerButton, "2   TOWER  $" + towerCost, prep && money >= towerCost);

        String status;
        if (prep) status = "BUILD  " + (int) Math.ceil(prepTimer) + "s";
        else if (currentState == GameState.DEFEND) {
            int remaining = (spawner.enemiesPerWave - spawner.enemiesSpawnedThisWave) + enemies.size();
            status = "ENEMIES  " + remaining + "/" + spawner.enemiesPerWave;
        } else status = "";
        drawRightAligned(font, status, worldWidth - 20, textY, Color.WHITE);
        drawRightAligned(font, "WAVE " + wave, worldWidth - 230, textY, new Color(0.8f, 0.82f, 0.88f, 1f));
        drawRightAligned(font, "$" + money, worldWidth - 380, textY, GOLD);

        if (bannerTimer > 0 && currentState != GameState.GAMEOVER) {
            largeFont.setColor(bannerColor.r, bannerColor.g, bannerColor.b, Math.min(1f, bannerTimer));
            drawCentered(largeFont, bannerText, BANNER_Y);
        }

        if (currentState == GameState.GAMEOVER) {
            largeFont.setColor(0.95f, 0.25f, 0.2f, 1f);
            drawCentered(largeFont, "GAME OVER", worldHeight / 2f + 50);
            font.setColor(Color.WHITE);
            drawCentered(font, "you made it to wave " + wave, worldHeight / 2f - 20);
            font.setColor(0.7f, 0.7f, 0.75f, 0.6f + 0.4f * MathUtils.sin(clock * 3f));
            drawCentered(font, "click or press enter to play again", worldHeight / 2f - 60);
        }
        largeFont.setColor(Color.WHITE);
        font.setColor(Color.WHITE);
        batch.end();
    }

    private void drawButtonBg(Rectangle b, boolean selected, boolean enabled) {
        boolean hover = enabled && b.contains(mouse.x, mouse.y);
        if (selected) shapeRenderer.setColor(ACCENT.r, ACCENT.g, ACCENT.b, 1f);
        else shapeRenderer.setColor(0.3f, 0.32f, 0.36f, 1f);
        shapeRenderer.rect(b.x - 2, b.y - 2, b.width + 4, b.height + 4);
        float base = hover ? 0.22f : 0.15f;
        if (selected) shapeRenderer.setColor(0.25f, 0.17f, 0.08f, 1f);
        else shapeRenderer.setColor(base, base + 0.01f, base + 0.03f, 1f);
        shapeRenderer.rect(b.x, b.y, b.width, b.height);
    }

    private void drawButtonLabel(Rectangle b, String text, boolean enabled) {
        font.setColor(enabled ? Color.WHITE : new Color(0.5f, 0.5f, 0.55f, 1f));
        layout.setText(font, text);
        font.draw(batch, text, b.x + (b.width - layout.width) / 2f, b.y + (b.height + layout.height) / 2f);
        font.setColor(Color.WHITE);
    }

    private void drawRightAligned(BitmapFont f, String text, float rightX, float y, Color color) {
        f.setColor(color);
        layout.setText(f, text);
        f.draw(batch, text, rightX - layout.width, y);
    }

    private void drawCentered(BitmapFont f, String text, float y) {
        layout.setText(f, text);
        f.draw(batch, text, (worldWidth - layout.width) / 2f, y);
    }

    @Override
    public void dispose() {
        shapeRenderer.dispose(); batch.dispose(); font.dispose(); largeFont.dispose();
        groundTexture.dispose(); baseTexture.dispose(); wallAtlasTexture.dispose();
        towerTexture.dispose(); enemySheet.dispose(); projectileTexture.dispose(); spawnTowerTexture.dispose();
        pixel.dispose(); glow.dispose();
    }
}
