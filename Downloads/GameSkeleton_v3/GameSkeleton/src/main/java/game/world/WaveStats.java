package game.world;

import java.util.ArrayList;
import java.util.List;

/** Atribut musuh pada satu wave. Dihitung di WaveData. */
public final class WaveStats {
    public double hpMult = 1;        // pengali HP
    public double damageMult = 1;    // pengali damage
    public double speedMult = 1;     // pengali kecepatan jalan
    public double attackSpeed = 1;   // pengali kecepatan serang (animasi & cooldown)
    public double critChance = 0;    // peluang critical (0..1)
    public double critMult = 1.5;    // pengali damage saat critical
    public double regenPct = 0;      // regen HP per detik, sebagai bagian dari HP maksimal (0.01 = 1%/detik)
    public double armor = 0;         // pengurangan damage dari serangan MC (0..1)

    private static String x(double v) { return "x" + String.format("%.2f", v); }

    /** Daftar teks atribut untuk ditampilkan. Atribut yang baru muncul diberi tanda NEW. */
    public List<String> lines(WaveStats prev) {
        List<String> l = new ArrayList<String>();
        l.add("HP " + x(hpMult));
        l.add("Damage " + x(damageMult));
        l.add("Attack speed " + x(attackSpeed));
        l.add("Movement speed " + x(speedMult));
        if (critChance > 0) l.add("Critical " + Math.round(critChance * 100) + "% (" + x(critMult) + ")"
                + (prev == null || prev.critChance <= 0 ? "  NEW" : ""));
        if (regenPct > 0) l.add("Regen " + String.format("%.1f", regenPct * 100) + "% HP/detik"
                + (prev == null || prev.regenPct <= 0 ? "  NEW" : ""));
        if (armor > 0) l.add("Armor " + Math.round(armor * 100) + "%"
                + (prev == null || prev.armor <= 0 ? "  NEW" : ""));
        return l;
    }

    /** Ringkasan satu baris untuk HUD. */
    public String summary() {
        StringBuilder sb = new StringBuilder();
        sb.append("HP ").append(x(hpMult)).append("  DMG ").append(x(damageMult)).append("  ATK ").append(x(attackSpeed));
        if (critChance > 0) sb.append("  CRIT ").append(Math.round(critChance * 100)).append('%');
        if (regenPct > 0) sb.append("  REGEN ").append(String.format("%.1f", regenPct * 100)).append('%');
        if (armor > 0) sb.append("  ARMOR ").append(Math.round(armor * 100)).append('%');
        return sb.toString();
    }
}
