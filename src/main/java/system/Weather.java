package system;

import java.util.Random;

/**
 * สภาพอากาศ 4 แบบ: แจ่มใส / ฝน / พายุ / หมอก
 *
 * - ฝนและพายุ: ทุก ๆ 1-2 นาที (เวลาจริง) สุ่มครั้งหนึ่ง
 *   พายุ 10% (นาน 30-60 วินาที), ฝน 25% (นาน 40-80 วินาที), นอกนั้นแจ่มใส
 *   แผนที่ที่ไม่มีพายุ (แม่น้ำ — setStormsAllowed(false)): ช่วงพายุกลายเป็นฝน = ฝน 35% เท่าระบบเดิม
 *   ตอนฝนตกปลากินเหยื่อเร็วขึ้น ตอนพายุเร็วขึ้นอีก (ดู FishingSystem.getWaitTime)
 * - หมอกยามเช้า: ทุกครั้งที่นาฬิกาในเกม "เดิน" ผ่าน 05:00 สุ่ม 35% ว่าเช้านี้มีหมอก
 *   หมอกอยู่ถึงประมาณ 08:00-09:00 แล้วจางไป
 *   ถ้านอนข้ามรุ่งเช้าที่กองไฟ (เวลากระโดดข้าม 05:00) จะไม่มีหมอก = ฟาร์มหมอกด้วยการนอนไม่ได้
 *
 * ชนิดอากาศเก็บเป็นข้อความ (CLEAR / RAIN / STORM / FOG) ให้บอสใช้เช็คเงื่อนไขโผล่ (BossFish.canAppear)
 */
public class Weather {

    public static final String CLEAR = "CLEAR";
    public static final String RAIN = "RAIN";
    public static final String STORM = "STORM";
    public static final String FOG = "FOG";

    // โอกาสต่อการสุ่ม 1 ครั้ง
    private static final double STORM_CHANCE = 0.10;
    private static final double RAIN_CHANCE = 0.25;

    // หมอกยามเช้า
    private static final double FOG_CHANCE = 0.35;
    private static final double FOG_START_HOUR = 5.0;

    private final Random random;

    private String type = CLEAR;

    // แผนที่ตอนนี้มีพายุได้ไหม (แม่น้ำ = ไม่ได้, ทะเล = ได้) ตั้งจาก GameMap.hasStorms()
    private boolean stormsAllowed = true;
    private double timeUntilChange;

    // เวลาที่หมอกจะจาง (ชั่วโมงในเกม)
    private double fogEndHour = 0;

    // ชั่วโมงในเกมของเฟรมก่อน (-1 = ยังไม่รู้) ใช้ดูว่านาฬิกาเดินผ่าน 05:00 หรือเปล่า
    private double lastHour = -1;

    // ความแรงที่มองเห็น 0.0 - 1.0 (ค่อย ๆ เพิ่ม/ลด ไม่ให้ภาพกระตุก)
    private double rainStrength = 0;
    private double stormStrength = 0;
    private double fogStrength = 0;

    public Weather() {
        this(new Random());
    }

    /** ใส่ Random เองได้ (ใช้ใน JUnit ให้ผลเหมือนเดิมทุกครั้ง) */
    public Weather(Random random) {
        this.random = random;
        this.timeUntilChange = randomBetween(60, 120);
    }

    // =================================
    // อัปเดตทุกเฟรม
    // =================================

    /** อัปเดตฝน/พายุอย่างเดียว (ไม่รู้เวลาในเกม จึงไม่มีหมอก) */
    public void update(double deltaTime) {
        update(deltaTime, -1);
    }

    /**
     * @param deltaTime เวลาจริงที่ผ่านไป (วินาที)
     * @param hour      ชั่วโมงในเกม 0-24 (ใช้เช็คหมอกยามเช้า; -1 = ไม่ใช้หมอก)
     */
    public void update(double deltaTime, double hour) {
        if (hour >= 0) {
            updateFog(hour);
        }

        // ตอนหมอกไม่สุ่มฝน/พายุ (หมอกอยู่จนจางเอง)
        if (!type.equals(FOG)) {
            updateRainAndStorm(deltaTime);
        }

        // ภาพค่อย ๆ เปลี่ยน
        rainStrength = moveToward(rainStrength, isRaining() ? 1.0 : 0.0, deltaTime * 0.4);
        stormStrength = moveToward(stormStrength, isStorm() ? 1.0 : 0.0, deltaTime * 0.4);
        fogStrength = moveToward(fogStrength, isFoggy() ? 1.0 : 0.0, deltaTime * 0.25);
    }

    private void updateRainAndStorm(double deltaTime) {
        timeUntilChange -= deltaTime;
        if (timeUntilChange > 0) {
            return;
        }

        // ฝน/พายุหมดเวลา → กลับเป็นแจ่มใส
        if (isRaining()) {
            stopRain();
            return;
        }

        // แจ่มใส → สุ่มครั้งเดียว แบ่งช่วง: พายุ 0-0.10 / ฝน 0.10-0.35 / แจ่มใส
        // (แผนที่ไม่มีพายุ: ช่วงพายุกลายเป็นฝน → ฝนรวม 35%)
        double roll = random.nextDouble();
        if (roll < STORM_CHANCE && stormsAllowed) {
            startStorm(randomBetween(30, 60));
        } else if (roll < STORM_CHANCE + RAIN_CHANCE) {
            startRain(randomBetween(40, 80));
        } else {
            timeUntilChange = randomBetween(60, 120);
        }
    }

    private void updateFog(double hour) {
        // นาฬิกา "เดิน" ผ่าน 05:00 ในเฟรมนี้ (เดินทีละนิด ไม่ใช่กระโดดข้ามตอนนอน)
        boolean walkedPastDawn = lastHour >= 0 && lastHour < FOG_START_HOUR
                && hour >= FOG_START_HOUR && hour - lastHour < 1.0;

        if (walkedPastDawn && random.nextDouble() < FOG_CHANCE) {
            startFog(8.0 + random.nextDouble());     // จางตอน 08:00-09:00
        }

        // หมอกจาง (หรือเวลากระโดดออกนอกช่วงเช้า เช่น พักถึง 19:30)
        if (type.equals(FOG) && (hour >= fogEndHour || hour < FOG_START_HOUR)) {
            stopRain();
        }

        lastHour = hour;
    }

    // =================================
    // เปลี่ยนอากาศทันที (ใช้ใน Demo / ตอนนอน / JUnit)
    // =================================

    /** ให้ฝนตกทันที นานตามเวลาที่กำหนด (วินาที) */
    public void startRain(double duration) {
        type = RAIN;
        timeUntilChange = duration;
    }

    /** ให้พายุเข้าทันที นานตามเวลาที่กำหนด (วินาที) */
    public void startStorm(double duration) {
        type = STORM;
        timeUntilChange = duration;
    }

    /** ให้หมอกลงทันที อยู่ถึงชั่วโมงที่กำหนดในเกม */
    public void startFog(double endHour) {
        type = FOG;
        fogEndHour = endHour;
    }

    /**
     * ตั้งว่าแผนที่ตอนนี้มีพายุได้ไหม (เรียกตอนเปลี่ยนแผนที่)
     * ถ้ากำลังมีพายุแล้วย้ายไปแผนที่ที่ไม่มีพายุ → เหลือเป็นฝนธรรมดา (เวลาที่เหลือเท่าเดิม)
     */
    public void setStormsAllowed(boolean allowed) {
        stormsAllowed = allowed;
        if (!allowed && type.equals(STORM)) {
            type = RAIN;
        }
    }

    public boolean isStormsAllowed() {
        return stormsAllowed;
    }

    /** กลับเป็นแจ่มใสทันที (ฝน พายุ หมอก หยุดหมด) — ใช้ตอนนอนที่กองไฟ */
    public void stopRain() {
        type = CLEAR;
        timeUntilChange = randomBetween(60, 120);
    }

    // =================================
    // ถามสภาพอากาศ
    // =================================

    /** CLEAR / RAIN / STORM / FOG */
    public String getType() {
        return type;
    }

    /** ฝนตกไหม (พายุก็นับว่าฝนตก) */
    public boolean isRaining() {
        return type.equals(RAIN) || type.equals(STORM);
    }

    public boolean isStorm() {
        return type.equals(STORM);
    }

    public boolean isFoggy() {
        return type.equals(FOG);
    }

    /** ชนิดอากาศนี้มีฝนไหม (ใช้กับข้อความชนิดอากาศ เช่นใน BossFish.canAppear) */
    public static boolean isRainType(String weatherType) {
        return weatherType.equals(RAIN) || weatherType.equals(STORM);
    }

    public double getRainStrength() {
        return rainStrength;
    }

    public double getStormStrength() {
        return stormStrength;
    }

    public double getFogStrength() {
        return fogStrength;
    }

    // =================================
    // ตัวช่วย
    // =================================

    /** ขยับค่าเข้าหาเป้าหมายทีละ step (ไม่เกินเป้า) */
    private double moveToward(double value, double target, double step) {
        if (value < target) {
            return Math.min(target, value + step);
        }
        return Math.max(target, value - step);
    }

    private double randomBetween(double min, double max) {
        return min + random.nextDouble() * (max - min);
    }
}
