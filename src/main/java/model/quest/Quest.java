package model.quest;

import model.catchitem.CatchItem;

/**
 * คลาสแม่ของเควสทุกแบบบนบอร์ดเควส
 *
 * เควสทุกแบบมีเป้าหมาย (จับกี่ชิ้น) ความคืบหน้า และรางวัลเป็นเหยื่อ (ไม่ให้เงิน เพราะเงินหาง่ายอยู่แล้ว)
 * สิ่งที่ต่างกันคือ "ของที่ตกได้ชิ้นนี้นับให้เควสไหม" → คลาสลูกแต่ละตัว override matches() เอง (Polymorphism)
 *
 * คลาสนี้ไม่มีโค้ดหน้าจอ จึงเขียน JUnit ทดสอบได้
 */
public abstract class Quest {

    private final int target;              // ต้องจับให้ครบกี่ชิ้น
    private int progress;                  // จับได้แล้วกี่ชิ้น
    private final String rewardBaitName;   // ชื่อเหยื่อที่เป็นรางวัล
    private final int rewardAmount;        // จำนวนเหยื่อที่ได้

    /**
     * @param target         จำนวนที่ต้องจับให้ครบ
     * @param rewardBaitName ชื่อเหยื่อรางวัล เช่น "Premium Bait"
     * @param rewardAmount   จำนวนเหยื่อรางวัล
     */
    public Quest(int target, String rewardBaitName, int rewardAmount) {
        this.target = Math.max(1, target);
        this.progress = 0;
        this.rewardBaitName = rewardBaitName;
        this.rewardAmount = rewardAmount;
    }

    // =================================
    // เมธอดที่คลาสลูกต้องเขียนเอง
    // =================================

    /**
     * ของที่ตกได้ชิ้นนี้นับให้เควสนี้ไหม
     *
     * @param item      ของที่ดึงขึ้นมาได้ (ปลา ขยะ หรือหีบสมบัติ)
     * @param night     ตกได้ตอนกลางคืนไหม
     * @param deepWater ทุ่นอยู่ในน้ำลึกไหม
     */
    public abstract boolean matches(CatchItem item, boolean night, boolean deepWater);

    /** ข้อความเควสที่แสดงบนบอร์ด เช่น "Catch 2 Salmon" */
    public abstract String getDescription();

    /** ชื่อแบบของเควส (ใช้ตอนเซฟ และกันไม่ให้บอร์ดมีเควสแบบเดียวกันซ้ำ) */
    public abstract String getType();

    /** ค่าเพิ่มเติมของเควส เช่น ชื่อปลา (เควสที่ไม่มีคืนข้อความว่าง) */
    public String getParameter() {
        return "";
    }

    // =================================
    // นับความคืบหน้า
    // =================================

    /**
     * เรียกทุกครั้งที่ดึงของขึ้นมาได้
     *
     * @return true ถ้าของชิ้นนี้นับให้เควสนี้ (ความคืบหน้าเพิ่มขึ้น)
     */
    public boolean onCatch(CatchItem item, boolean night, boolean deepWater) {
        // ทำเสร็จแล้ว ไม่ต้องนับต่อ (รอกดรับรางวัล)
        if (isComplete()) {
            return false;
        }

        if (matches(item, night, deepWater)) {
            progress++;
            return true;
        }
        return false;
    }

    public boolean isComplete() {
        return progress >= target;
    }

    public int getProgress() {
        return progress;
    }

    public int getTarget() {
        return target;
    }

    /** ใช้ตอนโหลดเซฟ (ไม่ให้ติดลบหรือเกินเป้า) */
    public void setProgress(int progress) {
        this.progress = Math.max(0, Math.min(target, progress));
    }

    /** ความคืบหน้าเป็นข้อความ เช่น "1/2" */
    public String getProgressText() {
        return progress + "/" + target;
    }

    // =================================
    // รางวัล
    // =================================

    public String getRewardBaitName() {
        return rewardBaitName;
    }

    public int getRewardAmount() {
        return rewardAmount;
    }

    /** ข้อความรางวัล เช่น "2x Premium Bait" */
    public String getRewardText() {
        return rewardAmount + "x " + rewardBaitName;
    }

    // =================================
    // เซฟ
    // =================================

    /** ข้อความสำหรับเซฟ: แบบ:ค่าเพิ่มเติม:เป้าหมาย:ความคืบหน้า เช่น "Species:Salmon:2:1" */
    public String getSaveCode() {
        return getType() + ":" + getParameter() + ":" + target + ":" + progress;
    }

    // =================================
    // ตัวช่วยที่คลาสลูกใช้ร่วมกัน
    // =================================

    /**
     * ลำดับความหายาก Common = 0 ... Legendary = 4, Mythic (บอส) = 5 (ไม่รู้จัก = -1)
     * ใช้เทียบว่าปลา "หายากตั้งแต่ระดับนี้ขึ้นไป" ไหม
     */
    public static int rarityRank(String rarity) {
        if (rarity.equals("Common")) {
            return 0;
        } else if (rarity.equals("Uncommon")) {
            return 1;
        } else if (rarity.equals("Rare")) {
            return 2;
        } else if (rarity.equals("Epic")) {
            return 3;
        } else if (rarity.equals("Legendary")) {
            return 4;
        } else if (rarity.equals("Mythic")) {
            return 5;   // ปลาบอส → นับในเควส "Epic+" ด้วย
        }
        return -1;
    }
}
