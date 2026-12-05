package screen;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import data.BossData;
import data.FishData;
import model.BossFish;
import model.Fish;
import model.FishCollection;
import model.Player;
import model.map.GameMap;
import model.map.RiverMap;
import model.map.SeaMap;

import java.util.ArrayList;

/**
 * สมุดสะสมปลา: ปลาทั้ง 40 ชนิด แยก 2 แท็บ RIVER / SEA (แท็บละ 20 ชนิด)
 * แต่ละแท็บมีหมวด BOSS ของแผนที่นั้นต่อท้าย (RIVER = Old Whiskers, SEA = Kraken)
 * ชนิดที่จับได้แล้วแสดงรูปและสถิติ ชนิดที่ยังไม่พบแสดงเป็นเงาดำ
 * บอสที่ยังจับไม่ได้แสดงคำใบ้ว่าโผล่ตอนไหน
 * เปิดสมุดตอนอยู่แผนที่ไหน แท็บของแผนที่นั้นจะถูกเลือกไว้ก่อน
 */
public class CollectionPanel extends VBox {

    private static final int COLUMNS = 4;

    public CollectionPanel(Player player, Runnable onClose) {
        super(10);

        setAlignment(Pos.TOP_CENTER);
        setPadding(new Insets(18));
        setMaxSize(760, 580);
        setPrefSize(760, 580);
        setFocusTraversable(true);
        UIStyle.stylePanel(this);

        FishCollection collection = player.getCollection();
        int discovered = collection.getDiscoveredCount();
        int total = FishData.getTotalSpecies();

        Label title = UIStyle.createLabel("FISH COLLECTION", 28);
        title.setTextFill(Color.web(UIStyle.GOLD));

        Label progressLabel = UIStyle.createLabel(
                "Discovered " + discovered + " / " + total
                        + "    Bosses " + collection.getBossCount() + " / " + BossData.getAllBosses().size(),
                16);

        ProgressBar progressBar = new ProgressBar(discovered / (double) total);
        progressBar.setPrefWidth(400);
        progressBar.setStyle(UIStyle.progressBarStyle("#FFD966"));

        // รางวัลถัดไป
        String rewardText;
        if (collection.getNextMilestone() < 0) {
            rewardText = "All rewards collected. You are a Master Angler!";
        } else {
            rewardText = "Next reward: discover " + collection.getNextMilestone()
                    + " species  ->  +" + collection.getNextReward() + " coins";
        }
        Label rewardLabel = UIStyle.createLabel(rewardText, 13);
        rewardLabel.setTextFill(Color.web("#D8C9A3"));

        // แท็บแม่น้ำ / ทะเล (แบบเดียวกับแท็บในร้านค้า)
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().add(new Tab(
                "RIVER  " + countDiscovered(false, collection) + " / " + FishData.getFishOfMap(false).size(),
                createMapPage(false, player)));
        tabs.getTabs().add(new Tab(
                "SEA  " + countDiscovered(true, collection) + " / " + FishData.getFishOfMap(true).size(),
                createMapPage(true, player)));
        tabs.setStyle("-fx-font-family: '" + UIStyle.FONT_NAME + "'; -fx-font-weight: bold;");
        VBox.setVgrow(tabs, Priority.ALWAYS);

        // อยู่ทะเล = เปิดแท็บ SEA ก่อน
        if (player.getMapId().equals(SeaMap.ID)) {
            tabs.getSelectionModel().select(1);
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

        getChildren().addAll(title, progressLabel, progressBar, rewardLabel, tabs, closeButton);
    }

    /** นับว่าค้นพบปลาของแผนที่นี้แล้วกี่ชนิด */
    private int countDiscovered(boolean sea, FishCollection collection) {
        int count = 0;
        for (Fish fish : FishData.getFishOfMap(sea)) {
            if (collection.hasDiscovered(fish.getName())) {
                count++;
            }
        }
        return count;
    }

    /**
     * หน้าของแท็บ 1 แผนที่: ตารางปลา 20 ชนิด + หมวด BOSS ของแผนที่นั้นต่อท้าย
     *
     * @param sea true = แท็บทะเล, false = แท็บแม่น้ำ
     */
    private VBox createMapPage(boolean sea, Player player) {
        FishCollection collection = player.getCollection();

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(8));

        ArrayList<Fish> mapFish = FishData.getFishOfMap(sea);

        for (int i = 0; i < mapFish.size(); i++) {
            Fish fish = mapFish.get(i);
            grid.add(createCard(fish, collection), i % COLUMNS, i / COLUMNS);
        }

        // หมวดปลาบอสของแผนที่นี้ (แม่น้ำ = Old Whiskers, ทะเล = Kraken) ต่อท้ายตาราง การ์ดกว้าง 2 คอลัมน์
        String bossName = GameMap.createMap(sea ? SeaMap.ID : RiverMap.ID).getBossName();
        BossFish boss = BossData.createBoss(bossName);

        if (boss != null) {
            int bossRow = (mapFish.size() + COLUMNS - 1) / COLUMNS;

            Label bossTitle = UIStyle.createLabel("BOSS", 20);
            bossTitle.setTextFill(UIStyle.rarityColor(BossFish.MYTHIC));
            grid.add(bossTitle, 0, bossRow, COLUMNS, 1);

            grid.add(createBossCard(boss, collection), 0, bossRow + 1, 2, 1);
        }

        ScrollPane scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: #3A2614; -fx-background-color: #3A2614;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        VBox page = new VBox(6);
        page.setAlignment(Pos.TOP_CENTER);

        // ทะเลยังไม่ปลดล็อก: บอกวิธีไป
        if (sea && !player.isSeaUnlocked()) {
            Label lockedLabel = UIStyle.createLabel(
                    "Take the boat at the end of the river dock (ticket " + SeaMap.TICKET_PRICE
                            + " coins, discover " + SeaMap.REQUIRED_SPECIES + " species first)",
                    12);
            lockedLabel.setTextFill(Color.web("#7FE3F0"));
            page.getChildren().add(lockedLabel);
        }

        page.getChildren().add(scroll);
        return page;
    }

    /** การ์ดบอส 1 ใบ: จับได้แล้ว = รูปและสถิติ, ยังไม่ได้ = เงาดำและคำใบ้ */
    private VBox createBossCard(BossFish boss, FishCollection collection) {
        String name = boss.getName();
        boolean found = collection.hasDiscovered(name);

        Canvas image = found
                ? FishArt.createCanvas(name, 4)
                : FishArt.createSilhouette(name, 4);

        Label nameLabel = UIStyle.createLabel(found ? name : "???", 15);

        Label rarityLabel = UIStyle.createLabel(BossFish.MYTHIC + "  ·  BOSS", 11);
        rarityLabel.setTextFill(UIStyle.rarityColor(BossFish.MYTHIC));

        Label infoLabel;
        if (found) {
            infoLabel = UIStyle.createLabel(
                    "Caught: " + collection.getCaughtCount(name)
                            + "  Best: " + String.format("%.1f", collection.getBestWeight(name)) + " kg",
                    11);
        } else {
            // คำใบ้ของบอสแต่ละตัว (Polymorphism: getAppearHint)
            infoLabel = UIStyle.createLabel("Hint: " + boss.getAppearHint(), 11);
            infoLabel.setTextFill(Color.web("#D8C9A3"));
            infoLabel.setWrapText(true);
            infoLabel.setMaxWidth(300);
        }

        VBox card = new VBox(3, image, nameLabel, rarityLabel, infoLabel);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(8));
        card.setPrefWidth(330);
        UIStyle.centerCardText(card, 314);
        card.setStyle(
                "-fx-background-color: " + (found ? "rgba(255, 94, 126, 0.15)" : "rgba(0, 0, 0, 0.25)") + ";"
                        + "-fx-background-radius: 8;"
                        + "-fx-border-color: #FF5E7E;"
                        + "-fx-border-width: 2;"
                        + "-fx-border-radius: 8;"
        );
        return card;
    }

    /** การ์ดปลา 1 ใบ */
    private VBox createCard(Fish fish, FishCollection collection) {
        String name = fish.getName();
        boolean found = collection.hasDiscovered(name);

        boolean shinyFound = collection.hasShiny(name);

        // เคยได้ตัวเรืองแสง = รูปมีประกาย
        Canvas image = found
                ? FishArt.createCanvas(name, 3, shinyFound)
                : FishArt.createSilhouette(name, 3);

        Label nameLabel = UIStyle.createNameLabel(found ? name : "???", 13, 148);

        Label rarityLabel = UIStyle.createNameLabel(fish.getRarity(), 11, 148);
        rarityLabel.setTextFill(UIStyle.rarityColor(fish.getRarity()));

        // ข้อความในการ์ดใช้ createNameLabel = ยาวเกินการ์ดก็ขึ้นบรรทัดใหม่ตรงกลาง (ไม่ถูกตัดเป็น ...)
        Label statsLabel;
        if (found) {
            statsLabel = UIStyle.createNameLabel(
                    "Caught: " + collection.getCaughtCount(name)
                            + "  Best: " + String.format("%.1f", collection.getBestWeight(name)) + " kg",
                    10, 148);
        } else {
            statsLabel = UIStyle.createNameLabel("Not discovered yet", 10, 148);
            statsLabel.setTextFill(Color.web("#9C8A6A"));
        }

        VBox card = new VBox(3, image, nameLabel, rarityLabel);

        // ปลากลางคืน: ป้าย "Night only" แยกบรรทัด (เดิมต่อท้ายระดับแล้วยาวเกินการ์ด เช่น "Uncommon · Night ...")
        if (FishData.isNightOnly(name)) {
            Label nightLabel = UIStyle.createNameLabel("Night only", 10, 148);
            nightLabel.setTextFill(Color.web("#9FB8FF"));
            card.getChildren().add(nightLabel);
        }
        card.getChildren().add(statsLabel);

        // ป้ายบอกว่าเคยได้ตัวเรืองแสงของชนิดนี้แล้ว
        if (shinyFound) {
            Label shinyLabel = UIStyle.createNameLabel("★ Shiny found", 10, 148);
            shinyLabel.setTextFill(SparkleArt.SHINY_COLOR);
            card.getChildren().add(shinyLabel);
        }
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(6));
        card.setPrefWidth(160);
        UIStyle.centerCardText(card, 148);
        card.setStyle(
                "-fx-background-color: " + (found ? "rgba(255, 244, 214, 0.12)" : "rgba(0, 0, 0, 0.25)") + ";"
                        + "-fx-background-radius: 8;"
        );

        return card;
    }
}
