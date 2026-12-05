package system;

import model.BossFish;

import java.util.Random;

/**
 * ตัดสินว่า "เงาบอส" จะโผล่เมื่อไร (บอส 1 ตัว ต่อ 1 BossSpawner)
 *
 * กติกา
 * - บอสต้องอยู่ในเงื่อนไขของตัวเอง (boss.canAppear เช่น Old Whiskers = กลางคืนที่ฝนตก)
 * - ต้องอยู่ในเงื่อนไขต่อเนื่อง CONDITION_DELAY วินาทีก่อน จึงจะสุ่ม
 * - สุ่มคืนละ 1 ครั้งเท่านั้น → เงาโผล่คืนละไม่เกิน 1 ครั้ง
 * - หลังสุ่มแต่ละครั้ง ต้องเล่นจริงอีก ROLL_COOLDOWN วินาทีก่อนสุ่มได้อีก
 *   (กันการนอนที่กองไฟวนข้ามคืนเพื่อสุ่มบอสรัว ๆ — นอนข้ามเวลาไม่ได้นับเวลาจริง)
 * - โอกาส: บอสแต่ละตัวกำหนดเอง (boss.getFirstChance / getRepeatChance)
 *   ยังไม่เคยจับ = โอกาสแรก, เคยจับแล้ว = โอกาสหลัง (ตัวต่อไปหายากขึ้น)
 * - Demo Mode ใช้ setGuaranteed(true) ให้โผล่แน่นอน (ไว้อัดวิดีโอ)
 *
 * ไม่มีโค้ดหน้าจอ จึงเขียน JUnit ทดสอบได้ (ส่วนวาดเงาอยู่ใน screen/effect/BossShadow)
 */
public class BossSpawner {

    /** หลังสุ่มแต่ละครั้ง ต้องผ่านเวลาจริงกี่วินาทีจึงสุ่มได้อีก (240 วิ = ครึ่งวันในเกม) */
    public static final double ROLL_COOLDOWN = 240;

    /** ต้องอยู่ในเงื่อนไขต่อเนื่องกี่วินาทีก่อนจะสุ่ม (ฝนตกมาสักพักก่อน) */
    public static final double CONDITION_DELAY = 8;

    /** เงาบอสอยู่บนน้ำนานกี่วินาที */
    public static final double SHADOW_SECONDS = 45;

    private final BossFish boss;
    private final Random random;

    private boolean guaranteed = false;     // Demo Mode: โผล่แน่นอน
    private boolean caughtBefore = false;   // เคยจับบอสตัวนี้ได้แล้วหรือยัง
    private double timeSinceRoll = ROLL_COOLDOWN;   // เวลาจริงตั้งแต่สุ่มครั้งล่าสุด (เริ่มเกม = สุ่มได้เลย)
    private int rollCount = 0;              // สุ่มไปแล้วกี่ครั้ง
    private int lastRolledNight = -1;       // คืนล่าสุดที่สุ่มไปแล้ว
    private double conditionTime = 0;       // อยู่ในเงื่อนไขมานานกี่วินาทีแล้ว
    private int appearCount = 0;            // เงาโผล่ไปแล้วกี่ครั้ง

    /**
     * @param boss   บอสต้นแบบ (ใช้แค่ชื่อและเงื่อนไขการโผล่)
     * @param random ตัวสุ่ม (ใส่ seed ได้ตอนทดสอบ)
     */
    public BossSpawner(BossFish boss, Random random) {
        this.boss = boss;
        this.random = random;
    }

    public BossFish getBoss() {
        return boss;
    }

    /** Demo Mode: คืนที่เข้าเงื่อนไขครั้งแรก เงาโผล่แน่นอน */
    public void setGuaranteed(boolean guaranteed) {
        this.guaranteed = guaranteed;
    }

    /** บอกว่าผู้เล่นเคยจับบอสตัวนี้ได้แล้วหรือยัง (มีผลกับโอกาสโผล่) */
    public void setCaughtBefore(boolean caughtBefore) {
        this.caughtBefore = caughtBefore;
    }

    /** โอกาสโผล่ตอนนี้: ยังไม่เคยจับ = โอกาสแรกของบอสตัวนี้, เคยจับแล้ว = โอกาสหลัง */
    public double getAppearChance() {
        // Polymorphism: Old Whiskers 40% / 10%, Kraken 25% / 8%
        return caughtBefore ? boss.getRepeatChance() : boss.getFirstChance();
    }

    /** สุ่มไปแล้วกี่ครั้ง (ใช้ตอนทดสอบ) */
    public int getRollCount() {
        return rollCount;
    }

    /** เงาโผล่มาแล้วอย่างน้อย 1 ครั้งหรือยัง */
    public boolean hasAppeared() {
        return appearCount > 0;
    }

    public int getAppearCount() {
        return appearCount;
    }

    /**
     * เรียกทุกเฟรม
     *
     * @param deltaTime   เวลาที่ผ่านไป (วินาที)
     * @param night       เป็นกลางคืนไหม
     * @param weatherType สภาพอากาศ Weather.CLEAR / RAIN / STORM / FOG
     * @param nightNumber เลขคืน (จาก getNightNumber) ใช้กันโผล่ซ้ำในคืนเดียวกัน
     *                    (ช่วงเช้าก่อนเที่ยงนับเป็นคืนก่อนหน้า หมอกยามเช้าจึงใช้สิทธิ์ร่วมกับคืนนั้น)
     * @return true ถ้าเงาบอสควรโผล่ "ตอนนี้"
     */
    public boolean update(double deltaTime, boolean night, String weatherType, int nightNumber) {
        // เวลาจริงเดินตลอด (นอนข้ามเวลาที่กองไฟไม่ได้ทำให้เวลานี้เดินเร็วขึ้น)
        timeSinceRoll += deltaTime;

        // ไม่อยู่ในเงื่อนไข: เริ่มนับเวลาใหม่
        if (!boss.canAppear(night, weatherType)) {
            conditionTime = 0;
            return false;
        }

        // คืนนี้สุ่มไปแล้ว (โผล่หรือไม่โผล่ก็ตาม) → รอคืนถัดไป
        if (nightNumber == lastRolledNight) {
            return false;
        }

        conditionTime += deltaTime;
        if (conditionTime < CONDITION_DELAY) {
            return false;
        }

        // เพิ่งสุ่มไปไม่นาน → ยังไม่สุ่ม (คืนนี้ยังมีสิทธิ์ ถ้าเล่นต่อจนครบเวลา)
        if (timeSinceRoll < ROLL_COOLDOWN) {
            return false;
        }

        // สุ่ม 1 ครั้งต่อคืน
        lastRolledNight = nightNumber;
        timeSinceRoll = 0;
        rollCount++;
        boolean appear = guaranteed || random.nextDouble() < getAppearChance();

        if (appear) {
            appearCount++;
            guaranteed = false;   // Demo ช่วยแค่ครั้งแรก
        }
        return appear;
    }

    /**
     * แบบเดิม: บอกแค่ว่าฝนตกไหม (ฝน = RAIN, ไม่ตก = CLEAR)
     */
    public boolean update(double deltaTime, boolean night, boolean raining, int nightNumber) {
        String weatherType = raining ? Weather.RAIN : Weather.CLEAR;
        return update(deltaTime, night, weatherType, nightNumber);
    }

    /**
     * เลขคืน: กลางคืน 19:00 ของวันที่ N ถึง 05:00 ของวันที่ N+1 นับเป็นคืนเดียวกัน (คืนที่ N)
     *
     * @param day  วันที่ในเกม
     * @param hour ชั่วโมง 0-24
     */
    public static int getNightNumber(int day, double hour) {
        if (hour < 12) {
            return day - 1;   // หลังเที่ยงคืน = ยังเป็นคืนของเมื่อวาน
        }
        return day;
    }
}
