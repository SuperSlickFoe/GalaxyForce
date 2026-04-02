package spacegame;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Vaydos extends GameObject {

    public static final int MAX_HP = 900;
    private int hp = MAX_HP;

    private int shootTimer = 0;
    private int missileTimer = 0;
    private int mineTimer = 0;
    private int chargeTimer = 0;

    private boolean charging = false;
    private double chargeAngle = 0;
    private double angle = 0;
    private int tick = 0;

    private int debugPhase = 0; // 1, 2 or 3 -- set this to watch phase transitions

    private static final Random rand = new Random();


    public Vaydos(Vector2D pos) {
        super(pos, new Vector2D(0.6, 0.4), 58);
    }

    public void update(Vector2D playerPos) {
        tick++;

        Vector2D toPlayer = playerPos.subtract(position);
        double dist = toPlayer.magnitude();
        Vector2D dir = toPlayer.normalize();
        angle = Math.atan2(dir.y, dir.x);

        // System.out.println("vaydos tick=" + tick + " hp=" + hp + " dist=" + (int)dist);

        if (charging) {
            velocity = new Vector2D(Math.cos(chargeAngle), Math.sin(chargeAngle)).scale(7.5);
            chargeTimer--;
            if (chargeTimer <= 0) {
                charging = false;
                velocity = dir.scale(1.2);
            }
        } else {
            double spd = isPhase3() ? 2.1 : isPhase2() ? 1.5 : 0.9;
            velocity = dist < 190 ? dir.scale(-spd * 0.6) : dir.scale(spd);
        }

        super.update();

        if (shootTimer > 0)   shootTimer--;
        if (missileTimer > 0) missileTimer--;
        if (mineTimer > 0)    mineTimer--;

        // charge dash only in phase 2+
        // TODO might be cool to do two charges back to back in phase3 sometime
        if (isPhase2() && !charging && tick % 220 == 0) {
            charging = true;
            chargeAngle = angle;
            chargeTimer = 45;
        }

        int p = isPhase3() ? 3 : isPhase2() ? 2 : 1;
        if (p != debugPhase) debugPhase = p;
    }

    public List<Bullet> tryShoot(Vector2D playerPos) {
        int rate = isPhase3() ? 38 : isPhase2() ? 58 : 88;
        if (shootTimer > 0) return null;
        shootTimer = rate;

        List<Bullet> out = new ArrayList<>();
        double baseA = Math.atan2(playerPos.y - position.y, playerPos.x - position.x);
        int count = isPhase3() ? 5 : isPhase2() ? 3 : 1;
        double step = Math.toRadians(22);

        if (count == 1) {
            double spread = (rand.nextDouble() - 0.5) * 0.3;
            Vector2D bv = new Vector2D(Math.cos(baseA + spread), Math.sin(baseA + spread)).scale(5.5);
            out.add(new Bullet(position.copy(), bv, false));
        } else {
            double startA = baseA - step * (count - 1) / 2.0;
            for (int i = 0; i < count; i++) {
                double a = startA + i * step;
                out.add(new Bullet(position.copy(), new Vector2D(Math.cos(a), Math.sin(a)).scale(5.5), false));
            }
        }

        return out;
    }

    public Missile tryLaunchMissile(Vector2D playerPos) {
        int rate = isPhase2() ? 175 : 280;
        if (missileTimer > 0) return null;
        missileTimer = rate;
        Vector2D mdir = playerPos.subtract(position).normalize();
        return new Missile(position.copy(), mdir);
    }

    public Mine tryDropMine() {
        if (!isPhase2()) return null;
        int rate = isPhase3() ? 110 : 200;
        if (mineTimer > 0) return null;
        mineTimer = rate;
        return new Mine(position.copy());
    }

    public void damage(int amt) {
        hp -= amt;
        if (hp < 0) hp = 0;
        if (hp == 0) active = false;
    }

    public int getHp() { return hp; }
    public boolean isPhase2()   { return hp <= MAX_HP / 2; }
    public boolean isPhase3()   { return hp <= MAX_HP / 4; }
    public boolean isCharging() { return charging; }

    @Override
    public void update() { /* dont call this one -- use update(playerPos) */ }

    // had a whole "true form" idea for when hp hits 0 the first time
    // vaydos was gonna survive at 1hp and go berserk for 10 seconds
    // gave up on it, too much work to hook into gamePanel properly
    @SuppressWarnings("unused")
    private void enrage() {
        // velocity = velocity.scale(3.0);
        // hp = 1;
        // shootTimer = 0;
        // TODO spinning bullet ring here?
        // int bulletCount = 16;
        // for (int i = 0; i < bulletCount; i++) { ... }
    }

    @Override
    public void draw(Graphics2D g) {
        if (!active) return;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(position.x, position.y);
        g2.rotate(angle + Math.PI / 2.0);

        int glowA = isPhase3() ? 90 : isPhase2() ? 62 : 35;
        g2.setColor(isPhase3() ? new Color(255, 50, 0, glowA) : new Color(140, 0, 255, glowA));
        g2.fillOval(-72, -72, 144, 144);

        int[] hx = {  0, -30, -50, -35,  0,  35, 50,  30 };
        int[] hy = { -58, -30,  10,  35, 20,  35, 10, -30 };

        g2.setColor(isPhase2() ? new Color(110, 0, 0) : new Color(55, 0, 95));
        g2.fillPolygon(hx, hy, 8);
        g2.setColor(isPhase3() ? new Color(255, 100, 0) : isPhase2() ? new Color(220, 50, 50) : new Color(175, 70, 255));
        g2.drawPolygon(hx, hy, 8);

        int[] lwx = { -30, -62, -50, -35 };
        int[] lwy = { -10,  20,  40,  10 };
        g2.setColor(isPhase2() ? new Color(75, 0, 0) : new Color(38, 0, 78));
        g2.fillPolygon(lwx, lwy, 4);

        int[] rwx = { 30, 62, 50, 35 };
        g2.fillPolygon(rwx, lwy, 4);

        // the eye
        int eyeR = isPhase3() ? 14 : 10;
        int eyeA = (int)(Math.sin(tick * 0.1) * 75 + 180);
        g2.setColor(isPhase3() ? new Color(255, 80, 0, eyeA) : new Color(200, 0, 255, eyeA));
        g2.fillOval(-eyeR, -eyeR - 10, eyeR*2, eyeR*2);

        if (charging) {
            g2.setColor(new Color(255, 210, 0, 160));
            g2.fillOval(-32, -32, 64, 64);
        }

        g2.dispose();

        // hp bar above boss
        int bw = 120;
        int bx = (int)(position.x - bw / 2.0);
        int by = (int)(position.y - 82);

        g.setColor(new Color(55, 0, 0));
        g.fillRect(bx, by, bw, 9);

        double pct = (double) hp / MAX_HP;
        g.setColor(isPhase3() ? new Color(255, 80, 0) : isPhase2() ? new Color(220, 50, 50) : new Color(175, 0, 255));
        g.fillRect(bx, by, (int)(bw * pct), 9);

        g.setColor(Color.DARK_GRAY);
        g.drawRect(bx, by, bw, 9);

        g.setFont(new Font("Monospaced", Font.BOLD, 11));
        g.setColor(new Color(220, 180, 255));
        FontMetrics fm = g.getFontMetrics();
        String lbl = "VAYDOS";
        g.drawString(lbl, (int)(position.x - fm.stringWidth(lbl) / 2.0), by - 3);
    }
}
