package game.world;

import game.entity.MobType;
import java.util.ArrayList;
import java.util.List;

/**
 * Data satu map: background, daftar mob biasa, dan (opsional) bos di wave terakhir map itu.
 * Didaftarkan di GameData.MAPS (urutan = urutan map). Setelah wave terakhir (bos) selesai, pemain disuruh maju ke kanan
 * untuk pindah ke map berikutnya, dan game tersimpan otomatis.
 */
public final class MapDef {
    public final String id, name;
    public final BgLayer[] background;
    /** Mob biasa yang muncul di map ini (map lain memakai daftar sendiri). */
    public final List<MobType> mobs = new ArrayList<MobType>();
    /** Bos yang muncul SENDIRIAN di wave terakhir map ini (null = tidak ada bos). */
    public MobType boss;
    public String bossName = "";
    /** Jumlah wave di map ini. Wave terakhir = wave bos (kalau ada bos). */
    public int waves = 10;
    /** true = saat masuk map ini (dari map sebelumnya / dari save) diputar cutscene mobil, dan mobil terparkir di titik awal. */
    public boolean introCutscene;

    public MapDef(String id, String name, BgLayer[] background) {
        this.id = id;
        this.name = name;
        this.background = background;
    }

    public MapDef mobs(List<MobType> list) { mobs.addAll(list); return this; }
    public MapDef mob(MobType t) { mobs.add(t); return this; }
    public MapDef boss(MobType b, String title) { boss = b; bossName = title; return this; }
    public MapDef waves(int n) { waves = n; return this; }
    /** Putar cutscene mobil (assets/cutscene/) sebelum wave pertama map ini. */
    public MapDef cutscene(boolean b) { introCutscene = b; return this; }
}
