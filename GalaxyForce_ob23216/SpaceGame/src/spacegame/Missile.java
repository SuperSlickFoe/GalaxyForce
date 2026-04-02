package spacegame;

import java.awt.*;

// heat seaking missile -- homes in on the player
// TODO: add a warning sound or something when one is close
public class Missile extends GameObject {

    private double angle;
    private static final double SPEED = 4.2;  // was 5.0, way too fast and unfair
    private static final double TURN = 0.038;

    private int ttl = 320;
    private int flameTick = 0;


    public Missile(Vector2D pos, Vector2D initialDir) {
        super(pos, initialDir.normalize().scale(SPEED), 6);
        angle = Math.atan2(initialDir.y, initialDir.x);
    }

    public void updateHoming(Vector2D target) {
        Vector2D toTarget = target.subtract(position).normalize();
        double tAngle = Math.atan2(toTarget.y, toTarget.x);

        double diff = tAngle - angle;
        while (diff > Math.PI)  diff -= 2 * Math.PI;
        while (diff < -Math.PI) diff += 2 * Math.PI;

        angle += Math.signum(diff) * Math.min(TURN, Math.abs(diff));
        velocity = new Vector2D(Math.cos(angle), Math.sin(angle)).scale(SPEED);

        // System.out.println("missile ttl=" + ttl + " diff=" + diff);
        super.update();
        ttl--;
        flameTick++;
        if (ttl < 0) active = false; // was <= but that killed it one frame early for some reason
    }

    @Override
    public void update() {
        ttl--;
        flameTick++;
        if (ttl <= 0) active = false;
        super.update();
    }


    @Override
    public void draw(Graphics2D g) {
        if (!active) return;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(position.x, position.y);
        g2.rotate(angle);

        g2.setColor(new Color(220, 120, 30));
        g2.fillRect(-10, -3, 18, 6);

        // nose cone
        int[] nx = { 8, 15, 8 };
        int[] ny = { -3, 0,  3 };
        g2.setColor(new Color(255, 60, 60));
        g2.fillPolygon(nx, ny, 3);

        int fh = 6 + (flameTick % 4);
        g2.setColor(new Color(255, 160, 0, 200));
        g2.fillRect(-10 - fh, -2, fh, 4);

        g2.dispose();
    }
}
