package data;

import model.catchitem.BossFish;
import model.catchitem.Kraken;
import model.catchitem.OldWhiskers;

import java.util.ArrayList;

/**
 * รายชื่อปลาบอสทั้งหมด (แยกจาก FishData เพราะบอสไม่อยู่ในการสุ่มปลาปกติ)
 * มี Old Whiskers (แม่น้ำ) และ Kraken (ทะเล) — แผนที่บอกชื่อบอสของตัวเองด้วย GameMap.getBossName()
 */
public final class BossData {

    private static final ArrayList<BossFish> ALL_BOSSES = createAllBosses();

    private BossData() {
        // ใช้ผ่านเมธอด static เท่านั้น
    }

    private static ArrayList<BossFish> createAllBosses() {
        ArrayList<BossFish> list = new ArrayList<>();
        list.add(new OldWhiskers());   // แม่น้ำ
        list.add(new Kraken());        // ทะเล
        return list;
    }

    /** บอสต้นแบบทั้งหมด (ห้ามแก้ไข ให้ใช้ createBoss เพื่อสร้างตัวใหม่) */
    public static ArrayList<BossFish> getAllBosses() {
        return ALL_BOSSES;
    }

    /** ชื่อนี้เป็นบอสไหม */
    public static boolean isBoss(String name) {
        for (BossFish boss : ALL_BOSSES) {
            if (boss.getName().equals(name)) {
                return true;
            }
        }
        return false;
    }

    /**
     * สร้างบอสตัวใหม่จากชื่อ
     *
     * @return บอสตัวใหม่ หรือ null ถ้าไม่มีบอสชื่อนี้
     */
    public static BossFish createBoss(String name) {
        for (BossFish boss : ALL_BOSSES) {
            if (boss.getName().equals(name)) {
                return (BossFish) boss.copy();
            }
        }
        return null;
    }
}
