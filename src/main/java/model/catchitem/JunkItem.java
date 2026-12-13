package model.catchitem;

/**
 * ขยะที่ดึงขึ้นมาจากน้ำ: รองเท้าบู๊ต กระป๋อง สาหร่าย
 *
 * - ไม่มีชีวิต จึงไม่ดิ้นและไม่พุ่งหนี ดึงง่ายกว่าปลา Common
 * - ขายได้นิดหน่อย (1-3 coins) ยกเว้นสาหร่ายที่เก็บไว้ทำอาหารทีหลัง
 * - ไม่ถูกบันทึกลงสมุดสะสมปลา
 */
public class JunkItem extends CatchItem {

    public static final String OLD_BOOT = "Old Boot";
    public static final String TIN_CAN = "Tin Can";
    public static final String SEAWEED = "Seaweed";

    /** ชื่อขยะทุกชนิด (ใช้วนตอนแสดงผลและเซฟ) */
    public static final String[] ALL_NAMES = {OLD_BOOT, TIN_CAN, SEAWEED};

    private int sellPrice;

    /**
     * @param name ชื่อขยะ เช่น JunkItem.OLD_BOOT (ราคาขายกำหนดจากชื่อ)
     */
    public JunkItem(String name) {
        super(name);
        this.sellPrice = priceOf(name);
    }

    /** ราคาขายของขยะแต่ละชนิด */
    public static int priceOf(String name) {
        if (name.equals(OLD_BOOT)) {
            return 3;
        } else if (name.equals(SEAWEED)) {
            return 2;
        } else {
            return 1;   // Tin Can และชื่ออื่น ๆ
        }
    }

    /** สาหร่ายเก็บไว้ทำอาหาร (Seaweed Snack) ร้านจึงไม่รับซื้อ */
    public boolean isSeaweed() {
        return getName().equals(SEAWEED);
    }

    @Override
    public int getSellPrice() {
        return sellPrice;
    }

    // --------------------------------
    // ดึงง่าย: สายตึงช้า ไม่ดิ้น ไม่พุ่งหนี
    // --------------------------------

    @Override
    public double getTensionRate(double time) {
        return 10;   // ปลา Common = 22
    }

    @Override
    public double getEscapeSpeed() {
        return 3;    // ปลา Common = 6
    }

    @Override
    public double getReelFactor() {
        return 1.2;  // เบา ดึงได้เร็วกว่าความเร็วรอกปกติ
    }

    @Override
    public double getRunDistance() {
        return 0;
    }

    // --------------------------------
    // แสดงผล
    // --------------------------------

    @Override
    public String getRarity() {
        return "Junk";
    }

    @Override
    public String getCatchMessage() {
        return "JUST JUNK... " + getName().toUpperCase() + "!";
    }

    @Override
    public String getResultText() {
        if (isSeaweed()) {
            return "[Junk]\nKeep it for cooking later!";
        }
        return "[Junk]\nSell Price: " + sellPrice + " Coins";
    }
}
