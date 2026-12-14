package game;

import game.core.SpriteDef;
import game.entity.CompanionDef;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;


public final class CompanionData {
    private CompanionData() {}

    public static final List<CompanionDef> LIST = new ArrayList<CompanionDef>();

    private static final double IDLE_FPS = 12;
    private static final double RUN_FPS = 20;
  
    private static SpriteDef run() { return new SpriteDef("companion/run", 353, 234, RUN_FPS, true); }
    private static SpriteDef attack() { return new SpriteDef("companion/attack", 791, 221, 22, 24, false); }

    static {
        LIST.add(new CompanionDef("Kyu", "Kyu")
                .description("Hewan gelap yang setia mengikuti hero dan menembakkan sinar menembus semua musuh di depannya.")
                
                .stand(new SpriteDef("companion/idle3", 384, 227, IDLE_FPS, true), 191.5, 146)
              
                .idle(new SpriteDef("companion/idle2", 359, 172, IDLE_FPS, true), 169.5, 109)
                .idle(new SpriteDef("companion/idle1", 387, 201, IDLE_FPS, true), 192.5, 124)
                .run(run(), 166.5, 148)
                .attack(attack(), 133, 143)
                .restAfter(3.0) 
                .beam(30, 0.9, 450) 
                .glow(new Color(150, 230, 255)));
    }

   
    public static CompanionDef get(int i) {
        return i >= 0 && i < LIST.size() ? LIST.get(i) : null;
    }
}
