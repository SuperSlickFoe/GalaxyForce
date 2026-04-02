package spacegame;

import java.awt.Graphics2D;

// base class for all game objects
public abstract class GameObject {

    protected Vector2D position;
    protected Vector2D velocity;
    protected double radius;
    protected boolean active = true;


    protected static int SCREEN_W = 800;
    protected static int SCREEN_H = 600;

    public GameObject(Vector2D pos, Vector2D vel, double radius) {
        this.position = pos.copy();
        this.velocity = vel.copy();
        this.radius = radius;
    }

    // moves object and wraps it arond the screen edges
    public void update() {
        position.addInPlace(velocity);

        if (position.x < -radius)           position.x = SCREEN_W + radius;
        if (position.x > SCREEN_W + radius)  position.x = -radius;
        if (position.y < -radius)           position.y = SCREEN_H + radius;
        if (position.y > SCREEN_H + radius)  position.y = -radius;
    }

    public boolean collidesWith(GameObject other) {
        if (!active || !other.active) return false;
        return position.distanceTo(other.position) < radius + other.radius;
    }

    public abstract void draw(Graphics2D g);

    public Vector2D getPosition() { return position; }
    public Vector2D getVelocity() { return velocity; }
    public double getRadius() { return radius; }
    public boolean isActive() { return active; }
    public void setActive(boolean a) { this.active = a; }

    public static void setScreenSize(int w, int h) {
        SCREEN_W = w;
        SCREEN_H = h;
    }
}
