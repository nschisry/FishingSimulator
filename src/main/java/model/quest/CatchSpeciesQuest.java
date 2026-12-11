package model.quest;

import data.FishData;
import model.catchitem.CatchItem;
import model.catchitem.Fish;

/**
 * เควสจับปลาชนิดที่กำหนด เช่น "Catch 2 Salmon"
 * รางวัลขึ้นกับความหายากของปลาชนิดนั้น (ยิ่งหายาก รางวัลยิ่งดี)
 */
public class CatchSpeciesQuest extends Quest {

    private final String fishName;

    /**
     * @param fishName ชื่อปลาที่ต้องจับ
     * @param target   จำนวนตัวที่ต้องจับ
     */
    public CatchSpeciesQuest(String fishName, int target) {
        super(target, rewardBaitFor(fishName), rewardAmountFor(fishName));
        this.fishName = fishName;
    }

    /** นับเฉพาะปลา (instanceof Fish) ที่ชื่อตรงกัน */
    @Override
    public boolean matches(CatchItem item, boolean night, boolean deepWater) {
        if (item instanceof Fish) {
            return item.getName().equals(fishName);
        }
        return false;
    }

    @Override
    public String getDescription() {
        // ปลาทะเลบอกแผนที่ไว้ด้วย ผู้เล่นจะได้รู้ว่าต้องนั่งเรือไป
        if (FishData.isSeaFish(fishName)) {
            return "Catch " + getTarget() + " " + fishName + " (Sea)";
        }
        return "Catch " + getTarget() + " " + fishName;
    }

    @Override
    public String getType() {
        return "Species";
    }

    @Override
    public String getParameter() {
        return fishName;
    }

    public String getFishName() {
        return fishName;
    }

    // =================================
    // รางวัลตามความหายากของปลา
    // =================================

    /** ระดับความหายากของปลาชนิดนี้ (ไม่รู้จักชื่อ = Common) */
    private static String rarityOf(String fishName) {
        Fish fish = FishData.createFish(fishName);
        if (fish == null) {
            return "Common";
        }
        return fish.getRarity();
    }

    private static String rewardBaitFor(String fishName) {
        int rank = rarityRank(rarityOf(fishName));

        if (rank >= 2) {
            return "Legendary Bait";   // Rare ขึ้นไป
        } else if (rank == 1) {
            return "Premium Bait";     // Uncommon
        }
        return "Quality Bait";         // Common
    }

    private static int rewardAmountFor(String fishName) {
        int rank = rarityRank(rarityOf(fishName));

        if (rank >= 2) {
            return 1;
        } else if (rank == 1) {
            return 2;
        }
        return 3;
    }
}
