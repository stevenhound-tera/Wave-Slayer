package game.world;

import game.GameData;
import game.SaveGame;
import game.Settings;
import game.core.Input;
import game.effect.Effects;
import game.entity.Companion;
import game.entity.CompanionDef;
import game.entity.HeroDef;
import game.entity.Mob;
import game.entity.MobType;
import game.entity.Player;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Isi dunia game: background, MC, mob, effect, skor, dan sistem wave. */
public final class World {
    /** FIGHT = bertarung, BREAK = istirahat antar wave, TRAVEL = map selesai, menunggu pemain maju ke kanan. */
    public enum Phase { FIGHT, BREAK, TRAVEL }

    public final Input input;
    public final Player player;
    /** Hewan pendamping (null = tanpa companion). */
    public final Companion companion;
    public final List<Mob> mobs = new ArrayList<Mob>();
    public final Effects fx = new Effects();
    public int score, kills;
    public double hurtFlash;

    // ----- kamera: dunia selebar MAP_SCREENS layar, layar hanya menampilkan sebagian
    /** Lebar seluruh dunia (px). Dipakai juga oleh Player untuk membatasi gerak. */
    public static int width() { return Settings.WIDTH * GameData.MAP_SCREENS; }
    /** Tepi KIRI layar dalam koordinat dunia. */
    public double camX;

    // ----- wave
    public int wave;
    public WaveStats waveStats, prevStats;
    public Phase phase = Phase.FIGHT;
    public int toSpawn, totalInWave, healedAmount;
    public double breakTimer, bannerTimer;

    // ----- map
    public MapDef map;
    public int mapIndex;
    /** Nomor wave (global) yang menjadi wave ke-1 di map ini. Wave global terus bertambah antar map. */
    public int mapFirstWave = 1;
    private boolean bossWave;
    private Mob bossMob;
    private final CompanionDef compDef;
    /** Sisa detik pesan "game tersimpan". */
    public double savedT;

    // ----- transisi pindah map (layar menggelap lalu terang)
    private int tState; // 0 tidak ada, 1 menggelap, 2 menerang
    /** 0..1 = tingkat gelap layar saat pindah map (digambar GamePanel). */
    public double fade;

    // ----- cutscene masuk map (null = tidak sedang diputar)
    private CutScene cutscene;
    private int pendingWave;
    private java.awt.image.BufferedImage parkedCar;
    /** true selama cutscene diputar: dunia & HUD dibekukan, GamePanel tidak menggambar HUD. */
    public boolean inCutscene() { return cutscene != null; }

    private Background bg;
    private final Random rnd = new Random();
    private double spawnTimer;

    public World(Input input, HeroDef hero) {
        this(input, hero, null);
    }

    /** Game baru: mulai dari map pertama, wave 1. */
    public World(Input input, HeroDef hero, CompanionDef comp) {
        this(input, hero, comp, GameData.MAPS.get(0), 1);
    }

    /** Mulai di map & wave tertentu (dipakai untuk memuat save game: masuk di awal map). */
    public World(Input input, HeroDef hero, CompanionDef comp, MapDef map, int startWave) {
        this.input = input;
        this.map = map;
        this.mapIndex = Math.max(0, GameData.MAPS.indexOf(map));
        this.mapFirstWave = startWave;
        this.compDef = comp;
        this.bg = new Background(map.background);
        this.player = new Player(hero, startWave > 1 ? 140 : width() / 2.0);
        this.companion = comp == null ? null : new Companion(comp, player.x - comp.followDist, Settings.GROUND_Y);
        camX = camTarget();
        if (startWave > 1 && map.introCutscene) {
            // memuat save di awal map yang punya cutscene: putar cutscene dulu, wave dimulai sesudahnya
            cutscene = new CutScene(map);
            pendingWave = startWave;
            wave = startWave - 1;
            waveStats = WaveData.statsFor(startWave);
        } else {
            startWave(startWave);
        }
    }

    /** Dipakai setelah memuat save: pulihkan HP, skor, dan jumlah musuh yang dikalahkan. */
    public void restore(int hp, int score, int kills) {
        player.hp = Math.max(1, Math.min(player.maxHp, hp));
        this.score = score;
        this.kills = kills;
    }

    // ----- info wave / map
    public int localWave(int w) { return w - mapFirstWave + 1; }

    public boolean isBossWave(int w) { return map.boss != null && localWave(w) == map.waves; }

    /** Nama bos di wave w, atau null kalau bukan wave bos. */
    public String bossName(int w) { return isBossWave(w) ? map.bossName : null; }

    /** Jumlah musuh di wave global w (bos = 1). */
    public int enemyCountFor(int w) {
        return isBossWave(w) ? 1 : WaveData.enemyCount(Math.max(1, localWave(w)));
    }

    /** Bos yang sedang hidup (untuk bar HP), atau null. */
    public Mob boss() {
        return bossMob != null && bossMob.alive && !bossMob.isDying() ? bossMob : null;
    }

    private MapDef nextMap() {
        return mapIndex + 1 < GameData.MAPS.size() ? GameData.MAPS.get(mapIndex + 1) : null;
    }

    /** Jumlah musuh yang belum mati (yang belum muncul ikut dihitung). */
    public int enemiesLeft() {
        int n = toSpawn;
        for (int i = 0; i < mobs.size(); i++) if (!mobs.get(i).isDying()) n++;
        return n;
    }

    private void startWave(int n) {
        wave = n;
        prevStats = waveStats;
        waveStats = WaveData.statsFor(n);
        player.onWave(n);
        bossWave = isBossWave(n);
        toSpawn = totalInWave = enemyCountFor(n);
        phase = Phase.FIGHT;
        spawnTimer = 1.2;
        bannerTimer = 4.0;
        fx.spawn(GameData.FX_WAVE, player.x, player.centerY());
    }

    private void waveCleared() {
        boolean wasBoss = bossWave;
        MapDef next = nextMap();
        boolean mapDone = next != null && localWave(wave) >= map.waves;
        int heal = (int) Math.round(player.maxHp * Settings.HEAL_BETWEEN_WAVES);
        int before = player.hp;
        player.hp = Math.min(player.maxHp, player.hp + heal);
        healedAmount = player.hp - before;
        bossMob = null;
        if (mapDone) {
            // map selesai: simpan otomatis, lalu pemain harus maju ke kanan untuk masuk map berikutnya
            phase = Phase.TRAVEL;
            fx.text(wasBoss ? "BOSS DIKALAHKAN!" : "MAP SELESAI!", camX + Settings.WIDTH / 2.0, 150, new Color(255, 235, 120), 36);
            saveForNextMap(next);
        } else {
            phase = Phase.BREAK;
            breakTimer = Settings.WAVE_BREAK;
            fx.text("WAVE " + wave + " SELESAI!", camX + Settings.WIDTH / 2.0, 150, new Color(255, 235, 120), 34);
        }
        if (healedAmount > 0) fx.text("+" + healedAmount + " HP", player.x, player.y - player.bodyH - 10, new Color(90, 230, 120), 22);
    }

    /** Simpan: hero, companion, map tujuan, wave berikutnya, skor, HP. */
    private void saveForNextMap(MapDef next) {
        SaveGame.Data d = new SaveGame.Data();
        d.heroId = player.hero.id;
        d.companionId = compDef == null ? "" : compDef.id;
        d.mapId = next.id;
        d.wave = wave + 1;
        d.score = score;
        d.kills = kills;
        d.hp = player.hp;
        SaveGame.save(d);
        savedT = 5.0;
    }

    /** Dipanggil saat layar sudah gelap: ganti map, tetap pakai karakter yang sama. */
    private void enterNextMap() {
        MapDef next = nextMap();
        if (next == null) return;
        mapIndex++;
        map = next;
        mapFirstWave = wave + 1;
        bg = new Background(map.background);
        mobs.clear();
        bossMob = null;
        player.x = 140;
        if (companion != null) companion.x = player.x - companion.def.followDist;
        camX = camTarget();
        if (map.introCutscene) {
            cutscene = new CutScene(map);        // wave pertama dimulai setelah cutscene selesai
            pendingWave = wave + 1;
        } else {
            startWave(wave + 1);
        }
    }

    /** Hanya menggerakkan effect (dipakai di layar judul / game over). */
    public void updateIdle(double dt) {
        fx.update(dt);
    }

    private double camTarget() {
        double t = player.x - Settings.WIDTH / 2.0;
        return Math.max(0, Math.min(width() - Settings.WIDTH, t));
    }

    private void updateCamera(double dt) {
        double t = camTarget();
        camX += (t - camX) * (1 - Math.exp(-8 * dt)); // mengikuti halus
        if (Math.abs(t - camX) < 0.05) camX = t;
    }

    public void update(double dt) {
        // ----- cutscene: dunia dibekukan sampai selesai, lalu wave pertama map dimulai
        if (cutscene != null) {
            cutscene.update(dt, input);
            if (cutscene.isDone()) {
                cutscene = null;
                startWave(pendingWave);
                fade = 1;
                tState = 2;                      // layar terang lagi dari hitam
            }
            return;
        }
        player.update(dt, this);
        updateCamera(dt);
        if (companion != null) companion.update(dt, this);
        if (bannerTimer > 0) bannerTimer -= dt;
        if (savedT > 0) savedT -= dt;

        // ----- pindah map: layar menggelap -> ganti map -> menerang
        if (tState == 1) {
            fade = Math.min(1, fade + dt / 0.7);
            if (fade >= 1) {
                enterNextMap();
                if (cutscene != null) { fade = 0; tState = 0; }   // cutscene punya fade-in sendiri
                else tState = 2;
            }
        } else if (tState == 2) {
            fade = Math.max(0, fade - dt / 0.7);
            if (fade <= 0) tState = 0;
        }

        if (phase == Phase.FIGHT) {
            spawnTimer -= dt;
            if (player.alive && toSpawn > 0 && spawnTimer <= 0 && mobs.size() < WaveData.maxAlive(Math.max(1, localWave(wave)))) {
                spawnMob();
                toSpawn--;
                spawnTimer = WaveData.spawnInterval(Math.max(1, localWave(wave)));
            }
            if (player.alive && toSpawn == 0 && mobs.isEmpty()) waveCleared();
        } else if (phase == Phase.BREAK) {
            breakTimer -= dt;
            if (breakTimer <= 0) startWave(wave + 1);
        } else if (phase == Phase.TRAVEL) {
            // maju sampai ujung kanan dunia = masuk map berikutnya
            if (tState == 0 && player.alive && player.x >= width() - player.bodyW / 2.0 - 30) tState = 1; // (batas gerak hero = width - bodyW/2 - 10)
        }

        for (int i = 0; i < mobs.size(); i++) mobs.get(i).update(dt, this);

        // dorong mob yang bertumpuk (hanya sumbu X)
        for (int i = 0; i < mobs.size(); i++) {
            Mob a = mobs.get(i);
            if (a.isDying()) continue;
            for (int j = i + 1; j < mobs.size(); j++) {
                Mob b = mobs.get(j);
                if (b.isDying()) continue;
                double dx = b.x - a.x;
                double min = (a.bodyW + b.bodyW) * 0.35;
                if (Math.abs(dx) < min) {
                    double dir = dx == 0 ? (rnd.nextBoolean() ? 1 : -1) : Math.signum(dx);
                    double push = (min - Math.abs(dx)) / 2;
                    a.x -= dir * push;
                    b.x += dir * push;
                }
            }
        }
        for (int i = mobs.size() - 1; i >= 0; i--) if (!mobs.get(i).alive) mobs.remove(i);

        if (hurtFlash > 0) hurtFlash -= dt;
        fx.update(dt);
    }

    /** Musuh muncul dari KIRI atau KANAN layar. Mob diambil dari daftar mob map ini; wave bos = bos saja. */
    private void spawnMob() {
        if (bossWave && map.boss != null) {
            bossMob = new Mob(map.boss, camX + Settings.WIDTH + 160, Settings.GROUND_Y, waveStats);
            mobs.add(bossMob);
            return;
        }
        List<MobType> pool = new ArrayList<MobType>();
        int total = 0;
        // Map yang belum punya mob biasa sementara memakai mob map pertama (supaya wave tidak macet). Isi MapDef.mobs untuk menggantinya.
        List<MobType> src = map.mobs.isEmpty() ? GameData.MOBS : map.mobs;
        for (MobType t : src) {
            if (t.minWave <= Math.max(1, localWave(wave))) {
                pool.add(t);
                total += t.weight;
            }
        }
        if (pool.isEmpty()) return;
        int r = rnd.nextInt(Math.max(1, total));
        MobType pick = pool.get(0);
        for (MobType t : pool) {
            r -= t.weight;
            if (r < 0) { pick = t; break; }
        }
        boolean left = rnd.nextBoolean();
        double x = left ? camX - 70 : camX + Settings.WIDTH + 70; // tepat di luar layar yang terlihat
        mobs.add(new Mob(pick, x, Settings.GROUND_Y, waveStats));
    }

    public void draw(Graphics2D g) {
        if (cutscene != null) { cutscene.draw(g); return; }
        int cam = (int) Math.round(camX);
        bg.drawBack(g, camX + Settings.WIDTH / 2.0); // background digambar di koordinat layar (parallax)
        AffineTransform screen = g.getTransform();
        g.translate(-cam, 0);                         // semua yang di bawah ini koordinat dunia
        if (map.introCutscene) {                      // mobil yang tadi dinaiki, terparkir di titik awal map
            if (parkedCar == null) parkedCar = game.core.Assets.imageAny("cutscene/car_full");
            if (parkedCar != null) g.drawImage(parkedCar, -150, Settings.GROUND_Y - 115, null);
        }
        for (Mob m : mobs) m.draw(g);
        if (companion != null) companion.draw(g);
        player.draw(g);
        g.setTransform(screen);
        bg.drawFront(g, camX + Settings.WIDTH / 2.0);
        g.translate(-cam, 0);
        fx.draw(g);
        g.setTransform(screen);
    }
}
