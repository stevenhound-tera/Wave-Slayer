package game.entity;

import game.core.SpriteDef;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Data satu hero yang bisa dipilih di menu. Didaftarkan di GameData.HEROES.
 * Semua bagian animasi boleh dikosongkan (null) kecuali idle; yang kosong diganti otomatis / placeholder.
 */
public final class HeroDef {
    /** Satu serangan dalam combo. */
    public static final class AttackDef {
        public final SpriteDef anim;
        public final int damage, reach, hitFrame;
        public final double knockback;
        /** Setelah damage keluar, serangan berikutnya (kalau sudah ditekan) boleh langsung jalan mulai frame ini. -1 = tunggu animasi selesai. */
        public int cancelFrame = -1;
        AttackDef(SpriteDef anim, int damage, int reach, int hitFrame, double knockback) {
            this.anim = anim;
            this.damage = damage;
            this.reach = reach;
            this.hitFrame = hitFrame;
            this.knockback = knockback;
        }
    }

    public final String id, name;
    public String role = "", description = "";

    // status
    public int maxHp = 100;
    public double speed = 270;        // kecepatan jalan (px/detik)
    public double attackSpeed = 1.0;  // pengali kecepatan animasi serang
    public double jumpMult = 1.0;     // pengali kekuatan lompat
    public double armor = 0;          // pengurangan damage yang diterima (0.25 = 25%)

    // tampilan
    public double scale = 2, anchorX = 63, anchorY = 63; // anchor = titik KAKI di dalam gambar (piksel asli)
    public int bodyW = 30, bodyH = 78;                    // hitbox badan di layar (px)
    public boolean facesRight = true;
    /** Aura lembut di belakang hero (untuk sprite gelap supaya terlihat di background gelap). null = tanpa aura. */
    public Color glow;

    // animasi
    public SpriteDef idle, run, jump, jumpUp, jumpDown, air, hurt, death;
    public final List<AttackDef> attacks = new ArrayList<AttackDef>();
    public SkillDef skill;

    // kendaraan / senjata tembak (opsional, dipakai Tank)
    public SpriteDef sprint, brake, gun;
    /** Animasi minigun saat turret diputar menghadap BELAKANG (tombol R). */
    public SpriteDef gunRear;
    public double sprintMult = 1, sprintAfter = 0.6;       // lari: kecepatan x sprintMult setelah jalan terus sprintAfter detik
    public int ramDamage = 0;                              // damage tabrakan saat lari
    public double ramKnock = 600;
    public int gunAmmo = 0, gunDamage = 0;                 // minigun: jumlah peluru & damage per peluru
    public double gunRate = 20, gunRange = 800, gunMuzzleX = 40, gunMuzzleY = 40; // tembakan/detik, jarak, posisi moncong (px dari kaki)

    // pertumbuhan per wave (opsional, lihat growth())
    public boolean canJump = true;     // false = hero tidak bisa melompat
    public boolean grows = false;
    public double growSizeStep = 0, growMaxSize = 1, growHpStep = 0, growSlowStep = 0, growDmgStep = 0;

    public HeroDef(String id, String name) {
        this.id = id;
        this.name = name;
    }

    // ---------- info ----------
    public HeroDef role(String r) { role = r; return this; }
    public HeroDef description(String d) { description = d; return this; }

    // ---------- status ----------
    public HeroDef stats(int maxHp, double speed) { this.maxHp = maxHp; this.speed = speed; return this; }
    public HeroDef attackSpeed(double v) { attackSpeed = v; return this; }
    public HeroDef jumpMult(double v) { jumpMult = v; return this; }
    public HeroDef armor(double v) { armor = v; return this; }

    // ---------- tampilan ----------
    public HeroDef sprite(double scale, double anchorX, double anchorY) { this.scale = scale; this.anchorX = anchorX; this.anchorY = anchorY; return this; }
    public HeroDef body(int w, int h) { bodyW = w; bodyH = h; return this; }
    public HeroDef facesRight(boolean b) { facesRight = b; return this; }
    public HeroDef glow(Color c) { glow = c; return this; }
    /** false = hero tidak bisa melompat (tombol lompat diabaikan). */
    public HeroDef canJump(boolean b) { canJump = b; return this; }

    // ---------- animasi ----------
    public HeroDef idle(SpriteDef s) { idle = s; return this; }
    public HeroDef run(SpriteDef s) { run = s; return this; }
    /** Satu animasi lompat; frame dipilih berdasarkan kecepatan naik/turun. */
    public HeroDef jump(SpriteDef s) { jump = s; return this; }
    /** Dua animasi terpisah: naik dan turun. */
    public HeroDef jumpUpDown(SpriteDef up, SpriteDef down) { jumpUp = up; jumpDown = down; return this; }
    /** Serangan menukik saat di udara (hanya kalau ada). */
    public HeroDef air(SpriteDef s) { air = s; return this; }
    public HeroDef hurt(SpriteDef s) { hurt = s; return this; }
    public HeroDef death(SpriteDef s) { death = s; return this; }

    /**
     * Tambah satu serangan ke combo (urutan pemanggilan = urutan combo).
     * @param damage    damage serangan
     * @param reach     jangkauan ke depan (px)
     * @param hitFrame  damage terjadi di frame ke-berapa pada animasi serang
     * @param knockback dorongan ke musuh (px/detik)
     */
    public HeroDef attack(SpriteDef anim, int damage, int reach, int hitFrame, double knockback) {
        attacks.add(new AttackDef(anim, damage, reach, hitFrame, knockback));
        return this;
    }

    /**
     * Untuk serangan yang baru ditambahkan lewat attack(...): serangan berikutnya (kalau tombol sudah ditekan) boleh langsung
     * jalan mulai frame ke-'frame', tanpa menunggu sisa animasi pemulihan. Membuat combo terasa lebih responsif.
     */
    public HeroDef cancelAt(int frame) {
        if (!attacks.isEmpty()) attacks.get(attacks.size() - 1).cancelFrame = frame;
        return this;
    }

    public HeroDef skill(SkillDef s) { skill = s; return this; }

    /**
     * Lari: setelah berjalan terus 'after' detik, hero melaju x 'mult' dengan animasi 'anim' (animasi run()-nya dipakai sebagai jalan biasa).
     */
    public HeroDef sprint(SpriteDef anim, double mult, double after) { sprint = anim; sprintMult = mult; sprintAfter = after; return this; }
    /** Musuh yang tertabrak saat LARI (bukan jalan biasa) terkena damage + dorongan. */
    public HeroDef ram(int damage, double knockback) { ramDamage = damage; ramKnock = knockback; return this; }
    /** Animasi mengerem saat berhenti dari lari. */
    public HeroDef brake(SpriteDef anim) { brake = anim; return this; }
    /** Senjata tembak otomatis (tahan tombol serang): ammo butir, damage per butir, rate tembakan per detik, jarak maksimal. */
    public HeroDef minigun(SpriteDef anim, int ammo, int damage, double rate, double range) {
        gun = anim; gunAmmo = ammo; gunDamage = damage; gunRate = rate; gunRange = range; return this;
    }
    /** Animasi minigun saat turret diputar ke belakang (tombol R). */
    public HeroDef minigunRear(SpriteDef anim) { gunRear = anim; return this; }
    /** Posisi moncong minigun: maju 'forward' px dan naik 'up' px dari kaki. */
    public HeroDef gunMuzzle(double forward, double up) { gunMuzzleX = forward; gunMuzzleY = up; return this; }

    /**
     * Hero makin kuat tiap wave (tapi makin lambat menyerang). Wave 1 = ukuran normal.
     * @param sizeStep   tambahan ukuran per wave (0.25 = +25% ukuran asli tiap wave). Badan, jangkauan serang, dan radius skill ikut membesar
     * @param maxSize    ukuran maksimal (3.0 = paling besar 3x ukuran asli)
     * @param hpStep     tambahan HP maks per wave (0.30 = +30% HP awal tiap wave); HP sekarang ikut bertambah sebesar itu
     * @param slowStep   pelambatan serangan per wave (0.08 = tiap wave kecepatan serang dibagi (1 + 0.08 x (wave-1)))
     */
    /** Tambahan damage serangan biasa per langkah pertumbuhan ukuran (0.25 = +25% dari damage awal tiap wave, berhenti saat ukuran maksimal). */
    public HeroDef growthDamage(double step) { growDmgStep = step; return this; }

    public HeroDef growth(double sizeStep, double maxSize, double hpStep, double slowStep) {
        grows = true;
        growSizeStep = sizeStep;
        growMaxSize = maxSize;
        growHpStep = hpStep;
        growSlowStep = slowStep;
        return this;
    }

    // ---------- ringkasan untuk menu pilih hero ----------
    public double avgDamage() {
        if (attacks.isEmpty()) return gunDamage;
        double t = 0;
        for (AttackDef a : attacks) t += a.damage;
        return t / attacks.size();
    }
}
