package model.catchitem;

import interfaces.Sellable;

/**
 * คลาสแม่ของ "ทุกอย่างที่ดึงขึ้นมาจากน้ำได้" ได้แก่ ปลา ขยะ และหีบสมบัติ
 *
 * ของทุกชิ้นต้องดึงผ่านมินิเกมเหมือนกัน จึงต้องบอกได้ว่า "ดิ้นแรงแค่ไหน ดึงยากแค่ไหน"
 * ผ่านเมธอด abstract ด้านล่าง ให้คลาสลูกแต่ละแบบกำหนดเอง (polymorphism)
 * ReelingSystem จึงรับ CatchItem ได้เลย ไม่ต้องรู้ว่าเป็นปลาหรือรองเท้าบู๊ต
 *
 * คลาสลูก: Fish (ปลา 5 ระดับ), JunkItem (ขยะ), TreasureChest (หีบสมบัติ)
 */
public abstract class CatchItem implements Sellable {

    private String name;

    public CatchItem(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }

    // --------------------------------
    // พฤติกรรมตอนดึง (คลาสลูกกำหนดเอง)
    // --------------------------------

    /**
     * ความตึงของสายที่เพิ่มขึ้นต่อวินาที ขณะผู้เล่นกำลังดึง
     *
     * @param time เวลาที่ดึงมาแล้ว (วินาที) ใช้ทำให้ปลาดิ้นเป็นจังหวะ
     */
    public abstract double getTensionRate(double time);

    /** ของว่ายหนี/จมกลับออกไปเร็วแค่ไหน ตอนผู้เล่นปล่อยสาย (% ต่อวินาที) */
    public abstract double getEscapeSpeed();

    /**
     * ต้านแรงรอกแค่ไหน
     * 1.0 = ดึงได้เต็มความเร็วรอก, มากกว่า 1.0 = เบา ดึงง่ายกว่าปกติ
     */
    public abstract double getReelFactor();

    /** ตอนติดเบ็ด จะพุ่งหนีออกไปไกลขึ้นกี่ % (ของที่ไม่มีชีวิต = 0) */
    public abstract double getRunDistance();

    /** ตอนนี้กำลังกระชากแรงอยู่หรือไม่ (ค่าเริ่มต้น: ไม่กระชาก) */
    public boolean isStruggling(double time) {
        return false;
    }

    /**
     * ความเร็วที่ของลากทุ่นกลับออกไป แม้ผู้เล่นกำลังดึงอยู่ (% ต่อวินาที)
     * ค่าเริ่มต้น 0 = ไม่ลาก (ปลาปกติ ขยะ หีบ) — ปลาบอสจะ override ให้พุ่งหนีเป็นช่วง ๆ
     *
     * @param time เวลาที่ดึงมาแล้ว (วินาที)
     */
    public double getPullBackSpeed(double time) {
        return 0;
    }

    /** ตัวคูณแรงดึงตามน้ำหนัก (ค่าเริ่มต้น 1.0; Fish override ให้ตัวหนักดิ้นแรงขึ้น) */
    public double getWeightFactor() {
        return 1.0;
    }

    // --------------------------------
    // ข้อมูลสำหรับแสดงผล
    // --------------------------------

    /** ประเภท/ระดับ เช่น "Rare", "Junk", "Treasure" (ใช้เลือกสีและจำนวนประกาย) */
    public abstract String getRarity();

    /** ข้อความหัวเรื่องตอนดึงขึ้นมาได้ (คลาสลูก override ได้) */
    public String getCatchMessage() {
        return "YOU CAUGHT " + getName() + "!";
    }

    /** รายละเอียดที่แสดงในกรอบผล เช่น น้ำหนักและราคา (คลาสลูกกำหนดเอง) */
    public abstract String getResultText();
}
