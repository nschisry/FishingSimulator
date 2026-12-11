package screen;

import javafx.animation.AnimationTimer;
import javafx.animation.Animation;
import javafx.animation.ScaleTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.Duration;

import exception.OutOfBaitException;
import model.Bait;
import model.catchitem.BossFish;
import model.catchitem.CatchItem;
import model.catchitem.Fish;
import model.catchitem.JunkItem;
import model.Player;
import model.catchitem.TreasureChest;
import model.quest.Quest;

import system.ReelState;
import system.ReelingSystem;

import java.util.ArrayList;
import screen.art.FishArt;
import screen.art.ItemArt;

/**
 * มินิเกมดึงปลา (หรือขยะ/หีบสมบัติ ที่ติดเบ็ดขึ้นมาแทนปลา)
 * แสดงเป็นกรอบลอยอยู่บนฉากเกม (ไม่ปิดฉาก) ผู้เล่นจึงยังเห็นทุ่นถูกดึงเข้าฝั่ง
 */
public class FishingMinigame {

    // กลไกการดึงปลาทั้งหมดอยู่ใน ReelingSystem คลาสนี้ทำแค่หน้าจอและรับปุ่ม
    private ReelingSystem reeling;

    private boolean isReeling = false;
    private boolean startedReeling = false;
    private boolean finished = false;

    // เวลาที่ให้ผู้เล่นตอบสนองหลังปลากินเบ็ด
    private final double biteTimeLimit = 3;

    private AnimationTimer timer;

    private boolean baitConsumed = false;

    // พื้นที่เกมเดิม (StackPane ที่มี FishingWorld อยู่)
    private Node previousCenter;
    private StackPane gameArea;
    private FishingWorld fishingWorld;

    // ข้อมูลของรอบนี้ (เก็บเป็น field เพื่อไม่ต้องส่งต่อไปทุกเมธอด)
    private Player player;
    private CatchItem item;   // ของที่ติดเบ็ด: ปลา ขยะ หรือหีบสมบัติ
    private Bait bait;
    private Scene previousScene;
    private Label resultLabel;
    private Runnable onBaitUsed;
    private Runnable onFinished;

    // ตกได้ตอนกลางคืนไหม / ทุ่นอยู่ในน้ำลึกไหม (ใช้นับความคืบหน้าเควส)
    private boolean night = false;
    private boolean deepWater = false;

    // UI ของมินิเกม
    private VBox panel;
    private Label title;
    private ProgressBar reactionBar;
    private ScaleTransition titlePulse;

    /**
     * บอกที่ที่ตกได้ ก่อนเรียก show() (ใช้นับความคืบหน้าเควส)
     *
     * @param night     ตอนนี้เป็นกลางคืนไหม
     * @param deepWater ทุ่นอยู่ในน้ำลึกไหม
     */
    public void setCatchPlace(boolean night, boolean deepWater) {
        this.night = night;
        this.deepWater = deepWater;
    }

    /**
     * @param castRatio ระยะเหวี่ยง 0.0-1.0 (เหวี่ยงไกล ปลาเริ่มไกล ต้องดึงนาน)
     */
    public void show(Stage stage, Player player, CatchItem item,
                     Bait bait, double castRatio, Label resultLabel,
                     Runnable onBaitUsed, Runnable onFinished) {

        // ค่าความเร็วรอก / สาย / คันเบ็ด มาจากอุปกรณ์ของผู้เล่น
        reeling = new ReelingSystem(item, player.getReelStats(), castRatio);

        isReeling = false;
        startedReeling = false;
        finished = false;
        baitConsumed = false;

        this.player = player;
        this.item = item;
        this.bait = bait;
        this.resultLabel = resultLabel;
        this.onBaitUsed = onBaitUsed;
        this.onFinished = onFinished;
        this.previousScene = stage.getScene();

        // รากของ Scene เป็น StackPane (BorderPane ของเกม + ชั้นเอฟเฟกต์ RewardEffects ทับด้านบน)
        // จึงหา BorderPane ที่อยู่ชั้นล่างสุดก่อน
        Node rootNode = previousScene.getRoot();
        if (rootNode instanceof StackPane) {
            StackPane rootStack = (StackPane) rootNode;
            rootNode = rootStack.getChildren().get(0);
        }
        BorderPane previousRoot = (BorderPane) rootNode;

        previousCenter = previousRoot.getCenter();
        // ตรวจว่าเป็น StackPane ก่อน แล้วค่อยแปลงชนิด (cast)
        if (previousCenter instanceof StackPane) {
            StackPane stackPane = (StackPane) previousCenter;
            gameArea = stackPane;

            for (Node node : stackPane.getChildren()) {
                if (node instanceof FishingWorld) {
                    fishingWorld = (FishingWorld) node;
                    break;
                }
            }
        }

        // --------------------------------
        // สร้างกรอบมินิเกม
        // --------------------------------

        // ปลาบอสขึ้นหัวข้อพิเศษ
        String titleText = (item instanceof BossFish) ? "BOSS FIGHT!" : "FISH ON!";
        title = UIStyle.createLabel(titleText, 30);
        title.setTextFill(Color.web(UIStyle.GOLD));

        Label statusLabel = UIStyle.createLabel(
                "PRESS SPACE OR CLICK!", 15
        );

        // แถบเวลาตอบสนอง 3 วินาที
        reactionBar = new ProgressBar(1);
        reactionBar.setPrefWidth(320);
        reactionBar.setStyle(UIStyle.progressBarStyle("#F2994A"));

        Label distanceLabel = UIStyle.createLabel(
                "Fish Distance: " + (int) reeling.getDistance() + "%", 14
        );
        Label tensionLabel = UIStyle.createLabel(
                "Line Tension: 0 / " + (int) reeling.getMaxTension(), 14
        );

        ProgressBar distanceBar = new ProgressBar(reeling.getDistance() / 100);
        ProgressBar tensionBar = new ProgressBar(0);

        distanceBar.setPrefWidth(320);
        tensionBar.setPrefWidth(320);

        distanceBar.setStyle(UIStyle.progressBarStyle("#4FB3D9"));
        tensionBar.setStyle(UIStyle.progressBarStyle("#6CC24A"));

        Label instructionLabel = UIStyle.createLabel(
                "HOLD SPACE / LEFT CLICK TO REEL", 12
        );
        instructionLabel.setTextFill(Color.web("#D8C9A3"));

        Button cancelButton = UIStyle.createButton("CANCEL (ESC)");

        // ไม่ให้ปุ่มรับโฟกัส ไม่งั้นกด Space จะไปกดปุ่มนี้แทนการดึงปลา
        cancelButton.setFocusTraversable(false);

        panel = new VBox(8);
        panel.setAlignment(Pos.CENTER);
        panel.setPadding(new Insets(16, 22, 16, 22));
        panel.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        panel.setFocusTraversable(true);
        UIStyle.stylePanel(panel);

        panel.getChildren().addAll(
                title,
                statusLabel,
                reactionBar,
                distanceLabel,
                distanceBar,
                tensionLabel,
                tensionBar,
                instructionLabel,
                cancelButton
        );

        // วางกรอบไว้มุมขวาบนของฉาก
        if (gameArea != null) {
            gameArea.getChildren().add(panel);
            StackPane.setAlignment(panel, Pos.TOP_RIGHT);
            StackPane.setMargin(panel, new Insets(20));
        }

        // ข้อความ FISH ON! เต้นเป็นจังหวะ
        titlePulse = new ScaleTransition(Duration.millis(300), title);
        titlePulse.setFromX(1.0);
        titlePulse.setFromY(1.0);
        titlePulse.setToX(1.2);
        titlePulse.setToY(1.2);
        titlePulse.setAutoReverse(true);
        titlePulse.setCycleCount(Animation.INDEFINITE);
        titlePulse.play();

        if (fishingWorld != null) {
            fishingWorld.setBiting(true);
            fishingWorld.setReelingFish(item.getName());
        }

        cancelButton.setOnAction(event -> {
            finish(false, "FISHING CANCELLED");
        });

        // กด ESC เพื่อยกเลิก และ Spacebar เพื่อดึงปลา
        previousScene.setOnKeyPressed(event -> {

            if (event.getCode() == KeyCode.ESCAPE && !finished) {

                finish(false, "FISHING CANCELLED");

                event.consume();
                return;
            }

            // กด Spacebar เพื่อเริ่มดึงปลา
            if (event.getCode() == KeyCode.SPACE && !finished) {

                startReeling();

                event.consume();
            }
        });

        // ปล่อย Spacebar
        previousScene.setOnKeyReleased(event -> {

            if (event.getCode() == KeyCode.SPACE) {
                isReeling = false;
                event.consume();
            }
        });

        // คลิกเมาส์ซ้ายเพื่อเริ่มดึงปลา
        previousScene.setOnMousePressed(event -> {

            if (event.getButton() == MouseButton.PRIMARY
                    && !finished) {

                startReeling();

                event.consume();
            }
        });

        // ปล่อยเมาส์ซ้าย
        previousScene.setOnMouseReleased(event -> {

            if (event.getButton() == MouseButton.PRIMARY) {
                isReeling = false;
                event.consume();
            }
        });

        panel.requestFocus();

        timer = new AnimationTimer() {

            private long lastTime = 0;
            private double biteElapsed = 0;
            private double shakeTime = 0;

            @Override
            public void handle(long now) {

                if (lastTime == 0) {
                    lastTime = now;
                    return;
                }

                double deltaTime =
                        (now - lastTime) / 1_000_000_000.0;

                lastTime = now;

                if (finished) {
                    return;
                }

                // รอผู้เล่นตอบสนองหลังปลากินเบ็ด
                if (!startedReeling) {

                    biteElapsed += deltaTime;
                    reactionBar.setProgress(
                            Math.max(0, 1 - biteElapsed / biteTimeLimit)
                    );

                    if (biteElapsed >= biteTimeLimit) {

                        finish(false, "FISH ESCAPED!");
                    }

                    return;
                }

                // ช่วงดึงปลา: ให้ ReelingSystem คำนวณ
                reeling.update(deltaTime, isReeling);

                double distance = reeling.getDistance();
                double tensionPercent = reeling.getTensionPercent();

                distanceLabel.setText(
                        "Fish Distance: " + (int) distance + "%"
                );

                tensionLabel.setText(
                        "Line Tension: " + (int) reeling.getTension()
                                + " / " + (int) reeling.getMaxTension()
                );

                distanceBar.setProgress(distance / 100);
                tensionBar.setProgress(tensionPercent / 100);

                // สีแถบความตึง: เขียว -> เหลือง -> แดง
                tensionBar.setStyle(UIStyle.progressBarStyle(tensionColor(tensionPercent)));

                // ข้อความสถานะ
                if (tensionPercent >= 80) {
                    statusLabel.setText("CAREFUL! LINE IS ABOUT TO SNAP!");
                    statusLabel.setTextFill(Color.web("#FF6B6B"));
                } else if (reeling.isFishStruggling()) {
                    statusLabel.setText("THE FISH IS PULLING HARD!");
                    statusLabel.setTextFill(Color.web("#F2994A"));
                } else if (isReeling) {
                    statusLabel.setText("REELING!");
                    statusLabel.setTextFill(Color.web("#FFF4D6"));
                } else {
                    statusLabel.setText("Let the line rest...");
                    statusLabel.setTextFill(Color.web("#FFF4D6"));
                }

                // กรอบสั่นเมื่อสายตึงมาก
                if (tensionPercent >= 80) {
                    shakeTime += deltaTime;
                    panel.setTranslateX(Math.sin(shakeTime * 60) * 3);
                } else {
                    panel.setTranslateX(0);
                }

                // ส่งสถานะให้ฉากเกม เพื่อวาดทุ่นถูกดึงเข้าฝั่ง
                if (fishingWorld != null) {
                    fishingWorld.setReelState(
                            distance,
                            reeling.getStartDistance(),
                            tensionPercent,
                            isReeling
                    );
                }

                ReelState state = reeling.getState();

                // สายเบ็ดขาด
                if (state == ReelState.LINE_BROKEN) {

                    finish(false, "LINE BROKEN!");

                    return;
                }

                // ปลาว่ายหนี
                if (state == ReelState.ESCAPED) {

                    finish(false, "FISH ESCAPED!");

                    return;
                }

                // จับปลาได้
                if (state == ReelState.CAUGHT) {

                    // ข้อความหัวเรื่องแต่ละแบบต่างกัน (polymorphism)
                    finish(true, item.getCatchMessage());
                }
            }
        };

        timer.start();
    }

    /** สีของแถบความตึงตามค่า 0-100 */
    private String tensionColor(double tension) {
        if (tension < 50) {
            return "#6CC24A";
        }
        if (tension < 80) {
            return "#F2C14E";
        }
        return "#E4572E";
    }

    // เริ่มดึงปลาและใช้เหยื่อครั้งแรก
    private boolean startReeling() {

        if (finished) {
            return false;
        }

        if (!baitConsumed) {

            // ใช้เหยื่อ 1 ชิ้น ถ้าเหยื่อหมดจะเกิด OutOfBaitException
            try {
                bait.useBait();
            } catch (OutOfBaitException e) {
                finish(false, "NOT ENOUGH BAIT!");
                return false;
            }

            baitConsumed = true;
            onBaitUsed.run();
        }

        // ครั้งแรกที่เริ่มดึง: หยุดข้อความเต้น และซ่อนแถบเวลาตอบสนอง
        if (!startedReeling) {
            titlePulse.stop();
            title.setScaleX(1);
            title.setScaleY(1);
            title.setText("REEL IT IN!");

            reactionBar.setVisible(false);
            reactionBar.setManaged(false);
        }

        startedReeling = true;
        isReeling = true;

        return true;
    }

    private void finish(boolean success, String message) {

        if (finished) {
            return;
        }

        finished = true;

        if (timer != null) {
            timer.stop();
        }

        if (titlePulse != null) {
            titlePulse.stop();
        }

        Color rarityColor = UIStyle.rarityColor(item.getRarity());
        boolean shiny = isShinyFish();

        if (success) {

            // รายละเอียดของแต่ละแบบ (ปลา: น้ำหนัก/ราคา, ขยะ: ราคา, หีบ: ของข้างใน)
            String text = message + "\n" + item.getResultText();

            if (item instanceof BossFish) {
                // ปลาบอส: ลงสมุดสะสม (ช่อง Boss) อย่างเดียว ไม่เข้ากระเป๋า ไม่ได้เงิน
                BossFish boss = (BossFish) item;
                boolean firstTime = player.catchBoss(boss);

                if (firstTime) {
                    text += "\n** NEW BOSS TROPHY! **";
                }

                resultLabel.setGraphic(FishArt.createCanvas(boss.getName(), 3));

            } else if (item instanceof Fish) {
                Fish fish = (Fish) item;

                // ตรวจก่อนบันทึก ว่าเป็นปลาชนิดใหม่หรือไม่
                boolean isNewSpecies = !player.hasDiscovered(fish.getName());

                // เพิ่มปลาเข้า Inventory และบันทึกลงสมุดสะสมปลา
                int reward = player.catchFish(fish);

                if (shiny) {
                    text += "\n** SHINY! **";
                }
                if (isNewSpecies) {
                    text += "\n** NEW SPECIES! **";
                }
                if (reward > 0) {
                    text += "\nCollection reward: +" + reward + " Coins";
                }

                resultLabel.setGraphic(FishArt.createCanvas(fish.getName(), 3, shiny));
            } else {
                // ของแปลก: ขยะเข้ากระเป๋า / หีบเปิดเลย แล้วแสดงรูปจาก ItemArt
                collectOddItem();
                resultLabel.setGraphic(ItemArt.createCanvas(item.getName(), 4));
            }

            // นับความคืบหน้าบอร์ดเควส (ปลา ขยะ หรือหีบ แต่ละเควสตัดสินเองว่านับไหม)
            text += getQuestText();

            resultLabel.setText(text);

            // สีข้อความตามความหายาก (ขยะ = เทา, หีบ = ทอง)
            resultLabel.setTextFill(rarityColor);
            resultLabel.setContentDisplay(ContentDisplay.TOP);

            SoundManager.play("catch");

        } else {

            String failText = message + "\nYou didn't catch the fish.";

            // บอสหลุด: ใบ้ว่าต้องอัปเกรดอุปกรณ์
            if (item instanceof BossFish) {
                failText = message + "\n" + item.getName() + " got away...\nUpgrade your Reel and Line!";
            }

            resultLabel.setText(failText);

            resultLabel.setTextFill(Color.WHITE);
            resultLabel.setGraphic(null);

            SoundManager.play("fail");
        }

        // เก็บเบ็ดและซ่อนทุ่นหลังจบการตกปลา
        if (fishingWorld != null) {
            fishingWorld.finishFishing(success, item.getName(), item.getRarity(), rarityColor, shiny);
        }

        // เอากรอบมินิเกมออกจากฉาก
        if (gameArea != null) {
            gameArea.getChildren().remove(panel);
        }

        // ล้าง Event ของ Minigame
        previousScene.setOnKeyPressed(null);
        previousScene.setOnKeyReleased(null);
        previousScene.setOnMousePressed(null);
        previousScene.setOnMouseReleased(null);

        // กลับไปควบคุมเกม โดยไม่เปิด Alert
        onFinished.run();
    }

    /**
     * อัปเดตเควสด้วยของที่ตกได้ แล้วคืนข้อความที่จะต่อท้ายผล
     * เช่น "Quest: Catch 2 Salmon (1/2)" หรือ "Quest done: Catch 2 Salmon!"
     */
    private String getQuestText() {
        ArrayList<Quest> progressed = player.getQuests().onCatch(item, night, deepWater);
        String text = "";

        for (Quest quest : progressed) {
            if (quest.isComplete()) {
                text += "\nQuest done: " + quest.getDescription() + "!";
            } else {
                text += "\nQuest: " + quest.getDescription() + " (" + quest.getProgressText() + ")";
            }
        }
        return text;
    }

    /** ของที่ติดเบ็ดเป็นปลาตัวเรืองแสงไหม (ของแปลกไม่มีตัวเรืองแสง) */
    private boolean isShinyFish() {
        if (item instanceof Fish) {
            Fish fish = (Fish) item;
            return fish.isShiny();
        }
        return false;
    }

    /** เก็บของแปลก: ขยะเข้ากระเป๋า, หีบสมบัติเปิดทันที (ได้เหยื่อ) */
    private void collectOddItem() {
        if (item instanceof JunkItem) {
            player.catchJunk((JunkItem) item);
        } else if (item instanceof TreasureChest) {
            player.openTreasure((TreasureChest) item);
        }
    }
}
