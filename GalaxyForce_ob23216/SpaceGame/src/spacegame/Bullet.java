package spacegame;

import java.awt.*;

public class Bullet extends GameObject {

    private int ttl;
    private final boolean fromPlayer;
    private final boolean laser;

    // player bullets live longer since they travel futher
    // private static final int PLAYER_TTL = 60; // was 60, felt too long
    private static final int PLAYER_TTL = 55;
    private static final int ENEMY_TTL = 70;
    // TODO: enemy bullets should maybe fade out near end of ttl


    public Bullet(Vector2D pos, Vector2D vel, boolean fromPlayer) {
        super(pos, vel, 3);
        this.fromPlayer = fromPlayer;
        this.laser = false;
        this.ttl = fromPlayer ? PLAYER_TTL : ENEMY_TTL;
    }

    // for ultimate form lazers
    public Bullet(Vector2D pos, Vector2D vel, boolean fromPlayer, boolean laser) {
        super(pos, vel, laser ? 5 : 3);
        this.fromPlayer = fromPlayer;
        this.laser = laser;
        this.ttl = fromPlayer ? PLAYER_TTL : ENEMY_TTL;
    }

    @Override
    public void update() {
        super.update();
        ttl--;
        if (ttl <= 0) active = false;
    }

    @Override
    public void draw(Graphics2D g) {
        if (!active) return;

        int px = (int) position.x;
        int py = (int) position.y;

        if (laser) {
            // elongated red lazer bolt
            Graphics2D g2 = (Graphics2D) g.create();
            double ang = Math.atan2(velocity.y, velocity.x); // idk why x and y are flipped here but it works
            g2.translate(px, py);
            g2.rotate(ang);
            g2.setColor(new Color(255, 0, 50, 220));
            g2.fillRect(-12, -2, 24, 4);
            g2.setColor(new Color(255, 140, 160, 160));
            g2.fillRect(-9, -1, 18, 2);
            g2.dispose();
        } else {
            // yellow for player, red for enemies
            if (fromPlayer)
                g.setColor(new Color(255, 255, 80));
            else
                g.setColor(new Color(255, 70, 70));

            g.fillOval(px - 3, py - 3, 6, 6);
        }
    }

    public boolean isFromPlayer() { return fromPlayer; }
    public boolean isLaser()      { return laser; }
}
