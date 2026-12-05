package model;

/**
 * สูตรอาหาร 1 เมนู: ใช้วัตถุดิบอะไรบ้าง และได้บัฟแบบไหน นานเท่าไร
 *
 * วัตถุดิบมีได้ 4 อย่าง (อย่างที่ไม่ใช้ให้เป็น null หรือ 0)
 * - ปลาหลัก 1 ตัว ตามระดับที่กำหนด เช่น "Rare"
 * - ปลาอะไรก็ได้ เพิ่มอีก n ตัว
 * - เครื่องปรุง 1 ชิ้น
 * - สาหร่าย n ชิ้น
 */
public class Recipe {

    private final String name;            // ชื่ออาหาร เช่น "Fish Soup"
    private final String mainRarity;      // ระดับปลาหลัก (null = ไม่ใช้ปลาหลัก)
    private final int extraFishCount;     // ปลาอะไรก็ได้เพิ่มกี่ตัว
    private final String seasoningName;   // เครื่องปรุง (null = ไม่ใช้)
    private final int seaweedCount;       // สาหร่ายกี่ชิ้น
    private final String buffType;        // แบบของบัฟที่ได้ เช่น CastBuff.TYPE
    private final double baseSeconds;     // เวลาบัฟเมื่อย่างได้ Good
    private final double grillSpeed;      // มินิเกมย่างเร็วกี่เท่า (อาหารหรูยิ่งย่างยาก)

    public Recipe(String name, String mainRarity, int extraFishCount,
                  String seasoningName, int seaweedCount,
                  String buffType, double baseSeconds, double grillSpeed) {
        this.name = name;
        this.mainRarity = mainRarity;
        this.extraFishCount = extraFishCount;
        this.seasoningName = seasoningName;
        this.seaweedCount = seaweedCount;
        this.buffType = buffType;
        this.baseSeconds = baseSeconds;
        this.grillSpeed = grillSpeed;
    }

    public String getName() {
        return name;
    }

    public String getMainRarity() {
        return mainRarity;
    }

    public boolean usesMainFish() {
        return mainRarity != null;
    }

    public int getExtraFishCount() {
        return extraFishCount;
    }

    public String getSeasoningName() {
        return seasoningName;
    }

    public boolean usesSeasoning() {
        return seasoningName != null;
    }

    public int getSeaweedCount() {
        return seaweedCount;
    }

    public String getBuffType() {
        return buffType;
    }

    public double getBaseSeconds() {
        return baseSeconds;
    }

    /** ความเร็วมินิเกมย่างปลา (1.0 = ปกติ, 2.0 = เร็วขึ้น 2 เท่า) */
    public double getGrillSpeed() {
        return grillSpeed;
    }
}
