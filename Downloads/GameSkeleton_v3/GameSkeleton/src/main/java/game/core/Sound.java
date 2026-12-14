package game.core;

import game.Settings;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineListener;

/** Pemutar suara WAV dari assets/sound/. Diam saja kalau file/audio tidak tersedia. */
public final class Sound {
    private Sound() {}

    private static final Map<String, byte[]> cache = new HashMap<String, byte[]>();
    private static Clip music;

    private static byte[] load(String name) {
        if (cache.containsKey(name)) return cache.get(name);
        byte[] data = null;
        InputStream in = Sound.class.getResourceAsStream("/assets/sound/" + name + ".wav");
        if (in != null) {
            try {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                data = out.toByteArray();
            } catch (IOException e) {
                data = null;
            } finally {
                try { in.close(); } catch (IOException ignored) { }
            }
        }
        cache.put(name, data);
        return data;
    }

    /** Mainkan efek suara sekali, mis. Sound.play("hit"). */
    public static void play(String name) {
        if (!Settings.SOUND_ON) return;
        byte[] data = load(name);
        if (data == null) return;
        try {
            AudioInputStream ais = AudioSystem.getAudioInputStream(new ByteArrayInputStream(data));
            final Clip clip = AudioSystem.getClip();
            clip.open(ais);
            clip.addLineListener(new LineListener() {
                @Override public void update(LineEvent ev) {
                    if (ev.getType() == LineEvent.Type.STOP) clip.close();
                }
            });
            clip.start();
        } catch (Exception ignored) {
            // tidak ada perangkat audio / format tidak didukung -> abaikan
        }
    }

    /** Musik latar berulang-ulang (assets/sound/<name>.wav). */
    public static void playMusic(String name) {
        stopMusic();
        if (!Settings.SOUND_ON) return;
        byte[] data = load(name);
        if (data == null) return;
        try {
            AudioInputStream ais = AudioSystem.getAudioInputStream(new ByteArrayInputStream(data));
            music = AudioSystem.getClip();
            music.open(ais);
            music.loop(Clip.LOOP_CONTINUOUSLY);
        } catch (Exception ignored) {
            music = null;
        }
    }

    public static void stopMusic() {
        if (music != null) {
            try { music.stop(); music.close(); } catch (Exception ignored) { }
            music = null;
        }
    }
}
