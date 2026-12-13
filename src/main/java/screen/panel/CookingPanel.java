package screen.panel;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import data.RecipeData;
import exception.MissingIngredientException;
import model.catchitem.Fish;
import model.Inventory;
import model.catchitem.JunkItem;
import model.Player;
import model.Recipe;
import model.Seasoning;
import model.buff.Buff;
import system.CookingSystem;
import system.GrillingSystem;

import java.util.ArrayList;
import java.util.function.Consumer;
import screen.SoundManager;
import screen.UIStyle;
import screen.art.ItemArt;

/**
 * หน้าสูตรอาหารที่กองไฟ (กด E ที่กองไฟ → COOK)
 *
 * แสดงอาหาร 5 เมนู แต่ละแถวมี
 * - ไอคอน ชื่ออาหาร และบัฟที่ได้ (เวลาบัฟปกติ / Perfect)
 * - ปุ่ม COOK + ความเร็วมินิเกม (heat) ใต้ปุ่ม
 * - วัตถุดิบ: มีแล้ว = สีเขียว, ขาด = สีแดง
 * - ปลาที่จะถูกใช้ (ระบบเลือกตัวที่ถูกที่สุดให้)
 * - ปุ่ม COOK กดได้เมื่อวัตถุดิบครบ → ไปมินิเกมย่างปลา
 *
 * กติกาการตรวจวัตถุดิบอยู่ใน CookingSystem คลาสนี้ทำแค่หน้าจอ
 */
public class CookingPanel extends VBox {

    private static final String HAVE_COLOR = "#7BE07B";
    private static final String MISSING_COLOR = "#FF6B6B";

    private final Player player;
    private final CookingSystem cooking;
    private final Consumer<Recipe> onCook;

    private final VBox recipeList = new VBox(6);
    private final Label messageLabel;

    /**
     * @param player  ผู้เล่น (ใช้ของในกระเป๋าและเครื่องปรุง)
     * @param cooking กติกาการทำอาหาร
     * @param onClose เมื่อกดปิด
     * @param onCook  เมื่อกด COOK และวัตถุดิบครบ (ส่งสูตรที่เลือกไปเริ่มมินิเกม)
     */
    public CookingPanel(Player player, CookingSystem cooking, Runnable onClose, Consumer<Recipe> onCook) {
        super(8);
        this.player = player;
        this.cooking = cooking;
        this.onCook = onCook;

        setAlignment(Pos.TOP_CENTER);
        setPadding(new Insets(16));
        // ความสูงรวม: หัวข้อ 36 + 2 บรรทัด 36 + 5 แถว (70 x 5 + ช่องว่าง 24) + ข้อความ 20 + ปุ่ม 36
        //            + ช่องว่าง 40 + ขอบ 32 ≈ 574 → ตั้ง 600 (จอ 720p ยังพอ)
        // ถ้าเตี้ยไป VBox จะหดแถวจนข้อความโดนตัด (บทเรียนจาก QuestPanel)
        setMaxSize(780, 600);
        setPrefSize(780, 600);
        setFocusTraversable(true);
        UIStyle.stylePanel(this);

        Label title = UIStyle.createLabel("CAMPFIRE COOKING", 28);
        title.setTextFill(Color.web(UIStyle.GOLD));

        Label pantryLabel = UIStyle.createLabel(getPantryText(), 13);
        Label buffLabel = UIStyle.createLabel(getCurrentBuffText(), 13);
        buffLabel.setTextFill(Color.web(UIStyle.GOLD));

        messageLabel = UIStyle.createLabel("", 14);

        // ปุ่ม CLOSE + กด ESC ปิดหน้าต่าง (ใช้ร่วมกันทุกหน้าต่าง อยู่ใน UIStyle)
        Button closeButton = UIStyle.createCloseButton(onClose);
        UIStyle.closeOnEscape(this, onClose);

        getChildren().addAll(title, pantryLabel, buffLabel, recipeList, messageLabel, closeButton);

        buildRecipeList();
    }

    // =================================
    // ข้อความด้านบน
    // =================================

    /** เครื่องปรุงและสาหร่ายที่มี เช่น "Herbs 2 · Salt &amp; Pepper 0 · Spice Box 1 · Seaweed 3" */
    private String getPantryText() {
        String text = "";

        for (Seasoning seasoning : player.getSeasonings()) {
            text += seasoning.getName() + " " + seasoning.getQuantity() + "  ·  ";
        }
        text += "Seaweed " + player.getInventory().getJunkCount(JunkItem.SEAWEED);
        return text;
    }

    /** บัฟตอนนี้ + อาหารที่เก็บไว้ในกระเป๋า เช่น "Current: Fish Soup (1:12), Fish Steak (0:40)  ·  Food bag 2/5" */
    private String getCurrentBuffText() {
        String bagText = "Food bag " + player.getInventory().getFoods().size() + "/" + Inventory.MAX_FOOD;

        if (player.getBuffs().isEmpty()) {
            return "No buff right now  ·  " + bagText;
        }

        String text = "Current: ";
        for (int i = 0; i < player.getBuffs().size(); i++) {
            Buff buff = player.getBuffs().get(i);
            if (i > 0) {
                text += ", ";
            }
            text += buff.getFoodName() + " (" + buff.getTimeText() + ")";
        }
        return text + "  ·  " + bagText;
    }

    // =================================
    // รายการอาหาร
    // =================================

    private void buildRecipeList() {
        recipeList.getChildren().clear();

        for (Recipe recipe : RecipeData.getAllRecipes()) {
            recipeList.getChildren().add(createRecipeRow(recipe));
        }
    }

    /** แถวอาหาร 1 เมนู: [ไอคอน] ชื่อ/บัฟ/วัตถุดิบ ....... [COOK] */
    private HBox createRecipeRow(Recipe recipe) {
        Buff sample = Buff.createBuff(recipe.getBuffType(), recipe.getBaseSeconds());

        // บรรทัด 1: ชื่ออาหาร + บัฟและเวลา (Perfect ได้นานขึ้น)
        // ชื่อห้ามถูกบีบ (ถ้าแถวแคบ ให้ตัดคำอธิบายบัฟแทน)
        Label nameLabel = UIStyle.createLabel(recipe.getName(), 16);
        nameLabel.setTextFill(Color.web(UIStyle.GOLD));
        nameLabel.setMinWidth(Region.USE_PREF_SIZE);

        int normalSeconds = (int) CookingSystem.getBuffSeconds(recipe, GrillingSystem.GOOD);
        int perfectSeconds = (int) CookingSystem.getBuffSeconds(recipe, GrillingSystem.PERFECT);
        Label buffLabel = UIStyle.createLabel(
                sample.getDescription() + " · " + normalSeconds + "s (Perfect " + perfectSeconds + "s)", 12);

        HBox nameRow = new HBox(12, nameLabel, buffLabel);
        nameRow.setAlignment(Pos.CENTER_LEFT);

        // บรรทัด 2: วัตถุดิบ สีเขียว/แดง
        HBox ingredientRow = new HBox(10);
        ingredientRow.setAlignment(Pos.CENTER_LEFT);
        ingredientRow.getChildren().add(UIStyle.createLabel("Needs:", 12));

        if (recipe.usesMainFish()) {
            addIngredient(ingredientRow, "1 " + recipe.getMainRarity() + " fish",
                    cooking.hasMainFish(recipe, player));
        }
        if (recipe.getExtraFishCount() > 0) {
            addIngredient(ingredientRow, "+" + recipe.getExtraFishCount() + " any fish",
                    cooking.hasExtraFish(recipe, player));
        }
        if (recipe.usesSeasoning()) {
            addIngredient(ingredientRow, recipe.getSeasoningName(),
                    cooking.hasSeasoning(recipe, player));
        }
        if (recipe.getSeaweedCount() > 0) {
            addIngredient(ingredientRow, recipe.getSeaweedCount() + " Seaweed",
                    cooking.hasSeaweed(recipe, player));
        }

        // บรรทัด 3: ปลาที่จะถูกใช้
        Label usesLabel = UIStyle.createLabel(getUsesText(recipe), 11);
        usesLabel.setTextFill(Color.web("#D8C9A3"));

        VBox info = new VBox(3, nameRow, ingredientRow, usesLabel);

        // ปุ่มทำอาหาร (วัตถุดิบไม่ครบ = กดไม่ได้)
        boolean ready = cooking.canCook(recipe, player);
        Button cookButton = UIStyle.createButton(ready ? "COOK" : "MISSING");
        cookButton.setFocusTraversable(false);
        cookButton.setDisable(!ready);
        cookButton.setOnAction(event -> startCooking(recipe));
        cookButton.setMinWidth(Region.USE_PREF_SIZE);   // ปุ่มห้ามถูกบีบจนเหลือ "..."

        // ความเร็วมินิเกม (heat) เป็นตัวเล็กใต้ปุ่ม — ย้ายออกจากบรรทัดแรกเพราะทำให้แถวกว้างเกิน
        Label heatLabel = UIStyle.createLabel("heat x" + recipe.getGrillSpeed(), 11);
        heatLabel.setTextFill(Color.web("#D8C9A3"));
        heatLabel.setMinWidth(Region.USE_PREF_SIZE);

        VBox buttonColumn = new VBox(4, cookButton, heatLabel);
        buttonColumn.setAlignment(Pos.CENTER);
        buttonColumn.setMinWidth(Region.USE_PREF_SIZE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(12, ItemArt.createCanvas(recipe.getName(), 3), info, spacer, buttonColumn);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(6, 10, 6, 10));
        row.setPrefHeight(70);
        // ห้าม VBox หดแถวให้เตี้ยกว่าที่ตั้งไว้ (บทเรียนจาก QuestPanel)
        row.setMinHeight(Region.USE_PREF_SIZE);
        row.setStyle("-fx-background-color: rgba(255, 244, 214, 0.08); -fx-background-radius: 6;");
        return row;
    }

    /** ป้ายวัตถุดิบ 1 อย่าง: มีแล้วสีเขียว ขาดสีแดง */
    private void addIngredient(HBox row, String text, boolean have) {
        Label label = UIStyle.createLabel(text, 12);
        label.setTextFill(Color.web(have ? HAVE_COLOR : MISSING_COLOR));
        row.getChildren().add(label);
    }

    /** ข้อความบอกปลาที่จะถูกใช้ เช่น "Uses: Bluegill 0.8 kg, Bass 1.2 kg" */
    private String getUsesText(Recipe recipe) {
        if (!recipe.usesMainFish() && recipe.getExtraFishCount() == 0) {
            return "Uses: " + recipe.getSeaweedCount() + " Seaweed from your bag";
        }

        Fish mainFish = cooking.findMainFish(recipe, player.getInventory());
        ArrayList<Fish> extraFish = cooking.findExtraFish(recipe, player.getInventory(), mainFish);

        String text = "";
        if (mainFish != null) {
            text = mainFish.getName() + String.format(" %.1f kg", mainFish.getWeight());
        }
        for (Fish fish : extraFish) {
            if (!text.isEmpty()) {
                text += ", ";
            }
            text += fish.getName() + String.format(" %.1f kg", fish.getWeight());
        }

        if (text.isEmpty()) {
            return "No usable fish (Legendary and shiny fish are never cooked)";
        }
        return "Uses: " + text + " (cheapest first)";
    }

    // =================================
    // กด COOK
    // =================================

    private void startCooking(Recipe recipe) {
        try {
            // ตรวจอีกรอบก่อนเริ่มมินิเกม (ของในกระเป๋าอาจเปลี่ยนไปแล้ว)
            cooking.checkIngredients(recipe, player);
            SoundManager.play("click");
            onCook.accept(recipe);
        } catch (MissingIngredientException e) {
            messageLabel.setText(e.getMessage());
            messageLabel.setTextFill(Color.web(MISSING_COLOR));
            SoundManager.play("fail");
            buildRecipeList();
        }
    }
}
