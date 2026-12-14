package game.entity;

import game.Settings;
import game.core.Animation;
import game.core.Draw;
import game.world.World;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Hewan pendamping: mengikuti hero, dan menembakkan sinar menembus musuh di depannya.
 * Tidak bisa terkena damage. Animasi yang tidak ada otomatis diganti (run -> idle) atau dilewati.
 */
public final class Companion {
    private enum S { IDLE, RUN, ATTACK }

    public final CompanionDef def;
    public double x, y;

    private final Animation run, attack, stand;
    private final Animation[] idles;       // variasi diam yang berhasil dimuat
    private final double[] idleAx, idleAy; // titik pijak tiap variasi diam
    private int idleIdx = -1;
    private double idleT;
    private double stillT;     // lama (detik) companion diam tanpa bergerak / menyerang
    private boolean rest;      // true = sudah masuk mode istirahat (idle1/2/3 acak)
    private final Random rnd = new Random();
    private Animation cur;
    private S state = S.IDLE;
    private boolean faceLeft, following;
    private double cd = 0.8, actT;
    private int ticksDone;
    private double dirX = 1;

    public Companion(CompanionDef def, double x, double groundY) {
        this.def = def;
        this.x = x;
        this.y = groundY;
        List<Animation> list = new ArrayList<Animation>();
        List<CompanionDef.Idle> src = new ArrayList<CompanionDef.Idle>();
        for (CompanionDef.Idle d : def.idles) {
            Animation a = d.sprite != null ? d.sprite.create() : null;
            if (a != null) { list.add(a); src.add(d); }
        }
        idles = list.toArray(new Animation[0]);
        idleAx = new double[idles.length];
        idleAy = new double[idles.length];
        for (int i = 0; i < idles.length; i++) { idleAx[i] = src.get(i).ax; idleAy[i] = src.get(i).ay; }
        this.stand = def.stand != null ? def.stand.create() : null;
        this.run = def.run != null ? def.run.create() : null;
        this.attack = def.attack != null ? def.attack.create() : null;
        pickIdle();
        this.cur = idleCur();
    }

    /** Pilih variasi diam secara acak (boleh sama dengan sebelumnya). */
    private void pickIdle() {
        idleIdx = idles.length == 0 ? -1 : rnd.nextInt(idles.length);
        idleT = 0;
        if (idleIdx >= 0) idles[idleIdx].reset();
    }

    private Animation idleCur() { return idleIdx < 0 ? null : idles[idleIdx]; }

    // ------------------------------------------------------------ update

    public void update(double dt, World world) {
        Player p = world.player;
        cd -= dt;

        if (state == S.ATTACK) {
            actT += dt;
            stillT = 0;
            rest = false;
            attack.update(dt);
            int idx = attack.frameIndex();
            while (ticksDone < def.tickFrames.length && idx >= def.tickFrames[ticksDone]) {
                ticksDone++;
                fire(world);
            }
            if (actT >= attack.duration()) {
                state = S.IDLE;
                cd = def.cooldown;
                cur = null; // dipilih ulang di bawah
            } else {
                cur = attack;
                return;
            }
        }

        // ----- teleport kalau tertinggal jauh (mis. hero berlari / menghindar jauh)
        double gap = p.x - x;
        if (Math.abs(gap) > 750) {
            x = p.x - Math.signum(gap == 0 ? 1 : gap) * def.followDist;
            world.fx.burst(x, y - def.bodyH / 2.0, def.glow, 8);
        }

        // ----- ikut hero: mulai lari kalau terlalu jauh, berhenti kalau sudah dekat
        double dist = Math.abs(p.x - x);
        if (!following && dist > def.followDist * 1.8) following = true;
        if (following && dist <= def.followDist) following = false;
        boolean moving = false;
        if (following) {
            x += Math.signum(p.x - x) * def.speed * dt;
            faceLeft = p.x < x;
            moving = true;
        }
        x = Math.max(0, Math.min(World.width(), x));

        // ----- serang kalau ada musuh di depan dan sudah siap
        if (attack != null && cd <= 0 && p.alive) {
            Mob target = findTarget(world);
            if (target != null) {
                faceLeft = target.x < x;
                dirX = faceLeft ? -1 : 1;
                state = S.ATTACK;
                stillT = 0;
                rest = false;
                actT = 0;
                ticksDone = 0;
                attack.reset();
                cur = attack;
                return;
            }
        }

        // ----- mode istirahat: baru masuk idle1/2/3 setelah diam (tidak bergerak & tidak menyerang) selama def.restAfter detik
        if (moving) {
            stillT = 0;
            rest = false;
        } else {
            stillT += dt;
            if (!rest && stillT >= def.restAfter && idleCur() != null) {
                rest = true;
                pickIdle();
            }
        }

        Animation want;
        boolean standing = false;
        if (moving && run != null) {
            want = run;
        } else if (rest) {
            // satu putaran idle selesai -> pilih variasi idle acak lagi (tetap di mode istirahat)
            if (idleCur() != null && idleT >= idleCur().duration()) pickIdle();
            want = idleCur();
        } else if (stand != null) {
            want = stand;     // belum lama berhenti (< restAfter detik): animasi berdiri siaga
        } else if (run != null) {
            want = run;       // tidak ada animasi siaga: pakai frame pertama animasi lari
            standing = true;
        } else {
            want = idleCur();
        }
        if (want != cur) {
            cur = want;
            if (cur != null) cur.reset();
        }
        if (cur != null) {
            if (standing) cur.setFrame(0);
            else cur.update(dt);
            if (rest && cur != run && cur != attack && cur != stand) idleT += dt;
        }
    }

    /** Musuh terdekat yang masuk jangkauan sinar (arah kiri atau kanan). */
    private Mob findTarget(World world) {
        double beamY = y - def.beamY;
        Mob best = null;
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < world.mobs.size(); i++) {
            Mob m = world.mobs.get(i);
            if (!m.alive || m.isDying()) continue;
            double d = Math.abs(m.x - x);
            if (d > def.reach) continue;
            if (Math.abs(m.centerY() - beamY) > def.beamThick / 2.0 + m.type.bodyH / 2.0) continue;
            if (d < bestD) {
                bestD = d;
                best = m;
            }
        }
        return best;
    }

    /** Satu tick damage sinar ke semua musuh di garis tembak. */
    private void fire(World world) {
        double beamY = y - def.beamY;
        int ticks = Math.max(1, def.tickFrames.length);
        int dmg = Math.max(1, (int) Math.round(def.damage / (double) ticks));
        for (int i = 0; i < world.mobs.size(); i++) {
            Mob m = world.mobs.get(i);
            if (!m.alive || m.isDying()) continue;
            double fwd = (m.x - x) * dirX;
            if (fwd < -10 || fwd > def.reach + m.type.bodyW / 2.0) continue;
            if (Math.abs(m.centerY() - beamY) > def.beamThick / 2.0 + m.type.bodyH / 2.0) continue;
            m.takeDamage(dmg, dirX, def.knockback, world);
        }
    }

    // ------------------------------------------------------------ gambar

    public void draw(Graphics2D g) {
        if (Settings.DRAW_SHADOW) Draw.shadow(g, x, y + 4, (int) (def.bodyW * 0.9));
        if (def.glow != null) {
            Draw.glow(g, x, y - def.bodyH / 2.0, (int) (def.bodyW * 1.6), (int) (def.bodyH * 2.4), def.glow, 60);
        }
        boolean flip = def.facesRight ? faceLeft : !faceLeft;
        if (cur != null) {
            double ax = 0, ay = 0;
            if (cur == run) { ax = def.runAx; ay = def.runAy; }
            else if (cur == attack) { ax = def.attackAx; ay = def.attackAy; }
            else if (cur == stand) { ax = def.standAx; ay = def.standAy; }
            else if (idleIdx >= 0) { ax = idleAx[idleIdx]; ay = idleAy[idleIdx]; }
            if (cur == attack) drawBeamStretched(g, cur.frame(), ax, ay, flip);
            else Draw.anchored(g, cur.frame(), x, y, ax, ay, def.scale, flip);
        } else {
            g.setColor(new Color(30, 30, 40));
            g.fillOval((int) (x - def.bodyW / 2.0), (int) (y - def.bodyH), def.bodyW, def.bodyH);
        }
    }

    /**
     * Gambar frame serang dengan bagian tengah sinar direntangkan, supaya panjang sinar di layar = def.reach.
     * Bagian kiri (badan + bola energi) dan ujung sinar tidak ikut melar.
     */
    private void drawBeamStretched(Graphics2D g, BufferedImage img, double ax, double ay, boolean flip) {
        int w = img.getWidth(), h = img.getHeight();
        int a = Math.max(1, Math.min(def.stretchFrom, w - 2));
        int b = Math.max(a + 1, Math.min(def.stretchTo, w - 1));
        double s = def.scale;
        double natural = (def.beamTipX - ax) * s;                 // panjang sinar asli di layar
        double extra = def.reach - natural;                         // selisih yang harus ditambah (bisa negatif)
        extra = Math.max(extra, -(b - a) * s * 0.9);

        AffineTransform old = g.getTransform();
        g.translate(x, y);
        if (flip) g.scale(-1, 1);
        double left = -ax * s, top = -ay * s;
        double midW = (b - a) * s + extra;
        int x0 = (int) Math.round(left);
        int x1 = (int) Math.round(left + a * s);
        int x2 = (int) Math.round(left + a * s + midW);
        int x3 = (int) Math.round(left + w * s + extra);
        int y0 = (int) Math.round(top);
        int hh = (int) Math.round(h * s);
        g.drawImage(img.getSubimage(0, 0, a, h), x0, y0, x1 - x0, hh, null);
        g.drawImage(img.getSubimage(a, 0, b - a, h), x1, y0, Math.max(1, x2 - x1), hh, null);
        g.drawImage(img.getSubimage(b, 0, w - b, h), x2, y0, x3 - x2, hh, null);
        g.setTransform(old);
    }
}
