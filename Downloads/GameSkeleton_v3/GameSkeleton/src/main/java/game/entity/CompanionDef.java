package game.entity;

import game.core.SpriteDef;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Data satu companion (hewan pendamping yang ikut menembak musuh). Didaftarkan di CompanionData.LIST.
 * Semua animasi boleh dikosongkan (null) kecuali idle; yang kosong diganti otomatis / placeholder.
 */
public final class CompanionDef {
    public final String id, name;
    public String description = "";

    /** Satu variasi animasi diam beserta titik pijaknya. */
    public static final class Idle {
        public final SpriteDef sprite;
        public final double ax, ay;
        Idle(SpriteDef sprite, double ax, double ay) { this.sprite = sprite; this.ax = ax; this.ay = ay; }
    }

    // animasi + titik pijak (anchor = titik KAKI di dalam gambar, piksel asli)
    public SpriteDef idle, run, attack;                 // idle = variasi istirahat pertama (dipakai untuk pratinjau di menu)
    public double idleAx, idleAy, runAx, runAy, attackAx, attackAy;
    /** Animasi berdiri siaga: dimainkan selama < restAfter detik setelah berhenti (belum masuk mode istirahat). */
    public SpriteDef stand;
    public double standAx, standAy;
    /** Semua variasi animasi diam. Saat diam, companion memilih salah satunya secara acak. */
    public final List<Idle> idles = new ArrayList<Idle>();

    // tampilan
    public double scale = 0.45;
    public boolean facesRight = true;
    public int bodyW = 120, bodyH = 46;            // ukuran badan di layar (untuk bayangan & aura)
    public Color glow = new Color(120, 220, 255);  // aura lembut supaya sprite gelap terlihat

    // gerak
    public double speed = 340;       // kecepatan lari (px/detik)
    public double followDist = 90;   // jarak yang dijaga dari hero (px)
    public double restAfter = 3.0;   // diam selama ini (detik) tanpa bergerak / menyerang -> masuk mode idle1/2/3 acak

    // serangan (sinar lurus menembus semua musuh di depan)
    public int damage = 15;                  // total damage satu tembakan (dibagi rata ke tiap tick)
    public double cooldown = 1.0;            // jeda setelah animasi serang selesai (detik)
    public double reach = 290;               // jangkauan sinar ke depan (px)
    public int beamThick = 40;               // tebal area kena sinar (px)
    public double beamY = 8;                 // tinggi sinar dari tanah (px)
    public int[] tickFrames = { 7, 11, 15 }; // damage keluar saat animasi serang mencapai frame ini
    public double knockback = 120;           // dorongan ke musuh (px/detik)

    // pemanjangan gambar sinar (dalam piksel asli frame serang). Bagian [stretchFrom, stretchTo) direntangkan
    // supaya panjang sinar di layar mengikuti `reach`. beamTipX = ujung sinar di gambar asli.
    public int stretchFrom = 420, stretchTo = 600;
    public double beamTipX = 777;

    public CompanionDef(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public CompanionDef description(String d) { description = d; return this; }

    /** Animasi berdiri siaga (dipakai selama baru berhenti, sebelum masuk mode istirahat). */
    public CompanionDef stand(SpriteDef s, double ax, double ay) { stand = s; standAx = ax; standAy = ay; return this; }

    /** Variasi MODE ISTIRAHAT. Boleh dipanggil beberapa kali: dipilih acak setelah diam selama restAfter detik. */
    public CompanionDef idle(SpriteDef s, double ax, double ay) {
        if (idle == null) { idle = s; idleAx = ax; idleAy = ay; }
        idles.add(new Idle(s, ax, ay));
        return this;
    }
    public CompanionDef run(SpriteDef s, double ax, double ay) { run = s; runAx = ax; runAy = ay; return this; }
    public CompanionDef attack(SpriteDef s, double ax, double ay) { attack = s; attackAx = ax; attackAy = ay; return this; }

    public CompanionDef scale(double s) { scale = s; return this; }
    public CompanionDef facesRight(boolean b) { facesRight = b; return this; }
    public CompanionDef body(int w, int h) { bodyW = w; bodyH = h; return this; }
    public CompanionDef glow(Color c) { glow = c; return this; }
    public CompanionDef move(double speed, double followDist) { this.speed = speed; this.followDist = followDist; return this; }
    /** Berapa detik diam (tanpa gerak / serang) sebelum companion masuk mode istirahat (idle acak). */
    public CompanionDef restAfter(double seconds) { restAfter = seconds; return this; }

    /** damage total per tembakan, jeda (detik), jangkauan sinar (px). */
    public CompanionDef beam(int damage, double cooldown, double reach) {
        this.damage = damage;
        this.cooldown = cooldown;
        this.reach = reach;
        return this;
    }
    public CompanionDef beamArea(int thick, double heightFromGround) { beamThick = thick; beamY = heightFromGround; return this; }
    /** Bagian sinar di gambar serang yang boleh direntangkan (from..to) dan posisi ujung sinar aslinya (tipX), semua dalam piksel gambar. */
    public CompanionDef beamSprite(int from, int to, double tipX) { stretchFrom = from; stretchTo = to; beamTipX = tipX; return this; }
    public CompanionDef ticks(int... frames) { tickFrames = frames; return this; }
    public CompanionDef knockback(double kb) { knockback = kb; return this; }
}
