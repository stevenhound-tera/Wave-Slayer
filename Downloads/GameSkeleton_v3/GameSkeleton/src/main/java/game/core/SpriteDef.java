package game.core;

import java.awt.image.BufferedImage;

/** Deskripsi sebuah sprite: di mana file-nya, ukuran frame (kalau sprite sheet), kecepatan animasi. */
public final class SpriteDef {
    public final String base;
    public final int frameW, frameH, maxFrames;
    public final double fps;
    public final boolean loop;
    /** Kalau tidak null: ambil frame dari baris-baris sprite sheet ini (digabung berurutan). */
    public final int[] rows;
    /** Kalau tidak null: durasi tiap frame dalam milidetik (menggantikan fps). */
    public final int[] ms;

    public SpriteDef(String base, int frameW, int frameH, double fps, boolean loop) {
        this(base, frameW, frameH, 0, null, fps, loop, null);
    }

    /** maxFrames > 0 membatasi jumlah frame yang dipakai. */
    public SpriteDef(String base, int frameW, int frameH, int maxFrames, double fps, boolean loop) {
        this(base, frameW, frameH, maxFrames, null, fps, loop, null);
    }

    private SpriteDef(String base, int frameW, int frameH, int maxFrames, int[] rows, double fps, boolean loop, int[] ms) {
        this.base = base;
        this.frameW = frameW;
        this.frameH = frameH;
        this.maxFrames = maxFrames;
        this.rows = rows;
        this.fps = fps;
        this.loop = loop;
        this.ms = ms;
    }

    /** Animasi dari SATU BARIS sprite sheet (tiap baris = satu animasi). maxFrames 0 = otomatis. */
    public static SpriteDef ofRow(String base, int frameW, int frameH, int row, int maxFrames, double fps, boolean loop) {
        return new SpriteDef(base, frameW, frameH, maxFrames, new int[] { row }, fps, loop, null);
    }

    /** Animasi dari BEBERAPA baris yang disambung berurutan (mis. baris 2 lalu baris 3). */
    public static SpriteDef ofRows(String base, int frameW, int frameH, int[] rows, int maxFrames, double fps, boolean loop) {
        return new SpriteDef(base, frameW, frameH, maxFrames, rows, fps, loop, null);
    }

    /** Salinan sprite ini dengan durasi tiap frame (milidetik), mis. .timed(150, 100, 100, 300). */
    public SpriteDef timed(int... durationsMs) {
        return new SpriteDef(base, frameW, frameH, maxFrames, rows, fps, loop, durationsMs);
    }

    /** Membuat animasi baru, atau null kalau filenya belum ada (-> pakai placeholder). */
    public Animation create() {
        BufferedImage[] f = Assets.frames(base, frameW, frameH, maxFrames, rows);
        if (f.length == 0) return null;
        if (ms != null && ms.length == f.length) return new Animation(f, ms, loop);
        return new Animation(f, fps > 0 ? fps : 10, loop);
    }
}
