package game.core;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;

/** Menyimpan status keyboard dan mouse. */
public final class Input extends MouseAdapter implements KeyListener {
    private final boolean[] down = new boolean[512];
    private final boolean[] pressed = new boolean[512];
    private int mouseX, mouseY;
    private boolean mouseDown, mouseClicked;
    private int lastPressed = -1;

    /** Sedang ditahan? */
    public boolean isDown(int keyCode) { return keyCode < 512 && down[keyCode]; }

    /** Baru ditekan pada frame ini? (sekali saja) */
    public boolean wasPressed(int keyCode) { return keyCode < 512 && pressed[keyCode]; }

    /** Kode tombol yang baru ditekan pada frame ini (-1 kalau tidak ada). Dipakai untuk menggeser tombol di menu. */
    public int pressedKey() { return lastPressed; }

    public boolean isMouseDown() { return mouseDown; }
    public boolean wasClicked() { return mouseClicked; }
    public int getMouseX() { return mouseX; }
    public int getMouseY() { return mouseY; }

    /** Dipanggil di akhir setiap frame. */
    public void endFrame() {
        Arrays.fill(pressed, false);
        mouseClicked = false;
        lastPressed = -1;
    }

    public void reset() {
        Arrays.fill(down, false);
        Arrays.fill(pressed, false);
        mouseDown = false;
        mouseClicked = false;
    }

    @Override public void keyPressed(KeyEvent e) {
        int k = e.getKeyCode();
        if (k < 0 || k >= 512) return;
        if (!down[k]) { pressed[k] = true; lastPressed = k; }
        down[k] = true;
    }

    @Override public void keyReleased(KeyEvent e) {
        int k = e.getKeyCode();
        if (k >= 0 && k < 512) down[k] = false;
    }

    @Override public void keyTyped(KeyEvent e) { }

    @Override public void mousePressed(MouseEvent e) {
        mouseDown = true;
        mouseClicked = true;
        mouseX = e.getX();
        mouseY = e.getY();
    }

    @Override public void mouseReleased(MouseEvent e) { mouseDown = false; }
    @Override public void mouseMoved(MouseEvent e) { mouseX = e.getX(); mouseY = e.getY(); }
    @Override public void mouseDragged(MouseEvent e) { mouseX = e.getX(); mouseY = e.getY(); }
}
