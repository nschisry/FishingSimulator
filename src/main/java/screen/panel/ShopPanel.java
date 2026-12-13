package screen.panel;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import data.FishData;
import exception.NotEnoughCoinsException;
import exception.UpgradeLockedException;
import model.Bait;
import model.catchitem.Fish;
import model.catchitem.JunkItem;
import model.Player;
import model.Seasoning;
import model.equipment.Equipment;
import system.ShopSystem;

import java.util.ArrayList;
import screen.SoundManager;
import screen.UIStyle;
import screen.art.FishArt;
import screen.art.ItemArt;
import screen.art.SparkleArt;

/**
 * หน้าต่างร้านค้า มี 4 แท็บ
 * 1. SELL FISH  ขายปลา
 * 2. BAIT       ซื้อเหยื่อ
 * 3. SEASONING  ซื้อเครื่องปรุงสำหรับทำอาหารที่กองไฟ
 * 4. UPGRADE    อัปเกรดคันเบ็ด รอก สายเบ็ด
 *
 * กติกาการซื้อขายอยู่ใน ShopSystem คลาสนี้ทำแค่หน้าจอ
 */
public class ShopPanel extends VBox {

    private final Player player;
    private final ShopSystem shop;
    private final Runnable onClose;

    // เรียกทุกครั้งที่ซื้อ/ขาย ให้ GameScreen อัปเดตเงินบนแถบด้านบนทันที (ไม่ต้องรอปิดร้าน)
    private final Runnable onChanged;

    private final Label coinsLabel;
    private final Label messageLabel;

    private final TabPane tabs;
    private final Button closeButton;

    // แถบ "Selling..." ระหว่างขายปลา
    private final VBox sellingBox;
    private final Label sellingLabel;
    private final ProgressBar sellingBar;
    private boolean selling = false;

    private final VBox sellList = new VBox(6);

    // ปลาเรืองแสงที่กดขายไปแล้ว 1 ครั้ง (รอกดยืนยันอีกครั้ง) — null = ไม่มี
    private Fish shinyToConfirm = null;
    private final VBox baitList = new VBox(6);
    private final VBox seasoningList = new VBox(6);
    private final VBox upgradeList = new VBox(8);

    public ShopPanel(Player player, ShopSystem shop, Runnable onClose, Runnable onChanged) {
        super(10);

        this.player = player;
        this.shop = shop;
        this.onClose = onClose;
        this.onChanged = onChanged;

        setAlignment(Pos.TOP_CENTER);
        setPadding(new Insets(18));
        setMaxSize(720, 560);
        setPrefSize(720, 560);
        setFocusTraversable(true);
        UIStyle.stylePanel(this);

        Label title = UIStyle.createLabel("FISHING SHOP", 28);
        title.setTextFill(Color.web(UIStyle.GOLD));

        coinsLabel = UIStyle.createLabel("", 16);

        messageLabel = UIStyle.createLabel("Welcome! What do you need today?", 14);
        messageLabel.setTextFill(Color.web("#D8C9A3"));

        // แท็บ
        tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().add(new Tab("SELL FISH", wrapInScroll(sellList)));
        tabs.getTabs().add(new Tab("BAIT", wrapInScroll(baitList)));
        tabs.getTabs().add(new Tab("SEASONING", wrapInScroll(seasoningList)));
        tabs.getTabs().add(new Tab("UPGRADE", wrapInScroll(upgradeList)));

        // เปลี่ยนแท็บ = ยกเลิกการยืนยันขายปลาเรืองแสงที่ค้างไว้
        tabs.getSelectionModel().selectedItemProperty().addListener((observable, oldTab, newTab) -> {
            if (shinyToConfirm != null) {
                shinyToConfirm = null;
                buildSellList();
            }
        });
        tabs.setStyle("-fx-font-family: '" + UIStyle.FONT_NAME + "'; -fx-font-weight: bold;");
        VBox.setVgrow(tabs, Priority.ALWAYS);

        // แถบแสดงความคืบหน้าตอนขายปลา (ซ่อนไว้ก่อน)
        sellingLabel = UIStyle.createLabel("Selling...", 14);
        sellingBar = new ProgressBar(0);
        sellingBar.setPrefWidth(360);
        sellingBar.setStyle(UIStyle.progressBarStyle(UIStyle.GOLD));

        sellingBox = new VBox(4, sellingLabel, sellingBar);
        sellingBox.setAlignment(Pos.CENTER);
        sellingBox.setVisible(false);
        sellingBox.setManaged(false);

        closeButton = UIStyle.createButton("LEAVE SHOP (ESC)");
        closeButton.setFocusTraversable(false);
        closeButton.setOnAction(event -> onClose.run());

        // กด ESC เพื่อออกจากร้าน (ระหว่างขายปลาออกไม่ได้)
        setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE && !selling) {
                onClose.run();
                event.consume();
            }
        });

        getChildren().addAll(title, coinsLabel, messageLabel, sellingBox, tabs, closeButton);

        refresh();
    }

    /** สร้างรายการใหม่ทั้งหมดหลังซื้อหรือขาย */
    private void refresh() {
        coinsLabel.setText("Coins: " + player.getCoins()
                + "     Fish discovered: " + player.getDiscoveredCount() + " / " + FishData.getTotalSpecies());

        buildSellList();
        buildBaitList();
        buildSeasoningList();
        buildUpgradeList();

        // บอก GameScreen ให้อัปเดตเงินและจำนวนเหยื่อบนแถบด้านบนด้วย
        onChanged.run();
    }

    private void showMessage(String text, boolean success) {
        messageLabel.setText(text);
        messageLabel.setTextFill(success ? Color.web("#7BE07B") : Color.web("#FF6B6B"));
        SoundManager.play(success ? "coin" : "fail");
    }

    // =================================
    // แท็บขายปลา
    // =================================

    private void buildSellList() {
        sellList.getChildren().clear();

        // แถวขายขยะ (ถ้ามี) อยู่บนสุด
        addJunkRow();

        ArrayList<Fish> fishes = player.getInventory().getFishes();

        if (fishes.isEmpty()) {
            sellList.getChildren().add(UIStyle.createLabel("No fish to sell. Go catch some!", 14));
            return;
        }

        addSellAllRow(fishes);

        // ใช้สำเนาของรายการ เพราะการขายจะลบปลาออกจากรายการจริง
        for (Fish fish : new ArrayList<>(fishes)) {
            Button sellButton = createSellButton(fish);

            // ตัวเรืองแสง: ★ หน้าชื่อ + ป้าย SHINY สีทอง
            String nameText = fish.isShiny() ? "★ " + fish.getName() : fish.getName();
            String rarityText = fish.isShiny() ? fish.getRarity() + " · SHINY" : fish.getRarity();

            Label info = UIStyle.createLabel(
                    nameText + "  [" + rarityText + "]\n"
                            + String.format("%.2f kg", fish.getWeight()),
                    13
            );

            if (fish.isShiny()) {
                info.setTextFill(SparkleArt.SHINY_COLOR);
            } else {
                info.setTextFill(UIStyle.rarityColor(fish.getRarity()));
            }

            sellList.getChildren().add(createRow(
                    FishArt.createCanvas(fish.getName(), 2, fish.isShiny()), info, sellButton));
        }
    }

    /**
     * ปุ่ม SELL ALL (ไม่ขายตัวเรืองแสง) + บรรทัดบอกว่าเก็บตัวเรืองแสงไว้กี่ตัว
     */
    private void addSellAllRow(ArrayList<Fish> fishes) {
        int shinyCount = player.getInventory().getShinyCount();
        int sellCount = fishes.size() - shinyCount;
        int total = player.getInventory().getSellAllValue();

        // มีแต่ตัวเรืองแสง = ไม่มีอะไรให้ SELL ALL
        if (sellCount > 0) {
            Button sellAllButton = UIStyle.createButton("SELL ALL (" + total + " coins)");
            sellAllButton.setFocusTraversable(false);
            sellAllButton.setOnAction(event -> {
                shinyToConfirm = null;
                startSelling(sellCount, () -> {
                    int earned = shop.sellAllFish(player);
                    showMessage("Sold " + sellCount + " fish for " + earned + " coins!", true);
                });
            });
            sellList.getChildren().add(sellAllButton);
        }

        if (shinyCount > 0) {
            Label keptLabel = UIStyle.createLabel(
                    shinyCount + " shiny fish kept - sell them one by one", 12);
            keptLabel.setTextFill(SparkleArt.SHINY_COLOR);
            sellList.getChildren().add(keptLabel);
        }
    }

    /**
     * ปุ่มขายปลา 1 ตัว
     * ตัวปกติ = ขายทันที, ตัวเรืองแสง = กด 2 ครั้ง (ครั้งแรกปุ่มเปลี่ยนเป็นสีแดง "SURE?")
     */
    private Button createSellButton(Fish fish) {
        int price = fish.getSellPrice();

        if (!fish.isShiny()) {
            Button button = UIStyle.createButton("SELL " + price);
            button.setFocusTraversable(false);
            button.setOnAction(event -> {
                shinyToConfirm = null;
                sellOneFish(fish);
            });
            return button;
        }

        // ปลาเรืองแสง: ตัวนี้กดไปแล้ว 1 ครั้งหรือยัง
        boolean waitingConfirm = (shinyToConfirm == fish);

        Button button;
        if (waitingConfirm) {
            button = new Button("SURE? SELL SHINY " + price);
            UIStyle.styleWarningButton(button);
        } else {
            button = UIStyle.createButton("SELL SHINY " + price);
        }

        // ข้อความปุ่มยาว: ห้ามให้แถวบีบปุ่มจนเหลือ "..."
        button.setMinWidth(Region.USE_PREF_SIZE);
        button.setFocusTraversable(false);

        button.setOnAction(event -> {
            if (shinyToConfirm == fish) {
                // กดครั้งที่ 2 = ขายจริง
                shinyToConfirm = null;
                sellOneFish(fish);
            } else {
                // กดครั้งแรก = เปลี่ยนปุ่มเป็นสีแดงให้ยืนยัน
                shinyToConfirm = fish;
                messageLabel.setText("This " + fish.getName() + " is SHINY! Press again to sell it.");
                messageLabel.setTextFill(SparkleArt.SHINY_COLOR);
                buildSellList();
            }
        });

        return button;
    }

    /** ขายปลา 1 ตัว (มีแถบ Selling...) */
    private void sellOneFish(Fish fish) {
        startSelling(1, () -> {
            int earned = shop.sellFish(player, fish);
            showMessage("Sold " + fish.getName() + " for " + earned + " coins!", true);
        });
    }

    /**
     * แถวขายขยะ: ขายรองเท้าบู๊ตกับกระป๋องรวดเดียว ส่วนสาหร่ายเก็บไว้ทำอาหาร (ไม่ขาย)
     */
    private void addJunkRow() {
        int junkValue = player.getInventory().getJunkSellValue();
        int boots = player.getInventory().getJunkCount(JunkItem.OLD_BOOT);
        int cans = player.getInventory().getJunkCount(JunkItem.TIN_CAN);

        if (junkValue <= 0) {
            return;
        }

        Button sellJunkButton = UIStyle.createButton("SELL JUNK (" + junkValue + " coins)");
        sellJunkButton.setFocusTraversable(false);
        sellJunkButton.setOnAction(event -> {
            startSelling(boots + cans, () -> {
                int earned = shop.sellJunk(player);
                showMessage("Sold junk for " + earned + " coins!", true);
            });
        });

        Label info = UIStyle.createLabel(
                "Junk: Old Boot x" + boots + ", Tin Can x" + cans + "\n"
                        + "(Seaweed is kept for cooking)",
                13
        );
        info.setTextFill(UIStyle.rarityColor("Junk"));

        sellList.getChildren().add(createRow(ItemArt.createCanvas(JunkItem.OLD_BOOT, 2), info, sellJunkButton));
    }

    /**
     * ขายปลาแบบใช้เวลา (ปลาตัวละ 0.2 วินาที อย่างน้อย 0.8 สูงสุด 3 วินาที)
     *
     * การรอทำใน Thread แยก หน้าจอจึงไม่ค้าง
     * ส่วนการแก้หน้าจอต้องทำผ่าน Platform.runLater() เพราะ JavaFX ให้แก้หน้าจอได้จาก JavaFX Thread เท่านั้น
     *
     * @param fishCount จำนวนปลาที่ขาย
     * @param onSold    สิ่งที่ทำเมื่อขายเสร็จ (บวกเงิน แสดงข้อความ)
     */
    private void startSelling(int fishCount, Runnable onSold) {
        if (selling) {
            return;
        }

        selling = true;
        setShopDisabled(true);

        sellingLabel.setText("Selling " + fishCount + " items...");
        sellingBar.setProgress(0);
        sellingBox.setVisible(true);
        sellingBox.setManaged(true);

        double seconds = Math.max(0.8, Math.min(3.0, fishCount * 0.2));
        int steps = 20;
        long stepTime = (long) (seconds * 1000 / steps);

        Thread thread = new Thread(() -> {
            try {
                for (int i = 1; i <= steps; i++) {
                    Thread.sleep(stepTime);

                    double progress = i / (double) steps;
                    Platform.runLater(() -> sellingBar.setProgress(progress));
                }
            } catch (InterruptedException e) {
                // ถูกหยุดกลางคัน: ขายต่อทันที
            }

            // ขายเสร็จ: กลับไปทำงานบน JavaFX Thread
            Platform.runLater(() -> {
                onSold.run();

                sellingBox.setVisible(false);
                sellingBox.setManaged(false);
                setShopDisabled(false);
                selling = false;

                refresh();
            });
        });

        // ปิดเกมระหว่างขาย Thread นี้จะหยุดตามไปด้วย
        thread.setDaemon(true);
        thread.start();
    }

    /** ปิด/เปิดการกดปุ่มทั้งร้าน (ระหว่างขายปลา) */
    private void setShopDisabled(boolean disabled) {
        tabs.setDisable(disabled);
        closeButton.setDisable(disabled);
    }

    // =================================
    // แท็บซื้อเหยื่อ
    // =================================

    private void buildBaitList() {
        baitList.getChildren().clear();

        for (Bait bait : player.getBaits()) {
            if (bait.isUnlimited()) {
                continue;
            }

            Label info = UIStyle.createLabel(
                    bait.getName() + "  (have " + bait.getQuantity() + ")\n"
                            + "Quality " + bait.getQuality() + " / 4   -   " + bait.getPrice() + " coins each",
                    13
            );

            Button buyOne = UIStyle.createButton("BUY 1");
            Button buyFive = UIStyle.createButton("BUY 5");
            buyOne.setFocusTraversable(false);
            buyFive.setFocusTraversable(false);

            buyOne.setOnAction(event -> buyBait(bait, 1));
            buyFive.setOnAction(event -> buyBait(bait, 5));

            HBox buttons = new HBox(6, buyOne, buyFive);
            baitList.getChildren().add(createRow(ItemArt.createCanvas(bait.getName(), 3), info, buttons));
        }

        baitList.getChildren().add(UIStyle.createLabel(
                "Better bait = shorter wait and more rare fish.", 12));
    }

    private void buyBait(Bait bait, int amount) {
        try {
            shop.buyBait(player, bait, amount);
            showMessage("Bought " + amount + " " + bait.getName() + "!", true);
        } catch (NotEnoughCoinsException e) {
            showMessage(e.getMessage(), false);
        }
        refresh();
    }

    // =================================
    // แท็บเครื่องปรุง (แบบเดียวกับแท็บเหยื่อ)
    // =================================

    private void buildSeasoningList() {
        seasoningList.getChildren().clear();

        for (Seasoning seasoning : player.getSeasonings()) {
            Label info = UIStyle.createLabel(
                    seasoning.getName() + "  (have " + seasoning.getQuantity() + ")\n"
                            + getSeasoningUse(seasoning.getName()) + "   -   " + seasoning.getPrice() + " coins each",
                    13
            );

            Button buyOne = UIStyle.createButton("BUY 1");
            Button buyThree = UIStyle.createButton("BUY 3");
            buyOne.setFocusTraversable(false);
            buyThree.setFocusTraversable(false);

            buyOne.setOnAction(event -> buySeasoning(seasoning, 1));
            buyThree.setOnAction(event -> buySeasoning(seasoning, 3));

            HBox buttons = new HBox(6, buyOne, buyThree);
            seasoningList.getChildren().add(createRow(ItemArt.createCanvas(seasoning.getName(), 3), info, buttons));
        }

        seasoningList.getChildren().add(UIStyle.createLabel(
                "Cook at the campfire (press E) for a short fishing buff.", 12));
    }

    /** บอกว่าเครื่องปรุงนี้ใช้ทำอาหารอะไร */
    private String getSeasoningUse(String name) {
        if (name.equals(Seasoning.HERBS)) {
            return "For Fish Soup";
        } else if (name.equals(Seasoning.SALT_PEPPER)) {
            return "For Fish Steak";
        } else {
            return "For Seafood Feast";
        }
    }

    private void buySeasoning(Seasoning seasoning, int amount) {
        try {
            shop.buySeasoning(player, seasoning, amount);
            showMessage("Bought " + amount + " " + seasoning.getName() + "!", true);
        } catch (NotEnoughCoinsException e) {
            showMessage(e.getMessage(), false);
        }
        refresh();
    }

    // =================================
    // แท็บอัปเกรด
    // =================================

    private void buildUpgradeList() {
        upgradeList.getChildren().clear();

        for (Equipment equipment : player.getEquipmentList()) {
            Label info = UIStyle.createLabel(
                    equipment.getName() + "  Lv." + equipment.getLevel() + " / " + equipment.getMaxLevel()
                            + "\n" + equipment.getEffectText(),
                    13
            );

            Button upgradeButton;
            String reason = shop.getUpgradeBlockReason(player, equipment);

            if (equipment.getLevel() >= equipment.getMaxLevel()) {
                upgradeButton = UIStyle.createButton("MAX");
                upgradeButton.setDisable(true);
            } else {
                upgradeButton = UIStyle.createButton("UPGRADE " + equipment.getUpgradeCost());
                upgradeButton.setDisable(!reason.isEmpty());
            }
            upgradeButton.setFocusTraversable(false);

            upgradeButton.setOnAction(event -> {
                try {
                    shop.upgrade(player, equipment);

                    SoundManager.play("upgrade");
                    messageLabel.setText(equipment.getName() + " upgraded to Lv." + equipment.getLevel() + "!");
                    messageLabel.setTextFill(Color.web("#7BE07B"));

                } catch (NotEnoughCoinsException e) {
                    showMessage(e.getMessage(), false);
                } catch (UpgradeLockedException e) {
                    showMessage(e.getMessage(), false);
                }
                refresh();
            });

            VBox right = new VBox(2, upgradeButton);
            right.setAlignment(Pos.CENTER_RIGHT);

            if (!reason.isEmpty() && equipment.getLevel() < equipment.getMaxLevel()) {
                Label reasonLabel = UIStyle.createLabel(reason, 11);
                reasonLabel.setTextFill(Color.web("#FF9E7A"));
                right.getChildren().add(reasonLabel);
            }

            // ไอคอนอุปกรณ์ กรอบเปลี่ยนสีตามเลเวล
            upgradeList.getChildren().add(createRow(
                    ItemArt.createEquipmentCanvas(equipment.getName(), equipment.getLevel(), 3),
                    info,
                    right
            ));
        }

        upgradeList.getChildren().add(UIStyle.createLabel(
                "Rod: more tension & longer cast   Reel: reel faster   Line: tension drops faster",
                12));
    }

    // =================================
    // ตัวช่วยจัดหน้า
    // =================================

    /** แถว 1 แถว: [รูป] ข้อความ ....... [ปุ่ม] */
    private HBox createRow(javafx.scene.Node image, Label info, javafx.scene.Node action) {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(6, 10, 6, 10));
        row.setStyle("-fx-background-color: rgba(255, 244, 214, 0.08); -fx-background-radius: 6;");

        if (image != null) {
            row.getChildren().add(image);
        }
        row.getChildren().addAll(info, spacer, action);

        return row;
    }

    private ScrollPane wrapInScroll(VBox content) {
        content.setPadding(new Insets(8));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: #3A2614; -fx-background-color: #3A2614;");
        return scroll;
    }
}
