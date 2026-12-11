
package system;

import model.Bait;
import model.catchitem.CatchItem;
import model.catchitem.Fish;
import model.catchitem.JunkItem;
import model.catchitem.TreasureChest;

import data.BossData;
import data.FishData;
import model.catchitem.BossFish;
import model.buff.Buff;
import model.map.GameMap;

import java.util.ArrayList;
import java.util.Random;

/**
 * ระบบสุ่มของที่ติดเบ็ด: หีบสมบัติ ขยะ หรือปลา
 * ระดับความหายากของปลาขึ้นกับคุณภาพเหยื่อ ระยะเหวี่ยง เวลากลางคืน จุดฟองน้ำ และบัฟจากอาหาร
 * ไม่ import JavaFX จึงทดสอบด้วย JUnit ได้
 */
public class FishingSystem {

    /** โอกาสที่ปลาจะเป็นตัวเรืองแสง (1.5% ≈ 1 ใน 67 ตัว) เท่ากันทุกชนิด */
    public static final double SHINY_CHANCE = 0.015;

    /** โอกาสได้หีบสมบัติ (2%) */
    public static final double TREASURE_CHANCE = 0.02;

    /** โอกาสได้หีบสมบัติเมื่อเหวี่ยงลงจุดฟองน้ำ (เพิ่มเป็น 2 เท่า) */
    public static final double HOTSPOT_TREASURE_CHANCE = 0.04;

    private Random random;

    // บัฟจากอาหารที่ผู้เล่นกินอยู่ (ว่าง = ไม่มีบัฟ)
    private ArrayList<Buff> activeBuffs = new ArrayList<>();

    // แผนที่ที่ผู้เล่นอยู่ (null = ไม่กรองแผนที่ สุ่มจากปลาทุกชนิด ใช้ในเทสต์เดิม)
    private GameMap map;

    // รายการปลาต้นแบบทั้งหมดอยู่ใน data/FishData

    public FishingSystem() {
        this(new Random());
    }

    /** ใช้ Random ที่กำหนดเอง (ใช้ตอนทดสอบด้วย seed) */
    public FishingSystem(Random random) {
        this.random = random;
    }

    /**
     * ตั้งบัฟจากอาหารที่ผู้เล่นกินอยู่ (null = ไม่มีบัฟ)
     * บัฟปรับเวลารอปลา โอกาสได้ปลาหายาก และโอกาสได้ขยะ
     */
    public void setActiveBuff(Buff buff) {
        activeBuffs = new ArrayList<>();
        if (buff != null) {
            activeBuffs.add(buff);
        }
    }

    /** ตั้งบัฟหลายตัวพร้อมกัน (กินอาหารหลายอย่าง) ตัวคูณของแต่ละบัฟคูณกัน */
    public void setActiveBuffs(ArrayList<Buff> buffs) {
        activeBuffs = new ArrayList<>(buffs);
    }

    /**
     * ตั้งแผนที่ที่ผู้เล่นอยู่ ปลาที่สุ่มได้จะเป็นปลาของแผนที่นี้เท่านั้น
     * (แม่น้ำได้ปลาแม่น้ำ ทะเลได้ปลาทะเล — แต่ละแผนที่ตัดสินเองด้วย canCatch)
     */
    public void setMap(GameMap map) {
        this.map = map;
    }

    public GameMap getMap() {
        return map;
    }

    // ตัวคูณจากบัฟ (ไม่มีบัฟ = 1.0 ไม่เปลี่ยนอะไร)
    private double getWaitMultiplier() {
        double multiplier = 1.0;
        for (Buff buff : activeBuffs) {
            multiplier *= buff.getWaitMultiplier();
        }
        return multiplier;
    }

    private double getRareMultiplier() {
        double multiplier = 1.0;
        for (Buff buff : activeBuffs) {
            multiplier *= buff.getRareMultiplier();
        }
        return multiplier;
    }

    private double getJunkMultiplier() {
        double multiplier = 1.0;
        for (Buff buff : activeBuffs) {
            multiplier *= buff.getJunkMultiplier();
        }
        return multiplier;
    }

    /**
     * สุ่มปลาที่มากินเหยื่อ
     *
     * @param bait          เหยื่อที่ใช้
     * @param distanceRatio ระยะเหวี่ยง 0.0 - 1.0
     * @param night         ตอนนี้กลางคืนไหม (ปลาบางชนิดออกเฉพาะกลางคืน)
     * @param hotspot       เหวี่ยงลงจุดฟองน้ำไหม (ได้ปลาหายากขึ้น)
     */
    public Fish catchFish(Bait bait, double distanceRatio, boolean night, boolean hotspot) {

        int quality = bait.getQuality();

        // จุดฟองน้ำ: นับเหมือนใช้เหยื่อดีขึ้น 1 ระดับ และเหวี่ยงไกลสุด
        if (hotspot) {
            quality = Math.min(4, quality + 1);
            distanceRatio = 1.0;
        }

        String rarity = randomRarity(quality, distanceRatio);

        ArrayList<Fish> candidates = new ArrayList<>();

        for (Fish fish : FishData.getAllFish()) {
            boolean rightRarity = fish.getRarity().equals(rarity);
            boolean rightTime = night || !FishData.isNightOnly(fish.getName());
            boolean rightMap = (map == null) || map.canCatch(fish.getName());

            if (rightRarity && rightTime && rightMap) {
                candidates.add(fish);
            }
        }

        // กันพลาด: ถ้าระดับนี้ไม่มีปลาในแผนที่นี้เลย ให้สุ่มจากปลาทุกระดับของแผนที่นี้แทน
        if (candidates.isEmpty()) {
            for (Fish fish : FishData.getAllFish()) {
                boolean rightTime = night || !FishData.isNightOnly(fish.getName());
                boolean rightMap = (map == null) || map.canCatch(fish.getName());

                if (rightTime && rightMap) {
                    candidates.add(fish);
                }
            }
        }

        // สุ่มชนิดแบบถ่วงน้ำหนัก ตัวแพงออกยากกว่า
        Fish selectedFish = randomSpecies(candidates);

        double weight = selectedFish.getMinWeight()
                + random.nextDouble()
                * (selectedFish.getMaxWeight() - selectedFish.getMinWeight());

        weight = Math.round(weight * 100.0) / 100.0;

        // สร้างปลาตัวใหม่จากต้นแบบ (copy() ของแต่ละคลาสลูกสร้างชนิดของตัวเอง)
        Fish caughtFish = selectedFish.copy();

        caughtFish.setWeight(weight);

        // สุ่มว่าเป็นตัวเรืองแสงไหม (เหยื่อ/จุดฟองน้ำไม่มีผล)
        caughtFish.setShiny(random.nextDouble() < SHINY_CHANCE);

        return caughtFish;
    }

    // =================================
    // ของแปลก: ขยะ และหีบสมบัติ
    // =================================

    /**
     * สุ่มของที่ติดเบ็ด: อาจเป็นหีบสมบัติ ขยะ หรือปลา
     *
     * สุ่มเลข 0.0 - 1.0 ครั้งเดียว แล้วแบ่งช่วง เช่น เหยื่อ Basic:
     *   0.00 - 0.02 = หีบสมบัติ (2%)
     *   0.02 - 0.10 = ขยะ (8%)
     *   ที่เหลือ    = ปลา (สุ่มต่อด้วย catchFish เดิม)
     *
     * @return ของที่ได้ เป็น Fish, JunkItem หรือ TreasureChest (ทุกแบบเป็น CatchItem)
     */
    public CatchItem catchSomething(Bait bait, double distanceRatio, boolean night, boolean hotspot) {
        double treasureChance = getTreasureChance(hotspot);
        // บัฟ Seaweed Snack ทำให้ได้ขยะน้อยลง
        double junkChance = getJunkChance(bait.getQuality()) * getJunkMultiplier();

        double roll = random.nextDouble();

        if (roll < treasureChance) {
            return randomTreasure();
        }
        if (roll < treasureChance + junkChance) {
            return randomJunk();
        }
        return catchFish(bait, distanceRatio, night, hotspot);
    }

    /**
     * โอกาสได้ขยะ ยิ่งเหยื่อดียิ่งได้ขยะน้อย
     *
     * @param quality คุณภาพเหยื่อ 0 (Bare Hook) - 4 (Legendary Bait)
     */
    public double getJunkChance(int quality) {
        if (quality <= 0) {
            return 0.10;
        } else if (quality == 1) {
            return 0.08;
        } else if (quality == 2) {
            return 0.06;
        } else if (quality == 3) {
            return 0.04;
        } else {
            return 0.03;
        }
    }

    /** โอกาสได้หีบสมบัติ (จุดฟองน้ำได้บ่อยขึ้น) */
    public double getTreasureChance(boolean hotspot) {
        return hotspot ? HOTSPOT_TREASURE_CHANCE : TREASURE_CHANCE;
    }

    /** สุ่มชนิดขยะ: Old Boot 30%, Tin Can 40%, Seaweed 30% */
    private JunkItem randomJunk() {
        int value = random.nextInt(100);

        if (value < 30) {
            return new JunkItem(JunkItem.OLD_BOOT);
        } else if (value < 70) {
            return new JunkItem(JunkItem.TIN_CAN);
        } else {
            return new JunkItem(JunkItem.SEAWEED);
        }
    }

    /** สุ่มของในหีบ: Quality Bait x3 (45%), Premium Bait x2 (35%), Legendary Bait x1 (20%) */
    private TreasureChest randomTreasure() {
        int value = random.nextInt(100);

        if (value < 45) {
            return new TreasureChest("Quality Bait", 3);
        } else if (value < 80) {
            return new TreasureChest("Premium Bait", 2);
        } else {
            return new TreasureChest("Legendary Bait", 1);
        }
    }

    /**
     * ทุ่นตกในเงาบอส: ได้บอสตัวนั้นแน่นอน (ไม่มีขยะ/หีบ, บอสไม่มีตัวเรืองแสง)
     *
     * @param bossName ชื่อบอส เช่น OldWhiskers.NAME
     * @return บอสตัวใหม่ที่สุ่มน้ำหนักแล้ว หรือ null ถ้าไม่มีบอสชื่อนี้
     */
    public BossFish catchBoss(String bossName) {
        BossFish boss = BossData.createBoss(bossName);

        if (boss != null) {
            double weight = boss.getMinWeight()
                    + random.nextDouble() * (boss.getMaxWeight() - boss.getMinWeight());
            boss.setWeight(Math.round(weight * 10) / 10.0);
        }
        return boss;
    }

    /** ตกปลาตอนกลางวัน ไม่ได้ลงจุดฟองน้ำ */
    public Fish catchFish(Bait bait, double distanceRatio) {
        return catchFish(bait, distanceRatio, false, false);
    }

    // สุ่มระดับความหายากโดยดูจากเหยื่อและระยะเหวี่ยง
    private String randomRarity(int quality, double distanceRatio) {

        // ป้องกันค่าระยะต่ำกว่า 0 หรือเกิน 1
        distanceRatio = Math.max(0.0, Math.min(1.0, distanceRatio));

        int[] baseChance;

        if (quality <= 0) {
            // Bare Hook: คูณ 2 ทุกระดับยกเว้น Legendary (= Legendary เหลือครึ่งเดียว)
            // เดิม {75, 18, 5, 1, 1} ทำให้โซนไกลสุดได้ Legendary 4.8% มากกว่า Basic Bait (3.7%)
            // ตอนนี้ได้ 2.4% เหยื่อฟรีจึงได้ปลาหายากน้อยกว่าเหยื่อที่ซื้อเสมอ
            baseChance = new int[]{150, 36, 10, 2, 1};
        } else if (quality == 1) {
            baseChance = new int[]{60, 25, 10, 4, 1};
        } else if (quality == 2) {
            baseChance = new int[]{40, 30, 18, 9, 3};
        } else if (quality == 3) {
            baseChance = new int[]{25, 30, 25, 15, 5};
        } else {
            baseChance = new int[]{10, 20, 30, 25, 15};
        }

        // ตัวคูณโอกาสตามระยะ
        double[] multiplier;

        if (distanceRatio <= 0.25) {
            // Zone 1: ใกล้ฝั่ง
            multiplier = new double[]{1.5, 1.0, 0.5, 0.2, 0.1};

        } else if (distanceRatio <= 0.50) {
            // Zone 2: ระยะกลาง
            multiplier = new double[]{1.0, 1.2, 1.0, 0.7, 0.4};

        } else if (distanceRatio <= 0.75) {
            // Zone 3: ระยะไกล
            multiplier = new double[]{0.6, 1.0, 1.5, 1.4, 1.0};

        } else {
            // Zone 4: ไกลที่สุด
            multiplier = new double[]{0.3, 0.7, 1.4, 1.8, 2.2};
        }

        String[] rarities = {
                "Common",
                "Uncommon",
                "Rare",
                "Epic",
                "Legendary"
        };

        // คำนวณน้ำหนักโอกาสของปลาแต่ละระดับ
        double[] weights = new double[5];
        double totalWeight = 0;

        for (int i = 0; i < 5; i++) {
            weights[i] = baseChance[i] * multiplier[i];

            // บัฟ Seafood Feast: ระดับ Rare ขึ้นไป (ช่อง 2, 3, 4) ออกบ่อยขึ้น
            if (i >= 2) {
                weights[i] *= getRareMultiplier();
            }
            totalWeight += weights[i];
        }

        // สุ่มจากน้ำหนักที่คำนวณได้
        double randomValue = random.nextDouble() * totalWeight;

        for (int i = 0; i < 5; i++) {
            randomValue -= weights[i];

            if (randomValue < 0) {
                return rarities[i];
            }
        }

        return "Common";
    }

    /**
     * สุ่มชนิดปลาจากรายการ แบบถ่วงน้ำหนัก (วิธีเดียวกับ randomRarity)
     * น้ำหนักของแต่ละชนิดอยู่ใน FishData.getChanceWeight
     *
     * @param candidates ปลาที่ออกได้ (ระดับเดียวกัน และตรงช่วงเวลา)
     * @return ปลาต้นแบบที่สุ่มได้
     */
    private Fish randomSpecies(ArrayList<Fish> candidates) {

        // รวมน้ำหนักของปลาทุกตัวในรายการ
        int totalWeight = 0;

        for (Fish fish : candidates) {
            totalWeight += FishData.getChanceWeight(fish.getName());
        }

        // สุ่มจากน้ำหนักรวม แล้วลบทีละตัวจนติดลบ = ได้ตัวนั้น
        double randomValue = random.nextDouble() * totalWeight;

        for (Fish fish : candidates) {
            randomValue -= FishData.getChanceWeight(fish.getName());

            if (randomValue < 0) {
                return fish;
            }
        }

        // กันพลาดจากการปัดเศษ: คืนตัวสุดท้าย
        return candidates.get(candidates.size() - 1);
    }

    /**
     * สุ่มเวลารอปลากินเบ็ด (วินาที)
     * ฝนตก ปลากินเร็วขึ้น เหลือ 60% ของเวลาปกติ และบัฟ Grilled Fish ลดลงอีก 30%
     */
    public int getWaitTime(Bait bait, boolean raining) {
        return getWaitTime(bait, raining ? Weather.RAIN : Weather.CLEAR);
    }

    /**
     * เวลารอปลากินเบ็ดตามสภาพอากาศ: ฝน ×0.6, พายุ ×0.5 (หมอก/แจ่มใส = ปกติ)
     *
     * @param weatherType Weather.CLEAR / RAIN / STORM / FOG
     */
    public int getWaitTime(Bait bait, String weatherType) {
        int waitTime = getWaitTime(bait);

        if (weatherType.equals(Weather.STORM)) {
            waitTime = Math.max(1, (int) Math.round(waitTime * 0.5));
        } else if (weatherType.equals(Weather.RAIN)) {
            waitTime = Math.max(1, (int) Math.round(waitTime * 0.6));
        }

        // บัฟ Grilled Fish: ปลากินเหยื่อเร็วขึ้น
        if (getWaitMultiplier() != 1.0) {
            waitTime = Math.max(1, (int) Math.round(waitTime * getWaitMultiplier()));
        }
        return waitTime;
    }

    // สุ่มเวลารอปลากินเบ็ด
    public int getWaitTime(Bait bait) {

        int minTime;
        int maxTime;

        int quality = bait.getQuality();

        if (quality == 0) {
            minTime = 7;
            maxTime = 14;
        } else if (quality == 1) {
            minTime = 5;
            maxTime = 11;
        } else if (quality == 2) {
            minTime = 4;
            maxTime = 9;
        } else if (quality == 3) {
            minTime = 3;
            maxTime = 7;
        } else {
            minTime = 2;
            maxTime = 5;
        }

        return random.nextInt(maxTime - minTime + 1) + minTime;
    }
}
