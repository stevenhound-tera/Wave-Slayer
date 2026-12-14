package game;

/**
 * Pengaturan umum game. Ubah angka di sini untuk menyetel game-mu.
 * (Pengaturan wave & atribut musuh ada di world/WaveData.java)
 */
public final class Settings {
    private Settings() {}

    // ---------- Jendela ----------
    public static final String TITLE = "Knight vs Horror";
    public static final int WIDTH = 960;
    public static final int HEIGHT = 540;
    public static final int FPS = 60;

    // ---------- Tampilan ----------
    public static final boolean PIXEL_ART = true;          // gambar diperbesar tanpa blur
    public static final boolean SPRITE_FACES_RIGHT = true; // sprite aslinya menghadap kanan?
    public static final boolean DRAW_SHADOW = true;
    /** true = ada aura merah lembut di belakang musuh supaya mudah terlihat di background gelap. */
    public static final boolean ENEMY_GLOW = true;
    public static final boolean DEBUG_HITBOX = false;      // true = tampilkan kotak tabrakan
    public static final boolean SOUND_ON = true;
    /** Pembesaran gambar background (>1 supaya ada ruang untuk efek parallax di kiri-kanan). */
    public static final double BG_SCALE = 1.1;

    // ---------- Dunia ----------
    /** Posisi Y tanah (tempat kaki karakter berpijak), dalam piksel dari atas layar. */
    public static final int GROUND_Y = 484;
    public static final double GRAVITY = 2100;     // px/detik^2
    public static final double JUMP_SPEED = 800;   // kecepatan awal lompat (tinggi lompat ~ 150 px)

    // ---------- Player (MC) ----------
    // Status tiap hero (HP, kecepatan, damage, skill) diatur di GameData.HEROES.
    public static final double PLAYER_INVULN = 0.8;      // detik kebal setelah kena serangan
    public static final double COMBO_WINDOW = 0.55;      // detik untuk menyambung combo

    // Serangan menukik (khusus hero yang punya animasi udara, mis. Knight): tekan serang saat melompat
    public static final double PLUNGE_SPEED = 1100;
    public static final int PLUNGE_DAMAGE = 22;    // kena badan musuh saat menukik
    public static final int LAND_DAMAGE = 30;      // hentakan saat mendarat
    public static final int LAND_RADIUS = 150;     // jangkauan hentakan (px)
    public static final double LAND_TIME = 0.4;

    // ---------- Skala pemain per wave ----------
    /** true = atribut pemain (HP, damage, kecepatan jalan, kecepatan serang) ikut naik tiap wave, mengikuti musuh. */
    public static final boolean PLAYER_SCALING = true;
    /** Keunggulan pemain atas musuh: kenaikan atribut pemain per wave = kenaikan musuh x angka ini (1.05 = 5% lebih besar). 1.0 = sama persis. */
    public static final double PLAYER_SCALE_EDGE = 1.05;

    // ---------- Wave ----------
    public static final int WAVE_ENEMY_STEP = 8;      // wave 1 = 8 musuh, wave 2 = 16, wave 3 = 24, ...
    public static final double WAVE_BREAK = 4.0;      // detik istirahat antar wave
    public static final double HEAL_BETWEEN_WAVES = 0.30; // MC pulih 30% HP tiap wave selesai
}
