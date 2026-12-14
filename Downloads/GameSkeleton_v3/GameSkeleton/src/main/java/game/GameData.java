package game;

import game.core.SpriteDef;
import game.effect.EffectType;
import game.entity.HeroDef;
import game.entity.MobType;
import game.entity.SkillDef;
import game.world.BgLayer;
import game.world.MapDef;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;


public final class GameData {
    private GameData() {}

  
    public static final int MAP_SCREENS = 3;

   
    public static final BgLayer[] BACKGROUND = {
        new BgLayer("background/forest_00", 0.000),
        new BgLayer("background/forest_01", 0.010),
        new BgLayer("background/forest_02", 0.030),
        new BgLayer("background/forest_03", 0.060),
        new BgLayer("background/forest_04", 0.060),
        new BgLayer("background/forest_05", 0.100),
        new BgLayer("background/forest_06", 0.140),
        new BgLayer("background/forest_07", 0.140),
        new BgLayer("background/forest_08", 0.220),
        new BgLayer("background/forest_09", 0.350),
        new BgLayer("background/forest_10", 1.000),
        new BgLayer("background/forest_11", 1.000).front(),
    };

   
    public static final List<HeroDef> HEROES = new ArrayList<HeroDef>();
    static {
        
        HEROES.add(new HeroDef("knight", "Knight")
                .role("Human")
                .description("Ksatria biasa, mungkin kamu berpikir biasa saja tapi jangan remehkan keahlian nya.")
                .stats(100, 270).attackSpeed(1.0)
                .sprite(2.0, 63, 63).body(30, 78)
                .idle(new SpriteDef("player/knight/idle", 128, 64, 8, true))
                .run(new SpriteDef("player/knight/run", 128, 64, 14, true))
                .jump(new SpriteDef("player/knight/jump", 128, 64, 10, false))
                .air(new SpriteDef("player/knight/attack_from_air", 128, 64, 16, false))
                .hurt(new SpriteDef("player/knight/hurt", 128, 64, 3, 10, false))
                .death(new SpriteDef("player/knight/death", 128, 64, 4, 6, false))
               
                .attack(new SpriteDef("player/knight/combo1", 128, 64, 20, false).timed(25, 25, 25, 45, 45, 40, 40), 22, 80, 3, 160)
                .cancelAt(5)
                .attack(new SpriteDef("player/knight/combo2", 128, 64, 20, false).timed(40, 40, 40, 50, 50, 45, 45), 21, 100, 3, 160)
                .cancelAt(5)
                .attack(new SpriteDef("player/knight/combo3", 128, 64, 20, false).timed(35, 35, 60, 60, 50, 40, 30, 30, 30), 26, 140, 2, 330)
                .cancelAt(6)
                .skill(SkillDef.dash("Guling", new SpriteDef("player/knight/roll", 128, 64, 4, 12, false), 2.5, 300, 0.38)
                        .invulnerable(true)
                        .description("Berguling cepat ke depan dan kebal akan semua serangan selama bergerak.")));

  
        HEROES.add(new HeroDef("tank", "Tank")
                .role("Vehicle")
                .description("Tank berat yang sangat kuat dan tebal. Melaju (lari) menabrak musuh sampai hancur. Tapi pelurunya terbatas: meriam 40 butir, minigun 2000 butir.")
                .stats(1500, 150).attackSpeed(1.0).armor(0.35).canJump(false)
                .sprite(0.84, 375, 244.5).body(300, 102)
                .idle(new SpriteDef("heroes/tank/idle", 740, 250, 6, true))
                .run(new SpriteDef("heroes/tank/walk", 740, 250, 12, true))                 // jalan biasa (tidak melukai)
                .sprint(new SpriteDef("heroes/tank/run", 740, 250, 14, true), 2.1, 0.6)      // jalan terus 0,6 dtk -> LARI x2,1
                .ram(90, 700)                                                               // damage tabrakan saat lari
                .brake(new SpriteDef("heroes/tank/brake", 740, 250, 16, false))
                // tahan klik kiri / tombol SERANG = minigun (boleh sambil jalan): 2000 butir, 20 tembakan/detik, 16 damage/butir
                // tombol R = putar turret depan <-> belakang (minigun & meriam menembak ke belakang)
                .minigun(new SpriteDef("heroes/tank/gun_front", 740, 250, 16, true), 2000, 16, 20, 850).gunMuzzle(62, 95)
                .minigunRear(new SpriteDef("heroes/tank/gun_back", 740, 250, 16, true))
                // tombol SKILL = meriam: 40 butir, damage 420 menembus semua musuh di garis tembak
                .skill(SkillDef.beam("Meriam", new SpriteDef("heroes/tank/cannon_front", 740, 250, 14, false), 1.2, 420, 1100)
                        .thickness(80).fireFrame(1).ammo(40).muzzle(246, 62).color(new Color(255, 170, 60))
                        .rear(new SpriteDef("heroes/tank/cannon_back", 740, 250, 14, false))
                        .description("Menembakkan peluru meriam yang menembus semua musuh di depan. Hanya 40 butir.")));

        HEROES.add(new HeroDef("moneter", "Moneter")
                .role("Monster Abbys")
                .description("Monster besar yang membunuh sesama monster?????.")
                .stats(240, 175).attackSpeed(0.85).jumpMult(0.85).armor(0.25)
                .sprite(0.9, 133, 183).body(150, 90)
                
                .growth(0.25, 3.0, 0.30, 0.08).growthDamage(0.25).canJump(false)
                .idle(new SpriteDef("heroes/moneter/idle", 266, 266, 8, true))
                .run(new SpriteDef("heroes/moneter/run", 266, 266, 12, true))
                .death(new SpriteDef("heroes/moneter/death", 266, 266, 10, false))
                
                .attack(new SpriteDef("heroes/moneter/attack", 266, 266, 12, false).timed(45, 45, 45, 45, 45, 45, 45, 90, 140), 30, 130, 7, 320)
                .cancelAt(8)
                .skill(SkillDef.guard("Gargan", new SpriteDef("heroes/moneter/block", 266, 266, 9, false)
                               
                                .timed(250, 250, 250, 250, 250, 250, 250, 250,
                                       60, 60, 60, 60, 60, 60, 60, 60,
                                       30, 30, 30, 30), 6.0, 1.8)
                        .counterFrame(15) 
                        .counter(40, 200).hpScale(0.15).massiveKnockback(500)
                        .description("Kebal sekitar 1,8 detik, lalu mendorong musuh di sekitar. Damage knockback naik mengikuti Maks HP; jika moneter mencapai HP 500, skill moneter akan meningkat yang dimana moneter mempunyai Massive Knockback.")));

        
        HEROES.add(new HeroDef("dawn", "Dawn")
                .role("Dimensional")
                .description("dia manusia? dia pahlawan? apakah pernah ada orang seperti dia di dunia ini? aku tidak peduli tetapi sepertinya dia membantu.")
                .stats(9500, 285).attackSpeed(2.0)
                .sprite(4.0, 91, 112).body(34, 88)
                .glow(new Color(210, 230, 255)) // sprite berwarna gelap -> beri aura terang
                .idle(new SpriteDef("heroes/gunner/idle", 192, 192, 20, true))
                .run(new SpriteDef("heroes/gunner/run", 192, 192, 20, true))
                .jumpUpDown(new SpriteDef("heroes/gunner/jumpup", 192, 192, 20, false),
                            new SpriteDef("heroes/gunner/jumpdown", 192, 192, 20, false))
               
                .attack(new SpriteDef("heroes/gunner/attack1", 192, 192, 20, false).timed(30, 30, 30, 30, 30, 30, 50, 50, 40, 40, 40, 40), 24, 130, 6, 170)
                .cancelAt(8)
                .attack(new SpriteDef("heroes/gunner/attack2", 192, 192, 20, false).timed(40, 40, 50, 50, 50, 45, 45, 40, 25, 25, 25, 25, 25), 26, 140, 2, 170)
                .cancelAt(6)
                .attack(new SpriteDef("heroes/gunner/attack3", 192, 192, 20, false).timed(40, 40, 50, 50, 50, 45, 30, 30, 30), 42, 150, 2, 360)
                .cancelAt(6)
                .skill(SkillDef.beam("BEAM", new SpriteDef("heroes/gunner/shoot", 192, 192, 20, false), 20.0, 1250, 950)
                        .thickness(80).fireFrame(0).color(new Color(255, 220, 120))
                        .description("menembakan laser kuat yang menghancurkan musuh yang melewati laser memiliki 1250 damage, dengan cooldown 20 detik.")));
    }

    
    public static final EffectType FX_HIT   = new EffectType(new SpriteDef("effects/hit",   0, 0, 24, false), 48,  Color.WHITE, 0.25);
    public static final EffectType FX_HURT  = new EffectType(new SpriteDef("effects/hurt",  0, 0, 20, false), 90,  new Color(255, 70, 70), 0.35);
    public static final EffectType FX_DEATH = new EffectType(new SpriteDef("effects/death", 0, 0, 18, false), 80,  new Color(255, 170, 40), 0.45);
    public static final EffectType FX_LAND  = new EffectType(new SpriteDef("effects/land",  0, 0, 20, false), 110, new Color(210, 210, 190), 0.30);
    public static final EffectType FX_WAVE  = new EffectType(new SpriteDef("effects/wave",  0, 0, 16, false), 240, new Color(90, 220, 255), 0.8);

   
    public static final List<MobType> MOBS = new ArrayList<MobType>();
    static {
       
        MOBS.add(new MobType("catto").sheet("mobs/catto", 48, 32)
                .anim(MobType.IDLE,   5, 0, 6,  true)
                .anim(MobType.WALK,   2, 0, 9,  true)
                .anim(MobType.ATTACK, 6, 0, 12, false)
                .anim(MobType.HURT,   7, 0, 10, false)
                .anim(MobType.DEATH,  8, 0, 12, false)
                .anchor(22, 31).scale(3).body(54, 58)
                .hp(24).speed(150).damage(8).score(10).reachHeight(55)
                .attackRange(70).attackCooldown(1.1).attackHitFrame(2)
                .color(new Color(200, 40, 60)).minWave(1).weight(7).healPct(0.10)); // kecil: pulihkan 10% HP MC

        
        MOBS.add(new MobType("mad_ghost").sheet("mobs/mad_ghost", 64, 64)
                .anim(MobType.IDLE,   0, 0, 6,  true)
                .anim(MobType.WALK,   1, 0, 7,  true)
                .animRows(MobType.ATTACK, new int[] {2, 3}, 0, 10, false) // cabut senjata (aba-aba) lalu tebas
                .anim(MobType.HURT,   5, 0, 10, false)
                .anim(MobType.DEATH,  6, 0, 10, false)
                .anchor(34, 62).scale(2.5).body(56, 92)
                .hp(55).speed(95).damage(10).score(20).reachHeight(95)
                .attackRange(120).attackCooldown(1.4).attackHitFrame(6)
                .color(new Color(150, 40, 80)).minWave(2).weight(4).healPct(0.15)); 

      
        MOBS.add(new MobType("abomination").sheet("mobs/abomination", 112, 48)
                .anim(MobType.IDLE,   0, 0, 6,  true)
                .anim(MobType.WALK,   1, 0, 6,  true)
                .anim(MobType.ATTACK, 2, 0, 12, false)
                .anim(MobType.HURT,   3, 0, 10, false)
                .anim(MobType.DEATH,  4, 0, 10, false)
                .anchor(25, 47).scale(2.5).body(100, 100)
                .hp(130).speed(50).damage(16).score(35).knockback(0.4).reachHeight(90)
                .attackRange(210).attackCooldown(2.0).attackHitFrame(5)
                .color(new Color(120, 60, 140)).minWave(3).weight(3).healPct(0.45));

       
        MOBS.add(new MobType("mage").sheet("mobs/mage", 112, 48)
                .anim(MobType.IDLE,   0, 0, 6,  true)
                .anim(MobType.WALK,   1, 0, 6,  true)
                .anim(MobType.ATTACK, 2, 0, 12, false)
                .anim(MobType.HURT,   3, 0, 10, false)
                .anim(MobType.DEATH,  4, 0, 10, false)
                .anchor(56, 47).scale(3).body(48, 93)
                .hp(70).speed(60).damage(14).score(30).reachHeight(75)
                .attackRange(150).attackCooldown(2.2).attackHitFrame(4)
                .color(new Color(220, 40, 70)).minWave(4).weight(3).healPct(0.15)); 

     
        MOBS.add(new MobType("demon_sword").sheet("mobs/demon_sword", 128, 64)
                .anim(MobType.IDLE,   0, 0, 10, true)
                .anim(MobType.WALK,   3, 0, 10, true)
                .anim(MobType.ATTACK, 4, 0, 14, false)
                .anim(MobType.HURT,   6, 0, 10, false)
                .anim(MobType.DEATH,  7, 0, 10, false)
                .anchor(32, 49).scale(3).shadow(false).body(60, 78)
                .hp(90).speed(85).damage(14).score(45).knockback(0.5).reachHeight(95)
                .attackRange(90).attackCooldown(1.0).attackHitFrame(8)
                .color(new Color(210, 70, 90)).minWave(5).weight(3).healPct(0.45) 

              
                .skill("combo", 5, 0, 10)
                    .range(110, 320).cooldown(6).windup(0.45).damage(20)
                    .trackX(32, 56, 90, 100, 100, 95, 95)
                    .hit(1, 30, 75).hit(2, 30, 85).hit(4, 0, 90).hit(5, 45, 100)
                    .done());
    }

   
    public static final MobType BOSS_PRTYP;
    static {
        MobType b = new MobType("prtyp_fairy")
                .animFile(MobType.IDLE,   "mobs/prtyp/idle",   194, 94, 10, true)
                .animFile(MobType.WALK,   "mobs/prtyp/walk",   194, 94, 12, true)
                .animFile(MobType.ATTACK, "mobs/prtyp/attack", 194, 94, 14, false)
                .animFile(MobType.DEATH,  "mobs/prtyp/death",  194, 94, 10, false)
                .anchor(87, 92).scale(6.0).body(270, 230)
                .hp(1200).speed(70).damage(12).score(500).knockback(0.05).reachHeight(140)
               
                .attackRange(330).attackCooldown(2.2).attackHitFrame(3)
                .healPct(0.6).color(new Color(220, 40, 70)).boss(true);

      
        b.skillFile("jump_skill", "mobs/prtyp/jump_skill", 194, 94, 14)
                .range(0, 420).cooldown(11).windup(0.5).damage(26)
                .hit(18, 0, 330)
                .done();
      
        b.skillFile("skill", "mobs/prtyp/skill", 194, 94, 14)
                .range(300, 800).cooldown(8).windup(0.55).damage(22)
                .hit(7, 360, 340)
                .done();
        BOSS_PRTYP = b;
    }

 
    public static final MobType BOSS_MK1;
    static {
        MobType m = new MobType("mk1")
                .animFile(MobType.IDLE,   "mobs/mk1/idle",   480, 304, 9,  true)
                .animFile(MobType.WALK,   "mobs/mk1/walk",   480, 304, 12, true)   // walk.png (loop!)
                .animFile(MobType.ATTACK, "mobs/mk1/attack", 480, 304, 14, false)
                .animFile(MobType.DEATH,  "mobs/mk1/death",  480, 304, 12, false)
                .anchor(191, 296).scale(2.0).body(560, 200).boss(true)
                .hp(800).speed(130).damage(10).score(600).knockback(0.08).reachHeight(150)
                .attackRange(420).attackCooldown(1.4).attackHitFrame(5)
                .color(new Color(190, 30, 50)).healPct(0.6);

        m.skillFile("pounce", "mobs/mk1/pounce", 480, 304, 14)
                .range(450, 1000).cooldown(6).windup(0.45).damage(10).moveSpeed(800)
                .hit(5, 240, 300).hit(7, 440, 380)
                .done();
        BOSS_MK1 = m;
    }

    // ======================= MOB MAP 2 (Infected Town) =======================
    // Hanya dipakai map 2 (lihat MAPS di bawah). Mob map 1 tidak muncul di sini.
    // Nomor wave di minWave = wave di dalam map ini (wave 1 = wave pertama map 2).
    public static final List<MobType> MOBS_TOWN = new ArrayList<MobType>();
    static {
        // ---- Chaser (frame 304x192): cepat, cakar. Wave 1.
        MOBS_TOWN.add(new MobType("chaser")
                .animFile(MobType.IDLE,   "mobs/chaser/idle",   304, 192, 8,  true)
                .animFile(MobType.WALK,   "mobs/chaser/walk",   304, 192, 14, true)
                .animFile(MobType.ATTACK, "mobs/chaser/attack", 304, 192, 16, false)
                .animFile(MobType.DEATH,  "mobs/chaser/death",  304, 192, 10, false)
                .anchor(149, 181).scale(0.85).body(55, 105)
                .hp(55).speed(190).damage(10).score(20).knockback(1.0).reachHeight(90)
                .attackRange(110).attackCooldown(1.0).attackHitFrame(5)
                .color(new Color(190, 30, 50)).minWave(1).weight(6).healPct(0.10)); // kecil

        // ---- Ruin (frame 440x360): berkaki empat, tebasan ekor. Wave 1.
        MOBS_TOWN.add(new MobType("ruin")
                .animFile(MobType.IDLE,   "mobs/ruin/idle",   440, 400, 8,  true)
                .animFile(MobType.WALK,   "mobs/ruin/walk",   440, 400, 10, true)
                .animFile(MobType.ATTACK, "mobs/ruin/attack", 440, 400, 14, false)
                .animFile(MobType.DEATH,  "mobs/ruin/death",  440, 400, 10, false)
                .anchor(172, 379).scale(0.62).body(110, 120)
                .hp(100).speed(90).damage(14).score(30).knockback(0.6).reachHeight(100)
                .attackRange(190).attackCooldown(1.8).attackHitFrame(5)
                .color(new Color(170, 30, 45)).minWave(1).weight(4).healPct(0.15)); // sedang

        // ---- Worm Blood (frame 366x204): berdiri, tebal dan lambat. Mulai wave 3.
        MOBS_TOWN.add(new MobType("worm_blood")
                .animFile(MobType.IDLE,   "mobs/worm_blood/idle",   366, 204, 8,  true)
                .animFile(MobType.WALK,   "mobs/worm_blood/walk",   366, 204, 10, true)
                .animFile(MobType.ATTACK, "mobs/worm_blood/attack", 366, 204, 13, false)
                .animFile(MobType.DEATH,  "mobs/worm_blood/death",  366, 204, 10, false)
                .anchor(158, 201).scale(0.9).body(90, 130)
                .hp(170).speed(60).damage(18).score(45).knockback(0.4).reachHeight(105)
                .attackRange(160).attackCooldown(2.0).attackHitFrame(6)
                .color(new Color(150, 20, 40)).minWave(3).weight(3).healPct(0.45)); // besar

        // ---- Razor (frame 448x352): humanoid cakar merah, tusukan melesat + tebasan putar. Mulai wave 1.
        MOBS_TOWN.add(new MobType("razor")
                .animFile(MobType.IDLE,   "mobs/razor/idle",   448, 352, 8,  true)
                .animFile(MobType.WALK,   "mobs/razor/walk",   448, 352, 12, true)
                .animFile(MobType.ATTACK, "mobs/razor/attack", 448, 352, 16, false)
                .animFile(MobType.DEATH,  "mobs/razor/death",  448, 352, 8,  false)
                .anchor(149, 267).scale(1.0).body(60, 125)
                .hp(85).speed(150).damage(12).score(40).knockback(0.8).reachHeight(110)
                .attackRange(200).attackCooldown(1.4).attackHitFrame(5)
                .color(new Color(180, 25, 45)).minWave(1).weight(4).healPct(0.15)
                // skill tebasan putar (frame 19-20 & 21-22 di sheet asli)
                .skillFile("slash", "mobs/razor/slash", 448, 352, 14)
                    .range(0, 240).cooldown(7).windup(0.3).damage(16)
                    .hit(8, 90, 190).hit(10, 60, 170)
                    .done());
    }

    
    public static final BgLayer[] BACKGROUND_TOWN = {
        new BgLayer("background/infected_1", 0.040),
        new BgLayer("background/infected_2", 0.120),
        new BgLayer("background/infected_3", 0.250),
        new BgLayer("background/infected_4", 0.500),
        new BgLayer("background/infected_5", 1.000),
    };

   
    public static final List<MapDef> MAPS = new ArrayList<MapDef>();
    static {
        MAPS.add(new MapDef("forest", "Hutan", BACKGROUND).mobs(MOBS).boss(BOSS_PRTYP, "PRTYP FAIRY").waves(10));
       
        MAPS.add(new MapDef("infected_town", "Infected Town", BACKGROUND_TOWN).mobs(MOBS_TOWN).boss(BOSS_MK1, "MK-1").waves(10).cutscene(true));
    }

    
    public static final String[] CREDITS = {
        "# KNIGHT VS HORROR",
        "Game dibuat dengan Java Swing (GameSkeleton)",
        "",
        "# ASET",
        "Knight (MC)  -  2D Pixel Art Knight",
        "Hero: Demon Girl Fase 1  -  Demon Girls Asset Pack",
        "Hero: Moneter",
        "Hero: Gunner  -  Character Pack",
        "Musuh: Catto, Mad Ghost, Abomination, Mage  -  Horror Pixel Art Enemy Pack by AshDeal",
        "Musuh: Demon Sword",
        "Boss: PRTYP FAIRY (Hutan)  |  Boss: MK-1 (Infected Town)",
        "Background hutan  -  Free Pixel Art Forest by Eder Muniz",
        "Background Infected Town  -  WCP",
        "",
        "# CATATAN",
        "Semua aset adalah milik pembuat aslinya, dipakai sesuai lisensi masing-masing.",
        "Detail lisensi ada di folder assets/_licenses.",
    };

    
}
