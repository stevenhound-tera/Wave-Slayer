package game.ui;

import game.core.Input;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

/** Daftar tombol vertikal yang bisa dipilih dengan keyboard (atas/bawah + Enter) atau mouse. */
public final class ButtonList {
    private final String[] labels;
    private final int cx, top, w, h, gap;
    private int sel;
    private int lastMx = -1, lastMy = -1;

    public ButtonList(int cx, int top, int w, int h, int gap, String... labels) {
        this.cx = cx;
        this.top = top;
        this.w = w;
        this.h = h;
        this.gap = gap;
        this.labels = labels;
    }

    private int x() { return cx - w / 2; }
    private int y(int i) { return top + i * (h + gap); }

    public void select(int i) { sel = Math.max(0, Math.min(labels.length - 1, i)); }

    /** @return nomor tombol yang diaktifkan pada frame ini, atau -1. */
    public int update(Input in) {
        int mx = in.getMouseX(), my = in.getMouseY();
        boolean moved = mx != lastMx || my != lastMy;
        lastMx = mx;
        lastMy = my;
        int hover = -1;
        for (int i = 0; i < labels.length; i++) if (UI.hit(x(), y(i), w, h, mx, my)) hover = i;
        if (hover >= 0 && moved) sel = hover;

        if (in.wasPressed(KeyEvent.VK_UP) || in.wasPressed(KeyEvent.VK_W)) sel = (sel + labels.length - 1) % labels.length;
        if (in.wasPressed(KeyEvent.VK_DOWN) || in.wasPressed(KeyEvent.VK_S)) sel = (sel + 1) % labels.length;
        if (in.wasPressed(KeyEvent.VK_ENTER) || in.wasPressed(KeyEvent.VK_SPACE)) return sel;
        if (in.wasClicked() && hover >= 0) {
            sel = hover;
            return hover;
        }
        return -1;
    }

    public void draw(Graphics2D g) {
        for (int i = 0; i < labels.length; i++) UI.button(g, x(), y(i), w, h, labels[i], i == sel);
    }
}
