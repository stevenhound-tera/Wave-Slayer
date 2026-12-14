package game.core;

import java.awt.image.BufferedImage;

/** Animasi dari beberapa frame gambar. Durasi tiap frame bisa sama (fps) atau berbeda-beda (milidetik per frame). */
public final class Animation {
    private final BufferedImage[] frames;
    private final double fps;
    private final boolean loop;
    private final double[] cum;   // waktu akhir tiap frame (detik), null kalau durasinya seragam
    private double time;

    public Animation(BufferedImage[] frames, double fps, boolean loop) {
        this.frames = frames;
        this.fps = fps;
        this.loop = loop;
        this.cum = null;
    }

    /** Durasi tiap frame berbeda-beda (milidetik). */
    public Animation(BufferedImage[] frames, int[] ms, boolean loop) {
        this.frames = frames;
        this.fps = 0;
        this.loop = loop;
        this.cum = new double[frames.length];
        double t = 0;
        for (int i = 0; i < frames.length; i++) {
            t += Math.max(1, ms[i]) / 1000.0;
            cum[i] = t;
        }
    }

    public void update(double dt) { time += dt; }

    public void reset() { time = 0; }

    /** Langsung menampilkan frame ke-idx (mulai 0). Dipakai untuk animasi yang dikontrol manual. */
    public void setFrame(int idx) {
        idx = Math.max(0, Math.min(frames.length - 1, idx));
        if (cum != null) time = (idx == 0 ? 0 : cum[idx - 1]) + 0.001;
        else time = fps > 0 ? (idx + 0.01) / fps : 0;
    }

    /** Nomor frame yang sedang tampil (mulai dari 0). */
    public int frameIndex() {
        if (frames.length == 1) return 0;
        if (cum != null) {
            double total = cum[cum.length - 1];
            double t = loop ? time % total : Math.min(time, total - 1e-6);
            for (int i = 0; i < cum.length; i++) if (t < cum[i]) return i;
            return frames.length - 1;
        }
        if (fps <= 0) return 0;
        int idx = (int) (time * fps);
        if (loop) idx %= frames.length;
        else if (idx >= frames.length) idx = frames.length - 1;
        return idx;
    }

    public int frameCount() { return frames.length; }

    public BufferedImage frame() { return frames[frameIndex()]; }

    /** Lama satu putaran animasi (detik). */
    public double duration() {
        if (cum != null) return cum[cum.length - 1];
        return fps > 0 ? frames.length / fps : 0.5;
    }
}
