package game.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** Fungsi bantu menggambar elemen menu. */
public final class UI {
    private UI() {}

    public static final Color GOLD = new Color(255, 235, 120);
    public static final Color SKY = new Color(120, 220, 255);

    public static boolean hit(int x, int y, int w, int h, int mx, int my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public static void panel(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(10, 12, 24, 205));
        g.fillRoundRect(x, y, w, h, 18, 18);
        g.setColor(new Color(255, 255, 255, 40));
        g.drawRoundRect(x, y, w, h, 18, 18);
    }

    public static void button(Graphics2D g, int x, int y, int w, int h, String label, boolean selected) {
        g.setColor(selected ? new Color(255, 235, 120, 235) : new Color(20, 24, 44, 215));
        g.fillRoundRect(x, y, w, h, 14, 14);
        g.setColor(selected ? Color.WHITE : new Color(255, 255, 255, 90));
        g.drawRoundRect(x, y, w, h, 14, 14);
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(selected ? new Color(30, 24, 10) : Color.WHITE);
        g.drawString(label, x + (w - fm.stringWidth(label)) / 2, y + (h + fm.getAscent() - fm.getDescent()) / 2);
    }

    public static void text(Graphics2D g, String s, int x, int y, int size, boolean bold, Color c) {
        g.setFont(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, size));
        g.setColor(new Color(0, 0, 0, 190));
        g.drawString(s, x + 2, y + 2);
        g.setColor(c);
        g.drawString(s, x, y);
    }

    public static void centered(Graphics2D g, String s, int cx, int y, int size, boolean bold, Color c) {
        g.setFont(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, size));
        int w = g.getFontMetrics().stringWidth(s);
        text(g, s, cx - w / 2, y, size, bold, c);
    }

    /** Memecah teks menjadi beberapa baris sesuai lebar maksimum (font harus sudah di-set). */
    public static List<String> wrap(Graphics2D g, String text, int maxWidth) {
        List<String> lines = new ArrayList<String>();
        FontMetrics fm = g.getFontMetrics();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String test = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(test) > maxWidth && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(test);
            }
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines;
    }

    /** Batang status: isi sebanyak ratio (0..1). */
    public static void bar(Graphics2D g, int x, int y, int w, int h, double ratio, Color c) {
        g.setColor(new Color(0, 0, 0, 170));
        g.fillRoundRect(x, y, w, h, h, h);
        g.setColor(c);
        g.fillRoundRect(x, y, (int) Math.max(h, w * Math.max(0, Math.min(1, ratio))), h, h, h);
    }
}
