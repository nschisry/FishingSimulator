package data;

import model.catchitem.CommonFish;
import model.catchitem.EpicFish;
import model.catchitem.Fish;
import model.catchitem.LegendaryFish;
import model.catchitem.RareFish;
import model.catchitem.UncommonFish;

import java.util.ArrayList;

/**
 * ฐานข้อมูลปลาทั้งหมดในเกม (40 ชนิด: แม่น้ำ 20 + ทะเล 20, แผนที่ละ 5 ระดับ ระดับละ 4 ชนิด)
 * ใช้ร่วมกันทั้งตอนสุ่มปลา สมุดสะสมปลา และตอนโหลดเซฟ
 *
 * ลำดับในรายการ: ปลาแม่น้ำก่อน แล้วปลาทะเล, ในแต่ละระดับเรียงราคาถูก → แพง
 * (สมุดสะสมแสดงตามลำดับนี้ และตู้ปลาโหมดอัตโนมัติเลือกจากท้ายรายการ = ตัวแพงก่อน)
 */
public final class FishData {

    private static final ArrayList<Fish> ALL_FISH = createAllFish();

    // ปลาที่ออกเฉพาะกลางคืน (แม่น้ำ 4 ชนิด, ทะเล 5 ชนิด)
    private static final String[] NIGHT_ONLY_FISH = {
            "Catfish", "Pike", "Sturgeon", "Electric Eel",
            "Moray Eel", "Swordfish", "Oarfish", "Coelacanth", "Ancient Leviathan"
    };

    // ปลาทะเล (ตกได้เฉพาะแผนที่ทะเล) ชนิดที่ไม่อยู่ในรายการนี้เป็นปลาแม่น้ำ
    private static final String[] SEA_FISH = {
            "Sardine", "Mackerel", "Flounder", "Pufferfish",
            "Sea Bass", "Red Snapper", "Barracuda", "Moray Eel",
            "Tuna", "Mahi-Mahi", "Swordfish", "Giant Trevally",
            "Giant Grouper", "Hammerhead Shark", "Oarfish", "Blue Marlin",
            "Sea Dragon", "Coelacanth", "Great White Shark", "Ancient Leviathan"
    };

    // น้ำหนักโอกาสของปลาแต่ละชนิด (ใช้สุ่มชนิดในระดับเดียวกัน ในแผนที่เดียวกัน)
    // แต่ละระดับเรียงจากราคาถูกไปแพง = 40 / 30 / 20 / 10 → ตัวแพงออกยากกว่า
    // CHANCE_FISH[i] คู่กับ CHANCE_WEIGHTS[i]
    private static final String[] CHANCE_FISH = {
            // ---------- แม่น้ำ ----------
            "Bluegill", "Bass", "Carp", "Catfish",                                         // Common
            "Tilapia", "Trout", "Salmon", "Pike",                                          // Uncommon
            "Peacock Bass", "Giant Snakehead", "Muskellunge", "Arapaima",                  // Rare
            "Sturgeon", "Alligator Gar", "Giant Freshwater Stingray", "Mekong Giant Catfish", // Epic
            "Golden Mahseer", "Golden Koi", "Golden Arowana", "Electric Eel",              // Legendary
            // ---------- ทะเล ----------
            "Sardine", "Mackerel", "Flounder", "Pufferfish",                               // Common
            "Sea Bass", "Red Snapper", "Barracuda", "Moray Eel",                           // Uncommon
            "Tuna", "Mahi-Mahi", "Swordfish", "Giant Trevally",                            // Rare
            "Giant Grouper", "Hammerhead Shark", "Oarfish", "Blue Marlin",                 // Epic
            "Sea Dragon", "Coelacanth", "Great White Shark", "Ancient Leviathan"           // Legendary
    };

    private static final int[] CHANCE_WEIGHTS = {
            40, 30, 20, 10,
            40, 30, 20, 10,
            40, 30, 20, 10,
            40, 30, 20, 10,
            40, 30, 20, 10,

            40, 30, 20, 10,
            40, 30, 20, 10,
            40, 30, 20, 10,
            40, 30, 20, 10,
            40, 30, 20, 10
    };

    /** น้ำหนักโอกาสของปลาที่ไม่มีในตาราง */
    private static final int DEFAULT_CHANCE_WEIGHT = 10;

    private FishData() {
        // ใช้ผ่านเมธอด static เท่านั้น
    }

    /** ปลาต้นแบบ (ชื่อ, ราคาพื้นฐาน, น้ำหนักต่ำสุด, น้ำหนักสูงสุด) เรียงราคาถูก → แพงในแต่ละระดับ */
    private static ArrayList<Fish> createAllFish() {
        ArrayList<Fish> list = new ArrayList<>();

        // ========== แม่น้ำ ==========

        // Common
        list.add(new CommonFish("Bluegill", 30, 0.2, 1.5));
        list.add(new CommonFish("Bass", 40, 0.5, 5.0));
        list.add(new CommonFish("Carp", 50, 1.0, 8.0));
        list.add(new CommonFish("Catfish", 60, 1.0, 10.0));

        // Uncommon
        list.add(new UncommonFish("Tilapia", 75, 0.3, 4.0));
        list.add(new UncommonFish("Trout", 80, 0.5, 6.0));
        list.add(new UncommonFish("Salmon", 90, 2.0, 15.0));
        list.add(new UncommonFish("Pike", 110, 2.0, 20.0));

        // Rare
        list.add(new RareFish("Peacock Bass", 160, 1.0, 6.0));
        list.add(new RareFish("Giant Snakehead", 170, 1.0, 15.0));
        list.add(new RareFish("Muskellunge", 190, 3.0, 25.0));
        list.add(new RareFish("Arapaima", 225, 10.0, 200.0));

        // Epic
        list.add(new EpicFish("Sturgeon", 290, 10.0, 100.0));
        list.add(new EpicFish("Alligator Gar", 320, 10.0, 150.0));
        list.add(new EpicFish("Giant Freshwater Stingray", 380, 30.0, 600.0));
        list.add(new EpicFish("Mekong Giant Catfish", 400, 50.0, 300.0));

        // Legendary
        list.add(new LegendaryFish("Golden Mahseer", 700, 5.0, 40.0));   // เดิมชื่อ Golden Fish (0.5–3 kg)
        list.add(new LegendaryFish("Golden Koi", 850, 1.0, 10.0));
        list.add(new LegendaryFish("Golden Arowana", 1200, 2.0, 7.0));
        list.add(new LegendaryFish("Electric Eel", 2000, 5.0, 25.0));

        // ========== ทะเล ==========

        // Common
        list.add(new CommonFish("Sardine", 30, 0.05, 0.2));
        list.add(new CommonFish("Mackerel", 40, 0.3, 2.0));
        list.add(new CommonFish("Flounder", 50, 0.5, 5.0));
        list.add(new CommonFish("Pufferfish", 55, 0.2, 2.0));

        // Uncommon
        list.add(new UncommonFish("Sea Bass", 80, 1.0, 8.0));
        list.add(new UncommonFish("Red Snapper", 85, 1.0, 10.0));
        list.add(new UncommonFish("Barracuda", 100, 2.0, 20.0));
        list.add(new UncommonFish("Moray Eel", 110, 2.0, 30.0));

        // Rare
        list.add(new RareFish("Tuna", 150, 5.0, 50.0));
        list.add(new RareFish("Mahi-Mahi", 165, 3.0, 20.0));
        list.add(new RareFish("Swordfish", 180, 10.0, 100.0));
        list.add(new RareFish("Giant Trevally", 200, 5.0, 60.0));

        // Epic
        list.add(new EpicFish("Giant Grouper", 360, 20.0, 300.0));
        list.add(new EpicFish("Hammerhead Shark", 400, 50.0, 400.0));
        list.add(new EpicFish("Oarfish", 420, 20.0, 270.0));
        list.add(new EpicFish("Blue Marlin", 435, 20.0, 500.0));

        // Legendary
        list.add(new LegendaryFish("Sea Dragon", 1400, 50.0, 1000.0));
        list.add(new LegendaryFish("Coelacanth", 1600, 30.0, 90.0));
        list.add(new LegendaryFish("Great White Shark", 2000, 300.0, 2000.0));
        list.add(new LegendaryFish("Ancient Leviathan", 2800, 100.0, 2000.0));

        return list;
    }

    /** รายการปลาต้นแบบทั้งหมด (ห้ามแก้ไข ให้ใช้ createFish เพื่อสร้างตัวใหม่) */
    public static ArrayList<Fish> getAllFish() {
        return ALL_FISH;
    }

    public static int getTotalSpecies() {
        return ALL_FISH.size();
    }

    /**
     * ปลาทั้งหมดของแผนที่เดียว (เรียงตามลำดับในฐานข้อมูล)
     *
     * @param sea true = ปลาทะเล, false = ปลาแม่น้ำ
     */
    public static ArrayList<Fish> getFishOfMap(boolean sea) {
        ArrayList<Fish> list = new ArrayList<>();

        for (Fish fish : ALL_FISH) {
            if (isSeaFish(fish.getName()) == sea) {
                list.add(fish);
            }
        }
        return list;
    }

    /** ปลาชนิดนี้ออกเฉพาะกลางคืนหรือไม่ */
    public static boolean isNightOnly(String name) {
        for (String nightFish : NIGHT_ONLY_FISH) {
            if (nightFish.equals(name)) {
                return true;
            }
        }
        return false;
    }

    /** ปลาชนิดนี้เป็นปลาทะเลหรือไม่ (ไม่ใช่ = ปลาแม่น้ำ) */
    public static boolean isSeaFish(String name) {
        for (String seaFish : SEA_FISH) {
            if (seaFish.equals(name)) {
                return true;
            }
        }
        return false;
    }

    /**
     * น้ำหนักโอกาสของปลาชนิดนี้ เทียบกับปลาระดับเดียวกัน
     * (ค่ามาก = ออกบ่อย, ค่าน้อย = ออกยาก)
     *
     * @param name ชื่อปลา
     * @return น้ำหนักโอกาส (ถ้าไม่รู้จักชื่อ คืนค่า 10)
     */
    public static int getChanceWeight(String name) {
        for (int i = 0; i < CHANCE_FISH.length; i++) {
            if (CHANCE_FISH[i].equals(name)) {
                return CHANCE_WEIGHTS[i];
            }
        }
        return DEFAULT_CHANCE_WEIGHT;
    }

    /** สร้างปลาตัวใหม่จากชื่อ (ใช้ตอนโหลดเซฟ) คืนค่า null ถ้าไม่รู้จักชื่อนี้ */
    public static Fish createFish(String name) {
        for (Fish template : ALL_FISH) {
            if (template.getName().equals(name)) {
                return template.copy();
            }
        }
        return null;
    }
}
