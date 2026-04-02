package spacegame;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

public class Ship extends GameObject {

    private double angle;
    private static BufferedImage shipImg;
    private static BufferedImage demonShipImg;

    static {
        try {
            shipImg = ImageIO.read(Ship.class.getResourceAsStream("ship.png"));
        } catch (Exception e) {
            shipImg = null; // fallback to polygon if image fails
        }
        try {
            demonShipImg = ImageIO.read(Ship.class.getResourceAsStream("demonship.png"));
        } catch (Exception e) {
            demonShipImg = null;
        }
    }

    private boolean thrusting = false;
    private boolean shieldOn  = false;

    private int shieldEnergy;
    private static final int MAX_SHIELD = 200;

    private int invincTimer = 0;
    private int fireCooldown = 0;
    private int fireRate = 12;
    private int rapidTimer = 0;

    private int ultimateTimer   = 0;
    private int laserSweepTick  = 0;
    private static final int ULTIMATE_DURATION = 1800; // 30 seconds at 60fps

    private static final double TURN       = 0.068;
    private static final double THRUST_AMT = 0.18;
    private static final double MAX_SPD    = 8.0;
    // private static final double FRICTION = 0.975; // was too slidey
    // private static final double FRICTION = 0.988; // too floaty, barely slowed down
    private static final double FRICTION   = 0.955;


    public Ship(Vector2D pos) {
        super(pos, new Vector2D(0, 0), 15);
        angle = -Math.PI / 2.0; // point upwards initaly
        shieldEnergy = MAX_SHIELD;
        invincTimer = 120;
    }

    public void rotateLeft()  { angle -= TURN; }
    public void rotateRight() { angle += TURN; }

    public void thrust() {
        thrusting = true;
        double thrust = ultimateTimer > 0 ? THRUST_AMT * 2.2 : THRUST_AMT;
        Vector2D t = new Vector2D(Math.cos(angle), Math.sin(angle)).scale(thrust);
        velocity.addInPlace(t);
        double cap = ultimateTimer > 0 ? MAX_SPD * 2.0 : MAX_SPD;
        if (velocity.magnitude() > cap)
            velocity = velocity.normalize().scale(cap);
    }

    @Override
    public void update() {
        velocity = velocity.scale(FRICTION);
        super.update();

        if (invincTimer  > 0) invincTimer--;
        if (fireCooldown > 0) fireCooldown--;

        if (shieldOn && shieldEnergy > 0) {
            shieldEnergy--;
        } else if (!shieldOn && shieldEnergy < MAX_SHIELD) {
            shieldEnergy = Math.min(MAX_SHIELD, shieldEnergy + 1);
        }


        if (rapidTimer > 0) {
            rapidTimer--;
            fireRate = 5;
        } else {
            fireRate = 12;
        }

        if (ultimateTimer > 0) ultimateTimer--;

        thrusting = false;
    }

    @Override
    public void draw(Graphics2D g) {
        if (!active) return;

        // blink during invincibilty frames
        if (invincTimer > 0 && (invincTimer / 5) % 2 == 0) return;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(position.x, position.y);
        g2.rotate(angle + Math.PI / 2.0);

        // thruster flame when acellerating
        if (thrusting) {
            int flameH = 16 + (int)(Math.random() * 10);
            int[] fx = { -4,  0,  4 };
            int[] fy = { 17, 17 + flameH, 17 };
            g2.setColor(new Color(255, 140, 0, 200));
            g2.fillPolygon(fx, fy, 3);
        }

        if (ultimateTimer > 0 && demonShipImg != null) {
            // bigger demon form
            int w = 60, h = 76;
            g2.drawImage(demonShipImg, -w/2, -h/2, w, h, null);
        } else if (shipImg != null) {
            int w = 40, h = 56;
            g2.drawImage(shipImg, -w/2, -h/2, w, h, null);
        } else {
            // fallback shape if image didnt load
            int[] sx = { 0, -10,  0, 10 };
            int[] sy = {-15,  10,  5, 10 };
            g2.setColor(new Color(80, 190, 255));
            g2.fillPolygon(sx, sy, 4);
        }

        g2.dispose();

        // red aura when in ultimate form
        if (ultimateTimer > 0) {
            int px = (int) position.x;
            int py = (int) position.y;
            int glowR = 34 + (int)(Math.sin(ultimateTimer * 0.18) * 7);
            int glowA = (int)(Math.sin(ultimateTimer * 0.18) * 40 + 65);
            g.setColor(new Color(255, 0, 40, glowA));
            g.fillOval(px - glowR, py - glowR, glowR * 2, glowR * 2);
            g.setColor(new Color(255, 50, 80, 190));
            g.drawOval(px - 28, py - 28, 56, 56);

            // warn player when almost out -- last 3 seconds
            if (ultimateTimer < 180 && (ultimateTimer / 8) % 2 == 0) {
                g.setColor(new Color(255, 255, 255, 120));
                g.drawOval(px - 32, py - 32, 64, 64);
            }
        }

        if (shieldOn && shieldEnergy > 0) {
            int alpha = Math.min(200, shieldEnergy + 50);
            int r = (int) radius + 9;
            int px = (int) position.x;
            int py = (int) position.y;

            g.setColor(new Color(0, 140, 255, alpha / 3));
            g.fillOval(px - r, py - r, r * 2, r * 2);
            g.setColor(new Color(80, 200, 255, alpha));
            g.drawOval(px - r, py - r, r * 2, r * 2);
        }
    }

    public Bullet shoot() {
        if (fireCooldown > 0) return null;
        fireCooldown = fireRate;

        double spd = 12.5;
        Vector2D dir = new Vector2D(Math.cos(angle), Math.sin(angle));
        Vector2D bvel = dir.scale(spd).add(velocity);
        Vector2D bpos = position.add(dir.scale(22)); // 22 not 20, was clipping the ship nose
        return new Bullet(bpos, bvel, true);
    }

    public void setShield(boolean on) { shieldOn = on; }

    public boolean isInvincible() { return invincTimer > 0; }

    public boolean hasShield() { return shieldOn && shieldEnergy > 0; }

    public void makeInvincible(int frames) { invincTimer = frames; }

    public void activateRapidFire(int dur) { rapidTimer = dur; }

    public void addShieldEnergy(int amt) {
        // dont let it go over max, was causing a display bug before
        shieldEnergy = Math.min(MAX_SHIELD, shieldEnergy + amt);
    }

    public int getShieldEnergy()    { return shieldEnergy; }
    public int getMaxShieldEnergy() { return MAX_SHIELD; }
    public double getAngle()        { return angle; }

    public void activateUltimate() {
        ultimateTimer  = ULTIMATE_DURATION;
        laserSweepTick = 0;
        // System.out.println("ultimate activated, duration=" + ULTIMATE_DURATION);
    }

    public boolean isUltimate()    { return ultimateTimer > 0; }
    public int getUltimateTimer()  { return ultimateTimer; }


    // called each frame the player holds shoot during ultimate
    public void advanceLaserSweep() { laserSweepTick++; }

    public List<Bullet> shootUltimate() {
        if (fireCooldown > 0) return null;
        fireCooldown = fireRate;

        List<Bullet> out = new ArrayList<>();
        double spd = 14.0;

        // outer two lazers sweep up to 50 degrees based on how long shoot is held
        double sweep = Math.sin(laserSweepTick * 0.05) * Math.toRadians(50);
        double[] offsets = { -sweep, 0.0, sweep };

        for (double off : offsets) {
            double a    = angle + off;
            Vector2D dir  = new Vector2D(Math.cos(a), Math.sin(a));
            Vector2D bvel = dir.scale(spd).add(velocity);
            Vector2D bpos = position.add(dir.scale(26));
            out.add(new Bullet(bpos, bvel, true, true));
        }

        return out;
    }
}
