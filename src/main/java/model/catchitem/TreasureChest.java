package model.catchitem;

/**
 * หีบสมบัติที่ดึงขึ้นมาจากน้ำ
 *
 * ข้างในเป็นเหยื่อดี (ไม่ใช่เงินก้อนใหญ่ เพราะเงินในเกมหาง่ายอยู่แล้ว)
 * ของข้างในถูกสุ่มตอนสร้างหีบ (ใน FishingSystem) แล้วเปิดทันทีตอนดึงขึ้นมาได้
 * หีบจึงไม่ถูกเก็บไว้ใน Inventory
 */
public class TreasureChest extends CatchItem {

    public static final String NAME = "Treasure Chest";

    private String rewardBaitName;
    private int rewardAmount;

    /**
     * @param rewardBaitName ชื่อเหยื่อที่อยู่ในหีบ เช่น "Premium Bait"
     * @param rewardAmount   จำนวนเหยื่อ
     */
    public TreasureChest(String rewardBaitName, int rewardAmount) {
        super(NAME);
        this.rewardBaitName = rewardBaitName;
        this.rewardAmount = rewardAmount;
    }

    public String getRewardBaitName() {
        return rewardBaitName;
    }

    public int getRewardAmount() {
        return rewardAmount;
    }

    /** หีบเปิดทันที ไม่ได้เอาไปขาย */
    @Override
    public int getSellPrice() {
        return 0;
    }

    // --------------------------------
    // หนักแต่ไม่ดิ้น: ดึงช้ากว่าปลา Common เล็กน้อย
    // --------------------------------

    @Override
    public double getTensionRate(double time) {
        return 14;
    }

    @Override
    public double getEscapeSpeed() {
        return 4;
    }

    @Override
    public double getReelFactor() {
        return 0.8;   // หนัก ดึงได้แค่ 80% ของความเร็วรอก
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
        return "Treasure";
    }

    @Override
    public String getCatchMessage() {
        return "TREASURE CHEST!";
    }

    @Override
    public String getResultText() {
        return "[Treasure]\nInside: " + rewardAmount + "x " + rewardBaitName;
    }
}
