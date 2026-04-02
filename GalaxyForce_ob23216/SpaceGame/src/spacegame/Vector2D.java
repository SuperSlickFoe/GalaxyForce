package spacegame;

// basic 2d vector class, taken from lab 2 and extended
public class Vector2D {

    public double x, y;

    public Vector2D(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public Vector2D() { this(0.0, 0.0); }


    public Vector2D copy() {
        return new Vector2D(x, y);
    }

    public Vector2D add(Vector2D v) {
        return new Vector2D(x + v.x, y + v.y);
    }

    public void addInPlace(Vector2D v) {
        x += v.x;
        y += v.y;
    }

    public Vector2D subtract(Vector2D v) {
        return new Vector2D(x - v.x, y - v.y);
    }

    public Vector2D scale(double s) {
        return new Vector2D(x * s, y * s);
    }

    public double magnitude() {
        return Math.sqrt(x * x + y * y);
    }

    public Vector2D normalize() {
        double mag = magnitude();
        if (mag < 0.00001) return new Vector2D(0, 0);
        return new Vector2D(x / mag, y / mag);
    }

    public double dot(Vector2D v) { return x * v.x + y * v.y; }

    // rotates vector by angle (radians)
    public Vector2D rotate(double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new Vector2D(x * cos - y * sin, x * sin + y * cos);
    }

    public double distanceTo(Vector2D v) {
        double dx = x - v.x;
        double dy = y - v.y;
        return Math.sqrt(dx*dx + dy*dy);
    }

    // public Vector2D lerp(Vector2D target, double t) {
    //     // TODO finish this
    // }

    @Override
    public String toString() {
        return String.format("(%.2f, %.2f)", x, y);
    }
}
