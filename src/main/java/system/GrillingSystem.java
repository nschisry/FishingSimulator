package system;

import java.util.Random;

/**
 * กติกามินิเกมย่างปลา "พลิกปลา" (Java ล้วน ไม่มีโค้ดหน้าจอ จึงเขียน JUnit ทดสอบได้)
 *
 * ปลาบนไม้ย่างทีละด้าน รวม 2 ด้าน "เวลาย่าง" ของแต่ละด้านนับจาก 0:
 *   0.0 - 3.0  ยังดิบ
 *   3.0 - 4.5  สุกเหลืองทอง (กดพลิกตอนนี้ = Good)
 *   3.4 - 4.1  พอดีเป๊ะ อยู่กลางช่วงเหลืองทอง (กดพลิกตอนนี้ = Perfect)
 *   4.5 ขึ้นไป  ไหม้
 *   ถึง 6.0 แล้วยังไม่กด = ไหม้ แล้วพลิกเอง
 *
 * ความยาก (เวลาย่างเดินเร็วกว่าเวลาจริง):
 *   - speed: อาหารหรูยิ่งย่างเร็ว (Recipe.getGrillSpeed) เช่น x2 = ช่วงพอดีเหลือ 0.35 วินาทีจริง
 *   - ด้านที่ 2 เร็วขึ้นอีก x1.2 (ไฟร้อนขึ้นแล้ว)
 *   - ทุกด้านช่วงสุก/ไหม้เลื่อนแบบสุ่ม ±0.5 (zoneOffset) จะได้จำจังหวะเดิมไม่ได้
 *
 * ผลรวม 2 ด้าน:
 *   Perfect ทั้ง 2 ด้าน = PERFECT (บัฟนานขึ้น 50%)
 *   ไม่มีด้านไหนดิบหรือไหม้ = GOOD (บัฟปกติ)
 *   มีด้านดิบหรือไหม้ = BURNT (บัฟสั้นลงครึ่งหนึ่ง แต่ยังได้บัฟ ไม่เสียของฟรี)
 */
public class GrillingSystem {

    // ผลของแต่ละด้าน และผลรวม
    public static final String RAW = "Raw";
    public static final String PERFECT = "Perfect";
    public static final String GOOD = "Good";
    public static final String BURNT = "Burnt";

    public static final int SIDE_COUNT = 2;

    // ช่วงเวลาของแต่ละด้าน (วินาที)
    public static final double GOLDEN_START = 3.0;
    public static final double PERFECT_START = 3.4;
    public static final double PERFECT_END = 4.1;
    public static final double GOLDEN_END = 4.5;
    public static final double BURN_LIMIT = 6.0;

    // ด้านที่ 2 ย่างเร็วกว่าด้านแรก
    public static final double SECOND_SIDE_SPEEDUP = 1.2;

    // ช่วงสุก/ไหม้เลื่อนได้สูงสุดกี่หน่วย (สุ่ม -0.5 ถึง +0.5)
    public static final double MAX_ZONE_SHIFT = 0.5;

    private final double speed;        // ความเร็วย่าง (1.0 = ปกติ)
    private final Random random;       // null = ไม่สุ่มเลื่อนช่วง (ใช้ในเทสต์)
    private double zoneOffset;         // ด้านนี้ช่วงสุก/ไหม้เลื่อนไปเท่าไร

    private int side;                  // ด้านที่กำลังย่าง (0 หรือ 1)
    private double sideTime;           // ด้านนี้ย่างมากี่วินาทีแล้ว
    private final String[] sideResults;
    private boolean finished;

    /** ย่างความเร็วปกติ ช่วงไม่เลื่อน (ใช้ในเทสต์) */
    public GrillingSystem() {
        this(1.0, null);
    }

    /**
     * @param speed  ความเร็วย่าง เช่น recipe.getGrillSpeed()
     * @param random ใช้สุ่มเลื่อนช่วงสุกทุกด้าน (null = ไม่เลื่อน)
     */
    public GrillingSystem(double speed, Random random) {
        this.speed = speed;
        this.random = random;
        side = 0;
        sideTime = 0;
        sideResults = new String[SIDE_COUNT];
        finished = false;
        zoneOffset = randomZoneOffset();
    }

    /** สุ่มว่าด้านนี้ช่วงสุกเลื่อนไปเท่าไร (-0.5 ถึง +0.5) */
    private double randomZoneOffset() {
        if (random == null) {
            return 0;
        }
        return (random.nextDouble() * 2 - 1) * MAX_ZONE_SHIFT;
    }

    // =================================
    // ระหว่างเล่น
    // =================================

    /**
     * อัปเดตทุกเฟรม: นับเวลาย่าง ถ้าปล่อยไว้นานเกินจะไหม้แล้วพลิกเอง
     *
     * @param deltaTime เวลาจริงที่ผ่านไป (วินาที)
     * @return true ถ้าเฟรมนี้ปลาไหม้จนพลิกเอง (หน้าจอใช้แสดงข้อความ)
     */
    public boolean update(double deltaTime) {
        if (finished) {
            return false;
        }

        sideTime += deltaTime * getCurrentSpeed();

        if (sideTime >= getBurnLimit()) {
            finishSide(BURNT);
            return true;
        }
        return false;
    }

    /**
     * ผู้เล่นกดพลิกปลา (SPACE)
     *
     * @return ผลของด้านนี้ (RAW / PERFECT / GOOD / BURNT) หรือ null ถ้าย่างเสร็จแล้ว
     */
    public String flip() {
        if (finished) {
            return null;
        }

        // ช่วงเลื่อนไป zoneOffset → เทียบเวลาที่หักส่วนที่เลื่อนออกแล้ว
        String grade = gradeSide(sideTime - zoneOffset);
        finishSide(grade);
        return grade;
    }

    /** จบด้านนี้ แล้วไปด้านถัดไป (ครบ 2 ด้าน = เสร็จ) */
    private void finishSide(String grade) {
        sideResults[side] = grade;
        side++;
        sideTime = 0;
        zoneOffset = randomZoneOffset();   // ด้านใหม่ ช่วงสุกเลื่อนใหม่

        if (side >= SIDE_COUNT) {
            finished = true;
            side = SIDE_COUNT - 1;
        }
    }

    /** ความเร็วตอนนี้: ด้านที่ 2 เร็วขึ้นอีก x1.2 */
    public double getCurrentSpeed() {
        if (side >= 1) {
            return speed * SECOND_SIDE_SPEEDUP;
        }
        return speed;
    }

    /** ด้านนี้ช่วงสุก/ไหม้เลื่อนไปเท่าไร (หน้าจอใช้วาดแถบความร้อน) */
    public double getZoneOffset() {
        return zoneOffset;
    }

    /** เวลาที่ไหม้จนพลิกเอง (เลื่อนตามช่วงของด้านนี้) */
    public double getBurnLimit() {
        return BURN_LIMIT + zoneOffset;
    }

    /** ตัดสินผลของ 1 ด้าน จากเวลาที่ย่าง (ช่วงยังไม่เลื่อน) */
    public static String gradeSide(double time) {
        if (time < GOLDEN_START) {
            return RAW;
        } else if (time >= PERFECT_START && time <= PERFECT_END) {
            return PERFECT;
        } else if (time <= GOLDEN_END) {
            return GOOD;
        } else {
            return BURNT;
        }
    }

    // =================================
    // ผลลัพธ์
    // =================================

    /** ผลรวม 2 ด้าน (เรียกหลังย่างเสร็จ) */
    public String getResult() {
        int perfectCount = 0;

        for (String grade : sideResults) {
            if (grade == null || grade.equals(RAW) || grade.equals(BURNT)) {
                return BURNT;
            }
            if (grade.equals(PERFECT)) {
                perfectCount++;
            }
        }

        if (perfectCount == SIDE_COUNT) {
            return PERFECT;
        }
        return GOOD;
    }

    /** ตัวคูณเวลาบัฟตามผลการย่าง: Perfect x1.5, Good x1.0, Burnt x0.5 */
    public static double getDurationMultiplier(String result) {
        if (result.equals(PERFECT)) {
            return 1.5;
        } else if (result.equals(GOOD)) {
            return 1.0;
        } else {
            return 0.5;
        }
    }

    public boolean isFinished() {
        return finished;
    }

    /** ด้านที่กำลังย่าง เริ่มที่ 0 */
    public int getSide() {
        return side;
    }

    public double getSideTime() {
        return sideTime;
    }

    /** ผลของด้านที่ index (null = ยังย่างไม่เสร็จ) */
    public String getSideResult(int index) {
        return sideResults[index];
    }

    /**
     * ด้านนี้สุกแค่ไหน 0.0 (ดิบ) ถึง 1.0 (ไหม้เต็มที่)
     * หน้าจอใช้คำนวณสีปลา ดิบ → เหลืองทอง → ไหม้
     */
    public double getCookRatio() {
        return Math.min(1.0, sideTime / getBurnLimit());
    }
}
