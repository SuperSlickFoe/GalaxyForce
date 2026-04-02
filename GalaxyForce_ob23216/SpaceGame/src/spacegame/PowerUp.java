package spacegame;

import java.awt.*;

public class PowerUp extends GameObject {

    public enum Type { SHIELD_RECHARGE, EXTRA_LIFE, RAPID_FIRE, ULTIMATE }

    private final Type type;
    private int ttl = 600;
    private int tick = 0;

    public PowerUp(Vector2D pos, Type type) {
        super(pos, new Vector2D(0, 0), 13);
        this.type = type;
    }

    @Override
    public void update() {
        tick++;
        ttl--;
        if (ttl <= 0) active = false;
    }

    @Override
    public void draw(Graphics2D g) {
        if (!active) return;

        // blink when about to disapear
        if (ttl < 120 && (ttl / 7) % 2 == 0) return;

        double bob = Math.sin(tick * 0.1) * 4.0;
        int px = (int) position.x;
        int py = (int)(position.y + bob);

        Color c;
        String lbl;

        if (type == Type.ULTIMATE) {
            // pulsing red aura ring behind it
            int glowA = (int)(Math.sin(tick * 0.15) * 35 + 75);
            g.setColor(new Color(255, 0, 50, glowA));
            g.fillOval(px - 22, py - 22, 44, 44);

            int pulse = (int)(Math.sin(tick * 0.15) * 40 + 175);
            c   = new Color(pulse, 0, 30);
            lbl = "U";
        } else {
            switch (type) {
                case SHIELD_RECHARGE: c = new Color(0, 140, 255);  lbl = "S"; break;
                case EXTRA_LIFE:      c = new Color(0, 230, 90);   lbl = "+"; break;
                case RAPID_FIRE: default:
                                      c = new Color(255, 200, 0);  lbl = "R"; break;
            }
        }

        g.setColor(c);
        g.fillOval(px - 13, py - 13, 26, 26);
        g.setColor(type == Type.ULTIMATE ? new Color(255, 80, 100) : Color.WHITE);
        g.drawOval(px - 13, py - 13, 26, 26);

        g.setFont(new Font("Arial", Font.BOLD, 15));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(Color.WHITE);
        g.drawString(lbl, px - fm.stringWidth(lbl) / 2, py + fm.getAscent() / 2 - 1);
    }

    public Type getType() { return type; }
}
