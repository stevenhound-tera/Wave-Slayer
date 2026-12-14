package game.world;

/** Satu lapis background. Lihat GameData.BACKGROUND. */
public final class BgLayer {
    public final String base;
    public final double parallax;
    public boolean front;

    /**
     * @param base     path gambar tanpa ekstensi, mis. "background/forest_00"
     * @param parallax seberapa jauh layer bergeser mengikuti gerak MC (0 = diam, makin besar makin dekat; maks ~0.06)
     */
    public BgLayer(String base, double parallax) {
        this.base = base;
        this.parallax = parallax;
    }

    /** Layer ini digambar DI DEPAN karakter (mis. rumput depan). */
    public BgLayer front() {
        this.front = true;
        return this;
    }
}
