package game;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;

/**
 * Save game otomatis (dibuat saat satu map selesai, yaitu setelah bos dikalahkan).
 * Tersimpan di ~/.knight_vs_horror/save.properties. Isinya: hero, companion, map tujuan, wave berikutnya, skor, HP.
 */
public final class SaveGame {
    private SaveGame() {}

    public static final class Data {
        public String heroId = "", companionId = "", mapId = "";
        public int wave = 1, score, kills, hp;
    }

    private static File file() {
        String custom = System.getProperty("game.save.file");
        if (custom != null) return new File(custom);
        return new File(new File(System.getProperty("user.home", "."), ".knight_vs_horror"), "save.properties");
    }

    public static boolean exists() { return file().isFile(); }

    public static void save(Data d) {
        try {
            File f = file();
            if (f.getParentFile() != null) f.getParentFile().mkdirs();
            Properties p = new Properties();
            p.setProperty("hero", d.heroId);
            p.setProperty("companion", d.companionId);
            p.setProperty("map", d.mapId);
            p.setProperty("wave", String.valueOf(d.wave));
            p.setProperty("score", String.valueOf(d.score));
            p.setProperty("kills", String.valueOf(d.kills));
            p.setProperty("hp", String.valueOf(d.hp));
            FileOutputStream out = new FileOutputStream(f);
            try { p.store(out, "Save game Knight vs Horror"); } finally { out.close(); }
        } catch (IOException | RuntimeException e) {
            System.out.println("[Save] Gagal menyimpan: " + e.getMessage());
        }
    }

    /** @return data save, atau null kalau belum ada / rusak. */
    public static Data load() {
        try {
            File f = file();
            if (!f.isFile()) return null;
            Properties p = new Properties();
            FileInputStream in = new FileInputStream(f);
            try { p.load(in); } finally { in.close(); }
            Data d = new Data();
            d.heroId = p.getProperty("hero", "");
            d.companionId = p.getProperty("companion", "");
            d.mapId = p.getProperty("map", "");
            d.wave = Integer.parseInt(p.getProperty("wave", "1").trim());
            d.score = Integer.parseInt(p.getProperty("score", "0").trim());
            d.kills = Integer.parseInt(p.getProperty("kills", "0").trim());
            d.hp = Integer.parseInt(p.getProperty("hp", "1").trim());
            return d;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    public static void delete() {
        File f = file();
        if (f.isFile()) f.delete();
    }
}
