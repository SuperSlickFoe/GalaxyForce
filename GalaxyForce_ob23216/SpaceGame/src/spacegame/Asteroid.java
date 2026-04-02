package spacegame;

import java.awt.*;
import java.util.Random;

public class Asteroid extends GameObject {

    public enum Size { LARGE, MEDIUM, SMALL }

    private Size size;
    private double rotAngle;
    private final double rotSpeed;

    // polygon verts, relative to center
    private final int[] polyX;
    private final int[] polyY;
    private static final int NUM_VERTS = 11;

    private static final Random rand = new Random();

    public Asteroid(Vector2D pos, Vector2D vel, Size size) {
        super(pos, vel, radiusFor(size));
        this.size = size;
        this.rotAngle = rand.nextDouble() * Math.PI * 2;
        this.rotSpeed = (rand.nextDouble() - 0.5) * 0.04;

        polyX = new int[NUM_VERTS];
        polyY = new int[NUM_VERTS];
        buildShape();
    }

    private static double radiusFor(Size s) {
        switch (s) {
            case LARGE:  return 40;
            case MEDIUM: return 22;
            case SMALL:  return 12;
            default: return 40;
        }
    }


    // makes a kinda lumpy circle
    private void buildShape() {
        for (int i = 0; i < NUM_VERTS; i++) {
            double a = i * 2 * Math.PI / NUM_VERTS;
            double r = radius * (0.65 + rand.nextDouble() * 0.7); // 0.5 base made them too pointy
            polyX[i] = (int)(Math.cos(a) * r);
            polyY[i] = (int)(Math.sin(a) * r);
        }
    }

    @Override
    public void update() {
        super.update();
        rotAngle += rotSpeed;
    }

    @Override
    public void draw(Graphics2D g) {
        if (!active) return;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(position.x, position.y);
        g2.rotate(rotAngle);

        g2.setColor(new Color(155, 120, 90));
        g2.fillPolygon(polyX, polyY, NUM_VERTS);
        g2.setColor(new Color(210, 175, 135));
        g2.drawPolygon(polyX, polyY, NUM_VERTS);

        g2.dispose();
    }

    public Size getSize() { return size; }

    // split into 2 smaler asteroids, returns empty array if already small
    public Asteroid[] split() {
        if (size == Size.SMALL) return new Asteroid[0];

        Size next = (size == Size.LARGE) ? Size.MEDIUM : Size.SMALL;
        double spd = velocity.magnitude() + 1.2;

        double a1 = rand.nextDouble() * Math.PI * 2;
        double a2 = a1 + Math.PI + (rand.nextDouble() - 0.5) * 0.8;

        Vector2D v1 = new Vector2D(Math.cos(a1) * spd, Math.sin(a1) * spd);
        Vector2D v2 = new Vector2D(Math.cos(a2) * spd, Math.sin(a2) * spd);


        return new Asteroid[] {
            new Asteroid(position.copy(), v1, next),
            new Asteroid(position.copy(), v2, next)
        };
    }
}
