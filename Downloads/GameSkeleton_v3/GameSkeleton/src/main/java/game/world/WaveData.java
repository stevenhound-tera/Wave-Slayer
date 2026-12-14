package game.world;

import game.Settings;

/**
 * PENGATURAN WAVE. Ubah rumus di sini untuk menyetel tingkat kesulitan.
 *
 * Ringkasan default:
 *   Jumlah musuh : 8 x nomor wave  (wave 1 = 8, wave 2 = 16, wave 3 = 24, ...)
 *   Wave 1       : musuh lemah, damage hanya 50% (supaya MC tidak keberatan)
 *   Wave 2+      : HP, damage, kecepatan, kecepatan serang naik tiap wave
 *   Wave 3+      : musuh bisa Critical
 *   Wave 4+      : musuh Regen HP
 *   Wave 5+      : musuh punya Armor (damage MC berkurang)
 */
public final class WaveData {
    private WaveData() {}

    /** Jumlah musuh total di wave ini. */
    public static int enemyCount(int wave) {
        return Settings.WAVE_ENEMY_STEP * wave;
    }

    /** Maksimal musuh yang hidup bersamaan (sisanya menyusul setelah ada yang mati). */
    public static int maxAlive(int wave) {
        return Math.min(5 + wave, 12);
    }

    /** Jeda antar kemunculan musuh (detik). */
    public static double spawnInterval(int wave) {
        return Math.max(0.55, 1.4 - 0.05 * wave);
    }

    /**
     * Pengali atribut PEMAIN di wave ini (dikalikan ke stat bawaan hero, stat aslinya tidak diubah).
     * Mengikuti kenaikan musuh dibanding wave 1, tapi dilebihkan Settings.PLAYER_SCALE_EDGE (mis. 5%).
     *   hpMult      <- HP musuh        damageMult <- damage musuh
     *   speedMult   <- kecepatan musuh attackSpeed <- kecepatan serang musuh
     */
    public static WaveStats playerStatsFor(int wave) {
        WaveStats p = new WaveStats();
        if (!Settings.PLAYER_SCALING) return p;
        WaveStats e = statsFor(wave), e1 = statsFor(1);
        p.hpMult      = edge(e.hpMult / e1.hpMult);
        p.damageMult  = edge(e.damageMult / e1.damageMult);
        p.speedMult   = edge(e.speedMult / e1.speedMult);
        p.attackSpeed = edge(e.attackSpeed / e1.attackSpeed);
        return p;
    }

    private static double edge(double enemyRatio) {
        return 1 + (enemyRatio - 1) * Settings.PLAYER_SCALE_EDGE;
    }

    /** Atribut musuh di wave ini. */
    public static WaveStats statsFor(int wave) {
        int n = wave - 1; // 0 di wave 1
        WaveStats s = new WaveStats();

        s.hpMult      = 1 + 0.15 * n;
        s.damageMult  = wave == 1 ? 0.5 : Math.min(3.0, 0.5 + 0.2 * n);   // wave1 0.5 -> wave2 0.7 -> wave3 0.9 -> ...
        s.speedMult   = Math.min(1.5, 1 + 0.03 * n);
        s.attackSpeed = Math.min(2.0, 1 + 0.06 * n);

        if (wave >= 3) {                                  // Critical mulai wave 3
            s.critChance = Math.min(0.35, 0.05 * (wave - 2));
            s.critMult   = Math.min(2.5, 1.5 + 0.05 * (wave - 3));
        }
        if (wave >= 4) {                                  // Regen mulai wave 4
            s.regenPct = Math.min(0.03, 0.005 * (wave - 3));
        }
        if (wave >= 5) {                                  // Armor mulai wave 5
            s.armor = Math.min(0.4, 0.04 * (wave - 4));
        }
        return s;
    }
}
