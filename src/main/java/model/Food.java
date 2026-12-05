package model;

import data.RecipeData;
import model.buff.Buff;
import system.GrillingSystem;

/**
 * อาหาร 1 จานที่ย่างเสร็จแล้ว เก็บไว้ในกระเป๋าเพื่อกินทีหลังได้
 *
 * จำผลการย่างไว้ด้วย (Perfect / Good / Burnt) เพราะผลการย่างกำหนดเวลาบัฟ
 * → จาน Perfect ที่เก็บไว้ กินทีหลังก็ยังได้บัฟนานกว่า
 * อาหารไม่บูด เก็บได้นานเท่าไรก็ได้
 */
public class Food {

    private final Recipe recipe;
    private final String result;   // GrillingSystem.PERFECT / GOOD / BURNT

    /**
     * @param recipe สูตรอาหาร
     * @param result ผลการย่าง
     */
    public Food(Recipe recipe, String result) {
        this.recipe = recipe;
        this.result = result;
    }

    public Recipe getRecipe() {
        return recipe;
    }

    public String getName() {
        return recipe.getName();
    }

    public String getResult() {
        return result;
    }

    /** เวลาบัฟที่จะได้ตอนกิน (วินาที) = เวลาของสูตร x ตัวคูณผลการย่าง */
    public double getBuffSeconds() {
        return recipe.getBaseSeconds() * GrillingSystem.getDurationMultiplier(result);
    }

    /** กินแล้วได้บัฟอะไร (สร้างบัฟใหม่ทุกครั้งที่เรียก) */
    public Buff createBuff() {
        return Buff.createBuff(recipe.getBuffType(), getBuffSeconds());
    }

    /** ข้อความเซฟ "ชื่ออาหาร:ผลการย่าง" เช่น "Fish Soup:Perfect" */
    public String getSaveCode() {
        return getName() + ":" + result;
    }

    /**
     * สร้างอาหารจากข้อความเซฟ
     *
     * @return อาหาร หรือ null ถ้าชื่ออาหาร/ผลการย่างไม่ถูกต้อง
     */
    public static Food createFromCode(String code) {
        String[] parts = code.split(":");
        if (parts.length != 2) {
            return null;
        }

        Recipe recipe = RecipeData.findRecipe(parts[0]);
        String result = parts[1];
        boolean validResult = result.equals(GrillingSystem.PERFECT)
                || result.equals(GrillingSystem.GOOD)
                || result.equals(GrillingSystem.BURNT);

        if (recipe == null || !validResult) {
            return null;
        }
        return new Food(recipe, result);
    }
}
