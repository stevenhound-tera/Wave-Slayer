package game.entity;

import game.GameData;
import game.Settings;
import game.core.Animation;
import game.core.Draw;
import game.core.Sound;
import game.core.SpriteDef;
import game.world.WaveStats;
import game.world.World;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.HashMap;
import java.util.Map;

/**
 * Musuh. State: bergerak (idle/walk), menyerang, memakai skill, kena hit, dan mati.
 * Atribut dari wave (HP, damage, kecepatan, kecepatan serang, critical, regen, armor) dipasang lewat WaveStats.
 * Animasi yang tidak tersedia otomatis diganti yang ada (walk <-> idle) atau dilewati.
 */
public final class Mob extends Entity {
    private enum S { MOVE, ATTACK, SKILL, HURT }

    public final MobType type;
    private final WaveStats st;
    private final Map<String, Animation> anims = new HashMap<String, Animation>();
    private final Animation[] skillAnims;
    private final double[] skillCd;
    private Animation cur;
    private S state = S.MOVE;
    private double stateT, actT, flash, kbX, attackCd;
    private boolean faceLeft, dying, hitDone;

    // regen
    private double regenAcc, regenShown, regenTimer;

    // data skill yang sedang berjalan
    private int skillIdx = -1;
    private boolean launched;
    private double dirX, startX;
    private boolean[] skillHit = new boolean[0];

    public Mob(MobType type, double x, double groundY, WaveStats st) {
        this.type = type;
        this.st = st;
        this.x = x;
        this.y = groundY;
        this.bodyW = type.bodyW;
        this.bodyH = type.bodyH;
        this.hp = this.maxHp = Math.max(1, (int) Math.round(type.hp * st.hpMult));
        this.faceLeft = x > Settings.WIDTH / 2.0;
        for (Map.Entry<String, SpriteDef> e : type.anims.entrySet()) {
            Animation a = e.getValue().create();
            if (a != null) anims.put(e.getKey(), a);
        }
        int n = type.skills.size();
        skillAnims = new Animation[n];
        skillCd = new double[n];
        for (int i = 0; i < n; i++) {
            MobSkill s = type.skills.get(i);
            skillAnims[i] = s.anim.create();
            skillCd[i] = s.cooldown * (0.3 + 0.7 * Math.random()); // acak supaya tidak serempak
        }
    }

    public boolean isDying() { return dying; }

    private Animation find(String first, String second) {
        Animation a = anims.get(first);
        return a != null ? a : anims.get(second);
    }

    private void knock(double dt) {
        x += kbX * dt;
        double decay = Math.max(0, 1 - 8 * dt);
        kbX *= decay;
    }

    /** Damage ke MC: sudah termasuk pengali wave dan peluang critical. */
    private void dealDamage(Player p, World world, int base) {
        double dmg = base * st.damageMult;
        boolean crit = Math.random() < st.critChance;
        if (crit) dmg *= st.critMult;
        p.hurt(Math.max(1, (int) Math.round(dmg)), crit, x, world);
    }

    @Override
    public void update(double dt, World world) {
        double atk = st.attackSpeed;
        stateT += dt;
        flash -= dt;
        attackCd -= dt * atk;
        for (int i = 0; i < skillCd.length; i++) if (skillCd[i] > 0) skillCd[i] -= dt * atk;

        // ----- regen HP (atribut wave)
        if (!dying && hp < maxHp && st.regenPct > 0 && !type.boss) {
            regenAcc += maxHp * st.regenPct * dt;
            int add = (int) regenAcc;
            if (add > 0) {
                hp = Math.min(maxHp, hp + add);
                regenAcc -= add;
                regenShown += add;
            }
            regenTimer += dt;
            if (regenTimer >= 1.0) {
                if (regenShown > 0) world.fx.text("+" + (int) regenShown, x, y - bodyH - 8, new Color(90, 230, 120), 13);
                regenShown = 0;
                regenTimer = 0;
            }
        }

        // ----- sedang mati: mainkan animasi mati lalu hilang
        if (dying) {
            if (cur != null) cur.update(dt);
            knock(dt);
            if (cur == null || stateT >= cur.duration()) alive = false;
            return;
        }

        Player p = world.player;
        double dx = p.x - x;
        double d = Math.abs(dx);

        // ----- kena hit: berhenti sebentar
        if (state == S.HURT) {
            knock(dt);
            if (cur != null) cur.update(dt);
            if (cur == null || stateT >= cur.duration()) state = S.MOVE;
            return;
        }

        // ----- memakai skill
        if (state == S.SKILL) {
            updateSkill(dt, world, p, dx);
            return;
        }

        // ----- menyerang biasa
        if (state == S.ATTACK) {
            knock(dt);
            cur.update(dt * atk);
            actT += dt * atk;
            if (!hitDone && cur.frameIndex() >= type.attackHitFrame) {
                hitDone = true;
                if (p.alive && Math.abs(p.x - x) <= type.attackRange * 1.15 && p.airHeight() <= type.reachHeight) {
                    dealDamage(p, world, type.damage);
                }
            }
            if (actT >= cur.duration()) {
                state = S.MOVE;
                attackCd = type.attackCooldown;
            }
            return;
        }

        // ----- bergerak mengejar
        boolean canAttack = type.attackRange > 0 && anims.containsKey(MobType.ATTACK);
        double stopDist = canAttack ? type.attackRange * 0.75 : type.bodyW * 0.4;
        boolean moving = false;
        if (p.alive && d > stopDist) {
            x += Math.signum(dx) * type.speed * st.speedMult * dt;
            moving = true;
        }
        if (p.alive && d > 1) faceLeft = dx < 0;
        knock(dt);

        // skill diprioritaskan kalau sudah siap & MC ada dalam jangkauan skill
        if (p.alive && attackCd <= 0) {
            for (int i = 0; i < skillAnims.length; i++) {
                MobSkill s = type.skills.get(i);
                if (skillAnims[i] != null && skillCd[i] <= 0 && d >= s.minRange && d <= s.maxRange) {
                    startSkill(i, world);
                    return;
                }
            }
        }

        if (canAttack) {
            if (p.alive && attackCd <= 0 && d <= type.attackRange) {
                state = S.ATTACK;
                stateT = 0;
                actT = 0;
                hitDone = false;
                cur = anims.get(MobType.ATTACK);
                cur.reset();
                return;
            }
        } else if (p.alive && attackCd <= 0 && hitbox().intersects(p.hitbox())) {
            dealDamage(p, world, type.damage); // tanpa animasi serang: damage saat bersentuhan
            attackCd = 0.9;
        }

        Animation want = moving ? find(MobType.WALK, MobType.IDLE) : find(MobType.IDLE, MobType.WALK);
        if (want != cur) {
            cur = want;
            if (cur != null) cur.reset();
        }
        if (cur != null) cur.update(dt);
    }

    // ------------------------------------------------------------ skill

    private void startSkill(int i, World world) {
        state = S.SKILL;
        skillIdx = i;
        stateT = 0;
        actT = 0;
        launched = false;
        skillHit = new boolean[type.skills.get(i).hits.size()];
        cur = skillAnims[i];
        cur.reset();
        world.fx.text("!", x, y - bodyH - 26, new Color(255, 80, 80), 30); // tanda bahaya
    }

    private void updateSkill(double dt, World world, Player p, double dx) {
        MobSkill s = type.skills.get(skillIdx);

        if (!launched) {
            // persiapan: diam di frame pertama sambil menghadap MC
            if (p.alive && Math.abs(dx) > 1) faceLeft = dx < 0;
            if (stateT < s.windup) return;
            launched = true;
            actT = 0;
            cur.reset();
            dirX = faceLeft ? -1 : 1;
            startX = x;
            if (s.sound != null) Sound.play(s.sound);
            if (s.fx != null) world.fx.spawn(s.fx, x, centerY());
        }

        double sdt = dt * st.attackSpeed;
        actT += sdt;
        cur.update(sdt);
        int idx = cur.frameIndex();

        if (s.trackX != null && s.trackX.length > 0) {
            // ikuti gerak maju yang sudah tergambar di animasi
            double off = (s.anchorAt(idx, type.anchorX) - s.anchorAt(0, type.anchorX)) * type.scale;
            x = clamp(startX + dirX * off, -80, World.width() + 80);
        } else if (s.moveSpeed > 0) {
            x = clamp(x + dirX * s.moveSpeed * dt, -80, World.width() + 80);
        }

        int base = s.damage > 0 ? s.damage : (int) Math.round(type.damage * 1.5);
        for (int i = 0; i < skillHit.length; i++) {
            MobSkill.Hit h = s.hits.get(i);
            if (!skillHit[i] && idx >= h.frame) {
                skillHit[i] = true;
                double cx = x + dirX * h.forward, cy = centerY();
                if (p.alive && Math.hypot(p.x - cx, p.centerY() - cy) <= h.radius) dealDamage(p, world, base);
            }
        }

        if (actT >= cur.duration()) {
            skillCd[skillIdx] = s.cooldown;
            attackCd = Math.max(attackCd, 0.6);
            state = S.MOVE;
            skillIdx = -1;
            cur = null;
        }
    }

    // ------------------------------------------------------------ damage

    /** Dipanggil saat MC menyerang mob ini. kb = dorongan (px/detik) searah dirX. */
    public void takeDamage(int dmg, double dirX, double kb, World world) {
        if (!alive || dying) return;
        dmg = Math.max(1, (int) Math.round(dmg * (1 - st.armor)));
        boolean armored = state == S.SKILL && skillIdx >= 0 && type.skills.get(skillIdx).superArmor;
        hp -= dmg;
        flash = 0.12;
        if (!armored) kbX = dirX * kb * type.knockback;
        world.fx.spawn(GameData.FX_HIT, x, centerY());
        world.fx.text(String.valueOf(dmg), x, y - bodyH - 4, Color.WHITE, 16);
        world.fx.burst(x, centerY(), type.color, 6);
        if (hp <= 0) {
            world.kills++;
            world.score += type.score;
            world.player.healPercent(type.healPct, world); // pulihkan HP MC
            Animation death = anims.get(MobType.DEATH);
            skillIdx = -1;
            state = S.MOVE;
            if (death != null) {
                dying = true;
                stateT = 0;
                cur = death;
                cur.reset();
            } else {
                alive = false;
            }
            if (type.deathFx != null) world.fx.spawn(type.deathFx, x, centerY());
            else if (death == null) world.fx.spawn(GameData.FX_DEATH, x, centerY());
            world.fx.burst(x, centerY(), type.color, 14);
            world.fx.shake(3, 0.1);
            Sound.play("die");
        } else {
            Sound.play("hit");
            Animation hurt = anims.get(MobType.HURT);
            if (hurt != null && !armored) {
                if (state == S.SKILL && skillIdx >= 0) { // skill terpotong
                    skillCd[skillIdx] = type.skills.get(skillIdx).cooldown;
                    skillIdx = -1;
                }
                state = S.HURT;
                stateT = 0;
                hitDone = true;
                cur = hurt;
                cur.reset();
            }
        }
    }

    // ------------------------------------------------------------ gambar

    @Override
    public void draw(Graphics2D g) {
        if (Settings.DRAW_SHADOW && type.shadow && !dying) Draw.shadow(g, x, y + 4, (int) (bodyW * 0.9));
        if (Settings.ENEMY_GLOW && !dying) {
            Draw.glow(g, x, centerY(), (int) (Math.max(bodyW, bodyH) * 1.7), (int) (bodyH * 1.5), new Color(255, 70, 80), 70);
        }
        boolean flipDraw = type.facesRight ? faceLeft : !faceLeft;
        if (cur != null) {
            if (type.anchorX >= 0) {
                double ax = type.anchorX;
                if (state == S.SKILL && skillIdx >= 0) ax = type.skills.get(skillIdx).anchorAt(cur.frameIndex(), ax);
                Draw.anchored(g, cur.frame(), x, y, ax, type.anchorY, type.scale, flipDraw);
            } else {
                Draw.sprite(g, cur.frame(), x, centerY(), bodyW, bodyH, flipDraw);
            }
        } else {
            g.setColor(type.color);
            g.fillRoundRect((int) (x - bodyW / 2.0), (int) (y - bodyH), bodyW, bodyH, bodyW / 3, bodyW / 3);
            g.setColor(Color.WHITE);
            int dir = faceLeft ? -1 : 1;
            int er = Math.max(5, bodyW / 7);
            g.fillOval((int) (x + dir * bodyW * 0.15) - er / 2, (int) (y - bodyH * 0.7), er, er);
            g.fillOval((int) (x + dir * bodyW * 0.32) - er / 2, (int) (y - bodyH * 0.7), er, er);
        }
        if (flash > 0 && !dying && !anims.containsKey(MobType.HURT)) {
            g.setColor(new Color(255, 255, 255, 150));
            g.fillOval((int) (x - bodyW / 2.0), (int) (y - bodyH), bodyW, bodyH);
        }
        if (hp < maxHp && !dying) {
            int bw = Math.max(40, (int) (bodyW * 0.9)), bx = (int) (x - bw / 2.0), by = (int) (y - bodyH - 14);
            g.setColor(new Color(0, 0, 0, 170));
            g.fillRect(bx - 1, by - 1, bw + 2, 7);
            g.setColor(new Color(230, 60, 60));
            g.fillRect(bx, by, (int) (bw * Math.max(0, hp) / (double) maxHp), 5);
        }
        drawDebug(g);
    }
}
