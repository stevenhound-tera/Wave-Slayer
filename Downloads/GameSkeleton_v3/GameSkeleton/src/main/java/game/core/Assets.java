package game.core;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;

/** Pemuat gambar dari folder resources/assets/. Tidak error kalau file belum ada. */
public final class Assets {
    private Assets() {}

    private static final String[] EXT = {".png", ".jpg", ".jpeg", ".gif"};
    private static final Map<String, BufferedImage> imageCache = new HashMap<String, BufferedImage>();
    private static final Map<String, BufferedImage[]> frameCache = new HashMap<String, BufferedImage[]>();
    private static final Set<String> warned = new HashSet<String>();

    /** Memuat satu gambar dengan path lengkap (mis. "player/idle.png"). null kalau tidak ada. */
    public static BufferedImage image(String path) {
        if (imageCache.containsKey(path)) return imageCache.get(path);
        BufferedImage img = null;
        InputStream in = Assets.class.getResourceAsStream("/assets/" + path);
        if (in != null) {
            try {
                img = ImageIO.read(in);
            } catch (IOException e) {
                System.out.println("[Assets] Gagal membaca " + path + ": " + e.getMessage());
            } finally {
                try { in.close(); } catch (IOException ignored) { }
            }
        }
        imageCache.put(path, img);
        return img;
    }

    /** Mencoba base + .png / .jpg / .jpeg / .gif. */
    public static BufferedImage imageAny(String base) {
        for (String ext : EXT) {
            BufferedImage img = image(base + ext);
            if (img != null) return img;
        }
        return null;
    }

    public static BufferedImage[] frames(String base, int frameW, int frameH, int maxFrames) {
        return frames(base, frameW, frameH, maxFrames, null);
    }

    /**
     * Memuat frame animasi. Urutan pencarian:
     *   rows != null : ambil dari baris-baris sprite sheet "base.png" (sel kosong di ujung baris dibuang)
     *   1. base_0.png, base_1.png, ...   (frame terpisah)
     *   2. base.png  -> kalau frameW/frameH diisi, dipotong jadi sprite sheet (kiri-kanan, atas-bawah)
     * Mengembalikan array kosong kalau tidak ada file sama sekali.
     */
    public static BufferedImage[] frames(String base, int frameW, int frameH, int maxFrames, int[] rows) {
        String key = base + "|" + frameW + "x" + frameH + "|" + maxFrames + "|" + java.util.Arrays.toString(rows);
        BufferedImage[] cached = frameCache.get(key);
        if (cached != null) return cached;

        List<BufferedImage> list = new ArrayList<BufferedImage>();
        if (rows != null) {
            BufferedImage sheet = imageAny(base);
            if (sheet != null && frameW > 0 && frameH > 0) {
                for (int row : rows) {
                    if ((row + 1) * frameH > sheet.getHeight()) continue;
                    int cols = sheet.getWidth() / frameW;
                    List<BufferedImage> r = new ArrayList<BufferedImage>();
                    int last = -1;
                    for (int c = 0; c < cols; c++) {
                        BufferedImage cell = sheet.getSubimage(c * frameW, row * frameH, frameW, frameH);
                        r.add(cell);
                        if (!isBlank(cell)) last = c;
                    }
                    list.addAll(r.subList(0, last + 1));
                }
            }
        } else {
            for (int i = 0; ; i++) {
                BufferedImage im = imageAny(base + "_" + i);
                if (im == null) break;
                list.add(im);
            }
            if (list.isEmpty()) {
                BufferedImage sheet = imageAny(base);
                if (sheet != null) {
                    int cols = frameW > 0 ? sheet.getWidth() / frameW : 1;
                    int rws = frameH > 0 ? sheet.getHeight() / frameH : 1;
                    if (frameW > 0 && frameH > 0 && cols * rws > 1) {
                        int last = -1;
                        for (int r = 0; r < rws; r++) {
                            for (int c = 0; c < cols; c++) {
                                BufferedImage cell = sheet.getSubimage(c * frameW, r * frameH, frameW, frameH);
                                list.add(cell);
                                if (!isBlank(cell)) last = list.size() - 1;
                            }
                        }
                        list = new ArrayList<BufferedImage>(list.subList(0, last + 1));
                    } else {
                        list.add(sheet);
                    }
                }
            }
        }
        if (list.isEmpty() && warned.add(key)) {
            System.out.println("[Assets] Belum ada gambar untuk '" + base + "'"
                    + (rows != null ? " (baris " + java.util.Arrays.toString(rows) + ")" : "") + " -> pakai placeholder.");
        }
        if (maxFrames > 0 && list.size() > maxFrames) list = list.subList(0, maxFrames);

        BufferedImage[] arr = list.toArray(new BufferedImage[0]);
        frameCache.put(key, arr);
        return arr;
    }

    private static boolean isBlank(BufferedImage im) {
        for (int y = 0; y < im.getHeight(); y++) {
            for (int x = 0; x < im.getWidth(); x++) {
                if ((im.getRGB(x, y) >>> 24) != 0) return false;
            }
        }
        return true;
    }
}
