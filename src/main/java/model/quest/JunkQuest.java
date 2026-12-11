package model.quest;

import model.catchitem.CatchItem;
import model.catchitem.JunkItem;

/**
 * เควสเก็บขยะในแม่น้ำ (รองเท้า กระป๋อง สาหร่าย) เช่น "Clean up 2 junk items"
 */
public class JunkQuest extends Quest {

    /**
     * @param target จำนวนขยะที่ต้องเก็บ
     */
    public JunkQuest(int target) {
        super(target, "Quality Bait", 3);
    }

    /** นับเฉพาะขยะ (instanceof JunkItem) ปลาและหีบสมบัติไม่นับ */
    @Override
    public boolean matches(CatchItem item, boolean night, boolean deepWater) {
        return item instanceof JunkItem;
    }

    @Override
    public String getDescription() {
        // 1 ชิ้นใช้คำเอกพจน์ (item) มากกว่า 1 ใช้พหูพจน์ (items)
        String word = (getTarget() == 1) ? "junk item" : "junk items";
        return "Clean up " + getTarget() + " " + word;
    }

    @Override
    public String getType() {
        return "Junk";
    }
}
