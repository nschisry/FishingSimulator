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
import data.FishData;
import model.BossFish;
import exception.FishNotDiscoveredException;
import model.AquariumTank;
import model.Fish;
import model.FishCollection;
import model.Player;

import java.util.ArrayList;

/**
 * หน้าเลือกปลาโชว์ในตู้ปลา (กด E ที่ตู้ปลา)
 *
 * แถวบน = ตู้ 3 ช่อง (คลิกเพื่อเลือกช่อง), ด้านล่าง = ปลาที่ค้นพบแล้วในสมุดสะสม
 * กด TO SLOT n เพื่อใส่ปลาลงช่องที่เลือกอยู่; ช่องที่ไม่ได้เลือก = อัตโนมัติ (ปลาหายากสุด)
 */
public class AquariumPanel extends VBox {

    private static final int COLUMNS = 4;

    private final AquariumTank tank;
    private final FishCollection collection;

    // เมื่อเปลี่ยนปลาในตู้ (GameScreen จะเซฟเกม)
    private final Runnable onChanged;

    // ช่องที่กำลังเลือกอยู่ (0, 1, 2)
    private int selectedSlot = 0;

    private final HBox slotRow = new HBox(12);
    private final GridPane fishGrid = new GridPane();
    private final Label messageLabel;

    /**
     * @param player    ผู้เล่น (ใช้ตู้ปลาและสมุดสะสมปลา)
     * @param onClose   เมื่อกดปิด
     * @param onChanged เมื่อเปลี่ยนปลาในตู้
     */
    public AquariumPanel(Player player, Runnable onClose, Runnable onChanged) {
        super(10);
        this.tank = player.getTank();
        this.collection = player.getCollection();
        this.onChanged = onChanged;

        setAlignment(Pos.TOP_CENTER);
        setPadding(new Insets(18));
        setMaxSize(760, 580);
        setPrefSize(760, 580);
        setFocusTraversable(true);
        UIStyle.stylePanel(this);

        Label title = UIStyle.createLabel("AQUARIUM", 28);
        title.setTextFill(Color.web(UIStyle.GOLD));

        Label hint = UIStyle.createLabel("Click a slot, then pick a fish to put in it. Empty slots = Auto (rarest fish).", 13);
        hint.setTextFill(Color.web("#D8C9A3"));

        messageLabel = UIStyle.createLabel("", 13);

        slotRow.setAlignment(Pos.CENTER);

        fishGrid.setHgap(10);
        fishGrid.setVgap(10);
        fishGrid.setPadding(new Insets(8));

        ScrollPane scroll = new ScrollPane(fishGrid);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: #3A2614; -fx-background-color: #3A2614;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        // ปุ่ม Auto: ทุกช่องกลับเป็นอัตโนมัติ
        Button autoButton = UIStyle.createButton("AUTO (ALL)");
        autoButton.setFocusTraversable(false);
        autoButton.setOnAction(event -> {
            tank.resetAuto();
            showMessage("All slots are Auto again.", true);
            changed();
        });

        Button closeButton = UIStyle.createButton("CLOSE (ESC)");
        closeButton.setFocusTraversable(false);
        closeButton.setOnAction(event -> onClose.run());

        HBox buttonRow = new HBox(12, autoButton, closeButton);
        buttonRow.setAlignment(Pos.CENTER);

        setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                onClose.run();
                event.consume();
            }
        });

        getChildren().addAll(title, hint, slotRow, messageLabel, scroll, buttonRow);

        refresh();
    }

    // =================================
    // สร้างหน้าจอใหม่หลังเปลี่ยน
    // =================================

    private void refresh() {
        buildSlots();
        buildFishGrid();
    }

    /** เปลี่ยนปลาในตู้แล้ว: บอก GameScreen ให้เซฟ และวาดหน้าใหม่ */
    private void changed() {
        onChanged.run();
        refresh();
    }

    private void showMessage(String text, boolean success) {
        messageLabel.setText(text);
        messageLabel.setTextFill(success ? Color.web("#7BE07B") : Color.web("#FF6B6B"));
        SoundManager.play(success ? "click" : "fail");
    }

    // =================================
    // ตู้ 3 ช่อง
    // =================================

    private void buildSlots() {
        slotRow.getChildren().clear();

        // ปลาที่โชว์จริงในแต่ละช่อง (รวมช่องอัตโนมัติ)
        String[] shown = tank.getSlotFish(collection);

        for (int i = 0; i < AquariumTank.SLOT_COUNT; i++) {
            slotRow.getChildren().add(createSlotCard(i, shown[i]));
        }
    }

    /** การ์ดช่องในตู้ 1 ช่อง คลิกเพื่อเลือกช่องนี้ */
    private VBox createSlotCard(int index, String fishName) {
        Label slotLabel = UIStyle.createLabel("SLOT " + (index + 1), 12);

        VBox card = new VBox(4);
        card.getChildren().add(slotLabel);

        if (fishName == null) {
            // ยังไม่มีปลาให้โชว์ (ค้นพบไม่ถึง 3 ชนิด)
            Label empty = UIStyle.createLabel("(empty)", 13);
            empty.setTextFill(Color.web("#9C8A6A"));
            empty.setPrefSize(132, 60);
            empty.setAlignment(Pos.CENTER);
            card.getChildren().add(empty);
        } else {
            card.getChildren().add(FishArt.createCanvas(fishName, 3, collection.hasShiny(fishName)));
        }

        // ช่องอัตโนมัติขึ้นว่า Auto และเป็นสีเทา, ช่องที่เลือกเองเป็นสีทอง
        Label nameLabel;
        if (tank.isAuto(index)) {
            String text = (fishName == null) ? "Auto" : "Auto: " + fishName;
            nameLabel = UIStyle.createNameLabel(text, 12, 188);
            nameLabel.setTextFill(Color.web("#B8AE98"));
        } else {
            nameLabel = UIStyle.createNameLabel(fishName, 12, 188);
            nameLabel.setTextFill(Color.web(UIStyle.GOLD));
        }
        card.getChildren().add(nameLabel);

        // ปุ่มล้างช่อง (กดได้เฉพาะช่องที่เลือกเอง)
        Button clearButton = UIStyle.createButton("CLEAR");
        clearButton.setFocusTraversable(false);
        clearButton.setDisable(tank.isAuto(index));
        clearButton.setOnAction(event -> {
            tank.clearSlot(index);
            showMessage("Slot " + (index + 1) + " is Auto again.", true);
            changed();
        });
        card.getChildren().add(clearButton);

        // คลิกการ์ด = เลือกช่องนี้
        card.setOnMouseClicked(event -> {
            selectedSlot = index;
            refresh();
        });

        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(8));
        card.setPrefWidth(200);
        UIStyle.centerCardText(card, 184);
        card.setStyle(slotStyle(index == selectedSlot));
        return card;
    }

    /** ช่องที่เลือกอยู่มีกรอบสีทอง */
    private String slotStyle(boolean selected) {
        String style = "-fx-background-color: rgba(79, 179, 217, 0.25);"
                + "-fx-background-radius: 8;";

        if (selected) {
            style += "-fx-border-color: " + UIStyle.GOLD + ";"
                    + "-fx-border-width: 3;"
                    + "-fx-border-radius: 8;";
        }
        return style;
    }

    // =================================
    // ปลาที่ค้นพบแล้ว
    // =================================

    private void buildFishGrid() {
        fishGrid.getChildren().clear();

        ArrayList<Fish> allFish = FishData.getAllFish();
        int count = 0;

        // บอสที่จับได้แล้ว ขึ้นก่อน (ใส่ตู้ได้เหมือนปลาปกติ)
        for (BossFish boss : BossData.getAllBosses()) {
            if (collection.hasDiscovered(boss.getName())) {
                fishGrid.add(createFishCard(boss), count % COLUMNS, count / COLUMNS);
                count++;
            }
        }

        for (Fish fish : allFish) {
            if (collection.hasDiscovered(fish.getName())) {
                fishGrid.add(createFishCard(fish), count % COLUMNS, count / COLUMNS);
                count++;
            }
        }

        if (count == 0) {
            Label empty = UIStyle.createLabel("No fish discovered yet. Go catch some!", 14);
            fishGrid.add(empty, 0, 0);
        }
    }

    /** การ์ดปลา 1 ชนิด พร้อมปุ่มใส่ลงตู้ */
    private VBox createFishCard(Fish fish) {
        String name = fish.getName();

        Label nameLabel = UIStyle.createNameLabel(name, 12, 148);

        Label rarityLabel = UIStyle.createNameLabel(fish.getRarity(), 10, 148);
        rarityLabel.setTextFill(UIStyle.rarityColor(fish.getRarity()));

        // ข้อความสั้นพอดีการ์ดกว้าง 160 (เดิม "PUT IN SLOT 1" ยาวเกินจนเหลือ "PUT IN S...")
        Button putButton = UIStyle.createButton("TO SLOT " + (selectedSlot + 1));
        putButton.setFocusTraversable(false);
        putButton.setOnAction(event -> putInTank(name));

        VBox card = new VBox(3,
                FishArt.createCanvas(name, 3, collection.hasShiny(name)),
                nameLabel, rarityLabel, putButton);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(6));
        card.setPrefWidth(160);
        UIStyle.centerCardText(card, 148);
        card.setStyle("-fx-background-color: rgba(255, 244, 214, 0.12);"
                + "-fx-background-radius: 8;");
        return card;
    }

    /** ใส่ปลาลงช่องที่เลือกอยู่ */
    private void putInTank(String fishName) {
        try {
            tank.setSlot(selectedSlot, fishName, collection);
            showMessage(fishName + " is now in slot " + (selectedSlot + 1) + "!", true);
            changed();
        } catch (FishNotDiscoveredException e) {
            showMessage(e.getMessage(), false);
        }
    }
}
