package spacegame;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import java.util.List;

public class GamePanel extends JPanel implements ActionListener, KeyListener, java.awt.event.MouseListener {

    enum State { MENU, PLAYING, PAUSED, GAME_OVER, LEVEL_TRANSITION }

    private State state = State.MENU;

    // viewport and world sizes
    public static final int W       = 800;
    public static final int H       = 600;
    public static final int WORLD_W = 1600;
    public static final int WORLD_H = 1200;

    private Ship player;
    private final List<Asteroid> asteroids = new ArrayList<>();
    private final List<Bullet>   bullets   = new ArrayList<>();
    private final List<Enemy>    enemies   = new ArrayList<>();
    private final List<PowerUp>  powerups  = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final List<Mine>     mines     = new ArrayList<>();
    private final List<Missile>  missiles  = new ArrayList<>();

    private Vaydos vaydos = null;

    private int score     = 0;
    private int lives     = 7;
    private int level     = 1;
    private int highScore = 0;

    private int shotHits = 0; // total shots landed, ultimate unlocks at 100

    private int dbgFrames = 0; // was using this for fps testing, leaving it for now
    private boolean showDbg = false;

    private int dmgBoost = 0;       // stat from level bonuses, TODO: actually wire this into bullet damage
    private int powerupDropCount = 0;

    private int transitionTimer = 0;

    private boolean kLeft, kRight, kUp, kShoot, kShield;
    private boolean wasUltimate = false;

    // camera tracks the player in world space
    private double camX = WORLD_W / 2.0;
    private double camY = WORLD_H / 2.0;

    private final Random rand = new Random();

    private int[][] stars;

    // walks up from the compiled classes untill it finds SpaceGame.iml
    // thats the project root where the music files live
    private static final String MUSIC_DIR = findMusicDir();

    private static String findMusicDir() {
        try {
            File dir = new File(GamePanel.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            if (!dir.isDirectory()) dir = dir.getParentFile();

            for (int i = 0; i < 8; i++) {
                if (new File(dir, "SpaceGame.iml").exists())
                    return dir.getAbsolutePath() + File.separator;
                dir = dir.getParentFile();
                if (dir == null) break;
            }
        } catch (Exception e) { /* shrug */ }

        return System.getProperty("user.dir") + File.separator;
    }

    private static final String MUSIC_MENU      = MUSIC_DIR + "Burning Depths (Intro) - Sonic & All-Stars Racing Transformed [OST] - (320 Kbps).wav";
    private static final String MUSIC_GAME      = MUSIC_DIR + "Garoad - Commencing Simulation - (320 Kbps).wav";
    private static final String MUSIC_ULTIMATE  = MUSIC_DIR + "Hajime no Ippo_ The Fighting - Opening 3 _ Tumbling Dice - (320 Kbps).wav";
    private static final String MUSIC_GAMEOVER  = MUSIC_DIR + "Egg Carrier_ A Song That Keeps Us on the Move - Sonic Adventure [OST] - (320 Kbps).wav";
    private static final String MUSIC_VAYDOS    = MUSIC_DIR + "moondoesntshine.wav";
    private static final String SFX_LAUGH       = MUSIC_DIR + "Sonic.OMT evil laugh sound effect - (320 Kbps).wav";

    private static final String HS_FILE = System.getProperty("user.home") + "/.burningrangers_hs.txt";


    public GamePanel() {
        setPreferredSize(new Dimension(W, H));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(this);
        addMouseListener(this);

        // world size for wrapping
        GameObject.setScreenSize(WORLD_W, WORLD_H);

        generateStars();
        highScore = loadHighScore();

        javax.swing.Timer loop = new javax.swing.Timer(16, this);
        loop.start();

        SoundManager.playMenuMusic(MUSIC_MENU);
    }

    private void generateStars() {
        // more stars to cover the larger world
        stars = new int[420][3];
        for (int[] s : stars) {
            s[0] = rand.nextInt(WORLD_W);
            s[1] = rand.nextInt(WORLD_H);
            s[2] = 100 + rand.nextInt(155);
        }
    }

    private int loadHighScore() {
        try {
            BufferedReader br = new BufferedReader(new FileReader(HS_FILE));
            int hs = Integer.parseInt(br.readLine().trim());
            br.close();
            return hs;
        } catch (Exception e) { return 0; }
    }

    // TODO: maybe save level number too, not just score
    private void saveHighScore(int hs) {
        try {
            PrintWriter pw = new PrintWriter(new FileWriter(HS_FILE));
            pw.println(hs);
            pw.close();
        } catch (Exception e) { /* cant save, oh well */ }

        // was gonna write a full stats log too -- runs, avg score, etc
        // try {
        //     PrintWriter log = new PrintWriter(new FileWriter(HS_FILE + ".log", true));
        //     log.println(hs + "," + level + "," + System.currentTimeMillis());
        //     log.close();
        // } catch (Exception ignored) {}
    }


    private void startGame() {
        SoundManager.stopMenuMusic();
        SoundManager.stopUltimateMusic();
        SoundManager.stopGameOverMusic();
        wasUltimate = false;
        score = 0; lives = 7; level = 1; shotHits = 0;
        setupLevel();
        state = State.PLAYING;
        SoundManager.playGameMusic(MUSIC_GAME);
    }

    private void setupLevel() {
        asteroids.clear();
        bullets.clear();
        enemies.clear();
        powerups.clear();
        particles.clear();
        mines.clear();
        missiles.clear();
        vaydos = null;
        SoundManager.stopVaydosMusic();

        player = new Ship(new Vector2D(WORLD_W / 2.0, WORLD_H / 2.0));
        camX = WORLD_W / 2.0;
        camY = WORLD_H / 2.0;

        int numRocks = 6 + level * 2;
        // System.out.println("setup level " + level + " rocks=" + numRocks);
        for (int i = 0; i < numRocks; i++) spawnAsteroid();

        // mix of enemy types, start showing up level 3
        if (level >= 3) {
            for (int i = 0; i < (level - 2); i++) {
                int r = rand.nextInt(3);
                Enemy.Type t = r == 0 ? Enemy.Type.CHASER : r == 1 ? Enemy.Type.BOMBER : Enemy.Type.SCOUT;
                spawnEnemy(t);
            }
        }

        // 15% chance to get vaydos, starts at level 3
        if (level >= 3 && rand.nextInt(100) < 15) {
            double bx = (WORLD_W * 0.75 + rand.nextDouble() * 80) % WORLD_W;
            double by = (WORLD_H * 0.75 + rand.nextDouble() * 80) % WORLD_H;
            vaydos = new Vaydos(new Vector2D(bx, by));
            SoundManager.playVaydosMusic(MUSIC_VAYDOS);
        }

        handleLevelBonus(level);
    }

    // was building a level-up reward system, never finished the damage part
    private void handleLevelBonus(int lvl) {
        if (lvl % 2 == 0) {
            player.addShieldEnergy(40);
        }
        if (lvl % 3 == 0) {
            dmgBoost++;
            // TODO: pass dmgBoost into bullet somehow, Ship doesnt have a damage field yet
        }
        // was gonna show a litle popup here
        // upgradePopupTimer = 90;
    }

    private void spawnAsteroid() {
        Vector2D pos;
        if (rand.nextBoolean())
            pos = new Vector2D(rand.nextInt(WORLD_W), rand.nextBoolean() ? -55.0 : WORLD_H + 55.0);
        else
            pos = new Vector2D(rand.nextBoolean() ? -55.0 : WORLD_W + 55.0, rand.nextInt(WORLD_H));

        double spd = 0.8 + rand.nextDouble() * 1.5 + level * 0.1;
        double a = rand.nextDouble() * Math.PI * 2;
        double vx = Math.cos(a) * spd;
        double vy = Math.sin(a) * spd;
        asteroids.add(new Asteroid(pos, new Vector2D(vx, vy), Asteroid.Size.LARGE));
    }

    private void spawnEnemy(Enemy.Type type) {
        Vector2D pos;
        if (rand.nextBoolean())
            pos = new Vector2D(rand.nextInt(WORLD_W), rand.nextBoolean() ? 0.0 : (double) WORLD_H);
        else
            pos = new Vector2D(rand.nextBoolean() ? 0.0 : (double) WORLD_W, rand.nextInt(WORLD_H));
        enemies.add(new Enemy(pos, type));
    }


    @Override
    public void actionPerformed(ActionEvent e) {
        update();
        repaint();
    }

    private void update() {
        if (state == State.LEVEL_TRANSITION) {
            transitionTimer--;
            particles.removeIf(p -> { p.update(); return !p.isActive(); });
            if (transitionTimer <= 0) {
                level++;
                setupLevel();
                state = State.PLAYING;
            }
            return;
        }

        if (state != State.PLAYING) return;

        if (kLeft)  player.rotateLeft();
        if (kRight) player.rotateRight();

        if (kUp) {
            player.thrust();
            double a = player.getAngle();
            double backX = Math.cos(a + Math.PI);
            double backY = Math.sin(a + Math.PI);

            for (int i = 0; i < 3; i++) {
                double spread = (rand.nextDouble() - 0.5) * 1.4;
                double spd    = 1.2 + rand.nextDouble() * 2.8;
                Vector2D ppos = player.getPosition().add(new Vector2D(backX * 17, backY * 17));
                Vector2D pvel = new Vector2D(Math.cos(a + Math.PI + spread) * spd, Math.sin(a + Math.PI + spread) * spd);
                Color c = rand.nextInt(4) == 0 ? new Color(200, 240, 255) : new Color(0, 170 + rand.nextInt(85), 255);
                particles.add(new Particle(ppos, pvel, 10 + rand.nextInt(12), c));
            }
        }

        player.setShield(kShield);

        if (kShoot) {
            if (player.isUltimate()) {
                player.advanceLaserSweep();
                List<Bullet> lazers = player.shootUltimate();
                if (lazers != null) { bullets.addAll(lazers); SoundManager.playShoot(); }
            } else {
                Bullet b = player.shoot();
                if (b != null) { bullets.add(b); SoundManager.playShoot(); }
            }
        }

        player.update();

        // +1 here because the camera was lagging one frame behind, looked weird
        camX = player.getPosition().x;
        camY = player.getPosition().y;

        // check if form just ran out
        boolean nowUltimate = player.isUltimate();
        if (wasUltimate && !nowUltimate) {
            SoundManager.stopUltimateMusic();
            SoundManager.playGameMusic(MUSIC_GAME);
        }
        wasUltimate = nowUltimate;

        for (Asteroid a : asteroids) a.update();

        bullets.removeIf(b -> { b.update(); return !b.isActive(); });

        for (Enemy en : enemies) {
            en.update(player.getPosition());
            Bullet eb = en.tryShoot(player.getPosition());
            if (eb != null) bullets.add(eb);
            Mine em = en.tryDropMine();
            if (em != null) mines.add(em);
        }

        if (vaydos != null && vaydos.isActive()) {
            vaydos.update(player.getPosition());
            List<Bullet> vShots = vaydos.tryShoot(player.getPosition());
            if (vShots != null) bullets.addAll(vShots);
            Missile ms = vaydos.tryLaunchMissile(player.getPosition());
            if (ms != null) missiles.add(ms);
            Mine vm = vaydos.tryDropMine();
            if (vm != null) mines.add(vm);

            // volume based on how close the player is, accounts for world wrapping
            double dx = Math.abs(player.getPosition().x - vaydos.getPosition().x);
            double dy = Math.abs(player.getPosition().y - vaydos.getPosition().y);
            if (dx > WORLD_W / 2.0) dx = WORLD_W - dx;
            if (dy > WORLD_H / 2.0) dy = WORLD_H - dy;
            double dist = Math.sqrt(dx * dx + dy * dy);

            float minDist = 120f;
            float maxDist = 950f;
            float t = (float)((Math.min(maxDist, Math.max(minDist, dist)) - minDist) / (maxDist - minDist));
            // t=0 is right next to boss (full volume), t=1 is far away (silent)
            SoundManager.setVaydosVolume(-55f * t);
        }

        for (Mine m : mines) m.update();

        missiles.removeIf(ms -> { ms.updateHoming(player.getPosition()); return !ms.isActive(); });

        powerups.removeIf(pu -> { pu.update(); return !pu.isActive(); });
        particles.removeIf(p  -> { p.update();  return !p.isActive(); });

        checkCollisions();

        long livingRocks   = asteroids.stream().filter(Asteroid::isActive).count();
        long livingEnemies = enemies.stream().filter(Enemy::isActive).count();
        boolean bossAlive  = vaydos != null && vaydos.isActive();

        if (livingRocks == 0 && livingEnemies == 0 && !bossAlive) {
            SoundManager.playLevelUp();
            state = State.LEVEL_TRANSITION;
            transitionTimer = 160;
        }

        asteroids.removeIf(a  -> !a.isActive());
        enemies.removeIf(en   -> !en.isActive());
        mines.removeIf(m      -> !m.isActive());
    }


    private void checkCollisions() {
        List<Asteroid> toAdd = new ArrayList<>();

        // player bullets vs world
        for (Bullet b : bullets) {
            if (!b.isActive() || !b.isFromPlayer()) continue;

            for (Asteroid a : asteroids) {
                if (!a.isActive() || !b.collidesWith(a)) continue;
                b.setActive(false);
                a.setActive(false);
                registerHit();
                score += scoreFor(a.getSize());
                explode(a.getPosition(), a.getSize() == Asteroid.Size.LARGE ? 22 : 11);
                SoundManager.playExplosion();
                Collections.addAll(toAdd, a.split());
                if (rand.nextInt(5) == 0) dropPowerUp(a.getPosition());
                break;
            }
            if (!b.isActive()) continue;

            for (Enemy en : enemies) {
                if (!en.isActive() || !b.collidesWith(en)) continue;
                b.setActive(false);
                registerHit();
                en.damage(1);
                if (!en.isActive()) {
                    score += scoreForEnemy(en.getType());
                    explode(en.getPosition(), 16);
                    SoundManager.playExplosion();
                    if (rand.nextInt(3) == 0) dropPowerUp(en.getPosition());
                }
                break;
            }
            if (!b.isActive()) continue;

            if (vaydos != null && vaydos.isActive() && b.collidesWith(vaydos)) {
                b.setActive(false);
                registerHit();
                vaydos.damage(b.isLaser() ? 3 : 1);
                if (!vaydos.isActive()) {
                    score += 5000;
                    explode(vaydos.getPosition(), 60);
                    SoundManager.playExplosion();
                    SoundManager.stopVaydosMusic();
                }
            }
            if (!b.isActive()) continue;

            for (Mine m : mines) {
                if (!m.isActive() || !b.collidesWith(m)) continue;
                b.setActive(false);
                registerHit();
                m.setActive(false);
                explode(m.getPosition(), 10);
                break;
            }
            if (!b.isActive()) continue;

            for (Missile ms : missiles) {
                if (!ms.isActive() || !b.collidesWith(ms)) continue;
                b.setActive(false);
                registerHit();
                ms.setActive(false);
                explode(ms.getPosition(), 7);
                break;
            }
        }

        // hazards vs player
        if (!player.isInvincible()) {

            for (Bullet b : bullets) {
                if (!b.isActive() || b.isFromPlayer()) continue;
                if (!b.collidesWith(player)) continue;
                b.setActive(false);
                if (player.hasShield() || player.isUltimate()) {
                    SoundManager.playShieldHit();
                } else { hitPlayer(); return; }
            }

            for (Asteroid a : asteroids) {
                if (!a.isActive() || !player.collidesWith(a)) continue;
                a.setActive(false);
                Collections.addAll(toAdd, a.split());
                explode(a.getPosition(), 12);
                if (player.hasShield() || player.isUltimate()) {
                    SoundManager.playShieldHit();
                } else { hitPlayer(); asteroids.addAll(toAdd); return; }
                break;
            }

            for (Enemy en : enemies) {
                if (!en.isActive() || !player.collidesWith(en)) continue;
                if (player.hasShield() || player.isUltimate()) {
                    SoundManager.playShieldHit();
                } else { hitPlayer(); asteroids.addAll(toAdd); return; }
                break;
            }

            for (Mine m : mines) {
                if (!m.isActive() || !m.inTriggerRange(player.getPosition())) continue;
                m.setActive(false);
                explode(m.getPosition(), 30);
                SoundManager.playExplosion();
                if (player.hasShield() || player.isUltimate()) {
                    SoundManager.playShieldHit();
                } else { hitPlayer(); asteroids.addAll(toAdd); return; }
                break;
            }

            for (Missile ms : missiles) {
                if (!ms.isActive() || !ms.collidesWith(player)) continue;
                ms.setActive(false);
                explode(ms.getPosition(), 20);
                SoundManager.playExplosion();
                if (player.hasShield() || player.isUltimate()) {
                    SoundManager.playShieldHit();
                } else { hitPlayer(); asteroids.addAll(toAdd); return; }
                break;
            }

            if (vaydos != null && vaydos.isActive() && player.collidesWith(vaydos)) {
                if (player.hasShield() || player.isUltimate()) {
                    SoundManager.playShieldHit();
                    player.makeInvincible(20);
                } else { hitPlayer(); asteroids.addAll(toAdd); return; }
            }
        }

        for (PowerUp pu : powerups) {
            if (!pu.isActive() || !player.collidesWith(pu)) continue;
            applyPowerUp(pu.getType());
            pu.setActive(false);
            SoundManager.playPowerUp();
        }

        asteroids.addAll(toAdd);
    }


    private void hitPlayer() {
        explode(player.getPosition(), 25);
        SoundManager.playDeath();
        lives--;
        if (lives < 0) lives = 0;
        if (lives <= 0) {
            if (score > highScore) { highScore = score; saveHighScore(highScore); }
            SoundManager.stopGameMusic();
            SoundManager.stopUltimateMusic();
            state = State.GAME_OVER;
            SoundManager.playGameOverMusic(MUSIC_GAMEOVER);
        } else {
            player.makeInvincible(120);
        }
    }

    private void explode(Vector2D pos, int count) {
        for (int i = 0; i < count; i++) {
            double a   = rand.nextDouble() * Math.PI * 2;
            double spd = 0.8 + rand.nextDouble() * 3.0;
            particles.add(new Particle(pos.copy(), new Vector2D(Math.cos(a) * spd, Math.sin(a) * spd), 25 + rand.nextInt(35)));
        }
    }

    private void dropPowerUp(Vector2D pos) {
        powerupDropCount++;
        // ultimate is rarer now -- about 1 in 150 asteroid kills overall
        if (rand.nextInt(30) == 0 && !player.isUltimate()) {
            powerups.add(new PowerUp(pos.copy(), PowerUp.Type.ULTIMATE));
        } else {
            PowerUp.Type[] types = { PowerUp.Type.SHIELD_RECHARGE, PowerUp.Type.EXTRA_LIFE, PowerUp.Type.RAPID_FIRE };
            powerups.add(new PowerUp(pos.copy(), types[rand.nextInt(types.length)]));
        }
    }

    private void applyPowerUp(PowerUp.Type t) {
        switch (t) {
            case SHIELD_RECHARGE: player.addShieldEnergy(120); break;
            case EXTRA_LIFE:      lives++; break;
            case RAPID_FIRE:      player.activateRapidFire(300); break;

            case ULTIMATE:
                player.activateUltimate();
                SoundManager.playWav(SFX_LAUGH);
                SoundManager.stopGameMusic();
                SoundManager.playUltimateMusic(MUSIC_ULTIMATE);

                for (int i = 0; i < 55; i++) {
                    double a   = rand.nextDouble() * Math.PI * 2;
                    double spd = 1.5 + rand.nextDouble() * 5.5;
                    Color c = rand.nextInt(3) == 0 ? new Color(255, 80, 110) : new Color(180 + rand.nextInt(70), 0, rand.nextInt(40));
                    particles.add(new Particle(player.getPosition().copy(), new Vector2D(Math.cos(a) * spd, Math.sin(a) * spd), 35 + rand.nextInt(35), c));
                }
                SoundManager.playLevelUp();
                break;
        }
    }

    private void registerHit() {
        if (player.isUltimate()) return; // dont count hits during form
        shotHits++;
        if (shotHits >= 100) {
            shotHits = 0;
            applyPowerUp(PowerUp.Type.ULTIMATE);
        }
    }

    private int scoreFor(Asteroid.Size s) {
        switch (s) {
            case LARGE:  return 20;
            case MEDIUM: return 50;
            case SMALL:  return 100;
            default: return 0;
        }
    }

    private int scoreForEnemy(Enemy.Type t) {
        switch (t) {
            case CHASER: return 350;
            case BOMBER: return 300;
            default:     return 200;
        }
    }


    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        AffineTransform screenTx = g2.getTransform(); // need this to get back to screen space later

        if (state == State.MENU) {
            drawStars(g2);
            drawMenu(g2);
            return;
        }

        g2.translate(W / 2.0 - camX, H / 2.0 - camY);

        drawStars(g2);

        for (Particle p  : particles) drawObj(g2, p);
        for (PowerUp  pu : powerups)  drawObj(g2, pu);
        for (Asteroid a  : asteroids) drawObj(g2, a);
        for (Mine     m  : mines)     drawObj(g2, m);
        for (Missile  ms : missiles)  drawObj(g2, ms);
        for (Enemy    en : enemies)   drawObj(g2, en);
        for (Bullet   b  : bullets)   drawObj(g2, b);

        if (vaydos != null && vaydos.isActive()) drawObj(g2, vaydos);

        if (state != State.GAME_OVER) player.draw(g2);

        g2.setTransform(screenTx);

        drawHUD(g2);
        drawMinimap(g2);

        if (state == State.PAUSED)
            drawOverlay(g2, "PAUSED", "Press P to resume");
        else if (state == State.GAME_OVER)
            drawOverlay(g2, "GAME OVER", "Score: " + score + "    Press Enter to play again");
        else if (state == State.LEVEL_TRANSITION)
            drawOverlay(g2, "LEVEL " + level + " COMPLETE!", "Get ready...");
    }

    // handles world edge wrapping so objects dont vanish at the borders
    private void drawObj(Graphics2D g2, GameObject obj) {
        double ox = obj.getPosition().x;
        double oy = obj.getPosition().y;
        double ax = ox, ay = oy;

        if (ox - camX >  WORLD_W / 2.0) ax -= WORLD_W;
        else if (camX - ox > WORLD_W / 2.0) ax += WORLD_W;

        if (oy - camY >  WORLD_H / 2.0) ay -= WORLD_H;
        else if (camY - oy > WORLD_H / 2.0) ay += WORLD_H;

        if (Math.abs(ax - ox) > 0.01 || Math.abs(ay - oy) > 0.01) {
            AffineTransform saved = g2.getTransform();
            g2.translate(ax - ox, ay - oy);
            obj.draw(g2);
            g2.setTransform(saved);
        } else {
            obj.draw(g2);
        }
    }

    private void drawStars(Graphics2D g) {
        for (int[] s : stars) {
            int b = s[2];
            g.setColor(new Color(b, b, Math.min(255, b + 30)));
            g.fillRect(s[0], s[1], 1, 1);
        }
    }

    private void drawMenu(Graphics2D g) {
        g.setColor(new Color(80, 190, 255));
        g.setFont(new Font("Monospaced", Font.BOLD, 56));
        String title = "BURNING RANGERS";
        FontMetrics fm = g.getFontMetrics();
        g.drawString(title, (W - fm.stringWidth(title)) / 2, 165);

        g.setColor(new Color(180, 180, 180));
        g.setFont(new Font("Monospaced", Font.PLAIN, 20));

        String[] lines = {
            "Press ENTER to start", "",
            "CONTROLS",
            "LEFT / RIGHT   Rotate ship",
            "UP             Thrust",
            "LEFT CLICK     Shoot",
            "RIGHT CLICK    Shield (rechargeable)",
            "P              Pause"
        };

        int y = 250;
        for (String line : lines) {
            fm = g.getFontMetrics();
            if (line.equals("CONTROLS"))  g.setColor(Color.WHITE);
            else if (line.isEmpty())       g.setColor(Color.WHITE);
            else                           g.setColor(new Color(180, 180, 180));
            g.drawString(line, (W - fm.stringWidth(line)) / 2, y);
            y += 28;
        }

        if (highScore > 0) {
            g.setColor(new Color(255, 215, 0));
            g.setFont(new Font("Monospaced", Font.BOLD, 20));
            String hs = "High Score: " + highScore;
            fm = g.getFontMetrics();
            g.drawString(hs, (W - fm.stringWidth(hs)) / 2, y + 25);
        }
    }

    private void drawHUD(Graphics2D g) {
        g.setFont(new Font("Monospaced", Font.BOLD, 18));
        g.setColor(Color.WHITE);
        g.drawString("Score: " + score, 10, 24);
        g.drawString("Level: " + level, W / 2 - 40, 24);
        g.drawString("Lives: " + lives, W - 115, 24);

        // shield bar
        int bx = 10, by = 34, bw = 110, bh = 9;
        g.setColor(new Color(30, 30, 60));
        g.fillRect(bx, by, bw, bh);
        double pct  = player.getShieldEnergy() / (double) player.getMaxShieldEnergy();
        g.setColor(new Color(0, 130, 255));
        g.fillRect(bx, by, (int)(bw * pct), bh);
        g.setColor(Color.DARK_GRAY);
        g.drawRect(bx, by, bw, bh);
        g.setFont(new Font("Monospaced", Font.PLAIN, 10));
        g.setColor(Color.LIGHT_GRAY);
        g.drawString("SHIELD", bx + 36, by + 9);

        // form charge bar
        if (!player.isUltimate()) {
            int hx = 10, hy = 50, hw = 110, hh = 7;
            g.setColor(new Color(30, 20, 40));
            g.fillRect(hx, hy, hw, hh);
            g.setColor(new Color(180, 0, 255));
            g.fillRect(hx, hy, (int)(hw * shotHits / 100.0), hh);
            g.setColor(Color.DARK_GRAY);
            g.drawRect(hx, hy, hw, hh);
            g.setFont(new Font("Monospaced", Font.PLAIN, 10));
            g.setColor(new Color(180, 130, 220));
            g.drawString("FORM " + shotHits + "/100", hx + 18, hy + 9);
        }

        // ultimate countdown
        if (player.isUltimate()) {
            int secs = (player.getUltimateTimer() + 59) / 60;
            g.setFont(new Font("Monospaced", Font.BOLD, 15));
            if (secs <= 3 && (player.getUltimateTimer() / 8) % 2 == 0) g.setColor(Color.WHITE);
            else g.setColor(new Color(255, 50, 80));
            String txt = "ULTIMATE  " + secs + "s";
            FontMetrics fm2 = g.getFontMetrics();
            g.drawString(txt, (W - fm2.stringWidth(txt)) / 2, 50);
        }

        // high score
        if (highScore > 0) {
            g.setFont(new Font("Monospaced", Font.PLAIN, 12));
            g.setColor(new Color(200, 180, 50));
            g.drawString("HI: " + highScore, W / 2 - 33, 45);
        }

        // vaydos warning in corner
        if (vaydos != null && vaydos.isActive()) {
            g.setFont(new Font("Monospaced", Font.BOLD, 13));
            g.setColor(new Color(255, 50, 50));
            g.drawString("! VAYDOS !", W - 108, 50);
        }
    }

    private void drawMinimap(Graphics2D g) {
        int mw = 160, mh = 120;
        int mx = W - mw - 8;
        int my = H - mh - 8;

        g.setColor(new Color(0, 0, 0, 160));
        g.fillRect(mx, my, mw, mh);
        g.setColor(new Color(55, 55, 75));
        g.drawRect(mx, my, mw, mh);

        double sx = (double) mw / WORLD_W;
        double sy = (double) mh / WORLD_H;

        // asteroids
        g.setColor(new Color(175, 140, 100, 170));
        for (Asteroid a : asteroids) {
            if (!a.isActive()) continue;
            g.fillRect(mx + (int)(a.getPosition().x * sx), my + (int)(a.getPosition().y * sy), 2, 2);
        }

        // mines
        g.setColor(new Color(255, 220, 0, 200));
        for (Mine m : mines) {
            if (!m.isActive()) continue;
            g.fillRect(mx + (int)(m.getPosition().x * sx), my + (int)(m.getPosition().y * sy), 2, 2);
        }

        // enemies
        g.setColor(new Color(220, 60, 60, 210));
        for (Enemy en : enemies) {
            if (!en.isActive()) continue;
            int px = mx + (int)(en.getPosition().x * sx);
            int py = my + (int)(en.getPosition().y * sy);
            g.fillRect(px - 1, py - 1, 3, 3);
        }

        // missiles
        g.setColor(new Color(255, 140, 0, 200));
        for (Missile ms : missiles) {
            if (!ms.isActive()) continue;
            g.fillRect(mx + (int)(ms.getPosition().x * sx), my + (int)(ms.getPosition().y * sy), 2, 2);
        }

        // vaydos
        if (vaydos != null && vaydos.isActive()) {
            g.setColor(new Color(255, 0, 200, 230));
            int px = mx + (int)(vaydos.getPosition().x * sx);
            int py = my + (int)(vaydos.getPosition().y * sy);
            g.fillOval(px - 3, py - 3, 7, 7);
        }

        // player
        g.setColor(Color.WHITE);
        int ppx = mx + (int)(player.getPosition().x * sx);
        int ppy = my + (int)(player.getPosition().y * sx);
        g.fillOval(ppx - 2, ppy - 2, 5, 5);

        // viewport rectangle
        g.setColor(new Color(100, 180, 255, 100));
        int vx = mx + (int)((camX - W / 2.0) * sx);
        int vy = my + (int)((camY - H / 2.0) * sy);
        g.drawRect(vx, vy, (int)(W * sx), (int)(H * sy));

        // label
        g.setFont(new Font("Monospaced", Font.PLAIN, 9));
        g.setColor(new Color(120, 120, 140));
        g.drawString("MAP", mx + 3, my + 10);
    }

    private void drawOverlay(Graphics2D g, String heading, String sub) {
        g.setColor(new Color(0, 0, 0, 160));
        g.fillRect(0, 0, W, H);

        g.setColor(new Color(255, 215, 0));
        g.setFont(new Font("Monospaced", Font.BOLD, 38));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(heading, (W - fm.stringWidth(heading)) / 2, H / 2 - 25);

        g.setColor(Color.WHITE);
        g.setFont(new Font("Monospaced", Font.PLAIN, 19));
        fm = g.getFontMetrics();
        g.drawString(sub, (W - fm.stringWidth(sub)) / 2, H / 2 + 22);
    }


    @Override
    public void keyPressed(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_LEFT:  kLeft   = true; break;
            case KeyEvent.VK_RIGHT: kRight  = true; break;
            case KeyEvent.VK_UP:    kUp     = true; break;
            case KeyEvent.VK_A:     kLeft   = true; break;
            case KeyEvent.VK_D:     kRight  = true; break;
            case KeyEvent.VK_W:     kUp     = true; break;
            case KeyEvent.VK_SPACE: kShoot  = true; break;

            case KeyEvent.VK_ENTER:
                if (state == State.MENU || state == State.GAME_OVER) startGame();
                break;

            case KeyEvent.VK_P:
                if      (state == State.PLAYING) state = State.PAUSED;
                else if (state == State.PAUSED)  state = State.PLAYING;
                break;
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_LEFT:  kLeft   = false; break;
            case KeyEvent.VK_RIGHT: kRight  = false; break;
            case KeyEvent.VK_UP:    kUp     = false; break;
            case KeyEvent.VK_A:     kLeft   = false; break;
            case KeyEvent.VK_D:     kRight  = false; break;
            case KeyEvent.VK_W:     kUp     = false; break;
            case KeyEvent.VK_SPACE: kShoot  = false; break;
        }
    }

    @Override public void keyTyped(KeyEvent e) {}

    @Override public void mousePressed(MouseEvent e) {
        if (e.getButton() == MouseEvent.BUTTON1) kShoot  = true;
        if (e.getButton() == MouseEvent.BUTTON3) kShield = true;
    }

    @Override public void mouseReleased(MouseEvent e) {
        if (e.getButton() == MouseEvent.BUTTON1) kShoot  = false;
        if (e.getButton() == MouseEvent.BUTTON3) kShield = false;
    }
    @Override public void mouseClicked(MouseEvent e)  {}
    @Override public void mouseEntered(MouseEvent e)  {}
    @Override public void mouseExited(MouseEvent e)   {}
}
