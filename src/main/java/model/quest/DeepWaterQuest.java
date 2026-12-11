package model.quest;

import model.catchitem.CatchItem;
import model.catchitem.Fish;

/**
 * เควสจับปลาในน้ำลึก (เหวี่ยงจากปลายท่าเรือ) เช่น "Catch 2 fish in deep water"
 * น้ำลึกตรวจด้วย HotspotPlanner.isDeepWater(ตำแหน่งทุ่น) ตอนปลากินเบ็ด
 */
public class DeepWaterQuest extends Quest {

    /**
     * @param target จำนวนตัวที่ต้องจับในน้ำลึก
     */
    public DeepWaterQuest(int target) {
        super(target, "Premium Bait", 2);
    }

    /** นับเฉพาะปลาที่ทุ่นอยู่ในน้ำลึก */
    @Override
    public boolean matches(CatchItem item, boolean night, boolean deepWater) {
        return (item instanceof Fish) && deepWater;
    }

    @Override
    public String getDescription() {
        return "Catch " + getTarget() + " fish in deep water";
    }

    @Override
    public String getType() {
        return "Deep";
    }
}
