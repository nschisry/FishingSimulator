package model.buff;

import system.ReelStats;

/**
 * คลาสแม่ของบัฟจากอาหารทุกแบบ (ได้จากการย่างปลาที่กองไฟ)
 *
 * บัฟทุกแบบมีชื่ออาหาร เวลาทั้งหมด และเวลาที่เหลือ (วินาทีจริง) เหมือนกัน
 * สิ่งที่ต่างกันคือ "บัฟนี้ช่วยเรื่องอะไร" → คลาสลูกแต่ละตัว override เฉพาะค่าที่ตัวเองปรับ (Polymorphism)
 *
 * ค่าที่บัฟปรับได้มี 4 อย่าง ค่าเริ่มต้นในคลาสแม่ = ไม่เปลี่ยนอะไร
 * - applyTo(stats)        ปรับค่าตอนเหวี่ยง/ดึงปลา แบบเดียวกับ Equipment.applyTo
 * - getWaitMultiplier()   ตัวคูณเวลารอปลากินเหยื่อ
 * - getRareMultiplier()   ตัวคูณโอกาสได้ปลาระดับ Rare ขึ้นไป
 * - getJunkMultiplier()   ตัวคูณโอกาสได้ขยะ
 *
 * บัฟช่วยเรื่องการตกปลาเท่านั้น ไม่มีบัฟที่เพิ่มเงินตรง ๆ
 * คลาสนี้ไม่มีโค้ดหน้าจอ จึงเขียน JUnit ทดสอบได้
 */
public abstract class Buff {

    private final String foodName;       // ชื่ออาหารที่ให้บัฟนี้ เช่น "Grilled Fish"
    private final double totalSeconds;   // เวลาบัฟทั้งหมด (วินาที)
    private double remainingSeconds;     // เวลาที่เหลือ (วินาที)

    /**
     * @param foodName ชื่ออาหาร
     * @param seconds  ระยะเวลาบัฟ (วินาทีจริง)
     */
    public Buff(String foodName, double seconds) {
        this.foodName = foodName;
        this.totalSeconds = Math.max(0, seconds);
        this.remainingSeconds = this.totalSeconds;
    }

    // =================================
    // เมธอดที่คลาสลูกต้องเขียนเอง
    // =================================

    /** ชื่อแบบของบัฟ (ใช้ตอนเซฟ) เช่น "BiteSpeed" */
    public abstract String getType();

    /** ข้อความบอกผลของบัฟ (แสดงบนหน้าสูตรอาหารและ HUD) เช่น "Fish bite 30% faster" */
    public abstract String getDescription();

    // =================================
    // ค่าที่บัฟปรับ (คลาสลูก override เฉพาะตัวที่ใช้)
    // =================================

    /** ปรับค่าสถานะตอนเหวี่ยง/ดึงปลา (ค่าเริ่มต้น: ไม่ปรับอะไร) */
    public void applyTo(ReelStats stats) {
        // บัฟส่วนใหญ่ไม่ได้ปรับค่าตอนดึงปลา
    }

    /** ตัวคูณเวลารอปลากินเหยื่อ (1.0 = เท่าเดิม, 0.7 = รอสั้นลง 30%) */
    public double getWaitMultiplier() {
        return 1.0;
    }

    /** ตัวคูณโอกาสได้ปลาระดับ Rare, Epic, Legendary (1.0 = เท่าเดิม) */
    public double getRareMultiplier() {
        return 1.0;
    }

    /** ตัวคูณโอกาสได้ขยะ (1.0 = เท่าเดิม, 0.5 = ขยะลดลงครึ่งหนึ่ง) */
    public double getJunkMultiplier() {
        return 1.0;
    }

    // =================================
    // เวลา
    // =================================

    /** ลดเวลาที่เหลือ (เรียกทุกเฟรม) */
    public void update(double deltaTime) {
        remainingSeconds = Math.max(0, remainingSeconds - deltaTime);
    }

    /** บัฟยังมีผลอยู่ไหม */
    public boolean isActive() {
        return remainingSeconds > 0;
    }

    public String getFoodName() {
        return foodName;
    }

    public double getTotalSeconds() {
        return totalSeconds;
    }

    public double getRemainingSeconds() {
        return remainingSeconds;
    }

    /** ใช้ตอนโหลดเซฟ (ไม่เกินเวลาทั้งหมด) */
    public void setRemainingSeconds(double seconds) {
        remainingSeconds = Math.max(0, Math.min(totalSeconds, seconds));
    }

    /** เวลาที่เหลือแบบ นาที:วินาที เช่น "1:05" (ปัดวินาทีขึ้น จะได้ไม่ขึ้น 0:00 ตอนยังเหลือเวลา) */
    public String getTimeText() {
        int seconds = (int) Math.ceil(remainingSeconds);
        return (seconds / 60) + ":" + String.format("%02d", seconds % 60);
    }

    /** ข้อความเซฟ "แบบ:เวลาที่เหลือ" เช่น "Tension:73.5" */
    public String getSaveCode() {
        return getType() + ":" + (Math.round(remainingSeconds * 10) / 10.0);
    }

    // =================================
    // สร้างบัฟจากชื่อแบบ
    // =================================

    /**
     * สร้างบัฟจากชื่อแบบ (ใช้ตอนทำอาหารเสร็จ และตอนโหลดเซฟ)
     *
     * @param type    ชื่อแบบ เช่น CastBuff.TYPE
     * @param seconds ระยะเวลาบัฟ
     * @return บัฟใหม่ หรือ null ถ้าไม่รู้จักชื่อแบบนี้
     */
    public static Buff createBuff(String type, double seconds) {
        if (type.equals(BiteSpeedBuff.TYPE)) {
            return new BiteSpeedBuff(seconds);
        } else if (type.equals(CastBuff.TYPE)) {
            return new CastBuff(seconds);
        } else if (type.equals(TensionBuff.TYPE)) {
            return new TensionBuff(seconds);
        } else if (type.equals(LuckBuff.TYPE)) {
            return new LuckBuff(seconds);
        } else if (type.equals(JunkGuardBuff.TYPE)) {
            return new JunkGuardBuff(seconds);
        }
        return null;
    }

    /**
     * สร้างบัฟจากข้อความเซฟ "แบบ:เวลาที่เหลือ"
     *
     * @return บัฟ หรือ null ถ้าข้อความผิดรูปแบบ / หมดเวลาแล้ว
     */
    public static Buff createFromCode(String code) {
        String[] parts = code.split(":");
        if (parts.length != 2) {
            return null;
        }

        double seconds;
        try {
            seconds = Double.parseDouble(parts[1]);
        } catch (NumberFormatException e) {
            return null;
        }

        if (seconds <= 0) {
            return null;
        }
        return createBuff(parts[0], seconds);
    }
}
