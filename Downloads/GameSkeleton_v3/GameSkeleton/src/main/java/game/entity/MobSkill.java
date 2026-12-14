package game.entity;

import game.core.SpriteDef;
import game.effect.EffectType;
import java.util.ArrayList;
import java.util.List;

/**
 * Skill khusus milik mob (contoh: serangan melesat + tebasan).
 * Dibuat lewat MobType.skill(...) di GameData.java, lalu diakhiri dengan .done().
 *
 * Alur skill:  [persiapan/windup: mob berhenti & muncul tanda "!"]  ->  [animasi skill dimainkan]
 *              -> selesai, skill masuk cooldown.
 */
public final class MobSkill {
    /** Satu titik damage: pada frame ke-'frame', lingkaran sejauh 'forward' px di depan mob, jari-jari 'radius' px. */
    public static final class Hit {
        public final int frame;
        public final double forward, radius;
        Hit(int frame, double forward, double radius) {
            this.frame = frame;
            this.forward = forward;
            this.radius = radius;
        }
    }

    private final MobType owner;
    public final String name;
    public final SpriteDef anim;
    public final List<Hit> hits = new ArrayList<Hit>();

    public double minRange = 0, maxRange = 300;  // skill dipakai kalau jarak ke MC ada di rentang ini
    public double cooldown = 6;                  // detik
    public double windup = 0.35;                 // detik berhenti & memberi tanda sebelum skill jalan
    public int damage = 0;                       // 0 = damage mob x 1.5
    public double moveSpeed = 0;                 // px/detik maju selama skill (untuk animasi yang TIDAK punya gerak bawaan)
    public double[] trackX;                      // anchor X per frame (untuk animasi yang gerak majunya sudah "tergambar")
    public boolean superArmor = true;            // true = tidak terganggu animasi HURT saat skill berjalan
    public EffectType fx;                        // effect saat skill mulai jalan (opsional)
    public String sound;                         // nama file suara saat skill mulai (opsional)

    MobSkill(MobType owner, String name, SpriteDef anim) {
        this.owner = owner;
        this.name = name;
        this.anim = anim;
    }

    /** Jarak minimum & maksimum ke MC supaya skill boleh dipakai. */
    public MobSkill range(double min, double max) { minRange = min; maxRange = max; return this; }
    public MobSkill cooldown(double sec) { cooldown = sec; return this; }
    public MobSkill windup(double sec) { windup = sec; return this; }
    public MobSkill damage(int v) { damage = v; return this; }
    public MobSkill moveSpeed(double v) { moveSpeed = v; return this; }
    public MobSkill superArmor(boolean b) { superArmor = b; return this; }
    public MobSkill fx(EffectType e) { fx = e; return this; }
    public MobSkill sound(String s) { sound = s; return this; }

    /**
     * Posisi X "badan" monster di tiap frame (piksel asli sprite). Dipakai kalau di gambar monsternya
     * bergeser maju (dash). Mob akan benar-benar ikut bergeser sesuai selisihnya, sehingga hitbox
     * dan hit-nya ikut ke badan. Frame yang kelebihan memakai nilai terakhir.
     */
    public MobSkill trackX(double... perFrame) { trackX = perFrame; return this; }

    /** Tambah titik damage. frame = nomor frame (mulai 0), forward = jarak di depan mob, radius = jangkauan (px layar). */
    public MobSkill hit(int frame, double forward, double radius) {
        hits.add(new Hit(frame, forward, radius));
        return this;
    }

    /** Selesai mengatur skill, kembali ke MobType agar bisa dilanjutkan (.hp(...) dst). */
    public MobType done() { return owner; }

    double anchorAt(int frame, double fallback) {
        if (trackX == null || trackX.length == 0) return fallback;
        return trackX[Math.min(Math.max(frame, 0), trackX.length - 1)];
    }
}
