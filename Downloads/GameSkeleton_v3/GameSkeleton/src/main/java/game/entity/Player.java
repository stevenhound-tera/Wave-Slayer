package game.entity;

import game.GameData;
import game.Settings;
import game.core.Animation;
import game.core.Draw;
import game.core.Input;
import game.core.Keys;
import game.core.Sound;
import game.world.WaveData;
import game.world.WaveStats;
import game.world.World;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * Karakter yang dimainkan. Semua statistik, animasi, combo, dan skill diambil dari HeroDef.
 * Tombol diatur lewat Keys (bisa diganti di menu Pengaturan): kiri, kanan, lompat, serang, skill, pause.
 */
public final class Player extends Entity {
    private enum S { NORMAL, ATTACK, PLUNGE, LAND, HURT, SKILL, GUN, BRAKE }

    public final HeroDef hero;

    private final Animation idle, run, jump, jumpUp, jumpDown, air, hurtAnim, death, skillAnim;
    private final Animation[] atk;

    private Animation cur;
    private S state = S.NORMAL;
    private boolean faceRight = true, moving;
    public double vy;

    private double stateT, actT, invuln, comboTimer, pushX, deathT;
    private int combo, atkRow;
    private boolean hitDone, queued;
    private final Set<Mob> plungeHit = new HashSet<Mob>();

    // skill
    public double skillCd;
    private double skillT, skillDir;
    private boolean skillFired, skillInv, guarding;
    private final Set<Mob> skillHit = new HashSet<Mob>();

    // tank: amunisi, lari (sprint), tabrakan
    public int gunAmmo, skillAmmo = -1;          // sisa peluru minigun / amunisi skill (-1 = tanpa batas)
    private final Animation sprintAnim, brakeAnim, gunAnim;
    private final Animation gunRearAnim, skillRearAnim;
    private Animation skillCurAnim;
    /** true = turret diputar menghadap belakang tank (tombol R). */
    public boolean turretRear;
    private double moveHold, lastDir, brakeT, gunTimer, gunHold;
    private boolean running;
    private final Map<Mob, Double> ramCd = new HashMap<Mob, Double>();

    // pertumbuhan per wave (hanya hero yang punya growth())
    private double sizeMult = 1.0;
    private double atkSpeed, dmgMult = 1.0;

    // pengali atribut dari wave (naik mengikuti musuh, lihat WaveData.playerStatsFor). Stat bawaan hero tidak diubah.
    private double waveHp = 1, waveDmg = 1, waveSpd = 1, waveAtk = 1;

    /** Dipanggil World tiap wave baru dimulai. Mengatur pengali wave, serta ukuran/HP/kecepatan serang hero yang punya growth(). */
    public void onWave(int wave) {
        int n = Math.max(0, wave - 1);
        WaveStats ps = WaveData.playerStatsFor(wave);
        waveHp = ps.hpMult;
        waveDmg = ps.damageMult;
        waveSpd = ps.speedMult;
        waveAtk = ps.attackSpeed;

        double baseAtk = hero.attackSpeed;
        double baseHp = hero.maxHp;
        if (hero.grows) {
            sizeMult = Math.min(hero.growMaxSize, 1.0 + hero.growSizeStep * n);
            bodyW = (int) Math.round(hero.bodyW * sizeMult);
            bodyH = (int) Math.round(hero.bodyH * sizeMult);
            baseAtk = hero.attackSpeed / (1.0 + hero.growSlowStep * n);
            // damage serangan naik tiap langkah ukuran (berhenti saat ukuran maksimal)
            double steps = hero.growSizeStep > 0 ? Math.min(n, Math.ceil((hero.growMaxSize - 1.0) / hero.growSizeStep)) : n;
            dmgMult = 1.0 + hero.growDmgStep * steps;
            baseHp = hero.maxHp * (1.0 + hero.growHpStep * n);
        }
        atkSpeed = baseAtk * waveAtk;
        gunAmmo = hero.gunAmmo;                                   // peluru diisi penuh lagi tiap wave baru
        if (hero.skill != null && hero.skill.ammo >= 0) skillAmmo = hero.skill.ammo;
        int newMax = (int) Math.round(baseHp * waveHp);
        if (newMax > maxHp) {
            int add = newMax - maxHp;
            maxHp = newMax;
            if (alive) hp = Math.min(maxHp, hp + add); // darah ikut bertambah
        }
    }

    public Player(HeroDef hero, double x) {
        this.hero = hero;
        this.x = x;
        this.y = Settings.GROUND_Y;
        this.bodyW = hero.bodyW;
        this.bodyH = hero.bodyH;
        this.hp = this.maxHp = hero.maxHp;
        this.atkSpeed = hero.attackSpeed;
        idle = create(hero.idle);
        run = create(hero.run);
        jump = create(hero.jump);
        jumpUp = create(hero.jumpUp);
        jumpDown = create(hero.jumpDown);
        air = create(hero.air);
        hurtAnim = create(hero.hurt);
        death = create(hero.death);
        atk = new Animation[hero.attacks.size()];
        for (int i = 0; i < atk.length; i++) atk[i] = create(hero.attacks.get(i).anim);
        skillAnim = hero.skill != null ? create(hero.skill.anim) : null;
        sprintAnim = create(hero.sprint);
        brakeAnim = create(hero.brake);
        gunAnim = create(hero.gun);
        gunRearAnim = create(hero.gunRear);
        skillRearAnim = hero.skill != null ? create(hero.skill.rearAnim) : null;
        gunAmmo = hero.gunAmmo;
        skillAmmo = hero.skill != null ? hero.skill.ammo : -1;
    }

    private static Animation create(game.core.SpriteDef s) { return s == null ? null : s.create(); }

    /** Tinggi MC dari tanah (px). 0 = di tanah. */
    public double airHeight() { return Math.max(0, Settings.GROUND_Y - y); }

    public boolean onGround() { return y >= Settings.GROUND_Y - 0.01 && vy >= 0; }

    private double jumpSpeed() { return Settings.JUMP_SPEED * hero.jumpMult; }

    /** 0 = skill siap dipakai, 1 = baru saja dipakai. */
    public double skillCooldownRatio() {
        if (hero.skill == null || hero.skill.cooldown <= 0) return 0;
        return Math.max(0, Math.min(1, skillCd / hero.skill.cooldown));
    }

    public boolean skillReady() { return hero.skill != null && skillCd <= 0 && (hero.skill.ammo < 0 || skillAmmo > 0); }

    // ============================================================ update

    @Override
    public void update(double dt, World world) {
        stateT += dt;
        invuln -= dt;
        comboTimer -= dt;
        if (skillCd > 0) skillCd -= dt;

        if (!alive) { // animasi mati
            deathT += dt;
            if (cur != death) { cur = death; if (cur != null) cur.reset(); }
            if (cur != null) cur.update(dt);
            return;
        }

        for (Iterator<Map.Entry<Mob, Double>> it = ramCd.entrySet().iterator(); it.hasNext(); ) { // jeda tabrakan per musuh
            Map.Entry<Mob, Double> e = it.next();
            e.setValue(e.getValue() - dt);
            if (e.getValue() <= 0 || !e.getKey().alive) it.remove();
        }

        Input in = world.input;
        if (hero.gun != null && state != S.SKILL && in.wasPressed(java.awt.event.KeyEvent.VK_R)) turretRear = !turretRear; // putar turret
        double move = 0;
        if (Keys.isDown(in, Keys.Action.LEFT)) move -= 1;
        if (Keys.isDown(in, Keys.Action.RIGHT)) move += 1;
        boolean jumpP = hero.canJump && Keys.wasPressed(in, Keys.Action.JUMP);
        boolean atkP = Keys.wasPressed(in, Keys.Action.ATTACK) || in.wasClicked();
        boolean atkHeld = Keys.isDown(in, Keys.Action.ATTACK) || in.isMouseDown();
        boolean skillP = Keys.wasPressed(in, Keys.Action.SKILL);
        moving = false;

        switch (state) {
            case NORMAL:
                if (move != 0) {
                    moveHold = (move * lastDir > 0) ? moveHold + dt : 0;   // jalan terus ke arah yang sama -> lama-lama LARI
                    lastDir = move;
                    running = hero.sprintMult > 1 && moveHold >= hero.sprintAfter;
                    x += move * hero.speed * waveSpd * (running ? hero.sprintMult : 1.0) * dt;
                    faceRight = move > 0;
                    moving = true;
                    if (running) ram(world, move);
                } else {
                    if (running && hero.brake != null && brakeAnim != null) { startBrake(); break; }
                    running = false;
                    moveHold = 0;
                }
                if (jumpP && onGround()) {
                    vy = -jumpSpeed();
                    Sound.play("jump");
                }
                if (skillP && skillReady()) startSkill(world);
                else if (hero.gun != null) {
                    if ((atkP || atkHeld) && gunAmmo > 0) startGun(atkP);
                } else if (atkP) {
                    if (onGround() || hero.air == null) startAttack();
                    else startPlunge();
                }
                break;
            case GUN:
                if (skillP && skillReady()) { startSkill(world); break; }
                updateGun(dt, world, move, atkP, atkHeld);
                break;
            case BRAKE:
                if (skillP && skillReady()) { startSkill(world); break; }
                if (hero.gun != null && gunAmmo > 0 && (atkP || atkHeld)) { startGun(atkP); break; }
                updateBrake(dt, world, move);
                break;
            case ATTACK:
                x += move * hero.speed * waveSpd * 0.3 * dt;
                if (skillP && skillReady()) { startSkill(world); break; }
                updateAttack(dt, world, atkP, jumpP);
                break;
            case PLUNGE:
                x += move * hero.speed * waveSpd * 0.3 * dt;
                vy = Math.max(vy, Settings.PLUNGE_SPEED);
                stomp(world);
                break;
            case LAND:
                if (stateT >= Settings.LAND_TIME) state = S.NORMAL;
                break;
            case HURT:
                x += pushX * dt;
                pushX *= Math.max(0, 1 - 8 * dt);
                if (stateT >= 0.3) state = S.NORMAL;
                break;
            case SKILL:
                updateSkill(dt, world);
                break;
        }

        // ----- fisika lompat
        boolean wasAir = !onGround();
        if (!onGround()) {
            vy += Settings.GRAVITY * dt;
            y += vy * dt;
            if (y >= Settings.GROUND_Y) {
                y = Settings.GROUND_Y;
                vy = 0;
            }
        }
        if (wasAir && onGround()) onLanded(world);

        x = clamp(x, bodyW / 2.0 + 10, World.width() - bodyW / 2.0 - 10);
        updateAnim(dt);
    }

    // ------------------------------------------------------------ tank: tabrakan, rem, minigun

    /** Saat LARI: musuh yang tersentuh badan terkena damage + dorongan (sekali per ~0.45 detik per musuh). */
    private void ram(World world, double dir) {
        if (hero.ramDamage <= 0) return;
        for (int i = 0; i < world.mobs.size(); i++) {
            Mob m = world.mobs.get(i);
            if (!m.alive || m.isDying()) continue;
            Double cd = ramCd.get(m);
            if (cd != null && cd > 0) continue;
            if (!hitbox().intersects(m.hitbox())) continue;
            ramCd.put(m, 0.45);
            m.takeDamage((int) Math.round(hero.ramDamage * waveDmg), dir, hero.ramKnock, world);
            world.fx.shake(5, 0.1);
        }
    }

    private void startBrake() {
        state = S.BRAKE;
        stateT = 0;
        brakeT = 0;
        running = false;
        moveHold = 0;
        cur = brakeAnim;
        if (cur != null) cur.reset();
    }

    /** Mengerem: meluncur sebentar sambil melambat, masih menabrak di awal. */
    private void updateBrake(double dt, World world, double move) {
        brakeT += dt;
        double total = cur != null ? cur.duration() : 0.6;
        double k = Math.max(0, 1 - brakeT / (total * 0.7));
        x += lastDir * hero.speed * waveSpd * hero.sprintMult * 0.6 * k * dt;
        if (k > 0.35) ram(world, lastDir);
        if (move != 0 || brakeT >= total) state = S.NORMAL;
    }

    private void startGun(boolean clicked) {
        state = S.GUN;
        stateT = 0;
        gunTimer = 0;
        gunHold = clicked ? 0.35 : 0;   // klik mouse = semburan singkat; tahan tombol = terus menembak
        running = false;
        moveHold = 0;
        cur = (turretRear && gunRearAnim != null) ? gunRearAnim : gunAnim;
        if (cur != null) cur.reset();
    }

    private void updateGun(double dt, World world, double move, boolean atkP, boolean held) {
        if (move != 0) { // boleh jalan (kecepatan jalan biasa) sambil menembak
            x += move * hero.speed * waveSpd * dt;
            faceRight = move > 0;
        }
        if (atkP) gunHold = 0.35;
        gunHold -= dt;
        if ((!held && gunHold <= 0) || gunAmmo <= 0) {
            state = S.NORMAL;
            comboTimer = 0;
            return;
        }
        Animation want = (turretRear && gunRearAnim != null) ? gunRearAnim : gunAnim; // turret diputar saat menembak
        if (want != null && want != cur) {
            int fi = cur != null ? cur.frameIndex() : 0;
            cur = want;
            cur.reset();
            cur.setFrame(Math.min(fi, cur.frameCount() - 1));
        }
        gunTimer -= dt;
        double interval = 1.0 / Math.max(1.0, hero.gunRate);
        while (gunTimer <= 0 && gunAmmo > 0) {
            gunTimer += interval;
            fireGun(world);
        }
    }

    /** Arah tembak turret: +1 kanan / -1 kiri (depan tank, atau belakang kalau turret diputar). */
    private double gunDir() {
        double f = faceRight ? 1 : -1;
        return turretRear ? -f : f;
    }

    /** Satu peluru minigun: mengenai musuh terdekat di arah turret. */
    private void fireGun(World world) {
        gunAmmo--;
        double d = gunDir();
        double x0 = x + d * hero.gunMuzzleX, yb = y - hero.gunMuzzleY;
        Mob best = null;
        double bestF = 1e9;
        for (int i = 0; i < world.mobs.size(); i++) {
            Mob m = world.mobs.get(i);
            if (!m.alive || m.isDying()) continue;
            double fwd = (m.x - x) * d;
            if (fwd < -10 || fwd > hero.gunRange + m.type.bodyW / 2.0) continue;
            if (m.y < y - 95 || m.y - m.type.bodyH > y + 10) continue;
            if (fwd < bestF) { bestF = fwd; best = m; }
        }
        double x1 = x0 + d * hero.gunRange;
        if (best != null) {
            x1 = best.x - d * best.type.bodyW * 0.3;
            best.takeDamage((int) Math.round(hero.gunDamage * waveDmg), d, 60, world);
        }
        world.fx.beam(x0, yb + (Math.random() - 0.5) * 8, x1, new Color(255, 230, 140), 3, 0.05);
    }

    // ------------------------------------------------------------ serangan biasa (combo)

    private void startAttack() {
        if (atk.length == 0 || hero.attacks.isEmpty()) return;
        state = S.ATTACK;
        stateT = 0;
        actT = 0;
        hitDone = false;
        queued = false;
        atkRow = comboTimer > 0 ? combo % hero.attacks.size() : 0; // sambung combo kalau masih dalam jendela waktu
        combo = atkRow + 1;
        cur = atk[atkRow];
        if (cur != null) cur.reset();
        Sound.play("slash");
    }

    private void updateAttack(double dt, World world, boolean atkP, boolean jumpP) {
        HeroDef.AttackDef def = hero.attacks.get(atkRow);
        // Animasi dimajukan DI SINI (bukan di updateAnim) supaya pengecekan frame memakai frame terbaru:
        // damage keluar tepat pada tick yang sama saat frame pukulan tampil, tidak telat satu tick.
        double step = dt * atkSpeed;
        actT += step;
        if (cur != null) cur.update(step);
        if (atkP) queued = true;
        double dur = cur != null ? cur.duration() : 0.5;
        int frame = cur != null ? cur.frameIndex() : (int) (actT * 16);

        // (actT >= dur = pengaman: kalau hitFrame di luar jumlah frame, damage tetap keluar di akhir animasi)
        if (!hitDone && (frame >= def.hitFrame || actT >= dur)) {
            hitDone = true;
            slash(world, def);
        }
        if (hitDone && jumpP && onGround()) { // batalkan sisa animasi dengan lompat
            state = S.NORMAL;
            vy = -jumpSpeed();
            comboTimer = Settings.COMBO_WINDOW;
            Sound.play("jump");
            return;
        }
        boolean chainNow = queued && hitDone && def.cancelFrame >= 0 && frame >= def.cancelFrame;
        if (actT >= dur || chainNow) {
            if (queued) {
                comboTimer = 1;
                startAttack();
            } else {
                state = S.NORMAL;
                comboTimer = Settings.COMBO_WINDOW;
            }
        }
    }

    /** Menebas semua musuh di depan dalam jangkauan. */
    private void slash(World world, HeroDef.AttackDef def) {
        double f = faceRight ? 1 : -1;
        int hits = 0;
        double below = onGround() ? 10 : 70; // saat di udara, jangkauan ke bawah lebih lebar
        for (int i = 0; i < world.mobs.size(); i++) {
            Mob m = world.mobs.get(i);
            if (!m.alive || m.isDying()) continue;
            double fwd = (m.x - x) * f;
            if (fwd < -25 || fwd > def.reach * sizeMult + m.type.bodyW / 2.0) continue;
            if (m.y < y - 95 || m.y - m.type.bodyH > y + below) continue; // tidak sejajar secara vertikal
            m.takeDamage((int) Math.round(def.damage * dmgMult * waveDmg), f, def.knockback, world);
            hits++;
        }
        if (hits > 0) world.fx.shake(2 + atkRow * 1.5, 0.08);
    }

    // ------------------------------------------------------------ serangan menukik (hero dengan animasi udara)

    private void startPlunge() {
        state = S.PLUNGE;
        stateT = 0;
        vy = Settings.PLUNGE_SPEED;
        plungeHit.clear();
        cur = air;
        if (cur != null) cur.reset();
        Sound.play("slash");
    }

    /** Selama menukik, musuh yang tertabrak terkena damage (sekali per musuh). */
    private void stomp(World world) {
        for (int i = 0; i < world.mobs.size(); i++) {
            Mob m = world.mobs.get(i);
            if (!m.alive || m.isDying() || plungeHit.contains(m)) continue;
            if (hitbox().intersects(m.hitbox())) {
                plungeHit.add(m);
                m.takeDamage((int) Math.round(Settings.PLUNGE_DAMAGE * waveDmg), Math.signum(m.x - x), 200, world);
            }
        }
    }

    private void onLanded(World world) {
        if (state == S.PLUNGE) {
            state = S.LAND;
            stateT = 0;
            for (int i = 0; i < world.mobs.size(); i++) { // hentakan ke sekitar
                Mob m = world.mobs.get(i);
                if (!m.alive || m.isDying()) continue;
                double d = Math.abs(m.x - x);
                if (d <= Settings.LAND_RADIUS + m.type.bodyW / 2.0) {
                    m.takeDamage((int) Math.round(Settings.LAND_DAMAGE * waveDmg), d < 1 ? 1 : Math.signum(m.x - x), 380, world);
                }
            }
            world.fx.spawn(GameData.FX_LAND, x, y - 10);
            world.fx.shake(8, 0.25);
            Sound.play("land");
        } else {
            world.fx.spawn(GameData.FX_LAND, x, y - 6);
            Sound.play("land");
        }
    }

    // ------------------------------------------------------------ skill

    private void startSkill(World world) {
        SkillDef s = hero.skill;
        state = S.SKILL;
        stateT = 0;
        skillT = 0;
        skillFired = false;
        skillHit.clear();
        boolean rearShot = turretRear && skillRearAnim != null;
        skillDir = (faceRight ? 1 : -1) * (rearShot ? -1 : 1);
        skillCurAnim = rearShot ? skillRearAnim : skillAnim;
        skillCd = s.cooldown;
        if (s.ammo >= 0 && skillAmmo > 0) skillAmmo--;
        running = false;
        moveHold = 0;
        guarding = s.type == SkillDef.Type.GUARD;
        skillInv = guarding || (s.type == SkillDef.Type.DASH && s.invulnerable);
        cur = skillCurAnim;
        if (cur != null) cur.reset();
        Sound.play(s.sound);
        world.fx.text(s.name, x, y - bodyH - 14, new Color(120, 230, 255), 16);
    }

    private void endSkill() {
        state = S.NORMAL;
        skillInv = false;
        guarding = false;
        comboTimer = 0;
    }

    private void updateSkill(double dt, World world) {
        SkillDef s = hero.skill;
        skillT += dt;
        switch (s.type) {
            case DASH: {
                double t = Math.min(1, skillT / s.duration);
                x += skillDir * (s.distance / s.duration) * dt;
                if (cur != null) cur.setFrame((int) (t * cur.frameCount()));
                if (s.damage > 0) {
                    for (int i = 0; i < world.mobs.size(); i++) {
                        Mob m = world.mobs.get(i);
                        if (!m.alive || m.isDying() || skillHit.contains(m)) continue;
                        double fwd = (m.x - x) * skillDir;
                        if (fwd > -30 && fwd < 50 + m.type.bodyW / 2.0 && m.y - m.type.bodyH < y + 10 && m.y > y - 95) {
                            skillHit.add(m);
                            m.takeDamage((int) Math.round(s.damage * waveDmg), skillDir, 340, world);
                        }
                    }
                }
                if (skillT >= s.duration) endSkill();
                break;
            }
            case GUARD: {
                if (cur != null) cur.update(dt); // animasi jalan terus; frame terakhir ditahan
                boolean byFrame = s.counterFrame >= 0 && cur != null;
                boolean fire = !skillFired && (byFrame ? cur.frameIndex() >= s.counterFrame : skillT >= s.duration);
                if (fire) {
                    skillFired = true;
                    world.fx.spawn(GameData.FX_WAVE, x, centerY());
                    world.fx.shake(7, 0.25);
                    int dmg = (int) Math.round(s.damage * waveDmg) + (int) Math.round(maxHp * s.hpScale);
                    // hentakan masif: HP maks di atas batas -> musuh terlempar sejauh jangkauan serang biasa
                    boolean massive = s.massiveHp > 0 && maxHp > s.massiveHp && !hero.attacks.isEmpty();
                    double atkReach = hero.attacks.isEmpty() ? 0 : hero.attacks.get(0).reach * sizeMult;
                    double rad = massive ? Math.max(s.radius * sizeMult, atkReach) : s.radius * sizeMult;
                    if (massive) world.fx.shake(14, 0.4);
                    for (int i = 0; i < world.mobs.size(); i++) { // hentakan balasan
                        Mob m = world.mobs.get(i);
                        if (!m.alive || m.isDying()) continue;
                        double d = Math.abs(m.x - x);
                        if (d <= rad + m.type.bodyW / 2.0) {
                            // jarak lempar ~ kb / 8 (gesekan mob), dikompensasi pengali knockback musuh
                            double kb = massive ? atkReach * 8.0 / Math.max(0.2, m.type.knockback) : 460;
                            m.takeDamage(dmg, d < 1 ? skillDir : Math.signum(m.x - x), kb, world);
                        }
                    }
                    guarding = false; // lingkaran pelindung hilang saat ekor menghempas
                }
                // mode frame: skill selesai setelah seluruh animasi hempasan habis; mode waktu: langsung selesai
                double total = byFrame ? cur.duration() : s.duration;
                if (skillFired && skillT >= total) endSkill();
                break;
            }
            case BEAM: {
                if (cur != null) cur.update(dt);
                if (!skillFired && (cur == null || cur.frameIndex() >= s.fireFrame)) {
                    skillFired = true;
                    fireBeam(world, s);
                }
                double dur = cur != null ? cur.duration() : 0.4;
                if (skillT >= dur) endSkill();
                break;
            }
        }
    }

    /** Tembakan lurus ke depan: semua musuh di jalur terkena damage penuh. */
    private void fireBeam(World world, SkillDef s) {
        double x0 = x + skillDir * s.muzzleX, yb = s.muzzleY >= 0 ? y - s.muzzleY : centerY();
        double x1 = x0 + skillDir * s.range;
        for (int i = 0; i < world.mobs.size(); i++) {
            Mob m = world.mobs.get(i);
            if (!m.alive || m.isDying()) continue;
            double fwd = (m.x - x) * skillDir;
            if (fwd < -10 || fwd > s.range + m.type.bodyW / 2.0) continue;
            if (Math.abs(m.centerY() - yb) > s.thickness / 2.0 + m.type.bodyH / 2.0) continue;
            m.takeDamage((int) Math.round(s.damage * waveDmg), skillDir, 480, world);
        }
        world.fx.beam(x0, yb, Math.max(-20, Math.min(World.width() + 20, x1)), s.color, s.thickness, 0.28);
        world.fx.shake(6, 0.2);
        x = clamp(x - skillDir * 30, bodyW / 2.0 + 10, World.width() - bodyW / 2.0 - 10); // hentakan mundur
    }

    // ------------------------------------------------------------ kena serangan / pulih

    /** Dipanggil mob saat serangannya mengenai MC. */
    public void hurt(int dmg, boolean crit, double fromX, World world) {
        if (!alive) return;
        if (state == S.SKILL && skillInv) { // kebal selama skill
            if (guarding) {
                world.fx.text("BLOCK", x, y - bodyH - 6, new Color(120, 230, 255), 18);
                world.fx.burst(x + (fromX > x ? 18 : -18), centerY(), new Color(150, 230, 255), 6);
            }
            return;
        }
        if (invuln > 0) return;
        dmg = Math.max(1, (int) Math.round(dmg * (1 - hero.armor)));
        hp -= dmg;
        invuln = Settings.PLAYER_INVULN;
        world.hurtFlash = 0.25;
        world.fx.spawn(GameData.FX_HURT, x, centerY());
        if (crit) world.fx.text("CRIT -" + dmg, x, y - bodyH - 6, new Color(255, 170, 40), 24);
        else world.fx.text("-" + dmg, x, y - bodyH - 6, new Color(255, 90, 90), 20);
        world.fx.shake(crit ? 10 : 6, 0.2);
        if (hp <= 0) {
            hp = 0;
            alive = false;
            state = S.NORMAL;
            world.fx.spawn(GameData.FX_DEATH, x, centerY());
            world.fx.burst(x, centerY(), new Color(120, 160, 230), 24);
            world.fx.shake(14, 0.4);
            Sound.play("die");
            return;
        }
        Sound.play("hurt");
        if (state == S.NORMAL) { // saat menyerang / menukik / skill tidak terhenti
            state = S.HURT;
            stateT = 0;
            pushX = (x >= fromX ? 1 : -1) * 160;
        }
    }

    /** Memulihkan HP sebesar persen dari HP maksimal (mis. 0.10 = 10%). Dipakai saat membunuh musuh. */
    public void healPercent(double pct, World world) {
        if (!alive || pct <= 0 || hp >= maxHp) return;
        int add = (int) Math.round(maxHp * pct);
        int before = hp;
        hp = Math.min(maxHp, hp + add);
        int real = hp - before;
        if (real > 0) {
            world.fx.text("+" + real + " HP", x, y - bodyH - 26, new Color(90, 230, 120), 18);
            world.fx.burst(x, centerY(), new Color(90, 230, 120), 8);
        }
    }

    // ------------------------------------------------------------ animasi

    private void updateAnim(double dt) {
        Animation want;
        switch (state) {
            case HURT:   want = hurtAnim != null ? hurtAnim : idle; break;
            case ATTACK: want = atk[atkRow] != null ? atk[atkRow] : idle; break;
            case PLUNGE:
            case LAND:   want = air != null ? air : idle; break;
            case SKILL:  want = skillCurAnim != null ? skillCurAnim : (skillAnim != null ? skillAnim : idle); break;
            case GUN:    want = cur != null ? cur : idle; break;
            case BRAKE:  want = brakeAnim != null ? brakeAnim : idle; break;
            default:
                if (!onGround()) {
                    if (jumpUp != null && jumpDown != null) want = vy < 0 ? jumpUp : jumpDown;
                    else want = jump != null ? jump : idle;
                } else {
                    want = moving ? (running && sprintAnim != null ? sprintAnim : (run != null ? run : idle)) : idle;
                }
        }
        if (want != cur) {
            cur = want;
            if (cur != null) cur.reset();
        }
        if (cur == null) return;

        double jv = jumpSpeed();
        if (state == S.NORMAL && !onGround() && cur == jump) {
            // satu animasi lompat: frame mengikuti kecepatan (naik = frame awal, turun = frame akhir)
            double t = (vy + jv) / (2 * jv);
            cur.setFrame((int) Math.floor(t * cur.frameCount()));
        } else if (state == S.NORMAL && !onGround() && cur == jumpUp) {
            double t = (vy + jv) / jv; // 0 saat mulai naik, 1 di puncak
            cur.setFrame((int) Math.floor(Math.max(0, Math.min(0.999, t)) * cur.frameCount()));
        } else if (state == S.NORMAL && !onGround() && cur == jumpDown) {
            double t = vy / jv;        // 0 di puncak, 1 saat cepat jatuh
            cur.setFrame((int) Math.floor(Math.max(0, Math.min(0.999, t)) * cur.frameCount()));
        } else if (cur == air && (state == S.PLUNGE || state == S.LAND)) {
            if (state == S.PLUNGE) cur.setFrame((int) (stateT * 18) % Math.min(3, cur.frameCount()));
            else cur.setFrame(Math.min(cur.frameCount() - 1, 3 + (int) (stateT * 16)));
        } else if (state == S.ATTACK) {
            // animasi serang dimajukan di updateAttack()
        } else if (state == S.SKILL && skillAnim != null && hero.skill.type == SkillDef.Type.DASH) {
            // frame diatur di updateSkill
        } else {
            cur.update(dt);
        }
    }

    // ============================================================ gambar

    @Override
    public void draw(Graphics2D g) {
        drawBody(g);
    }

    private void drawBody(Graphics2D g) {
        if (alive && invuln > 0 && state != S.SKILL && ((int) (invuln * 12) % 2 == 0)) return; // kedip saat kebal
        if (Settings.DRAW_SHADOW && alive) {
            int w = (int) Math.max(24, 56 - airHeight() * 0.15);
            Draw.shadow(g, x, Settings.GROUND_Y + 4, w);
        }
        if (alive && hero.glow != null) {
            Draw.glow(g, x, centerY(), (int) (bodyH * 1.7), (int) (bodyH * 1.5), hero.glow, 80);
        }
        boolean flip = faceRight != hero.facesRight;
        Animation draw = cur;
        if (!alive && draw == null) draw = idle; // belum ada animasi mati: pakai idle lalu direbahkan
        if (draw != null) {
            Graphics2D g2 = (Graphics2D) g.create();
            if (!alive && death == null) { // rebah & memudar
                double p = Math.min(1, deathT / 0.5);
                g2.rotate((faceRight ? 1 : -1) * Math.PI / 2 * p, x, y);
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (1 - 0.6 * p)));
            }
            if (state == S.SKILL && guarding) { // lingkaran pelindung
                g2.setColor(new Color(120, 220, 255, 70));
                g2.fillOval((int) (x - bodyH * 0.7), (int) (y - bodyH * 1.2), (int) (bodyH * 1.4), (int) (bodyH * 1.4));
                g2.setColor(new Color(170, 240, 255, 170));
                g2.drawOval((int) (x - bodyH * 0.7), (int) (y - bodyH * 1.2), (int) (bodyH * 1.4), (int) (bodyH * 1.4));
            }
            Draw.anchored(g2, draw.frame(), x, y, hero.anchorX, hero.anchorY, hero.scale * sizeMult, flip);
            g2.dispose();
        } else {
            drawPlaceholder(g);
        }
        drawDebug(g);
    }

    /** Dipakai kalau gambar hero belum ada. */
    private void drawPlaceholder(Graphics2D g) {
        int dir = faceRight ? 1 : -1;
        g.setColor(alive ? new Color(70, 130, 230) : new Color(60, 70, 100));
        if (alive) {
            g.fillRoundRect((int) (x - bodyW / 2.0), (int) (y - bodyH), bodyW, bodyH, 12, 12);
            g.setColor(Color.WHITE);
            g.fillOval((int) (x + dir * 6) - 4, (int) (y - bodyH * 0.8), 8, 8);
            g.fillOval((int) (x + dir * 14) - 4, (int) (y - bodyH * 0.8), 8, 8);
            if (state == S.ATTACK) { // busur tebasan
                g.setColor(new Color(255, 255, 255, 190));
                int r = (int) (hero.attacks.get(atkRow).reach * sizeMult);
                int x0 = dir > 0 ? (int) x : (int) x - r;
                g.drawArc(x0, (int) (y - bodyH) - 10, r, bodyH + 20, dir > 0 ? -60 : 120, 120);
            }
        } else {
            g.fillRoundRect((int) (x - bodyH / 2.0), (int) (y - 22), bodyH, 22, 10, 10);
        }
    }
}
