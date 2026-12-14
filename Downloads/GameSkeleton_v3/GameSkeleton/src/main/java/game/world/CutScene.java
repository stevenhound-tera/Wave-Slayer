package game.world;

import game.Settings;
import game.core.Assets;
import game.core.Draw;
import game.core.Input;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Cutscene masuk map baru, berbentuk DIALOG CERITA yang digerakkan pemain:
 *   1. Mobil melaju melewati gedung-gedung (tampak samping, karakter tidak terlihat). Mobil TIDAK akan berhenti
 *      selama dialog radio belum dilanjutkan sampai baris terakhir (atau cutscene dilewati).
 *   2. Setelah dialog radio terakhir dilanjutkan, mobil mengerem sampai berhenti.
 *   3. Pandangan dari kaca depan: monster berdiri diam di jalan, dialog lanjutan.
 *   4. Dialog terakhir dilanjutkan -> layar menggelap -> wave pertama dimulai.
 *
 * Kontrol: KLIK mouse / ENTER / SPASI = lanjut dialog (klik saat teks masih diketik = tampilkan semua teks).
 *          Tombol LEWATI (klik) atau BACKSPACE = lewati seluruh cutscene.
 *
 * Gambar (assets/cutscene/): car.png, car_full.png, near.png, fore.png, front.png, front_frame.png
 */
public final class CutScene {
    // ======================= ATUR DI SINI =======================
    /** Dialog saat mobil melaju. {pembicara, isi}. "\n" = ganti baris. Pembicara "" = narasi (tanpa label). */
    public static final String[][] DRIVE_LINES = {
        { "RADIO", "...krrk...  perhatian, perhatian..." },
        { "RADIO", "Kepada siapa pun yang memasuki area perkotaan,\nharap segera menjauh dari zona ini." },
        { "RADIO", "Area telah dinyatakan berbahaya.\nUlangi: menjauhlah dari area perkotaan." }
    };
    /** Dialog saat mobil sudah berhenti dan melihat monster di depan. */
    public static final String[][] FRONT_LINES = {
        { "", "Mobil berhenti.\nDi tengah jalan di depan sana, ada sesuatu yang berdiri diam..." },
        { "RADIO", "...krrk...  jangan...  masuk...  kkrrzzt..." }
    };

    static final double CRUISE = 400;      // kecepatan mobil (px/detik) saat melaju
    static final double CPS = 30;          // kecepatan ketik teks (huruf/detik)
    static final double FADE_IN = 0.9;     // layar terang dari hitam
    static final double DIALOG_DELAY = 1.4;// dialog pertama muncul setelah mobil sempat melaju
    static final double BRAKE_TIME = 2.2;  // lama mengerem sampai berhenti
    static final double HOLD_TIME = 0.9;   // diam sebentar setelah berhenti
    static final double CUT_TIME = 0.7;    // lama menggelap / menerang saat ganti pandangan
    static final double OUT_TIME = 0.9;    // lama menggelap di akhir
    // ============================================================

    private enum Ph { FADE_IN, DRIVE, BRAKE, HOLD, CUT_OUT, CUT_IN, FRONT, OUT, DONE }

    private static final int W = Settings.WIDTH, H = Settings.HEIGHT;
    private static final int ROAD_TOP = 494;
    private static final double VPX = 480, VPY = 236;   // titik hilang pandangan depan
    private static final Rectangle SKIP = new Rectangle(W - 150, 14, 136, 34);
    // mata monster di front.png: {x kiri, y kiri, x kanan, y kanan, tinggi monster}
    private static final float[][] EYES = {
        {515.4f, 217.7f, 518.8f, 217.7f, 54f},
        {446.2f, 219.1f, 449.8f, 219.1f, 56f},
        {610.1f, 218.5f, 613.8f, 218.5f, 58f},
        {353.5f, 212.1f, 357.4f, 212.1f, 60f},
        {407.2f, 214.2f, 413.1f, 214.2f, 92f},
        {562.0f, 210.1f, 568.1f, 210.1f, 96f},
        {476.1f, 194.7f, 485.1f, 194.7f, 140f},
        {324.2f, 173.1f, 338.0f, 173.1f, 215f},
        {645.4f, 174.5f, 659.8f, 174.5f, 225f}
    };

    private final Background bg;
    private final BufferedImage car, front, frame;
    private Ph ph = Ph.FADE_IN;
    private double pt;                 // waktu di fase sekarang
    private double t;                  // waktu total
    private double dist, speed;
    private int mx, my;
    private boolean hoverSkip;
    // dialog
    private String[][] lines;
    private int li;
    private double chars;
    private boolean lineDone;
    // debu knalpot
    private final float[] dx = new float[80], dy = new float[80], dr = new float[80], dl = new float[80];
    private int dn;
    private double dustAcc;
    private final Random rnd = new Random(7);

    public CutScene(MapDef map) {
        List<BgLayer> ls = new ArrayList<BgLayer>();
        BgLayer[] src = map.background;
        for (int i = 0; i < src.length - 1; i++) ls.add(src[i]);
        ls.add(new BgLayer("cutscene/near", 0.8));                    // gedung dekat yang dilewati
        if (src.length > 0) ls.add(src[src.length - 1]);              // tanah
        ls.add(new BgLayer("cutscene/fore", 1.8).front());            // tiang & kabel di depan mobil
        bg = new Background(ls.toArray(new BgLayer[0]));
        car = Assets.imageAny("cutscene/car");
        front = Assets.imageAny("cutscene/front");
        frame = Assets.imageAny("cutscene/front_frame");
    }

    public boolean isDone() { return ph == Ph.DONE; }

    // ------------------------------------------------------------ dialog

    private void dlgStart(String[][] l) { lines = l; li = 0; chars = 0; lineDone = false; }

    /** @return true kalau baris terakhir sudah dilanjutkan (dialog selesai). */
    private boolean dlgUpdate(double dt, boolean adv) {
        if (lines == null) return false;
        int len = lines[li][1].length();
        if (!lineDone) {
            if (adv) { chars = len; lineDone = true; }              // klik saat mengetik = tampilkan semua
            else { chars += CPS * dt; if (chars >= len) { chars = len; lineDone = true; } }
            return false;
        }
        if (adv) {                                                   // klik saat teks lengkap = baris berikutnya
            li++;
            if (li >= lines.length) { lines = null; return true; }
            chars = 0;
            lineDone = false;
        }
        return false;
    }

    // ------------------------------------------------------------ update

    private void go(Ph p) { ph = p; pt = 0; }

    public void update(double dt, Input in) {
        t += dt;
        pt += dt;
        mx = in.getMouseX();
        my = in.getMouseY();
        hoverSkip = SKIP.contains(mx, my);
        boolean click = in.wasClicked();
        boolean skipPressed = (click && hoverSkip) || in.wasPressed(KeyEvent.VK_BACK_SPACE);
        boolean adv = (click && !hoverSkip) || in.wasPressed(KeyEvent.VK_ENTER) || in.wasPressed(KeyEvent.VK_SPACE);

        if (skipPressed && ph != Ph.OUT && ph != Ph.DONE) { lines = null; go(Ph.OUT); }

        switch (ph) {
            case FADE_IN:
                speed = cruiseSpeed();
                if (pt >= FADE_IN) go(Ph.DRIVE);
                break;
            case DRIVE:
                speed = cruiseSpeed();                                // melaju terus sampai dialog selesai / dilewati
                if (lines == null && t >= DIALOG_DELAY && !dlgDriveDone) dlgStart(DRIVE_LINES);
                if (lines != null && dlgUpdate(dt, adv)) { dlgDriveDone = true; go(Ph.BRAKE); }
                break;
            case BRAKE: {
                double u = Math.min(1, pt / BRAKE_TIME);
                speed = CRUISE * (1 - u) * (1 - u);
                if (u >= 1) { speed = 0; go(Ph.HOLD); }
                break;
            }
            case HOLD:
                speed = 0;
                if (pt >= HOLD_TIME) go(Ph.CUT_OUT);
                break;
            case CUT_OUT:
                if (pt >= CUT_TIME) go(Ph.CUT_IN);
                break;
            case CUT_IN:
                if (pt >= CUT_TIME) { go(Ph.FRONT); dlgStart(FRONT_LINES); }
                break;
            case FRONT:
                if (lines != null && dlgUpdate(dt, adv)) go(Ph.OUT);
                break;
            case OUT:
                if (pt >= OUT_TIME) go(Ph.DONE);
                break;
            default:
                break;
        }
        dist += speed * dt;
        // debu dari ban belakang
        dustAcc += (speed / CRUISE) * 45 * dt;
        while (dustAcc >= 1) { dustAcc -= 1; spawnDust(); }
        for (int i = 0; i < dn; i++) {
            dl[i] -= dt;
            dx[i] -= (float) (speed * 0.85 * dt);
            dy[i] -= (float) (14 * dt);
            dr[i] += (float) (22 * dt);
        }
        for (int i = dn - 1; i >= 0; i--) if (dl[i] <= 0) removeDust(i);
    }

    private boolean dlgDriveDone;

    /** Tancap gas halus dalam 2 detik pertama, lalu konstan. */
    private double cruiseSpeed() {
        double u = Math.min(1, t / 2.0);
        return CRUISE * u * u * (3 - 2 * u);
    }

    private void spawnDust() {
        if (dn >= dx.length) return;
        dx[dn] = 314; dy[dn] = ROAD_TOP + 30 + rnd.nextInt(8); dr[dn] = 4 + rnd.nextInt(4); dl[dn] = 0.8f; dn++;
    }
    private void removeDust(int i) { dn--; dx[i] = dx[dn]; dy[i] = dy[dn]; dr[i] = dr[dn]; dl[i] = dl[dn]; }

    // ------------------------------------------------------------ gambar

    public void draw(Graphics2D g) {
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, W, H);
        boolean frontView = ph == Ph.CUT_IN || ph == Ph.FRONT || (ph == Ph.OUT && frontShown);
        if (frontView) { frontShown = true; drawFront(g); } else drawDrive(g);
        drawDialog(g);
        drawSkipButton(g);
        // fade hitam
        double a = 0;
        switch (ph) {
            case FADE_IN: a = 1 - pt / FADE_IN; break;
            case CUT_OUT: a = pt / CUT_TIME; break;
            case CUT_IN: a = 1 - pt / CUT_TIME; break;
            case OUT: a = pt / OUT_TIME; break;
            case DONE: a = 1; break;
            default: break;
        }
        if (a > 0) { g.setColor(new Color(0, 0, 0, (int) (255 * Math.min(1, a)))); g.fillRect(0, 0, W, H); }
    }

    private boolean frontShown;

    // ---- tampak samping: mobil melaju
    private void drawDrive(Graphics2D g) {
        double cam = W / 2.0 + dist;
        bg.drawBack(g, cam);
        // jalan
        g.setColor(new Color(45, 46, 41));
        g.fillRect(0, ROAD_TOP, W, H - ROAD_TOP);
        g.setColor(new Color(64, 65, 59));
        g.fillRect(0, ROAD_TOP, W, 2);
        g.setColor(new Color(92, 94, 86, 200));
        int off = (int) (dist % 140);
        for (int x = -140 - off; x < W + 140; x += 140) g.fillRect(x + 140, ROAD_TOP + 26, 70, 5);

        // debu
        for (int i = 0; i < dn; i++) {
            float al = Math.max(0, Math.min(1, dl[i] / 0.8f)) * 0.45f;
            g.setColor(new Color(110, 112, 104, (int) (255 * al)));
            g.fill(new Ellipse2D.Double(dx[i] - dr[i], dy[i] - dr[i], dr[i] * 2, dr[i] * 2));
        }

        // mobil
        double carX = 300, carY = 409;
        double k = speed / CRUISE;
        carY += Math.sin(t * 17) * 0.7 * k + Math.sin(t * 7.3) * 0.5 * k;
        double pitch = 0;
        if (t < 2.0 && ph != Ph.BRAKE) pitch = -0.021 * Math.sin(Math.PI * t / 2.0);          // moncong naik saat tancap gas
        else if (ph == Ph.BRAKE) pitch = 0.035 * Math.sin(Math.PI * Math.pow(Math.min(1, pt / BRAKE_TIME), 0.7)); // moncong turun saat rem
        else if (ph == Ph.HOLD || ph == Ph.CUT_OUT) pitch = -0.014 * Math.exp(-pt * 3) * Math.sin(pt * 9);        // goyang sedikit setelah berhenti
        AffineTransform old = g.getTransform();
        g.rotate(pitch, carX + 158, carY + 119);
        // cahaya lampu depan
        Polygon cone = new Polygon(new int[] { (int) carX + 308, (int) carX + 640, (int) carX + 640 }, new int[] { (int) carY + 64, (int) carY + 20, (int) carY + 112 }, 3);
        g.setPaint(new GradientPaint((float) carX + 308, 0, new Color(232, 224, 172, 70), (float) carX + 640, 0, new Color(232, 224, 172, 0)));
        g.fill(cone);
        // roda (berputar), lalu badan
        double ang = dist / 21.0;
        wheel(g, carX + 90, carY + 98, 21, ang);
        wheel(g, carX + 246, carY + 98, 21, ang);
        if (car != null) g.drawImage(car, (int) Math.round(carX), (int) Math.round(carY), null);
        else { g.setColor(new Color(20, 21, 18)); g.fillRoundRect((int) carX, (int) carY + 20, 316, 76, 16, 16); }
        // lampu rem menyala sejak mengerem
        if (ph == Ph.BRAKE || ph == Ph.HOLD || ph == Ph.CUT_OUT) {
            Draw.glow(g, carX + 20, carY + 66, 80, 60, new Color(255, 50, 40), 150);
            g.setColor(new Color(255, 80, 66));
            g.fillRect((int) carX + 20, (int) carY + 60, 6, 12);
        }
        g.setTransform(old);
        bg.drawFront(g, cam);
        vignette(g);
    }

    private void wheel(Graphics2D g, double cx, double cy, double r, double ang) {
        g.setColor(new Color(12, 13, 11));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        g.setColor(new Color(58, 60, 54));
        g.fill(new Ellipse2D.Double(cx - 9, cy - 9, 18, 18));
        g.setStroke(new BasicStroke(2f));
        g.setColor(new Color(24, 25, 22));
        for (int i = 0; i < 5; i++) {
            double a = ang + i * Math.PI * 2 / 5;
            g.draw(new Line2D.Double(cx, cy, cx + Math.cos(a) * 9, cy + Math.sin(a) * 9));
        }
        g.setColor(new Color(20, 21, 18));
        g.fill(new Ellipse2D.Double(cx - 3, cy - 3, 6, 6));
    }

    // ---- pandangan dari kaca depan: monster berdiri di jalan
    private void drawFront(Graphics2D g) {
        double ft = (ph == Ph.FRONT || ph == Ph.OUT) ? frontT() : 0;
        double zs = 1.0 + 0.07 * (1 - Math.exp(-ft / 9.0));       // perlahan maju mendekat selama menunggu
        AffineTransform old = g.getTransform();
        g.translate(VPX + Math.sin(t * 1.3) * 1.5, VPY + Math.sin(t * 0.9) * 1.2);
        g.scale(zs, zs);
        g.translate(-VPX, -VPY);
        if (front != null) g.drawImage(front, 0, 0, null);
        else { g.setColor(new Color(60, 62, 57)); g.fillRect(0, 0, W, H); }
        // mata merah berkedip (menyala pelan-pelan)
        for (int i = 0; i < EYES.length; i++) {
            float[] e = EYES[i];
            double fl = 0.55 + 0.45 * Math.sin(t * (4.0 + (i % 3)) + i * 1.7);
            fl *= Math.min(1, ft / 2.0);
            int al = (int) (230 * Math.max(0, Math.min(1, fl)));
            double s = Math.max(1.2, e[4] * 0.016);
            Draw.glow(g, (e[0] + e[2]) / 2, e[1], (int) (e[4] * 0.30), (int) (e[4] * 0.14), new Color(255, 50, 40), al / 3);
            g.setColor(new Color(255, 70, 56, al));
            g.fill(new Ellipse2D.Double(e[0] - s, e[1] - s, 2 * s, 2 * s));
            g.fill(new Ellipse2D.Double(e[2] - s, e[3] - s, 2 * s, 2 * s));
        }
        g.setTransform(old);
        if (frame != null) g.drawImage(frame, 0, 0, null);
        // lampu kecil unit radio di dashboard
        double bl = 0.5 + 0.5 * Math.sin(t * 6);
        g.setColor(new Color(255, 70, 56, (int) (110 + 120 * bl)));
        g.fill(new Ellipse2D.Double(398, 484, 7, 7));
    }

    private double frontStart = -1;
    private double frontT() {
        if (frontStart < 0) frontStart = t;
        return t - frontStart;
    }

    // ---- kotak dialog: teks diketik; "klik untuk lanjut" muncul setelah teks lengkap
    private void drawDialog(Graphics2D g) {
        if (lines == null || ph == Ph.OUT || ph == Ph.DONE) return;
        String sp = lines[li][0];
        String[] rows = lines[li][1].split("\n");
        int bw = 700, bh = 52 + rows.length * 26, px = (W - bw) / 2, y = 24;
        g.setColor(new Color(0, 0, 0, 165));
        g.fillRoundRect(px, y, bw, bh, 12, 12);
        g.setColor(new Color(150, 156, 144, 110));
        g.setStroke(new BasicStroke(1f));
        g.drawRoundRect(px, y, bw, bh, 12, 12);
        int ty = y + 26;
        if (sp.length() > 0) {
            boolean on = ((int) (t * 2)) % 2 == 0;
            g.setColor(on ? new Color(230, 70, 60) : new Color(120, 40, 36));
            g.fill(new Ellipse2D.Double(px + 14, y + 11, 9, 9));
            g.setFont(new Font("SansSerif", Font.BOLD, 11));
            g.setColor(new Color(190, 196, 184));
            g.drawString(sp.equals("RADIO") ? "RADIO  91.4" : sp, px + 30, y + 20);
            ty = y + 46;
        }
        g.setFont(new Font("Monospaced", Font.BOLD, 17));
        int left = (int) chars;
        for (String r : rows) {
            if (left <= 0) break;
            String part = r.substring(0, Math.min(r.length(), left));
            g.setColor(sp.length() > 0 ? new Color(214, 220, 200) : new Color(236, 238, 228));
            Draw.outlined(g, part, px + 18, ty);
            left -= r.length();
            ty += 26;
        }
        if (lineDone) {                                   // petunjuk lanjut: segitiga berkedip + teks
            double bl = 0.5 + 0.5 * Math.sin(t * 6);
            int a = (int) (110 + 145 * bl);
            int tx = px + bw - 176, tyy = y + bh - 14;
            g.setColor(new Color(255, 235, 120, a));
            g.fill(new Polygon(new int[] { tx, tx + 10, tx + 5 }, new int[] { tyy - 9, tyy - 9, tyy }, 3));
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            g.drawString("klik untuk lanjut", tx + 16, tyy);
        }
        // garis statis radio
        if ("RADIO".equals(sp)) {
            Random r = new Random((long) (t * 30));
            g.setColor(new Color(200, 205, 195, 34));
            for (int i = 0; i < 4; i++) g.drawLine(px + 4, y + 4 + r.nextInt(bh - 8), px + bw - 4, y + 4 + r.nextInt(bh - 8));
        }
    }

    private void drawSkipButton(Graphics2D g) {
        if (ph == Ph.OUT || ph == Ph.DONE) return;
        g.setColor(hoverSkip ? new Color(255, 235, 120, 235) : new Color(0, 0, 0, 150));
        g.fillRoundRect(SKIP.x, SKIP.y, SKIP.width, SKIP.height, 12, 12);
        g.setColor(hoverSkip ? Color.WHITE : new Color(255, 255, 255, 110));
        g.drawRoundRect(SKIP.x, SKIP.y, SKIP.width, SKIP.height, 12, 12);
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        String s = "LEWATI  >>";
        int w = g.getFontMetrics().stringWidth(s);
        g.setColor(hoverSkip ? new Color(30, 24, 10) : new Color(235, 238, 228));
        g.drawString(s, SKIP.x + (SKIP.width - w) / 2, SKIP.y + 22);
        if (lines != null) {
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g.setColor(new Color(255, 255, 255, 150));
            Draw.rightText(g, "KLIK / ENTER / SPASI: lanjut   |   BACKSPACE: lewati semua", W - 18, H - 14);
        }
    }

    private void vignette(Graphics2D g) {
        for (int i = 0; i < 40; i++) {
            int a = (int) (70 * Math.pow(1 - i / 40.0, 2));
            g.setColor(new Color(0, 0, 0, a));
            g.drawRect(i * 3, i * 2, W - i * 6, H - i * 4);
        }
    }
}
