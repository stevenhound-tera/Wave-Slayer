package game.world;

import game.GameData;
import game.Settings;
import game.core.Assets;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Background berlapis dengan parallax mengikuti posisi MC.
 * Gambar diletakkan rata bawah layar. Kalau belum ada gambar, tampil placeholder.
 */
public final class Background {
    private final BgLayer[] layers;
    private final BufferedImage[] imgs;
    private boolean anyImage;

    /** Background hutan (map pertama) - dipakai di menu. */
    public Background() {
        this(GameData.BACKGROUND);
    }

    /** Background dengan daftar layer sendiri (tiap map punya layer sendiri, lihat MapDef). */
    public Background(BgLayer[] layers) {
        this.layers = layers;
        this.imgs = new BufferedImage[layers.length];
        for (int i = 0; i < layers.length; i++) {
            imgs[i] = Assets.imageAny(layers[i].base);
            if (imgs[i] != null) anyImage = true;
        }
        if (!anyImage) System.out.println("[Assets] Belum ada background -> pakai placeholder.");
    }

    /** Layer yang berada di belakang karakter. */
    public void drawBack(Graphics2D g, double camX) {
        if (!anyImage) {
            drawPlaceholder(g);
            return;
        }
        for (int i = 0; i < layers.length; i++) if (!layers[i].front) drawLayer(g, i, camX);
    }

    /** Layer yang berada di depan karakter. */
    public void drawFront(Graphics2D g, double camX) {
        if (!anyImage) return;
        for (int i = 0; i < layers.length; i++) if (layers[i].front) drawLayer(g, i, camX);
    }

    private void drawLayer(Graphics2D g, int i, double camX) {
        BufferedImage img = imgs[i];
        if (img == null) return;
        int W = Settings.WIDTH, H = Settings.HEIGHT;
        int w = (int) Math.round(img.getWidth() * Settings.BG_SCALE);
        int h = (int) Math.round(img.getHeight() * Settings.BG_SCALE);
        int top = H - h; // rata bawah
        double shift = -(camX - W / 2.0) * layers[i].parallax;
        double left = (W - w) / 2.0 + shift;
        double xx = left;
        while (xx > 0) xx -= w;
        for (; xx < W; xx += w) g.drawImage(img, (int) Math.round(xx), top, w, h, null);
    }

    private void drawPlaceholder(Graphics2D g) {
        int W = Settings.WIDTH, H = Settings.HEIGHT;
        g.setPaint(new GradientPaint(0, 0, new Color(24, 28, 46), 0, Settings.GROUND_Y, new Color(48, 58, 92)));
        g.fillRect(0, 0, W, H);
        g.setColor(new Color(40, 70, 50));
        g.fillRect(0, Settings.GROUND_Y, W, H - Settings.GROUND_Y);
        g.setColor(new Color(255, 255, 255, 110));
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g.drawString("Background placeholder - taruh gambar di assets/background/ lalu daftarkan di GameData.BACKGROUND", 12, H - 12);
    }
}
