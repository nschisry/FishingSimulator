package screen;

import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

import java.net.URL;
import java.util.HashMap;

/**
 * เล่นเสียงประกอบและเพลงพื้นหลัง
 *
 * - เสียงประกอบสั้น ๆ ใช้ AudioClip
 * - เพลงพื้นหลังใช้ MediaPlayer เพราะปรับความดังได้ทันทีระหว่างเล่น
 *
 * ไฟล์เสียงอยู่ใน src/main/resources/sounds/
 * ถ้าหาไฟล์ไม่เจอหรือเครื่องเล่นเสียงไม่ได้ เกมยังเล่นต่อได้ตามปกติ (แค่ไม่มีเสียง)
 */
public final class SoundManager {

    private static final HashMap<String, AudioClip> clips = new HashMap<>();

    // ค่าเริ่มต้น: เปิดเสียง, เพลง 20%, เสียงประกอบ 70%
    private static boolean enabled = true;
    private static double musicVolume = 0.2;
    private static double effectVolume = 0.7;

    private static MediaPlayer music;

    // เสียงฝน (วนเล่นตอนฝนตก)
    private static MediaPlayer rain;
    private static boolean rainWanted = false;

    private SoundManager() {
        // ใช้ผ่านเมธอด static เท่านั้น
    }

    // =================================
    // เสียงประกอบ
    // =================================

    /** เล่นเสียงประกอบ เช่น play("splash") จะเล่นไฟล์ sounds/splash.wav */
    public static void play(String name) {
        if (!enabled || effectVolume <= 0) {
            return;
        }

        AudioClip clip = loadClip(name);
        if (clip != null) {
            clip.play(effectVolume);
        }
    }

    /** โหลดไฟล์เสียงครั้งแรกแล้วเก็บไว้ใน HashMap ครั้งต่อไปไม่ต้องโหลดใหม่ */
    private static AudioClip loadClip(String name) {
        if (clips.containsKey(name)) {
            return clips.get(name);
        }

        AudioClip clip = null;

        try {
            URL url = SoundManager.class.getResource("/sounds/" + name + ".wav");
            if (url != null) {
                clip = new AudioClip(url.toExternalForm());
            }
        } catch (Exception e) {
            System.out.println("Cannot load sound: " + name);
        }

        clips.put(name, clip);
        return clip;
    }

    // =================================
    // เพลงพื้นหลัง
    // =================================

    /** เล่นเพลงพื้นหลังวนไปเรื่อย ๆ */
    public static void startMusic() {
        if (!enabled) {
            return;
        }

        if (music == null) {
            music = loadLoop("music");
            if (music == null) {
                return;
            }
        }

        music.setVolume(musicVolume);
        music.play();
    }

    public static void stopMusic() {
        if (music != null) {
            music.pause();
        }
    }

    // =================================
    // เสียงฝน
    // =================================

    /** เปิด/ปิดเสียงฝน */
    public static void setRain(boolean on) {
        rainWanted = on;

        if (!on || !enabled) {
            if (rain != null) {
                rain.pause();
            }
            return;
        }

        if (rain == null) {
            rain = loadLoop("rain");
            if (rain == null) {
                return;
            }
        }

        rain.setVolume(effectVolume * 0.6);
        rain.play();
    }

    /** โหลดไฟล์เสียงที่จะเล่นวนไปเรื่อย ๆ (เพลง เสียงฝน) */
    private static MediaPlayer loadLoop(String name) {
        try {
            URL url = SoundManager.class.getResource("/sounds/" + name + ".wav");
            if (url == null) {
                return null;
            }

            MediaPlayer player = new MediaPlayer(new Media(url.toExternalForm()));
            player.setCycleCount(MediaPlayer.INDEFINITE);
            return player;

        } catch (Exception e) {
            System.out.println("Cannot load sound: " + name);
            return null;
        }
    }

    // =================================
    // การตั้งค่า
    // =================================

    public static boolean isEnabled() {
        return enabled;
    }

    /** เปิด/ปิดเสียงทั้งหมด */
    public static void setEnabled(boolean on) {
        enabled = on;

        if (on) {
            startMusic();
        } else {
            stopMusic();
        }

        // เสียงฝน: เปิดใหม่ถ้าฝนยังตกอยู่
        setRain(rainWanted);
    }

    public static double getMusicVolume() {
        return musicVolume;
    }

    /** ความดังเพลง 0.0 (เงียบ) ถึง 1.0 (ดังสุด) เปลี่ยนทันทีระหว่างเล่น */
    public static void setMusicVolume(double volume) {
        musicVolume = Math.max(0, Math.min(1, volume));

        if (music != null) {
            music.setVolume(musicVolume);
        }
    }

    public static double getEffectVolume() {
        return effectVolume;
    }

    /** ความดังเสียงประกอบ 0.0 ถึง 1.0 */
    public static void setEffectVolume(double volume) {
        effectVolume = Math.max(0, Math.min(1, volume));

        if (rain != null) {
            rain.setVolume(effectVolume * 0.6);
        }
    }
}
