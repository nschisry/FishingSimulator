package model.quest;

import model.CatchItem;
import model.Fish;

/**
 * เควสจับปลาที่หายากตั้งแต่ระดับที่กำหนดขึ้นไป เช่น "Catch 1 Rare+ fish"
 * (ได้ปลาระดับสูงกว่าก็นับด้วย เช่น เควส Rare+ แล้วได้ Epic = นับ)
 */
public class CatchRarityQuest extends Quest {

    private final String minRarity;

    /**
     * @param minRarity ระดับต่ำสุดที่นับ: "Uncommon", "Rare" หรือ "Epic"
     * @param target    จำนวนตัวที่ต้องจับ
     */
    public CatchRarityQuest(String minRarity, int target) {
        super(target, rewardBaitFor(minRarity), rewardAmountFor(minRarity));
        this.minRarity = minRarity;
    }

    /** นับเฉพาะปลาที่ระดับความหายากไม่ต่ำกว่า minRarity */
    @Override
    public boolean matches(CatchItem item, boolean night, boolean deepWater) {
        if (item instanceof Fish) {
            return rarityRank(item.getRarity()) >= rarityRank(minRarity);
        }
        return false;
    }

    @Override
    public String getDescription() {
        return "Catch " + getTarget() + " " + minRarity + "+ fish";
    }

    @Override
    public String getType() {
        return "Rarity";
    }

    @Override
    public String getParameter() {
        return minRarity;
    }

    public String getMinRarity() {
        return minRarity;
    }

    // =================================
    // รางวัลตามระดับที่ต้องจับ
    // =================================

    private static String rewardBaitFor(String minRarity) {
        int rank = rarityRank(minRarity);

        if (rank >= 3) {
            return "Legendary Bait";   // Epic ขึ้นไป
        } else if (rank == 2) {
            return "Premium Bait";     // Rare ขึ้นไป
        }
        return "Quality Bait";         // Uncommon ขึ้นไป
    }

    private static int rewardAmountFor(String minRarity) {
        int rank = rarityRank(minRarity);

        if (rank >= 3) {
            return 1;
        } else if (rank == 2) {
            return 2;
        }
        return 3;
    }
}
