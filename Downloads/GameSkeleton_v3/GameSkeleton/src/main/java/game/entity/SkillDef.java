package game.entity;

import game.core.SpriteDef;
import java.awt.Color;

/**
 * Skill hero (ditekan dengan tombol Skill, ada cooldown). Tiga jenis:
 *   DASH  : melesat ke depan (bisa kebal dan/atau melukai musuh yang dilewati)
 *   GUARD : bertahan (kebal beberapa detik), lalu melepas hentakan balasan ke musuh di sekitar
 *   BEAM  : tembakan lurus menembus semua musuh di depan
 */
public final class SkillDef {
    public enum Type { DASH, GUARD, BEAM }

    public final Type type;
    public final String name;
    public final SpriteDef anim;
    public String description = "";
    public double cooldown = 3;
    public int damage = 0;
    public String sound = "skill";

    // DASH
    public double distance = 300, duration = 0.4;
    public boolean invulnerable = false;
    // GUARD (duration = lama bertahan, radius & damage = hentakan balasan di akhir)
    public double radius = 160;
    /** Damage tambahan = maxHP pemilik x hpScale (0 = tidak ada). */
    public double hpScale = 0;
    /** Kalau maxHP pemilik di atas massiveHp: hentakan mendorong musuh sejauh jangkauan serang biasa (0 = nonaktif). */
    public int massiveHp = 0;
    /** Kalau >= 0: hentakan balasan keluar tepat saat animasi mencapai frame ini (urutan 0), lalu animasi dimainkan sampai habis. -1 = pakai waktu (duration). */
    public int counterFrame = -1;
    /** Animasi skill saat turret diputar ke belakang (tombol R). null = pakai animasi biasa. */
    public SpriteDef rearAnim;
    /** Jumlah amunisi skill (tiap dipakai -1). -1 = tanpa batas. */
    public int ammo = -1;
    // BEAM
    public double muzzleX = 26, muzzleY = -1;   // posisi moncong: maju muzzleX px dari badan, naik muzzleY px dari kaki (-1 = tengah badan)
    public double range = 900;
    public int thickness = 70, fireFrame = 0;
    public Color color = new Color(120, 220, 255);

    private SkillDef(Type type, String name, SpriteDef anim, double cooldown) {
        this.type = type;
        this.name = name;
        this.anim = anim;
        this.cooldown = cooldown;
    }

    /** Melesat sejauh distance px dalam duration detik. Animasi diregangkan mengikuti durasi itu. */
    public static SkillDef dash(String name, SpriteDef anim, double cooldown, double distance, double duration) {
        SkillDef s = new SkillDef(Type.DASH, name, anim, cooldown);
        s.distance = distance;
        s.duration = duration;
        return s;
    }

    /** Bertahan selama duration detik (kebal), lalu hentakan balasan di sekitar. */
    public static SkillDef guard(String name, SpriteDef anim, double cooldown, double duration) {
        SkillDef s = new SkillDef(Type.GUARD, name, anim, cooldown);
        s.duration = duration;
        return s;
    }

    /** Tembakan lurus menembus musuh dalam jarak range px. */
    public static SkillDef beam(String name, SpriteDef anim, double cooldown, int damage, double range) {
        SkillDef s = new SkillDef(Type.BEAM, name, anim, cooldown);
        s.damage = damage;
        s.range = range;
        return s;
    }

    public SkillDef description(String d) { description = d; return this; }
    public SkillDef damage(int v) { damage = v; return this; }
    public SkillDef invulnerable(boolean b) { invulnerable = b; return this; }
    public SkillDef counter(int damage, double radius) { this.damage = damage; this.radius = radius; return this; }
    /** Damage skill bertambah mengikuti HP maks pemilik: damage + maxHp x scale. */
    public SkillDef hpScale(double scale) { hpScale = scale; return this; }
    /** Kalau HP maks pemilik di atas minMaxHp, hentakan mendorong semua musuh dalam jangkauan serang biasa sejauh jangkauan itu. */
    public SkillDef massiveKnockback(int minMaxHp) { massiveHp = minMaxHp; return this; }
    /** Hentakan balasan keluar saat animasi mencapai frame ke-f (mulai dari 0), bukan menurut waktu. */
    public SkillDef counterFrame(int f) { counterFrame = f; return this; }
    public SkillDef thickness(int v) { thickness = v; return this; }
    /** Amunisi terbatas: skill tidak bisa dipakai kalau habis. */
    public SkillDef ammo(int n) { ammo = n; return this; }
    /** Animasi untuk tembakan ke belakang (turret diputar). */
    public SkillDef rear(SpriteDef anim) { rearAnim = anim; return this; }
    /** Posisi moncong tembakan (BEAM). */
    public SkillDef muzzle(double forward, double up) { muzzleX = forward; muzzleY = up; return this; }
    public SkillDef fireFrame(int f) { fireFrame = f; return this; }
    public SkillDef color(Color c) { color = c; return this; }
    public SkillDef sound(String s) { sound = s; return this; }
}
