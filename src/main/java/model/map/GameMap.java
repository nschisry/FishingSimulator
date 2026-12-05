package model.map;

import system.WorldLayout;

/**
 * คลาสแม่ของแผนที่ทุกแผนที่ (แม่น้ำ / ทะเล)
 *
 * เก็บ "ข้อมูล" ของแผนที่: ผิวน้ำอยู่ตรงไหน ท่าเรืออยู่ตรงไหน เรือจอดตรงไหน
 * ส่วนที่แต่ละแผนที่ต่างกันเป็นเมธอด abstract ให้คลาสลูก override (polymorphism)
 * - getId() / getDisplayName()  ชื่อแผนที่
 * - canCatch(fishName)          ปลาชนิดนี้อยู่ในแผนที่นี้ไหม
 * - getBossName()               บอสของแผนที่ (null = ไม่มีบอส)
 *
 * หน้าตาของแผนที่ (สีน้ำ หญ้า ทราย ต้นไม้) อยู่ที่ screen/WorldBackground แยกกัน
 * คลาสนี้ไม่ใช้ JavaFX จึงเขียน JUnit ได้
 *
 * ทุกแผนที่ขนาดเท่ากัน (WorldLayout.WORLD_WIDTH x WORLD_HEIGHT) กล้องจึงใช้ค่าเดิม
 */
public abstract class GameMap {

    private final double waterY;           // ผิวน้ำ
    private final double shoreWaterDepth;  // น้ำริมฝั่งกว้างเท่านี้ ถัดลงไปเป็นน้ำลึก
    private final double dockLeft;         // ขอบซ้ายของท่าเรือ
    private final double dockWidth;        // ความกว้างของท่าเรือ
    private final double dockLength;       // ท่าเรือยื่นลงไปในน้ำยาวเท่านี้ (วัดจากผิวน้ำ)

    /**
     * @param waterY          ผิวน้ำ (y)
     * @param shoreWaterDepth ความกว้างของน้ำริมฝั่ง
     * @param dockLeft        ขอบซ้ายของท่าเรือ (x)
     * @param dockWidth       ความกว้างของท่าเรือ
     * @param dockLength      ความยาวท่าเรือที่ยื่นลงน้ำ
     */
    protected GameMap(double waterY, double shoreWaterDepth,
                      double dockLeft, double dockWidth, double dockLength) {
        this.waterY = waterY;
        this.shoreWaterDepth = shoreWaterDepth;
        this.dockLeft = dockLeft;
        this.dockWidth = dockWidth;
        this.dockLength = dockLength;
    }

    // =================================
    // ส่วนที่แต่ละแผนที่ต่างกัน (คลาสลูก override)
    // =================================

    /** รหัสแผนที่ ใช้ในไฟล์เซฟ เช่น "RIVER" */
    public abstract String getId();

    /** ชื่อที่แสดงในเกม เช่น "River" */
    public abstract String getDisplayName();

    /** ปลาชนิดนี้ตกได้ในแผนที่นี้ไหม */
    public abstract boolean canCatch(String fishName);

    /** ชื่อปลาบอสของแผนที่นี้ (null = แผนที่นี้ไม่มีบอส) */
    public abstract String getBossName();

    /**
     * แผนที่นี้มีพายุไหม (ค่าเริ่มต้น: ไม่มี — ทะเล override เป็นมี)
     * พายุเป็นของ Kraken แม่น้ำจึงมีแค่ฝนธรรมดาเหมือนเดิม
     */
    public boolean hasStorms() {
        return false;
    }

    // =================================
    // ขนาดโลกและตำแหน่งสำคัญ (ใช้ร่วมกันทุกแผนที่)
    // =================================

    public double getWorldWidth() {
        return WorldLayout.WORLD_WIDTH;
    }

    public double getWorldHeight() {
        return WorldLayout.WORLD_HEIGHT;
    }

    public double getWaterY() {
        return waterY;
    }

    public double getShoreWaterDepth() {
        return shoreWaterDepth;
    }

    public double getDockLeft() {
        return dockLeft;
    }

    public double getDockWidth() {
        return dockWidth;
    }

    public double getDockRight() {
        return dockLeft + dockWidth;
    }

    /** ปลายท่าเรือ (ขอบล่าง) */
    public double getDockEnd() {
        return waterY + dockLength;
    }

    /** กึ่งกลางท่าเรือแนวนอน */
    public double getDockCenterX() {
        return dockLeft + dockWidth / 2;
    }

    /** ตำแหน่งนี้อยู่ในน้ำลึกไหม (เลยน้ำริมฝั่งลงไป) */
    public boolean isDeepWater(double y) {
        return y > waterY + shoreWaterDepth;
    }

    /** เรือจอดข้างปลายท่าเรือ (ด้านขวา) */
    public double getBoatX() {
        return getDockRight() + 44;
    }

    public double getBoatY() {
        return getDockEnd() - 12;
    }

    /** ลงจากเรือแล้วยืนตรงปลายท่าเรือ */
    public double getArrivalX() {
        return getDockCenterX();
    }

    public double getArrivalY() {
        return getDockEnd() - 30;
    }

    // =================================
    // สร้างแผนที่จากรหัส (ใช้ตอนโหลดเซฟ)
    // =================================

    /**
     * @param id รหัสแผนที่จากไฟล์เซฟ
     * @return SeaMap ถ้าเป็น "SEA" นอกนั้น (รวมเซฟเก่าที่ไม่มีค่านี้) เป็น RiverMap
     */
    public static GameMap createMap(String id) {
        if (SeaMap.ID.equals(id)) {
            return new SeaMap();
        }
        return new RiverMap();
    }
}
