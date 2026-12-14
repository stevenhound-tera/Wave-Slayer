package game.core;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.image.BufferedImage;

/** Fungsi bantu menggambar. */
public final class Draw {
    private Draw() {}

    /** Gambar sprite di titik tengah (cx, cy), muat dalam kotak boxW x boxH dengan rasio asli terjaga. */
    public static void sprite(Graphics2D g, BufferedImage img, double cx, double cy, int boxW, int boxH, boolean flip) {
        double s = Math.min((double) boxW / img.getWidth(), (double) boxH / img.getHeight());
        int w = (int) Math.round(img.getWidth() * s);
        int h = (int) Math.round(img.getHeight() * s);
        int x = (int) Math.round(cx - w / 2.0);
        int y = (int) Math.round(cy - h / 2.0);
        if (flip) g.drawImage(img, x + w, y, -w, h, null);
        else g.drawImage(img, x, y, w, h, null);
    }

    /**
     * Gambar sprite dengan titik anchor: titik (ax, ay) di dalam gambar (piksel asli) diletakkan
     * tepat di (x, y). Berguna kalau karakter tidak berada di tengah sel sprite sheet.
     */
    public static void anchored(Graphics2D g, BufferedImage img, double x, double y,
                                double ax, double ay, double scale, boolean flip) {
        int w = (int) Math.round(img.getWidth() * scale);
        int h = (int) Math.round(img.getHeight() * scale);
        int top = (int) Math.round(y - ay * scale);
        if (!flip) {
            int left = (int) Math.round(x - ax * scale);
            g.drawImage(img, left, top, w, h, null);
        } else {
            int left = (int) Math.round(x - (img.getWidth() - ax) * scale);
            g.drawImage(img, left + w, top, -w, h, null);
        }
    }

    /** Cahaya lembut berbentuk elips di belakang karakter (supaya karakter gelap tetap terlihat). */
    public static void glow(Graphics2D g, double cx, double cy, int w, int h, Color c, int alpha) {
        float[] fr = {0f, 1f};
        Color[] cols = {new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha), new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)};
        java.awt.geom.AffineTransform old = g.getTransform();
        g.translate(cx, cy);
        g.scale(1.0, h / (double) w);
        g.setPaint(new RadialGradientPaint(0f, 0f, w / 2f, fr, cols));
        g.fillOval(-w / 2, -w / 2, w, w);
        g.setTransform(old);
    }

    public static void shadow(Graphics2D g, double cx, double bottomY, int width) {
        g.setColor(new Color(0, 0, 0, 70));
        g.fillOval((int) (cx - width / 2.0), (int) (bottomY - width * 0.12), width, (int) (width * 0.28));
    }

    public static void centerText(Graphics2D g, String s, int cx, int y) {
        FontMetrics fm = g.getFontMetrics();
        outlined(g, s, cx - fm.stringWidth(s) / 2, y);
    }

    public static void rightText(Graphics2D g, String s, int rightX, int y) {
        FontMetrics fm = g.getFontMetrics();
        outlined(g, s, rightX - fm.stringWidth(s), y);
    }

    /** Teks dengan bayangan hitam supaya terbaca di background apa pun. */
    public static void outlined(Graphics2D g, String s, int x, int y) {
        Color c = g.getColor();
        g.setColor(new Color(0, 0, 0, 200));
        g.drawString(s, x + 2, y + 2);
        g.setColor(c);
        g.drawString(s, x, y);
    }
}
