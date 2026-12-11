package model.quest;

import model.catchitem.CatchItem;
import model.catchitem.Fish;

/**
 * เควสจับปลาตอนกลางคืน (ชนิดไหนก็ได้) เช่น "Catch 3 fish at night"
 */
public class NightCatchQuest extends Quest {

    /**
     * @param target จำนวนตัวที่ต้องจับตอนกลางคืน
     */
    public NightCatchQuest(int target) {
        super(target, "Premium Bait", 2);
    }

    /** นับเฉพาะปลาที่จับได้ตอนกลางคืน */
    @Override
    public boolean matches(CatchItem item, boolean night, boolean deepWater) {
        return (item instanceof Fish) && night;
    }

    @Override
    public String getDescription() {
        return "Catch " + getTarget() + " fish at night";
    }

    @Override
    public String getType() {
        return "Night";
    }
}
