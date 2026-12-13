package model.catchitem;

/**
 * คลาสแม่ของปลาบอส (ปลาในตำนานที่โผล่นาน ๆ ครั้ง)
 *
 * บอสเป็นปลา (extends Fish) จึงใช้มินิเกม ReelingSystem เดิมได้เลย แต่ต่างจากปลาปกติคือ
 * - ระดับความหายาก "Mythic" ใช้กับบอสเท่านั้น (ไม่อยู่ในการสุ่มปลาปกติ)
 * - ขายไม่ได้ ไม่เข้ากระเป๋า → รางวัลคือช่อง Boss ในสมุดสะสม ถ้วยบนแผนที่ และใส่ตู้ปลาได้
 * - พุ่งหนีเป็นช่วง ๆ: ระหว่างพุ่ง สายตึงเร็วขึ้น และลากทุ่นกลับออกไปแม้กำลังดึงอยู่
 *
 * บอสแต่ละตัว (คลาสลูก) กำหนดเองว่า ดิ้นแรงแค่ไหน พุ่งบ่อยแค่ไหน และโผล่เมื่อไร (Polymorphism)
 */
public abstract class BossFish extends Fish {

    /** ระดับความหายากของบอส (สูงกว่า Legendary) */
    public static final String MYTHIC = "Mythic";

    /**
     * @param name      ชื่อบอส
     * @param minWeight น้ำหนักต่ำสุด (kg)
     * @param maxWeight น้ำหนักสูงสุด (kg)
     */
    public BossFish(String name, double minWeight, double maxWeight) {
        super(name, MYTHIC, 0, minWeight, maxWeight);   // ราคา 0 = ขายไม่ได้
    }

    // =================================
    // ค่าที่บอสแต่ละตัวต้องกำหนดเอง
    // =================================

    /** แรงดิ้นปกติ (ความตึงที่เพิ่มต่อวินาทีตอนดึง) */
    protected abstract double getBaseTension();

    /** พุ่งหนีทุก ๆ กี่วินาที */
    protected abstract double getDashInterval();

    /** พุ่งหนีครั้งละกี่วินาที */
    protected abstract double getDashDuration();

    /** ระหว่างพุ่ง สายตึงเร็วขึ้นกี่เท่า */
    protected abstract double getDashTensionMultiplier();

    /** ระหว่างพุ่ง ลากทุ่นกลับออกไปเร็วแค่ไหน (% ต่อวินาที) */
    protected abstract double getDashPullSpeed();

    /** คำใบ้ในสมุดสะสม ตอนยังจับไม่ได้ */
    public abstract String getAppearHint();

    /**
     * ตอนนี้บอสโผล่ได้ไหม (บอสแต่ละตัวมีเงื่อนไขของตัวเอง)
     *
     * @param night       เป็นกลางคืนไหม
     * @param weatherType สภาพอากาศ Weather.CLEAR / RAIN / STORM / FOG
     */
    public abstract boolean canAppear(boolean night, String weatherType);

    // =================================
    // โอกาสโผล่ (บอสแต่ละตัว override ได้)
    // =================================

    /** โอกาสที่เงาจะโผล่ในคืนที่เข้าเงื่อนไข ตอนยังไม่เคยจับบอสตัวนี้ (ค่าเริ่มต้น 40%) */
    public double getFirstChance() {
        return 0.4;
    }

    /** โอกาสที่เงาจะโผล่ หลังจากเคยจับบอสตัวนี้ได้แล้ว (ค่าเริ่มต้น 10%) */
    public double getRepeatChance() {
        return 0.1;
    }

    // =================================
    // พฤติกรรมตอนดึง (ใช้ร่วมกันทุกบอส)
    // =================================

    /**
     * กำลังพุ่งหนีอยู่ไหม
     * ทุก ๆ getDashInterval() วินาที จะพุ่งในช่วงท้ายของรอบ นาน getDashDuration() วินาที
     * เช่น รอบละ 6 วิ พุ่ง 1.5 วิ → พุ่งช่วง 4.5–6, 10.5–12, 16.5–18 ...
     */
    @Override
    public boolean isStruggling(double time) {
        double timeInRound = time % getDashInterval();
        return timeInRound >= getDashInterval() - getDashDuration();
    }

    @Override
    public double getTensionRate(double time) {
        if (isStruggling(time)) {
            return getBaseTension() * getDashTensionMultiplier();
        }
        return getBaseTension();
    }

    @Override
    public double getPullBackSpeed(double time) {
        if (isStruggling(time)) {
            return getDashPullSpeed();
        }
        return 0;
    }

    // =================================
    // ข้อความ
    // =================================

    @Override
    public String getCatchMessage() {
        return "BOSS CAUGHT: " + getName().toUpperCase() + "!";
    }

    /** บอสไม่มีราคาขาย จึงบอกว่าได้ถ้วยรางวัลแทน */
    @Override
    public String getResultText() {
        return "[" + MYTHIC + " BOSS]\n"
                + "Weight: " + String.format("%.1f", getWeight()) + " kg\n"
                + "A trophy was added to your village!";
    }
}
