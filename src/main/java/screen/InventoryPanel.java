package screen;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import data.BossData;
import model.Bait;
import model.BossFish;
import model.Fish;
import model.FishCollection;
import model.Food;
import model.Inventory;
import model.JunkItem;
import model.Player;
import system.GrillingSystem;
import model.equipment.Equipment;

import java.util.ArrayList;
import java.util.function.Consumer;

/**
 * หน้ากระเป๋าของผู้เล่น
 * แสดงอุปกรณ์ เหยื่อ ของแปลก ถ้วยบอส และปลาที่จับได้ พร้อมรูป
 *
 * หัวข้อด้านบนกับปุ่ม CLOSE อยู่กับที่ ส่วนเนื้อหาทั้งหมดอยู่ใน ScrollPane เดียว
 * (เนื้อหายาวแค่ไหนก็เลื่อนดูได้ ไม่ถูกบีบจนมองไม่เห็น)
 */
public class InventoryPanel extends VBox {

    private static final int FISH_COLUMNS = 4;

    // สิ่งที่ทำเมื่อกดปุ่ม SHOW ที่ปลา (GameScreen จะให้ตัวละครชูปลาโชว์)
    private final Consumer<Fish> onShow;

    // สิ่งที่ทำเมื่อกดปุ่ม EAT ที่อาหาร (GameScreen จะให้กินแล้วได้บัฟ)
    private final Consumer<Food> onEat;

    /**
     * @param onClose เมื่อกดปิด
     * @param onShow  เมื่อกดปุ่ม SHOW ที่ปลาตัวไหน จะส่งปลาตัวนั้นมาให้
     * @param onEat   เมื่อกดปุ่ม EAT ที่อาหารจานไหน จะส่งจานนั้นมาให้
     */
    public InventoryPanel(Player player, Runnable onClose, Consumer<Fish> onShow, Consumer<Food> onEat) {
        super(10);
        this.onShow = onShow;
        this.onEat = onEat;

        setAlignment(Pos.TOP_CENTER);
        setPadding(new Insets(18));
        setMaxSize(780, 600);
        setPrefSize(780, 600);
        setFocusTraversable(true);
        UIStyle.stylePanel(this);

        Label title = UIStyle.createLabel("INVENTORY", 28);
        title.setTextFill(Color.web(UIStyle.GOLD));

        ArrayList<Fish> fishes = player.getInventory().getFishes();

        Label summary = UIStyle.createLabel(
                "Coins: " + player.getCoins()
                        + "     Fish: " + fishes.size()
                        + "     Total value: " + player.getInventory().getTotalValue(),
                15
        );

        // ---------- อุปกรณ์และเหยื่อ ----------
        HBox equipmentRow = new HBox(12);
        equipmentRow.setAlignment(Pos.CENTER);
        for (Equipment equipment : player.getEquipmentList()) {
            equipmentRow.getChildren().add(createEquipmentCard(equipment));
        }

        HBox baitRow = new HBox(10);
        baitRow.setAlignment(Pos.CENTER);
        for (Bait bait : player.getBaits()) {
            baitRow.getChildren().add(createBaitCard(bait));
        }

        // ---------- ของแปลก (ขยะ) ----------
        HBox itemRow = new HBox(10);
        itemRow.setAlignment(Pos.CENTER);
        for (String junkName : JunkItem.ALL_NAMES) {
            int count = player.getInventory().getJunkCount(junkName);
            if (count > 0) {
                itemRow.getChildren().add(createJunkCard(junkName, count));
            }
        }

        // ---------- อาหารที่เก็บไว้ (กด EAT เพื่อกิน) ----------
        HBox foodRow = new HBox(10);
        foodRow.setAlignment(Pos.CENTER);
        for (Food food : player.getInventory().getFoods()) {
            foodRow.getChildren().add(createFoodCard(food));
        }

        // ---------- ถ้วยบอส (จับได้แล้ว ชนิดละ 1 ใบ: โชว์ได้ แต่ขายไม่ได้) ----------
        HBox trophyRow = new HBox(10);
        trophyRow.setAlignment(Pos.CENTER);
        FishCollection collection = player.getCollection();

        for (BossFish boss : BossData.getAllBosses()) {
            if (collection.hasDiscovered(boss.getName())) {
                trophyRow.getChildren().add(createTrophyCard(boss.getName(), collection));
            }
        }

        // ---------- ปลา ----------
        VBox fishArea;

        if (fishes.isEmpty()) {
            Label empty = UIStyle.createLabel("No fish yet! Go catch some.", 15);
            empty.setTextFill(Color.web("#D8C9A3"));

            fishArea = new VBox(empty);
            fishArea.setAlignment(Pos.CENTER);
            fishArea.setPadding(new Insets(30));
        } else {
            GridPane grid = new GridPane();
            grid.setHgap(10);
            grid.setVgap(10);
            grid.setAlignment(Pos.CENTER);

            for (int i = 0; i < fishes.size(); i++) {
                grid.add(createFishCard(fishes.get(i)), i % FISH_COLUMNS, i / FISH_COLUMNS);
            }

            fishArea = new VBox(grid);
            fishArea.setAlignment(Pos.CENTER);
        }

        Button closeButton = UIStyle.createButton("CLOSE (ESC)");
        closeButton.setFocusTraversable(false);
        closeButton.setOnAction(event -> onClose.run());

        setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                onClose.run();
                event.consume();
            }
        });

        // ---------- เนื้อหาที่เลื่อนได้ ----------
        VBox content = new VBox(10);
        content.setAlignment(Pos.TOP_CENTER);
        content.setPadding(new Insets(4, 4, 12, 4));

        content.getChildren().addAll(
                createSectionLabel("EQUIPMENT"),
                equipmentRow,
                createSectionLabel("BAIT"),
                baitRow
        );

        // แสดงหัวข้อ ITEMS / TROPHIES เฉพาะตอนมีของ (ไม่มี = ไม่เปลืองพื้นที่)
        if (!foodRow.getChildren().isEmpty()) {
            content.getChildren().addAll(
                    createSectionLabel("FOOD  " + player.getInventory().getFoods().size() + "/" + Inventory.MAX_FOOD),
                    foodRow);
        }
        if (!itemRow.getChildren().isEmpty()) {
            content.getChildren().addAll(createSectionLabel("ITEMS"), itemRow);
        }
        if (!trophyRow.getChildren().isEmpty()) {
            content.getChildren().addAll(createSectionLabel("TROPHIES"), trophyRow);
        }

        content.getChildren().addAll(createSectionLabel("FISH"), fishArea);

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setFocusTraversable(false);
        scroll.setStyle("-fx-background: #3A2614; -fx-background-color: transparent;");

        // ScrollPane ได้พื้นที่ที่เหลือทั้งหมด (หัวข้อด้านบนกับปุ่ม CLOSE ไม่ถูกบีบ)
        VBox.setVgrow(scroll, Priority.ALWAYS);

        getChildren().addAll(title, summary, scroll, closeButton);
    }

    // =================================
    // การ์ดแต่ละแบบ
    // =================================

    private VBox createEquipmentCard(Equipment equipment) {
        Label name = UIStyle.createLabel(equipment.getName() + "  Lv." + equipment.getLevel(), 12);
        Label effect = UIStyle.createLabel(equipment.getEffectText(), 10);
        effect.setTextFill(Color.web("#D8C9A3"));

        VBox card = new VBox(4,
                ItemArt.createEquipmentCanvas(equipment.getName(), equipment.getLevel(), 2.5),
                name,
                effect
        );
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(8));
        card.setPrefWidth(230);
        UIStyle.centerCardText(card, 214);
        card.setStyle(cardStyle());
        return card;
    }

    private VBox createBaitCard(Bait bait) {
        String amount = bait.isUnlimited() ? "Unlimited" : "x " + bait.getQuantity();

        Label name = UIStyle.createLabel(bait.getName(), 10);
        Label count = UIStyle.createLabel(amount, 12);

        // เหยื่อหมด ให้ตัวเลขเป็นสีแดง
        if (!bait.isUnlimited() && bait.getQuantity() == 0) {
            count.setTextFill(Color.web("#FF6B6B"));
        }

        VBox card = new VBox(2, ItemArt.createCanvas(bait.getName(), 2.5), name, count);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(6));
        card.setPrefWidth(135);
        UIStyle.centerCardText(card, 123);
        card.setStyle(cardStyle());
        return card;
    }

    /** การ์ดอาหาร: รูป ชื่อ ผลการย่าง เวลาบัฟ และปุ่ม EAT */
    private VBox createFoodCard(Food food) {
        Label name = UIStyle.createLabel(food.getName(), 11);
        name.setTextFill(Color.web(UIStyle.GOLD));

        // ผลการย่าง: Perfect เขียว, Burnt แดง, Good ปกติ
        Label result = UIStyle.createLabel(food.getResult(), 11);
        if (food.getResult().equals(GrillingSystem.PERFECT)) {
            result.setTextFill(Color.web("#7BE07B"));
        } else if (food.getResult().equals(GrillingSystem.BURNT)) {
            result.setTextFill(Color.web("#FF6B6B"));
        }

        int seconds = (int) food.getBuffSeconds();
        Label time = UIStyle.createLabel(
                "Buff " + (seconds / 60) + ":" + String.format("%02d", seconds % 60), 10);
        time.setTextFill(Color.web("#D8C9A3"));

        Button eatButton = UIStyle.createButton("EAT");
        eatButton.setFocusTraversable(false);
        eatButton.setOnAction(event -> onEat.accept(food));

        VBox card = new VBox(2, ItemArt.createCanvas(food.getName(), 2.5), name, result, time, eatButton);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(6));
        card.setPrefWidth(135);
        UIStyle.centerCardText(card, 123);
        card.setStyle(cardStyle());
        return card;
    }

    /** การ์ดขยะ: รูป ชื่อ จำนวน และราคา (สาหร่ายบอกว่าเก็บไว้ทำอาหาร) */
    private VBox createJunkCard(String junkName, int count) {
        String priceText = junkName.equals(JunkItem.SEAWEED)
                ? "For cooking"
                : JunkItem.priceOf(junkName) + " coins each";

        Label name = UIStyle.createLabel(junkName, 10);
        name.setTextFill(UIStyle.rarityColor("Junk"));

        Label amount = UIStyle.createLabel("x " + count, 12);

        Label price = UIStyle.createLabel(priceText, 10);
        price.setTextFill(Color.web("#D8C9A3"));

        VBox card = new VBox(2, ItemArt.createCanvas(junkName, 2.5), name, amount, price);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(6));
        card.setPrefWidth(135);
        UIStyle.centerCardText(card, 123);
        card.setStyle(cardStyle());
        return card;
    }

    /**
     * การ์ดถ้วยบอส: รูป ชื่อ น้ำหนักที่หนักที่สุด จำนวนครั้งที่จับได้ และปุ่ม SHOW
     * บอสไม่ได้อยู่ในรายการปลาของกระเป๋า จึงไม่มีราคาและขายไม่ได้
     */
    private VBox createTrophyCard(String bossName, FishCollection collection) {
        double bestWeight = collection.getBestWeight(bossName);

        Label name = UIStyle.createLabel(bossName, 12);
        name.setTextFill(UIStyle.rarityColor(BossFish.MYTHIC));

        Label rarity = UIStyle.createLabel(BossFish.MYTHIC + "  ·  BOSS", 10);
        rarity.setTextFill(UIStyle.rarityColor(BossFish.MYTHIC));

        Label info = UIStyle.createLabel(
                "Best " + String.format("%.1f", bestWeight) + " kg   x" + collection.getCaughtCount(bossName),
                10
        );

        Label notForSale = UIStyle.createLabel("Trophy - not for sale", 10);
        notForSale.setTextFill(Color.web("#D8C9A3"));

        // ชูบอสด้วยท่าชูปลาเดิม (สร้างบอสตัวใหม่ น้ำหนักเท่าตัวที่หนักที่สุด)
        Button showButton = UIStyle.createButton("SHOW");
        showButton.setFocusTraversable(false);
        showButton.setOnAction(event -> {
            BossFish trophy = BossData.createBoss(bossName);
            trophy.setWeight(bestWeight);
            onShow.accept(trophy);
        });

        VBox card = new VBox(3,
                FishArt.createCanvas(bossName, 3),
                name, rarity, info, notForSale, showButton);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(6));
        card.setPrefWidth(230);
        UIStyle.centerCardText(card, 218);
        card.setStyle(cardStyle() + "-fx-border-color: #FF5E7E; -fx-border-width: 2; -fx-border-radius: 8;");
        return card;
    }

    private VBox createFishCard(Fish fish) {
        // ตัวเรืองแสงมี ★ หน้าชื่อ และป้าย SHINY ต่อท้ายระดับ
        String nameText = fish.isShiny() ? "★ " + fish.getName() : fish.getName();
        String rarityText = fish.isShiny() ? fish.getRarity() + "  ·  SHINY" : fish.getRarity();

        Label name = UIStyle.createNameLabel(nameText, 12, 158);
        name.setTextFill(UIStyle.rarityColor(fish.getRarity()));

        Label rarity = UIStyle.createLabel(rarityText, 10);
        rarity.setTextFill(UIStyle.rarityColor(fish.getRarity()));

        Label info = UIStyle.createLabel(
                String.format("%.2f kg", fish.getWeight()) + "   " + fish.getSellPrice() + " coins",
                10
        );

        Button showButton = UIStyle.createButton("SHOW");
        showButton.setFocusTraversable(false);
        showButton.setOnAction(event -> onShow.accept(fish));

        VBox card = new VBox(3,
                FishArt.createCanvas(fish.getName(), 3, fish.isShiny()),
                name, rarity, info, showButton);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(6));
        card.setPrefWidth(170);
        UIStyle.centerCardText(card, 158);
        card.setStyle(cardStyle());
        return card;
    }

    private Label createSectionLabel(String text) {
        Label label = UIStyle.createLabel(text, 13);
        label.setTextFill(Color.web("#D8C9A3"));
        return label;
    }

    private String cardStyle() {
        return "-fx-background-color: rgba(255, 244, 214, 0.10);"
                + "-fx-background-radius: 8;";
    }
}
