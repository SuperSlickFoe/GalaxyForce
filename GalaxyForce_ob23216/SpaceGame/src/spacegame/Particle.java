package spacegame;

import java.awt.*;

public class Particle extends GameObject {

    private int ttl;
    private final int maxTtl;

    private final Color baseColor;

    public Particle(Vector2D pos, Vector2D vel, int ttl) {
        super(pos, vel, 2);
        this.ttl = ttl;
        this.maxTtl = ttl;
        int r = 180 + (int)(Math.random() * 75);
        int g = (int)(Math.random() * 160);
        baseColor = new Color(r, g, 0);
    }

    // coloured version for engine trail etc
    public Particle(Vector2D pos, Vector2D vel, int ttl, Color color) {
        super(pos, vel, 2);
        this.ttl    = ttl;
        this.maxTtl = ttl;
        baseColor   = color;
    }

    @Override
    public void update() {
        super.update();
        velocity = velocity.scale(0.95); // was 0.97, looked too floaty
        ttl--;
        if (ttl <= 0) active = false;
    }

    @Override
    public void draw(Graphics2D g) {
        if (!active) return;
        float alpha = (float) ttl / maxTtl;
        int a = (int)(alpha * 255);
        g.setColor(new Color(baseColor.getRed(), baseColor.getGreen(), baseColor.getBlue(), a));
        int sz = Math.max(1, (int)(alpha * 5));
        int px = (int) position.x;
        int py = (int) position.y;
        g.fillOval(px - sz/2, py - sz/2, sz, sz);
    }
}
