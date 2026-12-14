package game.effect;

import game.core.Animation;
import game.core.Draw;
import game.core.Sound;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Composite;
import java.awt.Graphics2D;

/** Satu effect yang sedang bermain di posisi tertentu, hilang sendiri saat selesai. */
public final class Effect {
    private final EffectType type;
    private final Animation anim;
    private final double x, y, life;
    private double t;

    public Effect(EffectType type, double x, double y) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.anim = type.sprite != null ? type.sprite.create() : null;
        this.life = anim != null ? anim.duration() : type.duration;
        if (type.sound != null) Sound.play(type.sound);
    }

    public void update(double dt) {
        t += dt;
        if (anim != null) anim.update(dt);
    }

    public boolean isDone() { return t >= life; }

    public void draw(Graphics2D g) {
        if (anim != null) {
            Draw.sprite(g, anim.frame(), x, y, type.size, type.size, false);
            return;
        }
        // placeholder: cincin yang melebar lalu memudar
        double p = Math.min(1.0, t / life);
        double r = type.size * 0.5 * (0.3 + 0.7 * p);
        Composite old = g.getComposite();
        float a = (float) Math.max(0.0, 1.0 - p);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
        g.setColor(type.color);
        g.setStroke(new BasicStroke(3f));
        g.drawOval((int) (x - r), (int) (y - r), (int) (r * 2), (int) (r * 2));
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a * 0.35f));
        g.fillOval((int) (x - r), (int) (y - r), (int) (r * 2), (int) (r * 2));
        g.setComposite(old);
        g.setStroke(new BasicStroke(1f));
    }
}
