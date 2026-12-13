package model.catchitem;

/**
 * คลาสแม่ของปลาทุกชนิด (สืบทอดจาก CatchItem เหมือนขยะและหีบสมบัติ)
 *
 * ปลาทุกตัวมีชื่อ ราคา และน้ำหนัก เหมือนกัน
 * แต่ "วิธีดิ้น" ต่างกันตามความหายาก จึงให้คลาสลูกเป็นคนกำหนด
 * ผ่านเมธอด abstract getTensionRate() และ getEscapeSpeed() ที่ประกาศไว้ใน CatchItem
 */
public abstract class Fish extends CatchItem {

    private String rarity;
    private int basePrice;
    private double weight;
    private double minWeight;
    private double maxWeight;

    // ตัวเรืองแสง (Shiny) มีประกายวิ้ง ๆ หายาก แต่ราคาขายเท่าตัวปกติ
    private boolean shiny = false;

    public Fish(String name, String rarity, int basePrice,
                double minWeight, double maxWeight) {

        super(name);
        this.rarity = rarity;
        this.basePrice = basePrice;
        this.minWeight = minWeight;
        this.maxWeight = maxWeight;
        this.weight = minWeight;
    }

    // --------------------------------
    // พฤติกรรมตอนดึงปลา: getTensionRate / getEscapeSpeed / getReelFactor / getRunDistance
    // ประกาศเป็น abstract ไว้ใน CatchItem แล้ว คลาสลูก (CommonFish ... LegendaryFish) เป็นคนกำหนด
    // --------------------------------

    /** สร้างปลาชนิดเดียวกันตัวใหม่ (ใช้ตอนสุ่มปลาจากรายการต้นแบบ) */
    public abstract Fish copy();

    /**
     * น้ำหนักเทียบกับปลาชนิดเดียวกัน
     * ตัวเบาสุด = 0.0, ตัวหนักสุด = 1.0
     */
    public double getWeightRatio() {
        if (maxWeight <= minWeight) {
            return 0.0;
        }
        return (weight - minWeight) / (maxWeight - minWeight);
    }

    /**
     * ปลาตัวหนักดิ้นแรงกว่า
     * ตัวเบาสุดของชนิดนั้น = 1.0, ตัวหนักสุด = 1.2
     */
    @Override
    public double getWeightFactor() {
        return 1.0 + 0.2 * getWeightRatio();
    }

    // --------------------------------
    // ข้อมูลทั่วไป
    // --------------------------------

    @Override
    public String getRarity() {
        return rarity;
    }

    public int getBasePrice() {
        return basePrice;
    }

    /**
     * ราคาขาย: ตัวเบาสุดได้ 70% ของราคาพื้นฐาน ตัวหนักสุดได้ 130%
     */
    @Override
    public int getSellPrice() {
        return (int) Math.round(basePrice * (0.7 + 0.6 * getWeightRatio()));
    }

    /** รายละเอียดในกรอบผลตอนตกได้: ระดับ น้ำหนัก ราคา */
    @Override
    public String getResultText() {
        return "[" + rarity + "]\n"
                + "Weight: " + String.format("%.2f", weight) + " kg\n"
                + "Sell Price: " + getSellPrice() + " Coins";
    }

    public double getWeight() {
        return weight;
    }

    public double getMinWeight() {
        return minWeight;
    }

    public double getMaxWeight() {
        return maxWeight;
    }

    public void setWeight(double weight) {
        this.weight = weight;
    }

    /** ปลาตัวนี้เป็นตัวเรืองแสงหรือไม่ */
    public boolean isShiny() {
        return shiny;
    }

    public void setShiny(boolean shiny) {
        this.shiny = shiny;
    }
}
