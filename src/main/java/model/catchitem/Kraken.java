package model.catchitem;

import system.Weather;

/**
 * บอสทะเล: Kraken ปลาหมึกยักษ์จากทะเลลึก
 *
 * - โผล่เฉพาะแผนที่ทะเล ในน้ำลึกใกล้ปลายสะพาน ตอนกลางคืนที่มีพายุ หรือตอนหมอกยามเช้า
 * - โอกาสโผล่ใช้ค่าเริ่มต้นของ BossFish: ครั้งแรก 40% / เคยจับแล้ว 10%
 * - ตัวหนักมาก ดึงช้า และตอนพุ่งหนีสายตึงเร็ว
 *   (จำลองด้วย ReelingSystem: ต้องมีรอกและสายอย่างน้อย Lv4 ทั้งคู่ ยากกว่า Old Whiskers 1 ขั้น)
 */
public class Kraken extends BossFish {

    public static final String NAME = "Kraken";

    public Kraken() {
        super(NAME, 200, 600);
    }

    @Override
    protected double getBaseTension() {
        return 32;
    }

    @Override
    protected double getDashInterval() {
        return 8;
    }

    @Override
    protected double getDashDuration() {
        return 2;
    }

    @Override
    protected double getDashTensionMultiplier() {
        return 1.8;
    }

    @Override
    protected double getDashPullSpeed() {
        return 7;
    }

    @Override
    public double getEscapeSpeed() {
        return 6;
    }

    @Override
    public double getReelFactor() {
        return 0.55;
    }

    @Override
    public double getRunDistance() {
        return 15;
    }

    @Override
    public String getAppearHint() {
        // ตรงกับ canAppear: กลางคืนที่มีพายุ หรือหมอกยามเช้า
        return "Stormy nights or morning fog at sea. Tentacles rise near the end of the pier.";
    }

    /**
     * โผล่ได้ 2 แบบ:
     * - กลางคืนที่มีพายุ
     * - ตอนหมอกยามเช้า (ไม่ต้องเป็นกลางคืน)
     */
    @Override
    public boolean canAppear(boolean night, String weatherType) {
        boolean stormyNight = night && weatherType.equals(Weather.STORM);
        boolean foggy = weatherType.equals(Weather.FOG);
        return stormyNight || foggy;
    }

    // โอกาสโผล่ใช้ค่าเริ่มต้นของ BossFish (ครั้งแรก 40% / เคยจับแล้ว 10%) เท่า Old Whiskers
    // เพราะเงื่อนไขหายากพอแล้ว (พายุกลางคืน หรือหมอกยามเช้า) — จำลองแล้วเจอครั้งแรก ~35 นาที

    @Override
    public Fish copy() {
        return new Kraken();
    }
}
