package game.entity;

import game.Settings;
import game.world.World;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/** Dasar semua karakter. x = titik tengah, y = posisi KAKI (tanah). */
public abstract class Entity {
    public double x, y;
    public int bodyW, bodyH;
    public int hp, maxHp;
    public boolean alive = true;

    public abstract void update(double dt, World world);

    public abstract void draw(Graphics2D g);

    /** Kotak badan (untuk tabrakan). */
    public Rectangle2D.Double hitbox() {
        return new Rectangle2D.Double(x - bodyW / 2.0, y - bodyH, bodyW, bodyH);
    }

    /** Titik tengah badan (untuk posisi effect). */
    public double centerY() { return y - bodyH / 2.0; }

    protected void drawDebug(Graphics2D g) {
        if (!Settings.DEBUG_HITBOX) return;
        Rectangle2D.Double r = hitbox();
        g.setColor(Color.RED);
        g.drawRect((int) r.x, (int) r.y, (int) r.width, (int) r.height);
    }

    protected static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
