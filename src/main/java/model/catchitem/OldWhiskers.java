package model.catchitem;

import system.Weather;

/**
 * บอสแม่น้ำ: Old Whiskers ราชาปลาดุกยักษ์อายุร้อยปี หนวดยาว แผลเป็นเต็มตัว
 *
 * - โผล่เฉพาะกลางคืนที่ฝนตก
 * - พุ่งหนีทุก 6 วินาที ครั้งละ 1.5 วินาที (สายตึงเร็วขึ้น 2 เท่า + ลากทุ่นกลับ)
 * - ตัวหนักมาก ดึงช้า → ต้องอัปเกรดรอก สาย และคันเบ็ดก่อนถึงจะสู้ไหว
 *   (จำลองด้วย ReelingSystem: อุปกรณ์ Lv1–2 จับไม่ได้, Lv3 ต้องเล่นเก่ง, Lv4 ขึ้นไปจับได้)
 */
public class OldWhiskers extends BossFish {

    public static final String NAME = "Old Whiskers";

    public OldWhiskers() {
        super(NAME, 60, 180);
    }

    @Override
    protected double getBaseTension() {
        return 28;
    }

    @Override
    protected double getDashInterval() {
        return 6;
    }

    @Override
    protected double getDashDuration() {
        return 1.5;
    }

    @Override
    protected double getDashTensionMultiplier() {
        return 2.0;
    }

    @Override
    protected double getDashPullSpeed() {
        return 6;
    }

    @Override
    public double getEscapeSpeed() {
        return 6;
    }

    @Override
    public double getReelFactor() {
        return 0.6;
    }

    @Override
    public double getRunDistance() {
        return 15;
    }

    @Override
    public String getAppearHint() {
        return "Rainy nights. Look for a giant shadow in the river.";
    }

    /** โผล่ได้เฉพาะกลางคืนที่ฝนตก (พายุก็นับว่าฝนตก) */
    @Override
    public boolean canAppear(boolean night, String weatherType) {
        return night && Weather.isRainType(weatherType);
    }

    @Override
    public Fish copy() {
        return new OldWhiskers();
    }
}
