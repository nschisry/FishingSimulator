package system;

import exception.MissingIngredientException;
import model.catchitem.Fish;
import model.Food;
import model.Inventory;
import model.catchitem.JunkItem;
import model.Player;
import model.Recipe;
import model.Seasoning;

import java.util.ArrayList;

/**
 * กติกาการทำอาหารที่กองไฟ (Java ล้วน ไม่มีโค้ดหน้าจอ จึงเขียน JUnit ทดสอบได้)
 *
 * - ตรวจว่าวัตถุดิบครบไหม (ปลา เครื่องปรุง สาหร่าย)
 * - เลือกปลาที่จะใช้ให้อัตโนมัติ: ตัวที่ราคาขายถูกที่สุด
 *   และไม่ใช้ปลา Legendary กับปลาเรืองแสง (มีค่าเกินกว่าจะเอาไปย่าง)
 * - ทำอาหาร: หักวัตถุดิบ แล้วได้อาหาร 1 จาน (จำผลการย่างไว้) → กินเลย หรือเก็บไว้กินทีหลังก็ได้
 *
 * ปลาที่เอาไปทำอาหารขายไม่ได้แล้ว = ผู้เล่นแลกเงินกับบัฟ
 */
public class CookingSystem {

    // =================================
    // เลือกปลาที่จะใช้
    // =================================

    /** ปลาตัวนี้เอาไปทำอาหารได้ไหม (ไม่ใช้ Legendary และตัวเรืองแสง) */
    public static boolean canUseFish(Fish fish) {
        return !fish.isShiny() && !fish.getRarity().equals("Legendary");
    }

    /**
     * หาปลาหลักของสูตร: ปลาระดับที่กำหนด ตัวที่ราคาขายถูกที่สุด
     *
     * @return ปลาที่จะใช้ หรือ null ถ้าไม่มี (หรือสูตรนี้ไม่ใช้ปลาหลัก)
     */
    public Fish findMainFish(Recipe recipe, Inventory inventory) {
        if (!recipe.usesMainFish()) {
            return null;
        }

        Fish cheapest = null;
        for (Fish fish : inventory.getFishes()) {
            if (canUseFish(fish) && fish.getRarity().equals(recipe.getMainRarity())) {
                if (cheapest == null || fish.getSellPrice() < cheapest.getSellPrice()) {
                    cheapest = fish;
                }
            }
        }
        return cheapest;
    }

    /**
     * หาปลา "อะไรก็ได้" ของสูตร: ตัวที่ราคาถูกที่สุด ไม่ซ้ำกับปลาหลัก
     *
     * @param mainFish ปลาหลักที่เลือกไว้แล้ว (null ได้)
     * @return รายการปลาที่จะใช้ (อาจได้น้อยกว่าที่สูตรต้องการ ถ้าปลาไม่พอ)
     */
    public ArrayList<Fish> findExtraFish(Recipe recipe, Inventory inventory, Fish mainFish) {
        ArrayList<Fish> chosen = new ArrayList<>();

        // เลือกทีละตัว: รอบละ 1 ตัวที่ถูกที่สุดที่ยังไม่ถูกเลือก
        for (int i = 0; i < recipe.getExtraFishCount(); i++) {
            Fish cheapest = null;

            for (Fish fish : inventory.getFishes()) {
                boolean alreadyUsed = (fish == mainFish) || chosen.contains(fish);

                if (canUseFish(fish) && !alreadyUsed) {
                    if (cheapest == null || fish.getSellPrice() < cheapest.getSellPrice()) {
                        cheapest = fish;
                    }
                }
            }

            if (cheapest == null) {
                break;
            }
            chosen.add(cheapest);
        }
        return chosen;
    }

    // =================================
    // ตรวจวัตถุดิบ (หน้าสูตรอาหารใช้แสดงสีเขียว/แดง)
    // =================================

    public boolean hasMainFish(Recipe recipe, Player player) {
        return !recipe.usesMainFish() || findMainFish(recipe, player.getInventory()) != null;
    }

    public boolean hasExtraFish(Recipe recipe, Player player) {
        Inventory inventory = player.getInventory();
        Fish mainFish = findMainFish(recipe, inventory);
        return findExtraFish(recipe, inventory, mainFish).size() >= recipe.getExtraFishCount();
    }

    public boolean hasSeasoning(Recipe recipe, Player player) {
        if (!recipe.usesSeasoning()) {
            return true;
        }
        Seasoning seasoning = player.findSeasoning(recipe.getSeasoningName());
        return seasoning != null && seasoning.getQuantity() >= 1;
    }

    public boolean hasSeaweed(Recipe recipe, Player player) {
        return player.getInventory().getJunkCount(JunkItem.SEAWEED) >= recipe.getSeaweedCount();
    }

    /** วัตถุดิบครบทุกอย่างไหม */
    public boolean canCook(Recipe recipe, Player player) {
        return hasMainFish(recipe, player)
                && hasExtraFish(recipe, player)
                && hasSeasoning(recipe, player)
                && hasSeaweed(recipe, player);
    }

    /**
     * ข้อความบอกวัตถุดิบที่ขาด เช่น "1 Rare fish, Salt &amp; Pepper"
     *
     * @return ข้อความว่าง ถ้าวัตถุดิบครบ
     */
    public String getMissingText(Recipe recipe, Player player) {
        String missing = "";

        if (!hasMainFish(recipe, player)) {
            missing = addText(missing, "1 " + recipe.getMainRarity() + " fish");
        }
        if (!hasExtraFish(recipe, player)) {
            missing = addText(missing, recipe.getExtraFishCount() + " more fish");
        }
        if (!hasSeasoning(recipe, player)) {
            missing = addText(missing, recipe.getSeasoningName());
        }
        if (!hasSeaweed(recipe, player)) {
            missing = addText(missing, recipe.getSeaweedCount() + " Seaweed");
        }
        return missing;
    }

    /** ต่อข้อความด้วยเครื่องหมายจุลภาค */
    private String addText(String text, String more) {
        if (text.isEmpty()) {
            return more;
        }
        return text + ", " + more;
    }

    /**
     * ตรวจวัตถุดิบก่อนเริ่มมินิเกมย่างปลา
     *
     * @throws MissingIngredientException ถ้าวัตถุดิบไม่ครบ
     */
    public void checkIngredients(Recipe recipe, Player player) throws MissingIngredientException {
        String missing = getMissingText(recipe, player);

        if (!missing.isEmpty()) {
            throw new MissingIngredientException(recipe.getName(), missing);
        }
    }

    // =================================
    // ทำอาหาร
    // =================================

    /**
     * ทำอาหารเสร็จ (เรียกหลังจบมินิเกมย่างปลา): หักวัตถุดิบ แล้วได้อาหาร 1 จาน
     * ยังไม่ได้กิน → ผู้เรียกเลือกเองว่าจะกินเลย (player.eatFood) หรือเก็บ (inventory.addFood)
     *
     * @param result ผลการย่าง GrillingSystem.PERFECT / GOOD / BURNT
     * @return อาหารที่ได้
     * @throws MissingIngredientException ถ้าวัตถุดิบไม่ครบ (จะไม่หักอะไรเลย)
     */
    public Food cook(Recipe recipe, Player player, String result) throws MissingIngredientException {
        // ตรวจก่อน ถ้าไม่ครบ exception จะออกไป และบรรทัดล่างจะไม่ทำงาน
        checkIngredients(recipe, player);

        Inventory inventory = player.getInventory();

        // หักปลา (เลือกก่อน แล้วค่อยเอาออก จะได้ไม่เลือกตัวเดิมซ้ำ)
        Fish mainFish = findMainFish(recipe, inventory);
        ArrayList<Fish> extraFish = findExtraFish(recipe, inventory, mainFish);

        if (mainFish != null) {
            inventory.removeFish(mainFish);
        }
        for (Fish fish : extraFish) {
            inventory.removeFish(fish);
        }

        // หักเครื่องปรุงและสาหร่าย
        if (recipe.usesSeasoning()) {
            player.findSeasoning(recipe.getSeasoningName()).use(1);
        }
        if (recipe.getSeaweedCount() > 0) {
            inventory.removeJunk(JunkItem.SEAWEED, recipe.getSeaweedCount());
        }

        // เวลาบัฟตามผลการย่าง
        return new Food(recipe, result);
    }

    /** เวลาบัฟ (วินาที) ของสูตรนี้ ตามผลการย่าง (ใช้แสดงบนหน้าสูตรอาหาร) */
    public static double getBuffSeconds(Recipe recipe, String result) {
        return recipe.getBaseSeconds() * GrillingSystem.getDurationMultiplier(result);
    }
}
