package game.core;

import java.awt.event.KeyEvent;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;

/**
 * Pengaturan tombol yang bisa diganti pemain (menu Pengaturan). Tiap aksi punya 2 slot tombol.
 * Tersimpan otomatis di file ~/.knight_vs_horror/keys.properties
 */
public final class Keys {
    private Keys() {}

    public enum Action {
        LEFT("Gerak kiri"), RIGHT("Gerak kanan"), JUMP("Lompat"), ATTACK("Serang"), SKILL("Skill"), PAUSE("Pause");
        public final String label;
        Action(String label) { this.label = label; }
    }

    public static final int SLOTS = 2;

    private static final int[][] DEFAULTS = {
        {KeyEvent.VK_A, KeyEvent.VK_LEFT},      // LEFT
        {KeyEvent.VK_D, KeyEvent.VK_RIGHT},     // RIGHT
        {KeyEvent.VK_W, KeyEvent.VK_SPACE},     // JUMP
        {KeyEvent.VK_J, KeyEvent.VK_Z},         // ATTACK
        {KeyEvent.VK_K, KeyEvent.VK_X},         // SKILL
        {KeyEvent.VK_P, KeyEvent.VK_ESCAPE},    // PAUSE
    };

    private static final int[][] map = new int[Action.values().length][SLOTS];

    static {
        resetToDefaults();
        load();
    }

    // ------------------------------------------------------------ pemakaian di game

    public static int get(Action a, int slot) { return map[a.ordinal()][slot]; }

    public static boolean isDown(Input in, Action a) {
        for (int k : map[a.ordinal()]) if (k > 0 && in.isDown(k)) return true;
        return false;
    }

    public static boolean wasPressed(Input in, Action a) {
        for (int k : map[a.ordinal()]) if (k > 0 && in.wasPressed(k)) return true;
        return false;
    }

    // ------------------------------------------------------------ mengubah

    /**
     * Mengikat tombol ke slot. Kalau tombol itu sudah dipakai di tempat lain, tombol di sana dilepas.
     * @return deskripsi tempat tombol dilepas (mis. "Lompat"), atau null kalau tidak ada.
     */
    public static String set(Action a, int slot, int key) {
        String moved = null;
        for (Action o : Action.values()) {
            for (int s = 0; s < SLOTS; s++) {
                if (map[o.ordinal()][s] == key && !(o == a && s == slot)) {
                    map[o.ordinal()][s] = 0;
                    moved = o.label;
                }
            }
        }
        map[a.ordinal()][slot] = key;
        save();
        return moved;
    }

    public static void clear(Action a, int slot) {
        map[a.ordinal()][slot] = 0;
        save();
    }

    public static void reset() {
        resetToDefaults();
        save();
    }

    private static void resetToDefaults() {
        for (int i = 0; i < DEFAULTS.length; i++) System.arraycopy(DEFAULTS[i], 0, map[i], 0, SLOTS);
    }

    // ------------------------------------------------------------ nama tombol

    public static String keyName(int code) {
        if (code <= 0) return "-";
        switch (code) {
            case KeyEvent.VK_SPACE:  return "Space";
            case KeyEvent.VK_LEFT:   return "Panah Kiri";
            case KeyEvent.VK_RIGHT:  return "Panah Kanan";
            case KeyEvent.VK_UP:     return "Panah Atas";
            case KeyEvent.VK_DOWN:   return "Panah Bawah";
            case KeyEvent.VK_ESCAPE: return "Esc";
            case KeyEvent.VK_ENTER:  return "Enter";
            case KeyEvent.VK_SHIFT:  return "Shift";
            case KeyEvent.VK_CONTROL:return "Ctrl";
            default: return KeyEvent.getKeyText(code);
        }
    }

    // ------------------------------------------------------------ simpan / muat

    private static File file() {
        String custom = System.getProperty("game.keys.file");
        if (custom != null) return new File(custom);
        return new File(new File(System.getProperty("user.home", "."), ".knight_vs_horror"), "keys.properties");
    }

    private static void save() {
        try {
            File f = file();
            if (f.getParentFile() != null) f.getParentFile().mkdirs();
            Properties p = new Properties();
            for (Action a : Action.values()) {
                for (int s = 0; s < SLOTS; s++) p.setProperty(a.name() + "." + s, String.valueOf(map[a.ordinal()][s]));
            }
            FileOutputStream out = new FileOutputStream(f);
            try { p.store(out, "Pengaturan tombol Knight vs Horror"); } finally { out.close(); }
        } catch (IOException | RuntimeException e) {
            // gagal menyimpan -> abaikan, tombol tetap berlaku selama game berjalan
        }
    }

    private static void load() {
        try {
            File f = file();
            if (!f.isFile()) return;
            Properties p = new Properties();
            FileInputStream in = new FileInputStream(f);
            try { p.load(in); } finally { in.close(); }
            for (Action a : Action.values()) {
                for (int s = 0; s < SLOTS; s++) {
                    String v = p.getProperty(a.name() + "." + s);
                    if (v != null) map[a.ordinal()][s] = Integer.parseInt(v.trim());
                }
            }
        } catch (IOException | RuntimeException e) {
            resetToDefaults();
        }
    }
}
