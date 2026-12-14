package game.effect;

import game.core.SpriteDef;
import java.awt.Color;

/**
 * Jenis effect (hit, ledakan, dll). Kalau gambarnya belum ada, dipakai lingkaran placeholder
 * berwarna 'color' selama 'duration' detik.
 */
public final class EffectType {
    public final SpriteDef sprite;
    public final int size;
    public final Color color;
    public final double duration;
    public String sound;

    public EffectType(SpriteDef sprite, int size, Color color, double duration) {
        this.sprite = sprite;
        this.size = size;
        this.color = color;
        this.duration = duration;
    }

    /** Suara yang ikut dimainkan saat effect muncul (nama file di assets/sound/ tanpa .wav). */
    public EffectType sound(String name) {
        this.sound = name;
        return this;
    }
}
