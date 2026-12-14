package game;

import game.core.Draw;
import game.core.Input;
import game.core.Keys;
import game.core.Sound;
import game.entity.HeroDef;
import game.entity.Mob;
import game.entity.SkillDef;
import game.ui.ButtonList;
import game.ui.Menus;
import game.ui.UI;
import game.world.MapDef;
import game.world.WaveData;
import game.world.WaveStats;
import game.world.World;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.Timer;


public final class GamePanel extends JPanel implements ActionListener {
    private enum State { MENU, PLAYING, PAUSED, GAME_OVER }

    private static final int W = Settings.WIDTH, H = Settings.HEIGHT;
    private static final Color GOLD = new Color(255, 235, 120);

    private final Input input = new Input();
    private final Timer timer = new Timer(1000 / Settings.FPS, this);
    private long lastTime = System.nanoTime();
    private State state = State.MENU;
    private final Menus menus = new Menus();
    private World world;
    private HeroDef hero;
    private int companionIdx = -1; 
    private double overTimer;

    private final ButtonList pauseList = new ButtonList(W / 2, 250, 280, 46, 14, "LANJUTKAN", "MENU UTAMA");
    private ButtonList overList = new ButtonList(W / 2, 330, 280, 46, 12, "MAIN LAGI", "PILIH HERO", "MENU UTAMA");
    private boolean overHasSave;

    public GamePanel() {
        setPreferredSize(new Dimension(W, H));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(input);
        addMouseListener(input);
        addMouseMotionListener(input);
        addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) { input.reset(); }
        });
    }

    public void start() {
        lastTime = System.nanoTime();
        timer.start();
    }

    private void startGame(int heroIndex, int compIndex) {
        hero = GameData.HEROES.get(heroIndex);
        companionIdx = compIndex;
        world = new World(input, hero, CompanionData.get(compIndex));
        overTimer = 0;
        state = State.PLAYING;
        Sound.playMusic("bgm");
    }

   
    private boolean continueGame() {
        SaveGame.Data d = SaveGame.load();
        if (d == null) return false;
        HeroDef h = null;
        for (HeroDef x : GameData.HEROES) if (x.id.equals(d.heroId)) h = x;
        MapDef m = null;
        for (MapDef x : GameData.MAPS) if (x.id.equals(d.mapId)) m = x;
        if (h == null || m == null) return false;
        int ci = -1;
        for (int i = 0; i < CompanionData.LIST.size(); i++) if (CompanionData.LIST.get(i).id.equals(d.companionId)) ci = i;
        hero = h;
        companionIdx = ci;
        world = new World(input, hero, CompanionData.get(ci), m, Math.max(1, d.wave));
        world.restore(d.hp, d.score, d.kills);
        overTimer = 0;
        state = State.PLAYING;
        Sound.playMusic("bgm");
        return true;
    }

    private void toMenu(Menus.Screen screen) {
        Sound.stopMusic();
        state = State.MENU;
        menus.open(screen);
    }

    
    @Override
    public void actionPerformed(ActionEvent e) {
        long now = System.nanoTime();
        double dt = Math.min((now - lastTime) / 1e9, 0.05);
        lastTime = now;
        update(dt);
        input.endFrame();
        repaint();
    }

    private void update(double dt) {
        switch (state) {
            case MENU: {
                Menus.Result r = menus.update(input, dt);
                if (r == Menus.Result.START) startGame(menus.selectedHero(), menus.selectedCompanion());
                else if (r == Menus.Result.CONTINUE) continueGame();
                else if (r == Menus.Result.QUIT) System.exit(0);
                break;
            }
            case PLAYING:
                if (Keys.wasPressed(input, Keys.Action.PAUSE)) {
                    pauseList.select(0);
                    state = State.PAUSED;
                    break;
                }
                world.update(dt);
                if (!world.player.alive) {
                    overTimer += dt;
                    if (overTimer > 1.6) {
                        state = State.GAME_OVER;
                        overHasSave = SaveGame.exists();
                        overList = overHasSave
                                ? new ButtonList(W / 2, 300, 280, 46, 10, "MAIN LAGI", "LANJUTKAN SAVE", "PILIH HERO", "MENU UTAMA")
                                : new ButtonList(W / 2, 330, 280, 46, 12, "MAIN LAGI", "PILIH HERO", "MENU UTAMA");
                        overList.select(0);
                        Sound.stopMusic();
                    }
                }
                break;
            case PAUSED: {
                int r = pauseList.update(input);
                if (Keys.wasPressed(input, Keys.Action.PAUSE) || r == 0) state = State.PLAYING;
                else if (r == 1) toMenu(Menus.Screen.MAIN);
                break;
            }
            case GAME_OVER: {
                world.updateIdle(dt);
                int r = overList.update(input);
                if (r >= 0 && overHasSave) {
                    if (r == 1) {
                        if (!continueGame()) { 
                            overHasSave = false;
                            overList = new ButtonList(W / 2, 330, 280, 46, 12, "MAIN LAGI", "PILIH HERO", "MENU UTAMA");
                        }
                        break;
                    }
                    if (r > 1) r--; 
                }
                if (r == 0) startGame(GameDataIndex(hero), companionIdx);
                else if (r == 1) toMenu(Menus.Screen.HEROES);
                else if (r == 2) toMenu(Menus.Screen.MAIN);
                break;
            }
        }
    }

    private static int GameDataIndex(HeroDef h) {
        int i = GameData.HEROES.indexOf(h);
        return i < 0 ? 0 : i;
    }

    // ------------------------------------------------------------ gambar
    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, Settings.PIXEL_ART
                ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
                : RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        if (state == State.MENU) {
            menus.draw(g);
            g.dispose();
            return;
        }

        Graphics2D wg = (Graphics2D) g.create();
        wg.translate(world.fx.shakeX(), world.fx.shakeY());
        world.draw(wg);
        wg.dispose();

        int cx = W / 2, cy = H / 2;
        boolean cut = world.inCutscene();            // saat cutscene: HUD & banner wave disembunyikan
        if (!cut) drawHud(g);
        switch (state) {
            case PLAYING:
                if (!cut) {
                    drawWaveOverlay(g);
                    drawBossBar(g);
                    drawTravelHint(g);
                }
                break;
            case PAUSED:
                g.setColor(new Color(0, 0, 0, 150));
                g.fillRect(0, 0, W, H);
                UI.centered(g, "PAUSE", cx, 200, 48, true, Color.WHITE);
                pauseList.draw(g);
                break;
            case GAME_OVER:
                g.setColor(new Color(0, 0, 0, 175));
                g.fillRect(0, 0, W, H);
                UI.centered(g, "GAME OVER", cx, 150, 56, true, new Color(255, 90, 90));
                UI.centered(g, hero.name + "  -  wave " + world.wave + "  |  skor " + world.score + "  |  musuh dikalahkan " + world.kills,
                        cx, 200, 18, true, Color.WHITE);
                overList.draw(g);
                break;
            default:
                break;
        }
        if (world.fade > 0) {
            g.setColor(new Color(0, 0, 0, (int) (255 * Math.min(1.0, world.fade))));
            g.fillRect(0, 0, W, H);
        }
        g.dispose();
    }

    private void drawBossBar(Graphics2D g) {
        Mob boss = world.boss();
        if (boss == null) return;
        int bw = 420, bh = 16, bx = (W - bw) / 2, by = H - 44;
        double ratio = Math.max(0, boss.hp) / (double) boss.maxHp;
        UI.centered(g, "BOSS  -  " + world.map.bossName, W / 2, by - 8, 15, true, new Color(255, 120, 130));
        g.setColor(new Color(0, 0, 0, 190));
        g.fillRoundRect(bx - 3, by - 3, bw + 6, bh + 6, 10, 10);
        g.setColor(new Color(215, 45, 70));
        g.fillRoundRect(bx, by, (int) (bw * ratio), bh, 8, 8);
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        g.setColor(Color.WHITE);
        String t = Math.max(0, boss.hp) + " / " + boss.maxHp;
        g.drawString(t, bx + (bw - g.getFontMetrics().stringWidth(t)) / 2, by + 13);
    }

    private void drawTravelHint(Graphics2D g) {
        if (world.phase != World.Phase.TRAVEL) return;
        float blink = (float) (0.55 + 0.45 * Math.sin(System.nanoTime() / 2.5e8));
        UI.centered(g, "MAJU KE KANAN  >>>", W - 190, H / 2 - 20, 26, true, new Color(255, 235, 120, (int) (255 * blink)));
        UI.centered(g, "untuk masuk ke map berikutnya", W - 190, H / 2 + 8, 14, false, new Color(255, 255, 255, 220));
        if (world.savedT > 0) {
            UI.centered(g, "Game tersimpan otomatis", W / 2, 206, 18, true, new Color(150, 240, 170, (int) (255 * Math.min(1.0, world.savedT / 1.0))));
        }
    }

    private void drawHud(Graphics2D g) {
        if (world.hurtFlash > 0) {
            int a = (int) (110 * Math.min(1.0, world.hurtFlash / 0.25));
            g.setColor(new Color(255, 0, 0, a));
            g.fillRect(0, 0, W, H);
        }
        // HP
        int bx = 20, by = 14, bw = 260, bh = 20;
        double ratio = Math.max(0, world.player.hp) / (double) world.player.maxHp;
        g.setColor(new Color(0, 0, 0, 170));
        g.fillRoundRect(bx - 3, by - 3, bw + 6, bh + 6, 10, 10);
        g.setColor(ratio > 0.5 ? new Color(80, 210, 90) : ratio > 0.25 ? new Color(240, 170, 50) : new Color(230, 60, 60));
        g.fillRoundRect(bx, by, (int) (bw * ratio), bh, 8, 8);
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        g.setColor(Color.WHITE);
        g.drawString("HP " + Math.max(0, world.player.hp) + " / " + world.player.maxHp, bx + 8, by + 15);
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        g.setColor(new Color(255, 255, 255, 200));
        g.drawString(world.player.hero.name, bx + bw + 12, by + 15);

        // atribut musuh wave ini (ringkas)
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g.setColor(new Color(255, 255, 255, 220));
        Draw.outlined(g, "Atribut musuh: " + world.waveStats.summary(), bx, by + 44);
        if (Settings.PLAYER_SCALING) { // atribut pemain wave ini (pengali, naik mengikuti musuh)
            WaveStats ps = WaveData.playerStatsFor(world.wave);
            g.setColor(new Color(150, 240, 170));
            Draw.outlined(g, String.format("Atribut kamu: HP x%.2f  DMG x%.2f  SPD x%.2f  ATK x%.2f",
                    ps.hpMult, ps.damageMult, ps.speedMult, ps.attackSpeed), bx, by + 60);
        }

        // wave & skor
        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.setColor(GOLD);
        Draw.rightText(g, "WAVE " + world.wave, W - 20, 32);
        g.setFont(new Font("SansSerif", Font.BOLD, 15));
        g.setColor(Color.WHITE);
        Draw.rightText(g, "Sisa musuh: " + world.enemiesLeft() + " / " + world.totalInWave, W - 20, 54);
        Draw.rightText(g, "SKOR " + world.score, W - 20, 74);

        drawSkillHud(g);
    }

    /** Kotak skill di kiri bawah: nama tombol, cooldown. */
    private void drawSkillHud(Graphics2D g) {
        SkillDef s = world.player.hero.skill;
        if (s == null) return;
        int x = 20, y = H - 92, size = 68;
        double cd = world.player.skillCooldownRatio();
        boolean ready = world.player.skillReady();
        g.setColor(new Color(10, 12, 24, 215));
        g.fillRoundRect(x, y, size, size, 14, 14);
        if (cd > 0) {
            g.setColor(new Color(0, 0, 0, 170));
            g.fillRoundRect(x, y, size, (int) (size * cd), 14, 14);
        }
        g.setColor(ready ? GOLD : new Color(255, 255, 255, 90));
        g.drawRoundRect(x, y, size, size, 14, 14);
        if (ready) g.drawRoundRect(x + 1, y + 1, size - 2, size - 2, 13, 13);

        int code = Keys.get(Keys.Action.SKILL, 0);
        if (code <= 0) code = Keys.get(Keys.Action.SKILL, 1);
        String key = Keys.keyName(code);
        g.setFont(new Font("SansSerif", Font.BOLD, key.length() > 3 ? 14 : 28));
        int kw = g.getFontMetrics().stringWidth(key);
        g.setColor(ready ? GOLD : new Color(255, 255, 255, 160));
        g.drawString(key, x + (size - kw) / 2, y + size / 2 + (key.length() > 3 ? 5 : 10));
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        String status = ready ? "SIAP" : String.format("%.1f dtk", world.player.skillCd);
        int sw = g.getFontMetrics().stringWidth(status);
        g.setColor(ready ? new Color(150, 240, 170) : Color.WHITE);
        g.drawString(status, x + (size - sw) / 2, y + size - 8);
        UI.text(g, s.name, x + size + 10, y + size / 2 + 5, 14, true, new Color(255, 255, 255, 220));
        game.entity.Player pl = world.player;
        if (s.ammo >= 0) { // amunisi meriam
            UI.text(g, "Peluru meriam: " + pl.skillAmmo + " / " + s.ammo, x + size + 10, y + size / 2 + 24, 13, true,
                    pl.skillAmmo > 0 ? new Color(255, 200, 120) : new Color(255, 90, 90));
        }
        if (pl.hero.gun != null) { // amunisi minigun
            UI.text(g, "Peluru minigun: " + pl.gunAmmo + " / " + pl.hero.gunAmmo, x + size + 10, y + size / 2 + 42, 13, true,
                    pl.gunAmmo > 0 ? new Color(255, 230, 140) : new Color(255, 90, 90));
            UI.text(g, "Turret [R]: " + (pl.turretRear ? "BELAKANG" : "DEPAN"), x + size + 10, y + size / 2 + 60, 13, true,
                    new Color(180, 230, 255));
        }
    }

    /** Banner awal wave (atribut musuh) dan layar istirahat antar wave. */
    private void drawWaveOverlay(Graphics2D g) {
        int cx = W / 2;
        if (world.phase == World.Phase.FIGHT && world.bannerTimer > 0) {
            float a = (float) Math.min(1.0, world.bannerTimer / 0.8);
            String boss = world.bossName(world.wave);
            drawPanel(g, cx, 96, "WAVE " + world.wave,
                    boss != null ? "BOSS: " + boss : world.map.name + "  -  " + world.totalInWave + " musuh dari kiri & kanan",
                    world.waveStats.lines(world.prevStats), a);
        } else if (world.phase == World.Phase.BREAK) {
            int next = world.wave + 1;
            WaveStats ns = WaveData.statsFor(next);
            String nb = world.bossName(next);
            drawPanel(g, cx, 190, "WAVE " + next + " dalam " + (int) Math.ceil(Math.max(0, world.breakTimer)) + " detik",
                    nb != null ? "BOSS: " + nb + " - atribut musuh yang naik:" : world.enemyCountFor(next) + " musuh - atribut musuh yang naik:",
                    ns.lines(world.waveStats), 1f);
        }
    }

    private void drawPanel(Graphics2D g, int cx, int top, String title, String sub, List<String> lines, float alpha) {
        int h = 78 + lines.size() * 20;
        int w = 380;
        int a = (int) (170 * alpha);
        g.setColor(new Color(0, 0, 0, a));
        g.fillRoundRect(cx - w / 2, top - 38, w, h, 16, 16);
        g.setFont(new Font("SansSerif", Font.BOLD, 34));
        g.setColor(new Color(255, 235, 120, (int) (255 * alpha)));
        Draw.centerText(g, title, cx, top);
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g.setColor(new Color(255, 255, 255, (int) (230 * alpha)));
        Draw.centerText(g, sub, cx, top + 24);
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        int y = top + 50;
        for (String s : lines) {
            boolean isNew = s.endsWith("NEW");
            g.setColor(isNew ? new Color(255, 160, 60, (int) (255 * alpha)) : new Color(255, 255, 255, (int) (230 * alpha)));
            Draw.centerText(g, s, cx, y);
            y += 20;
        }
    }
}
