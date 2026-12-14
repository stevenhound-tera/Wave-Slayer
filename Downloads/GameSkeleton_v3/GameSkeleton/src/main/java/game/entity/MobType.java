package game.entity;

import game.Settings;
import game.core.SpriteDef;
import game.effect.EffectType;
import java.awt.Color;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Data satu jenis mob (status + semua animasinya). Didaftarkan di GameData.MOBS. */
public final class MobType {
    // Nama state animasi
    public static final String IDLE = "idle";      // diam
    public static final String WALK = "walk";      // berjalan mengejar MC
    public static final String ATTACK = "attack";  // menyerang
    public static final String HURT = "hurt";      // kena serang
    public static final String DEATH = "death";    // mati (dimainkan sekali, lalu mob hilang)

    public final String name;
    public final Map<String, SpriteDef> anims = new LinkedHashMap<String, SpriteDef>();
    public final List<MobSkill> skills = new ArrayList<MobSkill>();

    // status dasar (dikalikan atribut wave)
    public int hp = 20, damage = 5, score = 10, minWave = 1, weight = 5;
    public double speed = 70;
    public double knockback = 1.0;      // makin besar makin mudah terdorong
    /** HP MC yang pulih saat musuh ini dibunuh, sebagai bagian dari HP maksimal (0.10 = 10%). */
    public double healPct = 0.10;
    public Color color = new Color(80, 200, 90);
    /** Bos: tidak beregenerasi HP (regen atribut wave akan membuat bos nyaris mustahil dikalahkan). */
    public boolean boss = false;
    public EffectType deathFx;

    // badan (hitbox) dalam piksel layar
    public int bodyW = 50, bodyH = 60;
    /** Serangan hanya mengenai MC kalau tinggi lompatnya di bawah angka ini (px). Lompat tinggi = menghindar. */
    public double reachHeight = 90;

    // serangan (hanya dipakai kalau mob punya animasi ATTACK)
    public double attackRange = 0;      // jarak mulai menyerang (px)
    public double attackCooldown = 1.2; // jeda antar serangan (detik)
    public int attackHitFrame = 0;      // damage terjadi di frame ke-berapa pada animasi serang

    // tampilan
    public double anchorX = -1, anchorY = -1; // titik "kaki" di dalam gambar (piksel asli); -1 = otomatis
    public double scale = 1;                  // pembesaran gambar
    public boolean facesRight = Settings.SPRITE_FACES_RIGHT;
    public boolean shadow = true;

    private String sheetBase;
    private int cellW, cellH;

    public MobType(String name) { this.name = name; }

    // ---------- mendaftarkan animasi ----------

    /** Pakai satu sprite sheet besar (tiap BARIS = satu animasi). cellW x cellH = ukuran satu sel. */
    public MobType sheet(String base, int cellW, int cellH) {
        this.sheetBase = base;
        this.cellW = cellW;
        this.cellH = cellH;
        return this;
    }

    /** Animasi dari satu baris sheet. frames = jumlah frame (0 = otomatis). */
    public MobType anim(String state, int row, int frames, double fps, boolean loop) {
        needSheet();
        anims.put(state, SpriteDef.ofRow(sheetBase, cellW, cellH, row, frames, fps, loop));
        return this;
    }

    /** Animasi dari BEBERAPA baris sheet yang disambung (mis. {2, 3}). */
    public MobType animRows(String state, int[] rows, int frames, double fps, boolean loop) {
        needSheet();
        anims.put(state, SpriteDef.ofRows(sheetBase, cellW, cellH, rows, frames, fps, loop));
        return this;
    }

    /** Animasi dari file sendiri (frame terpisah "base_0.png", ... atau satu sheet "base.png"). */
    public MobType animFile(String state, String base, int frameW, int frameH, double fps, boolean loop) {
        anims.put(state, new SpriteDef(base, frameW, frameH, fps, loop));
        return this;
    }

    /** Cara singkat untuk mob yang hanya punya satu animasi (dipakai untuk jalan & diam). */
    public MobType sprite(String base, int frameW, int frameH, double fps) {
        return animFile(WALK, base, frameW, frameH, fps, true);
    }

    private void needSheet() {
        if (sheetBase == null) throw new IllegalStateException("Panggil .sheet(...) dulu sebelum .anim(...)");
    }

    /** Skill dari satu baris sheet. Lanjutkan dengan .range() .cooldown() .hit() dst, akhiri dengan .done(). */
    public MobSkill skill(String name, int row, int frames, double fps) {
        needSheet();
        MobSkill s = new MobSkill(this, name, SpriteDef.ofRow(sheetBase, cellW, cellH, row, frames, fps, false));
        skills.add(s);
        return s;
    }

    /** Skill dari file sendiri. */
    public MobSkill skillFile(String name, String base, int frameW, int frameH, double fps) {
        MobSkill s = new MobSkill(this, name, new SpriteDef(base, frameW, frameH, fps, false));
        skills.add(s);
        return s;
    }

    // ---------- status ----------
    public MobType hp(int v) { hp = v; return this; }
    public MobType damage(int v) { damage = v; return this; }
    public MobType score(int v) { score = v; return this; }
    public MobType minWave(int v) { minWave = v; return this; }
    public MobType weight(int v) { weight = v; return this; }
    public MobType speed(double v) { speed = v; return this; }
    public MobType knockback(double v) { knockback = v; return this; }
    public MobType healPct(double v) { healPct = v; return this; }
    public MobType color(Color c) { color = c; return this; }
    public MobType boss(boolean b) { boss = b; return this; }
    public MobType deathFx(EffectType e) { deathFx = e; return this; }
    public MobType body(int w, int h) { bodyW = w; bodyH = h; return this; }
    public MobType reachHeight(double v) { reachHeight = v; return this; }

    public MobType attackRange(double v) { attackRange = v; return this; }
    public MobType attackCooldown(double v) { attackCooldown = v; return this; }
    public MobType attackHitFrame(int f) { attackHitFrame = f; return this; }

    // ---------- tampilan ----------
    public MobType anchor(double ax, double ay) { anchorX = ax; anchorY = ay; return this; }
    public MobType scale(double s) { scale = s; return this; }
    public MobType facesRight(boolean b) { facesRight = b; return this; }
    public MobType shadow(boolean b) { shadow = b; return this; }
}
