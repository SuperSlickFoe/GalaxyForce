package spacegame;

import java.awt.*;
import java.util.List;
import java.util.Random;

public class Enemy extends GameObject {

    public enum Type { SCOUT, CHASER, BOMBER }

    private final Type type;
    private double spinAngle = 0;
    private int shootCooldown;
    private final int shootRate;
    private int changeDirTimer;
    private int mineCooldown = 0;
    private int hp;

    private int age = 0; // how long this enemy has been alive

    private static final Random rand = new Random();


    public Enemy(Vector2D pos, Type type) {
        super(pos, randomVel(type), radiusFor(type));
        this.type = type;
        this.hp = hpFor(type);
        this.shootRate = shootRateFor(type);
        this.shootCooldown = shootRate / 2;
        this.changeDirTimer = 60 + rand.nextInt(80);
        // System.out.println("enemy spawned type=" + type + " hp=" + this.hp);
    }

    public Enemy(Vector2D pos) { this(pos, Type.SCOUT); }

    private static double radiusFor(Type t) {
        if (t == Type.BOMBER) return 24;
        if (t == Type.CHASER) return 16;
        return 18;
    }

    private static int hpFor(Type t) {
        if (t == Type.CHASER) return 2;
        if (t == Type.BOMBER) return 3;
        return 1;
    }

    private static int shootRateFor(Type t) {
        if (t == Type.CHASER) return 55;
        return 80 + rand.nextInt(70);
    }

    private static Vector2D randomVel(Type t) {
        double spd = t == Type.CHASER ? 3.5 : t == Type.BOMBER ? 1.3 : 2.2;
        double a = Math.random() * Math.PI * 2;
        return new Vector2D(Math.cos(a) * spd, Math.sin(a) * spd);
    }


    public void update(Vector2D playerPos) {
        if (type == Type.CHASER) {
            // TODO maybe make chaser dodge bullets someday
            Vector2D dir = playerPos.subtract(position).normalize();
            velocity = velocity.scale(0.88).add(dir.scale(3.5 * 0.12));
            if (velocity.magnitude() > 3.5)
                velocity = velocity.normalize().scale(3.5);
        } else {
            changeDirTimer--;
            if (changeDirTimer <= 0) {
                double ang2 = rand.nextDouble() * Math.PI * 2;
                double spd = type == Type.BOMBER ? 1.3 : 2.2;
                velocity = new Vector2D(Math.cos(ang2) * spd, Math.sin(ang2) * spd);
                changeDirTimer = 60 + rand.nextInt(120);
            }
        }

        super.update();
        age++;

        // tried making scouts speed up the longer they live, didnt feel right
        // if (type == Type.SCOUT && age % 600 == 0) {
        //     velocity = velocity.scale(1.15);
        // }

        spinAngle += type == Type.CHASER ? 0.065 : 0.035;
        if (shootCooldown > 0) shootCooldown--;
        if (mineCooldown > 0)  mineCooldown--;
    }

    @Override
    public void update() { update(new Vector2D(400, 300)); }

    public Bullet tryShoot(Vector2D playerPos) {
        if (type == Type.BOMBER) return null; // bombers dont shoot
        if (shootCooldown > 0) return null;
        shootCooldown = shootRate;

        Vector2D dir = playerPos.subtract(position).normalize();
        double spread = (rand.nextDouble() - 0.5) * (type == Type.CHASER ? 0.14 : 0.35);
        double spd = type == Type.CHASER ? 7.5 : 6.0;
        // double spd = 6.5; // old value before i tuned chaser separately
        Vector2D bvel = dir.rotate(spread).scale(spd);
        return new Bullet(position.copy(), bvel, false);
    }

    public Mine tryDropMine() {
        if (type != Type.BOMBER) return null;
        if (mineCooldown > 0) return null;
        mineCooldown = 200 + rand.nextInt(100);
        return new Mine(position.copy());
    }

    public void damage(int amt) {
        hp -= amt;
        if (hp <= 0) { hp = 0; active = false; }
    }

    public Type getType() { return type; }


    @Override
    public void draw(Graphics2D g) {
        if (!active) return;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(position.x, position.y);

        if (type == Type.BOMBER) {
            g2.rotate(spinAngle);
            int r = 22, sides = 6;
            int[] bx = new int[sides];
            int[] by = new int[sides];
            for (int i = 0; i < sides; i++) {
                double a = i * Math.PI * 2 / sides;
                bx[i] = (int)(Math.cos(a) * r);
                by[i] = (int)(Math.sin(a) * r);
            }
            g2.setColor(new Color(200, 110, 10));
            g2.fillPolygon(bx, by, sides);
            g2.setColor(new Color(255, 165, 50));
            g2.drawPolygon(bx, by, sides);
            g2.setColor(new Color(255, 200, 100));
            g2.fillOval(-5, -5, 10, 10);

        } else if (type == Type.CHASER) {
            g2.rotate(spinAngle);
            int[] cx = {  0, -13, 13 };
            int[] cy = { -20,  12, 12 };
            g2.setColor(new Color(200, 20, 20));
            g2.fillPolygon(cx, cy, 3);
            g2.setColor(new Color(255, 100, 100));
            g2.drawPolygon(cx, cy, 3);
            g2.setColor(new Color(255, 230, 0));
            g2.fillOval(-4, -4, 8, 8);

        } else {
            // scout was the first one i made, did the rotation manually before i knew about g2.rotate
            double c = Math.cos(spinAngle);
            double s = Math.sin(spinAngle);
            int[] rawX = {  0, -18,  0, 18 };
            int[] rawY = { -9,   0,  9,  0 };
            int[] xs = new int[4];
            int[] ys = new int[4];
            for (int j = 0; j < 4; j++) {
                xs[j] = (int)(rawX[j] * c - rawY[j] * s);
                ys[j] = (int)(rawX[j] * s + rawY[j] * c);
            }
            g2.setColor(new Color(220, 60, 60));
            g2.fillPolygon(xs, ys, 4);
            g2.setColor(new Color(255, 130, 130));
            g2.drawPolygon(xs, ys, 4);
            g2.setColor(new Color(255, 210, 0));
            g2.fillOval(-5, -5, 10, 10);
        }

        g2.dispose();
    }
}
