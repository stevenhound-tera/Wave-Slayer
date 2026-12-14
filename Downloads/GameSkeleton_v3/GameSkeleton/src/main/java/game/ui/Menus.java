package game.ui;

import game.CompanionData;
import game.GameData;
import game.SaveGame;
import game.Settings;
import game.core.Animation;
import game.core.Draw;
import game.core.Input;
import game.core.Keys;
import game.entity.CompanionDef;
import game.entity.HeroDef;
import game.entity.SkillDef;
import game.world.Background;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.List;

/**
 * Semua layar menu sebelum bermain: Menu utama, Pilih hero, Pengaturan tombol, Credit.
 * Navigasi: panah / W-S / Enter / Esc, atau mouse (arahkan & klik).
 */
public final class Menus {
    public enum Screen { MAIN, HEROES, COMPANIONS, SETTINGS, CREDITS }
    public enum Result { NONE, START, CONTINUE, QUIT }

    private static final int W = Settings.WIDTH, H = Settings.HEIGHT;

    // kartu hero
    private static final int CARD_W = 196, CARD_H = 206, CARD_GAP = 14, CARD_Y = 86;
    // pengaturan tombol
    private static final int SET_Y = 116, SET_ROW_H = 50, SLOT_X = 440, SLOT_W = 190, SLOT_GAP = 14, SLOT_H = 40;

    private Screen screen = Screen.MAIN;
    private final Background bg = new Background();
    private double t;
    private ButtonList mainList;
    private boolean hasSave;

    // pilih hero
    private int heroSel;
    private final Animation[] previews;
    private final double maxHp, maxSpeed, maxDmg, maxAs;
    private int lastMx = -1, lastMy = -1;

    // pilih companion (kartu 0 = tanpa companion, kartu i = CompanionData.LIST[i-1])
    private int compSel = CompanionData.LIST.isEmpty() ? 0 : 1;
    private final Animation[] compPreviews;
    private final double maxCompDmg, maxCompRate, maxCompReach;

    // pengaturan
    private int row, slot;
    private boolean capturing;
    private String msg = "";
    private double msgT;

    public Menus() {
        List<HeroDef> heroes = GameData.HEROES;
        previews = new Animation[heroes.size()];
        double mh = 1, ms = 1, md = 1, ma = 1;
        for (int i = 0; i < previews.length; i++) {
            HeroDef h = heroes.get(i);
            previews[i] = h.idle != null ? h.idle.create() : null;
            mh = Math.max(mh, h.maxHp);
            ms = Math.max(ms, h.speed);
            md = Math.max(md, h.avgDamage());
            ma = Math.max(ma, h.attackSpeed);
        }
        maxHp = mh; maxSpeed = ms; maxDmg = md; maxAs = ma;

        List<CompanionDef> comps = CompanionData.LIST;
        compPreviews = new Animation[comps.size()];
        double cd = 1, cr = 1, cre = 1;
        for (int i = 0; i < compPreviews.length; i++) {
            CompanionDef c = comps.get(i);
            compPreviews[i] = c.idle != null ? c.idle.create() : null;
            cd = Math.max(cd, c.damage);
            cr = Math.max(cr, 1.0 / (c.cooldown + 0.9));
            cre = Math.max(cre, c.reach);
        }
        maxCompDmg = cd; maxCompRate = cr; maxCompReach = cre;
        rebuildMain();
    }

    /** Menu utama: kalau ada save game, muncul tombol LANJUTKAN di paling atas. */
    private void rebuildMain() {
        hasSave = SaveGame.exists();
        mainList = hasSave
                ? new ButtonList(W / 2, 205, 280, 46, 12, "LANJUTKAN", "MAIN", "CREDIT", "PENGATURAN", "KELUAR")
                : new ButtonList(W / 2, 232, 280, 46, 14, "MAIN", "CREDIT", "PENGATURAN", "KELUAR");
    }

    public int selectedHero() { return heroSel; }

    /** Nomor companion terpilih di CompanionData.LIST, atau -1 kalau tanpa companion. */
    public int selectedCompanion() { return compSel - 1; }

    public Screen screen() { return screen; }

    public void open(Screen s) {
        screen = s;
        capturing = false;
        if (s == Screen.MAIN) rebuildMain();
        if (s == Screen.SETTINGS) { row = 0; slot = 0; }
    }

    // ============================================================ update

    public Result update(Input in, double dt) {
        t += dt;
        if (msgT > 0) msgT -= dt;
        for (Animation a : previews) if (a != null) a.update(dt);
        for (Animation a : compPreviews) if (a != null) a.update(dt);
        switch (screen) {
            case MAIN:     return updateMain(in);
            case HEROES:   return updateHeroes(in);
            case COMPANIONS: return updateCompanions(in);
            case SETTINGS: updateSettings(in); return Result.NONE;
            default:       updateCredits(in); return Result.NONE;
        }
    }

    private Result updateMain(Input in) {
        int r = mainList.update(in);
        if (r >= 0 && hasSave) {
            if (r == 0) return Result.CONTINUE;
            r--; // sesudah tombol LANJUTKAN, nomor tombol bergeser satu
        }
        switch (r) {
            case 0: open(Screen.HEROES); break;
            case 1: open(Screen.CREDITS); break;
            case 2: open(Screen.SETTINGS); break;
            case 3: return Result.QUIT;
            default: break;
        }
        return Result.NONE;
    }

    // ------------------------------------------------------------ pilih hero

    private int cardX(int i) {
        int n = GameData.HEROES.size();
        int total = n * CARD_W + (n - 1) * CARD_GAP;
        return (W - total) / 2 + i * (CARD_W + CARD_GAP);
    }

    private static final int START_W = 240, START_H = 44, START_Y = 478;

    private Result updateHeroes(Input in) {
        int n = GameData.HEROES.size();
        int mx = in.getMouseX(), my = in.getMouseY();
        boolean moved = mx != lastMx || my != lastMy;
        lastMx = mx;
        lastMy = my;
        int hover = -1;
        for (int i = 0; i < n; i++) if (UI.hit(cardX(i), CARD_Y, CARD_W, CARD_H, mx, my)) hover = i;
        if (hover >= 0 && moved) heroSel = hover;

        if (in.wasPressed(KeyEvent.VK_LEFT) || in.wasPressed(KeyEvent.VK_A)) heroSel = (heroSel + n - 1) % n;
        if (in.wasPressed(KeyEvent.VK_RIGHT) || in.wasPressed(KeyEvent.VK_D)) heroSel = (heroSel + 1) % n;
        if (in.wasPressed(KeyEvent.VK_ESCAPE)) { open(Screen.MAIN); return Result.NONE; }
        if (in.wasPressed(KeyEvent.VK_ENTER) || in.wasPressed(KeyEvent.VK_SPACE)) return nextFromHeroes();
        if (in.wasClicked()) {
            if (hover >= 0) heroSel = hover;
            else if (UI.hit((W - START_W) / 2, START_Y, START_W, START_H, mx, my)) return nextFromHeroes();
        }
        return Result.NONE;
    }

    /** Setelah pilih hero: ke layar pilih companion (langsung main kalau belum ada companion terdaftar). */
    private Result nextFromHeroes() {
        if (CompanionData.LIST.isEmpty()) return Result.START;
        open(Screen.COMPANIONS);
        return Result.NONE;
    }

    // ------------------------------------------------------------ pilih companion

    private int compCount() { return CompanionData.LIST.size() + 1; }

    private int compCardW() {
        int n = compCount();
        return Math.min(CARD_W, (W - 80 - (n - 1) * CARD_GAP) / n);
    }

    private int compCardX(int i) {
        int n = compCount(), cw = compCardW();
        int total = n * cw + (n - 1) * CARD_GAP;
        return (W - total) / 2 + i * (cw + CARD_GAP);
    }

    private Result updateCompanions(Input in) {
        int n = compCount(), cw = compCardW();
        int mx = in.getMouseX(), my = in.getMouseY();
        boolean moved = mx != lastMx || my != lastMy;
        lastMx = mx;
        lastMy = my;
        int hover = -1;
        for (int i = 0; i < n; i++) if (UI.hit(compCardX(i), CARD_Y, cw, CARD_H, mx, my)) hover = i;
        if (hover >= 0 && moved) compSel = hover;

        if (in.wasPressed(KeyEvent.VK_LEFT) || in.wasPressed(KeyEvent.VK_A)) compSel = (compSel + n - 1) % n;
        if (in.wasPressed(KeyEvent.VK_RIGHT) || in.wasPressed(KeyEvent.VK_D)) compSel = (compSel + 1) % n;
        if (in.wasPressed(KeyEvent.VK_ESCAPE)) { open(Screen.HEROES); return Result.NONE; }
        if (in.wasPressed(KeyEvent.VK_ENTER) || in.wasPressed(KeyEvent.VK_SPACE)) return Result.START;
        if (in.wasClicked()) {
            if (hover >= 0) compSel = hover;
            else if (UI.hit((W - START_W) / 2, START_Y, START_W, START_H, mx, my)) return Result.START;
        }
        return Result.NONE;
    }

    // ------------------------------------------------------------ pengaturan tombol

    private static Keys.Action actionAt(int r) { return Keys.Action.values()[r]; }
    private static int slotX(int s) { return SLOT_X + s * (SLOT_W + SLOT_GAP); }
    private static int slotY(int r) { return SET_Y + r * SET_ROW_H; }
    private static final int BTN_Y = 440, BTN_W = 200, BTN_H = 44;

    private void updateSettings(Input in) {
        int rows = Keys.Action.values().length;
        int mx = in.getMouseX(), my = in.getMouseY();
        boolean moved = mx != lastMx || my != lastMy;
        lastMx = mx;
        lastMy = my;

        int hRow = -1, hSlot = 0;
        for (int r = 0; r < rows; r++) {
            for (int s = 0; s < Keys.SLOTS; s++) {
                if (UI.hit(slotX(s), slotY(r), SLOT_W, SLOT_H, mx, my)) { hRow = r; hSlot = s; }
            }
        }
        if (UI.hit(W / 2 - BTN_W - 10, BTN_Y, BTN_W, BTN_H, mx, my)) hRow = rows;      // reset
        if (UI.hit(W / 2 + 10, BTN_Y, BTN_W, BTN_H, mx, my)) hRow = rows + 1;          // kembali

        // ----- menunggu tombol baru
        if (capturing) {
            int k = in.pressedKey();
            if (in.wasClicked()) { capturing = false; return; }
            if (k >= 0) {
                capturing = false;
                if (k != KeyEvent.VK_ESCAPE) {
                    String moved2 = Keys.set(actionAt(row), slot, k);
                    msg = moved2 == null ? "Tombol diganti: " + Keys.keyName(k)
                            : Keys.keyName(k) + " dipindah dari \"" + moved2 + "\"";
                    msgT = 3.5;
                }
            }
            return;
        }

        if (moved && hRow >= 0) {
            row = hRow;
            if (row < rows) slot = hSlot;
        }

        // ----- navigasi keyboard
        if (in.wasPressed(KeyEvent.VK_UP) || in.wasPressed(KeyEvent.VK_W)) row = Math.max(0, row >= rows ? rows - 1 : row - 1);
        if (in.wasPressed(KeyEvent.VK_DOWN) || in.wasPressed(KeyEvent.VK_S)) row = row >= rows - 1 ? Math.max(row, rows) : row + 1;
        if (in.wasPressed(KeyEvent.VK_LEFT) || in.wasPressed(KeyEvent.VK_A)) { if (row < rows) slot = 0; else row = rows; }
        if (in.wasPressed(KeyEvent.VK_RIGHT) || in.wasPressed(KeyEvent.VK_D)) { if (row < rows) slot = 1; else row = rows + 1; }
        if (in.wasPressed(KeyEvent.VK_ESCAPE)) { open(Screen.MAIN); return; }
        if ((in.wasPressed(KeyEvent.VK_DELETE) || in.wasPressed(KeyEvent.VK_BACK_SPACE)) && row < rows) {
            Keys.clear(actionAt(row), slot);
            msg = "Slot dikosongkan";
            msgT = 2;
        }

        boolean activate = in.wasPressed(KeyEvent.VK_ENTER) || in.wasPressed(KeyEvent.VK_SPACE);
        if (in.wasClicked() && hRow >= 0) {
            row = hRow;
            if (row < rows) slot = hSlot;
            activate = true;
        }
        if (activate) {
            if (row < rows) {
                capturing = true;
            } else if (row == rows) {
                Keys.reset();
                msg = "Semua tombol dikembalikan ke bawaan";
                msgT = 3;
            } else {
                open(Screen.MAIN);
            }
        }
    }

    // ------------------------------------------------------------ credit

    private void updateCredits(Input in) {
        if (in.wasPressed(KeyEvent.VK_ESCAPE) || in.wasPressed(KeyEvent.VK_ENTER) || in.wasPressed(KeyEvent.VK_SPACE)
                || (in.wasClicked() && UI.hit(W / 2 - 100, 470, 200, 44, in.getMouseX(), in.getMouseY()))) {
            open(Screen.MAIN);
        }
    }

    // ============================================================ gambar

    public void draw(Graphics2D g) {
        double cam = W / 2.0 + Math.sin(t * 0.25) * 220;
        bg.drawBack(g, cam);
        bg.drawFront(g, cam);
        g.setColor(new Color(0, 0, 0, 120));
        g.fillRect(0, 0, W, H);
        switch (screen) {
            case MAIN:     drawMain(g); break;
            case HEROES:   drawHeroes(g); break;
            case COMPANIONS: drawCompanions(g); break;
            case SETTINGS: drawSettings(g); break;
            default:       drawCredits(g); break;
        }
    }

    private void drawMain(Graphics2D g) {
        UI.centered(g, "Wave", W / 2, 112, 64, true, UI.GOLD);
        UI.centered(g, "Slayer", W / 2, 170, 40, true, new Color(255, 120, 130));
        mainList.draw(g);
        UI.centered(g, "Panah / W-S = pilih   |   Enter = buka   |   atau pakai mouse", W / 2, H - 22, 13, false, new Color(255, 255, 255, 190));
    }

    private void drawHeroes(Graphics2D g) {
        List<HeroDef> heroes = GameData.HEROES;
        UI.centered(g, "PILIH HERO", W / 2, 58, 34, true, UI.GOLD);

        for (int i = 0; i < heroes.size(); i++) {
            HeroDef h = heroes.get(i);
            boolean sel = i == heroSel;
            int x = cardX(i), y = CARD_Y;
            g.setColor(sel ? new Color(40, 34, 14, 225) : new Color(12, 14, 28, 205));
            g.fillRoundRect(x, y, CARD_W, CARD_H, 18, 18);
            g.setColor(sel ? UI.GOLD : new Color(255, 255, 255, 60));
            g.drawRoundRect(x, y, CARD_W, CARD_H, 18, 18);
            if (sel) g.drawRoundRect(x + 1, y + 1, CARD_W - 2, CARD_H - 2, 17, 17);

            // sprite hero (animasi idle)
            Animation a = previews[i];
            int feetY = y + CARD_H - 56;
            if (a != null) {
                Color gc = h.glow != null ? h.glow : (sel ? new Color(255, 220, 120) : new Color(150, 170, 255));
                Draw.glow(g, x + CARD_W / 2.0, feetY - 50, 150, 100, gc, h.glow != null ? 90 : (sel ? 70 : 35));
                Draw.anchored(g, a.frame(), x + CARD_W / 2.0, feetY, h.anchorX, h.anchorY, h.scale * 1.35, h.facesRight ? false : true);
            } else {
                g.setColor(new Color(70, 130, 230));
                g.fillRoundRect(x + CARD_W / 2 - 22, feetY - 90, 44, 90, 14, 14);
            }
            UI.centered(g, h.name, x + CARD_W / 2, y + CARD_H - 30, 14, true, sel ? UI.GOLD : Color.WHITE);
            UI.centered(g, h.role, x + CARD_W / 2, y + CARD_H - 12, 12, false, sel ? Color.WHITE : new Color(255, 255, 255, 170));
        }

        // ----- detail hero terpilih
        HeroDef h = heroes.get(heroSel);
        int py = CARD_Y + CARD_H + 14;
        UI.panel(g, 40, py, W - 80, 168);

        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        UI.text(g, h.name, 60, py + 28, 22, true, UI.GOLD);
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        int ty = py + 50;
        for (String line : UI.wrap(g, h.description, 300)) {
            UI.text(g, line, 60, ty, 13, false, Color.WHITE);
            ty += 17;
        }

        // skill
        SkillDef s = h.skill;
        if (s != null) {
            int sx = 390;
            UI.text(g, "SKILL: " + s.name, sx, py + 28, 16, true, UI.SKY);
            g.setFont(new Font("SansSerif", Font.PLAIN, 13));
            int sy = py + 50;
            for (String line : UI.wrap(g, s.description, 230)) {
                UI.text(g, line, sx, sy, 13, false, Color.WHITE);
                sy += 17;
            }
            UI.text(g, "Cooldown " + trim(s.cooldown) + " detik  -  tombol " + Keys.keyName(Keys.get(Keys.Action.SKILL, 0)),
                    sx, py + 148, 13, true, new Color(255, 200, 120));
        }

        // statistik
        int bx = 650, bw = 200;
        statBar(g, bx, py + 22, bw, "HP", String.valueOf(h.maxHp), h.maxHp / maxHp, new Color(90, 210, 100));
        statBar(g, bx, py + 54, bw, "Kecepatan", String.valueOf((int) h.speed), h.speed / maxSpeed, new Color(90, 170, 240));
        statBar(g, bx, py + 86, bw, "Damage", String.valueOf(Math.round(h.avgDamage())), h.avgDamage() / maxDmg, new Color(240, 90, 90));
        statBar(g, bx, py + 118, bw, "Kec. serang", "x" + trim(h.attackSpeed), h.attackSpeed / maxAs, new Color(240, 190, 80));
        if (h.armor > 0) UI.text(g, "Armor " + Math.round(h.armor * 100) + "%", bx, py + 160, 12, true, new Color(180, 200, 255));

        UI.button(g, (W - START_W) / 2, START_Y, START_W, START_H, CompanionData.LIST.isEmpty() ? "MULAI" : "LANJUT", true);
        UI.text(g, "Esc = kembali", 24, H - 14, 12, false, new Color(255, 255, 255, 180));
        UI.text(g, "Kiri / Kanan = ganti hero", W - 190, H - 14, 12, false, new Color(255, 255, 255, 180));
    }

    private void drawCompanions(Graphics2D g) {
        List<CompanionDef> comps = CompanionData.LIST;
        int n = compCount(), cw = compCardW();
        UI.centered(g, "PILIH COMPANION", W / 2, 58, 34, true, UI.GOLD);

        for (int i = 0; i < n; i++) {
            boolean sel = i == compSel;
            int x = compCardX(i), y = CARD_Y;
            g.setColor(sel ? new Color(40, 34, 14, 225) : new Color(12, 14, 28, 205));
            g.fillRoundRect(x, y, cw, CARD_H, 18, 18);
            g.setColor(sel ? UI.GOLD : new Color(255, 255, 255, 60));
            g.drawRoundRect(x, y, cw, CARD_H, 18, 18);
            if (sel) g.drawRoundRect(x + 1, y + 1, cw - 2, CARD_H - 2, 17, 17);

            int feetY = y + CARD_H - 56;
            String title, sub;
            if (i == 0) {
                title = "Tanpa";
                sub = "Main sendiri";
                UI.centered(g, "-", x + cw / 2, feetY - 20, 54, true, new Color(255, 255, 255, sel ? 220 : 110));
            } else {
                CompanionDef c = comps.get(i - 1);
                title = c.name;
                sub = c.damage + " dmg / " + String.format("%.1f", c.cooldown + 0.9) + " dtk";
                Animation a = compPreviews[i - 1];
                if (a != null) {
                    Draw.glow(g, x + cw / 2.0, feetY - 25, 140, 70, c.glow != null ? c.glow : new Color(150, 170, 255), sel ? 90 : 50);
                    Draw.anchored(g, a.frame(), x + cw / 2.0, feetY, c.idleAx, c.idleAy, c.scale * 1.5, !c.facesRight);
                } else {
                    g.setColor(new Color(40, 40, 52));
                    g.fillOval(x + cw / 2 - 40, feetY - 50, 80, 50);
                }
            }
            UI.centered(g, title, x + cw / 2, y + CARD_H - 30, 14, true, sel ? UI.GOLD : Color.WHITE);
            UI.centered(g, sub, x + cw / 2, y + CARD_H - 12, 12, false, sel ? Color.WHITE : new Color(255, 255, 255, 170));
        }

        // ----- detail companion terpilih
        int py = CARD_Y + CARD_H + 14;
        UI.panel(g, 40, py, W - 80, 168);
        if (compSel == 0) {
            UI.text(g, "Tanpa companion", 60, py + 28, 22, true, UI.GOLD);
            g.setFont(new Font("SansSerif", Font.PLAIN, 13));
            int ty = py + 50;
            for (String line : UI.wrap(g, "Bermain sendirian, tanpa hewan pendamping.", 400)) {
                UI.text(g, line, 60, ty, 13, false, Color.WHITE);
                ty += 17;
            }
        } else {
            CompanionDef c = comps.get(compSel - 1);
            UI.text(g, c.name, 60, py + 28, 22, true, UI.GOLD);
            g.setFont(new Font("SansSerif", Font.PLAIN, 13));
            int ty = py + 50;
            for (String line : UI.wrap(g, c.description, 440)) {
                UI.text(g, line, 60, ty, 13, false, Color.WHITE);
                ty += 17;
            }
            UI.text(g, "Serangan: sinar lurus, menembus semua musuh di depannya.", 60, py + 148, 13, true, new Color(255, 200, 120));

            int bx = 650, bw = 200;
            statBar(g, bx, py + 22, bw, "Damage", String.valueOf(c.damage), c.damage / maxCompDmg, new Color(240, 90, 90));
            double rate = 1.0 / (c.cooldown + 0.9);
            statBar(g, bx, py + 54, bw, "Kec. tembak", String.format("%.2f/dtk", rate), rate / maxCompRate, new Color(240, 190, 80));
            statBar(g, bx, py + 86, bw, "Jangkauan", String.valueOf((int) c.reach), c.reach / maxCompReach, new Color(90, 170, 240));
        }

        UI.button(g, (W - START_W) / 2, START_Y, START_W, START_H, "MULAI", true);
        UI.text(g, "Esc = kembali", 24, H - 14, 12, false, new Color(255, 255, 255, 180));
        UI.text(g, "Kiri / Kanan = ganti companion", W - 220, H - 14, 12, false, new Color(255, 255, 255, 180));
    }

    private void statBar(Graphics2D g, int x, int y, int w, String label, String value, double ratio, Color c) {
        UI.text(g, label, x, y, 12, true, Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        int vw = g.getFontMetrics().stringWidth(value);
        UI.text(g, value, x + w - vw, y, 12, true, Color.WHITE);
        UI.bar(g, x, y + 5, w, 9, ratio, c);
    }

    private static String trim(double v) {
        return v == Math.floor(v) ? String.valueOf((int) v) : String.format("%.2f", v);
    }

    private void drawSettings(Graphics2D g) {
        int rows = Keys.Action.values().length;
        UI.centered(g, "PENGATURAN TOMBOL", W / 2, 56, 32, true, UI.GOLD);
        UI.centered(g, "Pilih slot lalu tekan Enter / klik, kemudian tekan tombol baru. Tiap aksi punya 2 slot.", W / 2, 84, 13, false, new Color(255, 255, 255, 200));
        UI.panel(g, 150, SET_Y - 14, W - 300, rows * SET_ROW_H + 8);

        for (int r = 0; r < rows; r++) {
            UI.text(g, Keys.Action.values()[r].label, 190, slotY(r) + 27, 18, true, Color.WHITE);
            for (int s = 0; s < Keys.SLOTS; s++) {
                boolean cursor = row == r && slot == s;
                String label = Keys.keyName(Keys.get(actionAt(r), s));
                if (cursor && capturing) label = "Tekan tombol...";
                int x = slotX(s), y = slotY(r);
                g.setColor(cursor ? (capturing ? new Color(255, 170, 60, 235) : new Color(255, 235, 120, 235)) : new Color(24, 28, 50, 220));
                g.fillRoundRect(x, y, SLOT_W, SLOT_H, 12, 12);
                g.setColor(cursor ? Color.WHITE : new Color(255, 255, 255, 80));
                g.drawRoundRect(x, y, SLOT_W, SLOT_H, 12, 12);
                g.setFont(new Font("SansSerif", Font.BOLD, 16));
                int tw = g.getFontMetrics().stringWidth(label);
                g.setColor(cursor ? new Color(30, 24, 10) : Color.WHITE);
                g.drawString(label, x + (SLOT_W - tw) / 2, y + 26);
            }
        }
        UI.text(g, "Serang juga bisa dengan klik kiri mouse.", 190, SET_Y + rows * SET_ROW_H + 8, 12, false, new Color(255, 255, 255, 170));

        UI.button(g, W / 2 - BTN_W - 10, BTN_Y, BTN_W, BTN_H, "RESET BAWAAN", row == rows);
        UI.button(g, W / 2 + 10, BTN_Y, BTN_W, BTN_H, "KEMBALI", row == rows + 1);

        if (msgT > 0 && !msg.isEmpty()) UI.centered(g, msg, W / 2, BTN_Y + BTN_H + 26, 15, true, new Color(150, 240, 170));
        UI.text(g, "Panah = pindah | Enter = ganti | Del = kosongkan | Esc = kembali", 24, H - 14, 12, false, new Color(255, 255, 255, 180));
    }

    private void drawCredits(Graphics2D g) {
        String[] lines = GameData.CREDITS;
        UI.panel(g, 120, 40, W - 240, 410);
        int y = 82;
        for (String line : lines) {
            if (line.startsWith("# ")) {
                y += 8;
                UI.centered(g, line.substring(2), W / 2, y, 22, true, UI.GOLD);
                y += 10;
            } else {
                UI.centered(g, line, W / 2, y, 14, false, Color.WHITE);
            }
            y += 22;
        }
        UI.button(g, W / 2 - 100, 470, 200, 44, "KEMBALI", true);
    }
}
