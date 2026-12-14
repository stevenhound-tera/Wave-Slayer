package game.effect;

import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Pengelola semua effect visual:
 *   spawn()  -> effect bergambar/animasi (EffectType)
 *   burst()  -> semburan partikel warna
 *   text()   -> angka/teks melayang (damage dll.)
 *   shake()  -> layar bergetar
 */
public final class Effects {
    private final List<Effect> effects = new ArrayList<Effect>();
    private final List<Particle> particles = new ArrayList<Particle>();
    private final List<FloatText> texts = new ArrayList<FloatText>();
    private final List<Beam> beams = new ArrayList<Beam>();
    private final Random rnd = new Random();

    private double shakeTime, shakeDur, shakePower, offX, offY;

    public void spawn(EffectType type, double x, double y) {
        effects.add(new Effect(type, x, y));
    }

    public void burst(double x, double y, Color c, int count) {
        for (int i = 0; i < count; i++) {
            double ang = rnd.nextDouble() * Math.PI * 2;
            double sp = 60 + rnd.nextDouble() * 200;
            particles.add(new Particle(x, y, Math.cos(ang) * sp, Math.sin(ang) * sp,
                    0.3 + rnd.nextDouble() * 0.4, 3 + rnd.nextInt(4), c));
        }
    }

    public void text(String s, double x, double y, Color c, int size) {
        texts.add(new FloatText(s, x, y, c, size));
    }

    /** Sinar horizontal dari x0 ke x1 pada tinggi y (dipakai skill tembakan). */
    public void beam(double x0, double y, double x1, Color c, int thick, double dur) {
        beams.add(new Beam(x0, y, x1, c, thick, dur));
    }

    public void shake(double power, double time) {
        if (shakeTime <= 0 || power >= shakePower) {
            shakePower = power;
            shakeTime = time;
            shakeDur = time;
        }
    }

    public double shakeX() { return offX; }
    public double shakeY() { return offY; }

    public void update(double dt) {
        for (Iterator<Effect> it = effects.iterator(); it.hasNext(); ) {
            Effect e = it.next();
            e.update(dt);
            if (e.isDone()) it.remove();
        }
        for (Iterator<Particle> it = particles.iterator(); it.hasNext(); ) {
            Particle p = it.next();
            p.life -= dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.vx *= Math.max(0, 1 - 3 * dt);
            p.vy *= Math.max(0, 1 - 3 * dt);
            if (p.life <= 0) it.remove();
        }
        for (Iterator<Beam> it = beams.iterator(); it.hasNext(); ) {
            Beam b = it.next();
            b.life -= dt;
            if (b.life <= 0) it.remove();
        }
        for (Iterator<FloatText> it = texts.iterator(); it.hasNext(); ) {
            FloatText t = it.next();
            t.life -= dt;
            t.y -= 45 * dt;
            if (t.life <= 0) it.remove();
        }
        if (shakeTime > 0) {
            shakeTime -= dt;
            double k = Math.max(0, shakeTime / Math.max(shakeDur, 0.001));
            offX = (rnd.nextDouble() * 2 - 1) * shakePower * k;
            offY = (rnd.nextDouble() * 2 - 1) * shakePower * k;
            if (shakeTime <= 0) { offX = 0; offY = 0; shakePower = 0; }
        }
    }

    public void draw(Graphics2D g) {
        for (Effect e : effects) e.draw(g);
        for (Beam b : beams) {
            float a = (float) Math.max(0, Math.min(1, b.life / b.maxLife));
            int xa = (int) Math.min(b.x0, b.x1), w = (int) Math.abs(b.x1 - b.x0);
            int top = (int) (b.y - b.thick / 2.0), half = b.thick / 2;
            Color edge = new Color(b.color.getRed(), b.color.getGreen(), b.color.getBlue(), 0);
            Color mid = new Color(b.color.getRed(), b.color.getGreen(), b.color.getBlue(), (int) (210 * a));
            g.setPaint(new GradientPaint(0, top, edge, 0, (float) b.y, mid));
            g.fillRect(xa, top, w, half);
            g.setPaint(new GradientPaint(0, (float) b.y, mid, 0, top + b.thick, edge));
            g.fillRect(xa, (int) b.y, w, b.thick - half);
            g.setColor(new Color(255, 255, 255, (int) (255 * a)));
            g.fillRect(xa, (int) (b.y - Math.max(2, b.thick * 0.08)), w, (int) Math.max(4, b.thick * 0.16));
        }
        for (Particle p : particles) {
            int a = (int) (255 * Math.max(0, Math.min(1, p.life / p.maxLife)));
            g.setColor(new Color(p.color.getRed(), p.color.getGreen(), p.color.getBlue(), a));
            g.fillRect((int) (p.x - p.size / 2.0), (int) (p.y - p.size / 2.0), p.size, p.size);
        }
        for (FloatText t : texts) {
            g.setFont(new Font("SansSerif", Font.BOLD, t.size));
            int w = g.getFontMetrics().stringWidth(t.text);
            int a = (int) (255 * Math.max(0, Math.min(1, t.life / 0.35)));
            g.setColor(new Color(0, 0, 0, a));
            g.drawString(t.text, (int) (t.x - w / 2.0) + 1, (int) t.y + 1);
            g.setColor(new Color(t.color.getRed(), t.color.getGreen(), t.color.getBlue(), a));
            g.drawString(t.text, (int) (t.x - w / 2.0), (int) t.y);
        }
    }

    private static final class Particle {
        double x, y, vx, vy, life;
        final double maxLife;
        final int size;
        final Color color;
        Particle(double x, double y, double vx, double vy, double life, int size, Color color) {
            this.x = x; this.y = y; this.vx = vx; this.vy = vy;
            this.life = life; this.maxLife = life; this.size = size; this.color = color;
        }
    }

    private static final class FloatText {
        final String text;
        double x, y, life = 0.9;
        final Color color;
        final int size;
        FloatText(String text, double x, double y, Color color, int size) {
            this.text = text; this.x = x; this.y = y; this.color = color; this.size = size;
        }
    }

    private static final class Beam {
        final double x0, y, x1;
        final Color color;
        final int thick;
        double life;
        final double maxLife;
        Beam(double x0, double y, double x1, Color color, int thick, double life) {
            this.x0 = x0; this.y = y; this.x1 = x1; this.color = color; this.thick = thick;
            this.life = life; this.maxLife = life;
        }
    }
}
