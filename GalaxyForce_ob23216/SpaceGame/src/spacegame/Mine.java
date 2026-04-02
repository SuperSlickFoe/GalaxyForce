package spacegame;

import java.awt.*;

public class Mine extends GameObject {

    private int armTimer = 90; // was 120 but enemies were placing them too far and they never went off
    private int bobTick = 0;

    public static final double TRIGGER_RADIUS = 45.0;
    // private static final double TRIGGER_RADIUS = 38.0; // old value


    public Mine(Vector2D pos) {
        super(pos, new Vector2D(0, 0), 9);
    }

    @Override
    public void update() {
        if (armTimer > 0) armTimer--;
        bobTick++;
        // position stays put, mines dont move
    }

    public boolean isArmed() { return armTimer <= 0; }

    public boolean inTriggerRange(Vector2D other) {
        return isArmed() && position.distanceTo(other) < TRIGGER_RADIUS;
    }

    @Override
    public void draw(Graphics2D g) {
        if (!active) return;

        int px = (int) position.x;
        int py = (int) position.y;

        double pulse = Math.sin(bobTick * 0.12);

        if (armTimer > 0) {
            g.setColor(new Color(140, 140, 140)); // not armed yet, grey
        } else {
            int r = (int)(200 + pulse * 55);
            g.setColor(new Color(r, 20, 20));
        }

        g.fillOval(px - 9, py - 9, 18, 18);

        g.setColor(armTimer > 0 ? new Color(180, 180, 180) : new Color(255, 80, 80));
        g.drawOval(px - 9, py - 9, 18, 18);


        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI * 2 / 6 + bobTick * 0.01;
            int x1 = (int)(px + Math.cos(a) * 9);
            int y1 = (int)(py + Math.sin(a) * 9);
            int x2 = (int)(px + Math.cos(a) * 15);
            int y2 = (int)(py + Math.sin(a) * 15);
            g.drawLine(x1, y1, x2, y2);
        }

        if (armTimer <= 0) {
            // show the danger zone, faint ring
            int alpha = (int)(25 + pulse * 15);
            g.setColor(new Color(255, 50, 50, alpha));
            int tr = (int) TRIGGER_RADIUS;
            // TODO: maybe show a blinking warning istead of just the ring
            g.drawOval(px - tr, py - tr, tr*2, tr*2);
        }
    }
}
