package data;

import model.Recipe;
import model.Seasoning;
import model.buff.BiteSpeedBuff;
import model.buff.CastBuff;
import model.buff.JunkGuardBuff;
import model.buff.LuckBuff;
import model.buff.TensionBuff;

import java.util.ArrayList;

/**
 * สูตรอาหารทั้งหมด 5 เมนู และเครื่องปรุงที่ขายในร้าน (แบบเดียวกับ FishData)
 *
 * | อาหาร          | วัตถุดิบ                                       | บัฟ                    | เวลา | ความเร็วย่าง |
 * | Grilled Fish   | ปลา Common 1                                  | ปลากินเหยื่อเร็วขึ้น 30% | 60  | x1.5 |
 * | Fish Soup      | ปลา Uncommon 1 + ปลาอะไรก็ได้ 1 + Herbs        | เหวี่ยงไกลขึ้น +40       | 90  | x2.0 |
 * | Fish Steak     | ปลา Rare 1 + Salt &amp; Pepper                    | สายรับแรงตึง +25%       | 90  | x2.0 |
 * | Seafood Feast  | ปลา Epic 1 + ปลาอะไรก็ได้ 2 + Spice Box        | ปลา Rare+ บ่อยขึ้น      | 120 | x2.5 |
 * | Seaweed Snack  | สาหร่าย 2                                      | ขยะลดลงครึ่งหนึ่ง        | 60  | x1.5 |
 */
public final class RecipeData {

    // ชื่อเครื่องปรุง คู่กับราคา (SEASONING_NAMES[i] คู่กับ SEASONING_PRICES[i])
    public static final String[] SEASONING_NAMES = {
            Seasoning.HERBS, Seasoning.SALT_PEPPER, Seasoning.SPICE_BOX
    };
    public static final int[] SEASONING_PRICES = {20, 40, 100};

    private static final ArrayList<Recipe> ALL_RECIPES = createAllRecipes();

    private RecipeData() {
        // ใช้ผ่านเมธอด static เท่านั้น
    }

    private static ArrayList<Recipe> createAllRecipes() {
        ArrayList<Recipe> list = new ArrayList<>();

        // new Recipe(ชื่อ, ระดับปลาหลัก, ปลาเพิ่ม, เครื่องปรุง, สาหร่าย, บัฟ, เวลา, ความเร็วย่าง)
        list.add(new Recipe(BiteSpeedBuff.FOOD_NAME, "Common", 0, null, 0, BiteSpeedBuff.TYPE, 60, 1.5));
        list.add(new Recipe(CastBuff.FOOD_NAME, "Uncommon", 1, Seasoning.HERBS, 0, CastBuff.TYPE, 90, 2.0));
        list.add(new Recipe(TensionBuff.FOOD_NAME, "Rare", 0, Seasoning.SALT_PEPPER, 0, TensionBuff.TYPE, 90, 2.0));
        list.add(new Recipe(LuckBuff.FOOD_NAME, "Epic", 2, Seasoning.SPICE_BOX, 0, LuckBuff.TYPE, 120, 2.5));
        list.add(new Recipe(JunkGuardBuff.FOOD_NAME, null, 0, null, 2, JunkGuardBuff.TYPE, 60, 1.5));

        return list;
    }

    public static ArrayList<Recipe> getAllRecipes() {
        return ALL_RECIPES;
    }

    /** หาสูตรจากชื่ออาหาร คืนค่า null ถ้าไม่มี */
    public static Recipe findRecipe(String name) {
        for (Recipe recipe : ALL_RECIPES) {
            if (recipe.getName().equals(name)) {
                return recipe;
            }
        }
        return null;
    }
}
